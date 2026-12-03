package ru.study.task4

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("session", MODE_PRIVATE) }
    private var registering = false
    private var busy = false
    private var syncNote = ""
    private lateinit var status: TextView
    private lateinit var login: EditText
    private lateinit var password: EditText
    private lateinit var email: EditText
    private lateinit var address: EditText
    private var home = false
    private val database by lazy { BookDatabase(this) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        authScreen()
        syncBooks()
    }

    private fun authScreen() {
        home = false
        screen(
            if (registering) "Создать аккаунт" else "Вход",
            "Библиотека",
        )
        address =
            field("Адрес сервера", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
                .apply { setText(prefs.getString("url", "http://10.0.2.2:8080")) }
        login = field("Логин")
        password =
            field(
                "Пароль (от 6 символов)",
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            )
        email =
            field(
                    "Электронная почта",
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                )
                .apply { visibility = if (registering) View.VISIBLE else View.GONE }
        button(if (registering) "Зарегистрироваться" else "Войти") { submit() }
        button(if (registering) "Уже есть аккаунт — войти" else "Создать новый аккаунт", secondary = true) {
            if (!busy) {
                registering = !registering
                authScreen()
            }
        }
        status = label("", 15)
    }

    private fun submit() {
        if (busy) return
        val l = login.text.toString().trim()
        val p = password.text.toString()
        val e = email.text.toString().trim()
        if (
            l.isEmpty() ||
                p.isEmpty() ||
                (registering &&
                    (p.length < 6 || !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()))
        ) {
            status.text = "Заполните поля: пароль от 6 символов и корректная почта"
            return
        }
        val url = address.text.toString().trim().trimEnd('/')
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            status.text = "Адрес должен начинаться с http:// или https://"
            return
        }
        prefs.edit().putString("url", url).apply()
        val path = if (registering) "/api/auth/register" else "/api/auth/login"
        busy = true
        status.text = "Отправка данных…"
        executor.execute {
            try {
                val result =
                    JSONObject(
                        request(
                            "POST",
                            path,
                            JSONObject().put("login", l).put("password", p).put("email", e),
                        )
                    )
                prefs
                    .edit()
                    .putString("token", result.getString("token"))
                    .putString("login", result.getJSONObject("user").getString("login"))
                    .apply()
                runOnUiThread {
                    busy = false
                    showHome()
                }
                syncBooks()
            } catch (ex: Exception) {
                runOnUiThread {
                    busy = false
                    status.text = ex.message ?: "Ошибка подключения"
                }
            }
        }
    }

    private fun showHome() {
        home = true
        screen(
            "Здравствуйте, ${prefs.getString("login","")}!",
            "Библиотека",
        )
        status = label(syncNote, 15)
        button("Обновить с сервера") { syncBooks() }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list, LinearLayout.LayoutParams(-1, -2))
        val books = database.all()
        if (books.isEmpty())
            list.addView(
                TextView(this).apply {
                    text = "Книг пока нет. Нажмите «Обновить с сервера»."
                    textSize = 18f
                }
            )
        books.forEach { b ->
            list.addView(
                TextView(this).apply {
                    text = android.text.SpannableString("${b.title}\n${b.author} • ${b.year}").apply {
                        setSpan(android.text.style.StyleSpan(Typeface.BOLD), 0, b.title.length, 0)
                        setSpan(android.text.style.RelativeSizeSpan(0.8f), b.title.length, length, 0)
                    }
                    background = panel(paper, 18)
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
                    setLineSpacing(dp(4).toFloat(), 1f)
                    textSize = 20f
                    setTextColor(ink)
                    setPadding(dp(18), dp(16), dp(18), dp(16))
                }
            )
        }
        button("Выйти", secondary = true) {
            val oldToken = prefs.getString("token", "") ?: ""
            prefs.edit().remove("token").remove("login").apply()
            executor.execute {
                try {
                    request("POST", "/api/auth/logout", token = oldToken)
                } catch (_: Exception) {}
            }
            registering = false
            authScreen()
        }
    }

    private fun syncBooks() {
        executor.execute {
            try {
                val array = JSONArray(request("GET", "/api/books"))
                val books =
                    (0 until array.length()).map {
                        val b = array.getJSONObject(it)
                        Book(
                            b.getLong("id"),
                            b.getString("title"),
                            b.getString("author"),
                            b.getInt("year"),
                        )
                    }
                database.replace(books)
                syncNote = "Синхронизировано книг: ${books.size}"
            } catch (_: Exception) {
                syncNote = "Сервер недоступен. Сохранённых книг: ${database.all().size}"
            }
            runOnUiThread { if (home && !isDestroyed) showHome() }
        }
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        token: String = prefs.getString("token", "") ?: "",
    ): String {
        val base = prefs.getString("url", "http://10.0.2.2:8080")!!
        val connection = URL(base + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            if (token.isNotBlank()) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }
            val code = connection.responseCode
            val text =
                (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() } ?: ""
            if (code !in 200..299)
                throw Exception(
                    try {
                        JSONObject(text).getString("message")
                    } catch (_: Exception) {
                        "Ошибка сервера: $code"
                    }
                )
            return text
        } finally {
            connection.disconnect()
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private lateinit var root: LinearLayout

    private val ink = Color.rgb(10, 32, 52)
    private val mint = Color.rgb(55, 222, 179)
    private val paper = Color.rgb(244, 245, 249)
    private val pale = Color.rgb(213, 248, 238)
    private val muted = Color.rgb(84, 101, 119)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun panel(fill: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }

    private fun screen(title: String, subtitle: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(30), dp(22), dp(22))
        }
        val frame = FrameLayout(this).apply {
            fitsSystemWindows = true
            setBackgroundColor(Color.WHITE)
            addView(ScrollView(context).apply {
                isFillViewport = true
                addView(root)
            })
        }
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(frame)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(ink, 28)
            setPadding(dp(22), dp(22), dp(22), dp(24))
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })
        header.addView(TextView(this).apply {
            text = subtitle.uppercase()
            letterSpacing = 0.1f
            textSize = 12f
            setTextColor(mint)
            setTypeface(null, Typeface.BOLD)
        })
        header.addView(TextView(this).apply {
            text = title
            textSize = 30f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun label(value: String, size: Int): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(ink)
            root.addView(this)
        }

    private fun field(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText =
        EditText(this).apply {
            hint = hintText
            inputType = type
            textSize = 17f
            setSingleLine(true)
            setTextColor(ink)
            setHintTextColor(muted)
            background = panel(paper, 16)
            setOnFocusChangeListener { _, focused ->
                background = panel(paper, 16).apply {
                    if (focused) setStroke(dp(2), Color.rgb(20, 163, 132))
                }
            }
            setPadding(dp(18), dp(12), dp(18), dp(12))
            minHeight = dp(58)
            root.addView(this, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }

    private fun Button.style(fill: Int) {
        stateListAnimator = null
        background = RippleDrawable(ColorStateList.valueOf(0x33009988), panel(fill, 18), null)
        setPadding(0, 0, 0, 0)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun button(title: String, secondary: Boolean = false, action: () -> Unit) =
        Button(this).apply {
            text = title
            isAllCaps = false
            textSize = if (secondary) 16f else 18f
            style(if (secondary) Color.WHITE else mint)
            setTextColor(ink)
            minHeight = dp(56)
            root.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            setOnClickListener { action() }
        }
}
