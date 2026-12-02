package ru.study.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@SpringBootApplication class Application

fun main(args: Array<String>) {
    runApplication<Application>(*args)
}

data class User(val id: Long, val login: String, val email: String)

data class Credentials(val login: String = "", val password: String = "", val email: String = "")

data class Session(val userId: Long, val expires: Instant)

object Passwords {
    private fun derive(password: String, salt: ByteArray) =
        PBEKeySpec(password.toCharArray(), salt, 210000, 256).let { spec ->
            try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }

    fun hash(password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return Base64.getEncoder().encodeToString(salt) +
            ":" +
            Base64.getEncoder().encodeToString(derive(password, salt))
    }

    fun matches(password: String, hash: String): Boolean {
        val parts = hash.split(':')
        return MessageDigest.isEqual(
            derive(password, Base64.getDecoder().decode(parts[0])),
            Base64.getDecoder().decode(parts[1]),
        )
    }
}

@RestController
@RequestMapping("/api")
class Api(private val db: JdbcTemplate) {
    private val sessions = ConcurrentHashMap<String, Session>()

    private fun fail(status: HttpStatus, message: String): Nothing =
        throw ResponseStatusException(status, message)

    private fun find(id: Long): User =
        db.query(
                "SELECT id,login,email FROM users WHERE id=?",
                { rs, _ -> User(rs.getLong(1), rs.getString(2), rs.getString(3)) },
                id,
            )
            .firstOrNull() ?: fail(HttpStatus.NOT_FOUND, "Пользователь не найден")

    private fun owner(auth: String?, id: Long? = null): Long {
        val token =
            auth?.takeIf { it.startsWith("Bearer ") }?.removePrefix("Bearer ")
                ?: fail(HttpStatus.UNAUTHORIZED, "Войдите в аккаунт")
        val session = sessions[token] ?: fail(HttpStatus.UNAUTHORIZED, "Сессия недействительна")
        if (session.expires.isBefore(Instant.now())) {
            sessions.remove(token)
            fail(HttpStatus.UNAUTHORIZED, "Сессия истекла")
        }
        if (id != null && id != session.userId)
            fail(HttpStatus.FORBIDDEN, "Доступ только к своему аккаунту")
        find(session.userId)
        return session.userId
    }

    private fun validate(c: Credentials) {
        if (!c.login.matches(Regex("[A-Za-zА-Яа-яЁё0-9_]{3,40}")))
            fail(HttpStatus.BAD_REQUEST, "Логин: от 3 до 40 букв, цифр или _")
        if (c.password.length !in 6..128)
            fail(HttpStatus.BAD_REQUEST, "Пароль: от 6 до 128 символов")
        if (c.email.length > 254 || !c.email.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")))
            fail(HttpStatus.BAD_REQUEST, "Некорректная почта")
    }

    private fun create(c: Credentials): User {
        validate(c)
        db.update(
            "INSERT INTO users(login,password_hash,email) VALUES(?,?,?)",
            c.login,
            Passwords.hash(c.password),
            c.email.lowercase(),
        )
        return db.query(
                "SELECT id,login,email FROM users WHERE login=?",
                { rs, _ -> User(rs.getLong(1), rs.getString(2), rs.getString(3)) },
                c.login,
            )
            .single()
    }

    private fun session(user: User): Map<String, Any> {
        sessions.entries.removeIf { it.value.expires.isBefore(Instant.now()) }
        val token =
            Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
        sessions[token] = Session(user.id, Instant.now().plusSeconds(86400))
        return mapOf("token" to token, "user" to user)
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@RequestBody c: Credentials) = session(create(c))

    @PostMapping("/auth/login")
    fun login(@RequestBody c: Credentials): Map<String, Any> {
        if (c.password.length > 128) fail(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль")
        val row =
            db.query(
                    "SELECT id,password_hash FROM users WHERE login=?",
                    { rs, _ -> rs.getLong(1) to rs.getString(2) },
                    c.login,
                )
                .firstOrNull()
        if (row == null || !Passwords.matches(c.password, row.second))
            fail(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль")
        return session(find(row.first))
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@RequestHeader("Authorization", required = false) auth: String?) {
        owner(auth)
        sessions.remove(auth!!.removePrefix("Bearer "))
    }

    @GetMapping("/users")
    fun users(@RequestHeader("Authorization", required = false) auth: String?) =
        listOf(find(owner(auth)))

    @GetMapping("/users/{id}")
    fun user(
        @RequestHeader("Authorization", required = false) auth: String?,
        @PathVariable id: Long,
    ): User {
        owner(auth, id)
        return find(id)
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    fun postUser(@RequestBody c: Credentials) = create(c)

    @PutMapping("/users/{id}")
    fun update(
        @RequestHeader("Authorization", required = false) auth: String?,
        @PathVariable id: Long,
        @RequestBody c: Credentials,
    ): User {
        owner(auth, id)
        validate(c)
        db.update(
            "UPDATE users SET login=?,password_hash=?,email=? WHERE id=?",
            c.login,
            Passwords.hash(c.password),
            c.email.lowercase(),
            id,
        )
        return find(id)
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @RequestHeader("Authorization", required = false) auth: String?,
        @PathVariable id: Long,
    ) {
        owner(auth, id)
        db.update("DELETE FROM users WHERE id=?", id)
        sessions.entries.removeIf { it.value.userId == id }
    }

    private fun books() =
        db.query(
            "SELECT id,title,author,publication_year FROM books ORDER BY id",
            { rs, _ ->
                mapOf(
                    "id" to rs.getLong(1),
                    "title" to rs.getString(2),
                    "author" to rs.getString(3),
                    "year" to rs.getInt(4),
                )
            },
        )

    @GetMapping("/books") fun getBooks() = books()
}

@RestControllerAdvice
class Errors {
    @ExceptionHandler(ResponseStatusException::class)
    fun status(ex: ResponseStatusException) =
        org.springframework.http.ResponseEntity.status(ex.statusCode)
            .body(mapOf("message" to (ex.reason ?: "Ошибка запроса")))

    @ExceptionHandler(DuplicateKeyException::class)
    fun duplicate() =
        org.springframework.http.ResponseEntity.status(409)
            .body(mapOf("message" to "Логин или почта уже заняты"))

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun badJson() = mapOf("message" to "Некорректный JSON")
}
