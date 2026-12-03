# Задание 4

Развитие задания 3. При каждом запуске приложение запрашивает GET /api/books и атомарно заменяет содержимое локальной SQLite. После входа список читается из SQLite. Кнопка обновления повторяет синхронизацию. Если сеть недоступна, предыдущий список сохраняется и отображается сообщение. Пустой успешный ответ очищает кеш. Регистрация и вход требуют работающего сервера.

## Запуск Android

Откройте подпапку `android` в Android Studio. Сервер находится в подпапке `server` и запускается отдельно.

1. Установите Android SDK Platform 35 и Build-Tools 34.0.0 через SDK Manager.
2. Для Gradle выберите JDK 17 (Settings → Build Tools → Gradle → Gradle JDK).
3. Дождитесь Gradle Sync. При первой сборке нужен интернет.
4. Запустите `app` на эмуляторе или устройстве с Android 8.0 (API 26) и выше.

Используются Kotlin 2.1.0, Android Gradle Plugin 8.7.3, Gradle Wrapper 8.9. Интерфейс без Compose и сторонних UI-библиотек. `local.properties` создаётся Android Studio под ваш SDK.

Сборка из PowerShell в `android`:

```powershell
.\gradlew.bat assembleDebug
```

Готовый APK лежит в `artifacts/app-debug.apk`. Это отладочная сборка.

## Запуск сервера

Установите JDK 17. Откройте PowerShell в `server`:

```powershell
.\gradlew.bat bootRun
```

Либо запустите приложенную сборку из этой же папки:

```powershell
java -jar ..\artifacts\study-server.jar
```

Сервер слушает порт 8080. Таблицы создаются автоматически. Файловая база находится в `server/data/studydb.mv.db`; данные сохраняются после перезапуска. У заданий 3 и 4 отдельные серверы — запускайте по одному, чтобы не занимать одинаковый порт.

В Android оставьте адрес `http://10.0.2.2:8080`: это адрес компьютера из стандартного эмулятора Android Studio. Если используется `adb reverse tcp:8080 tcp:8080`, можно указать `http://127.0.0.1:8080`. Для физического устройства через Wi-Fi нужен HTTPS-адрес сервера: незашифрованный HTTP разрешён только для локальных адресов, перечисленных в `network_security_config.xml`.

Создайте аккаунт в приложении: логин 3–40 букв/цифр/_, пароль 6–128 символов, корректная почта. Демо-аккаунты заранее не создаются. Пароли хешируются PBKDF2-HMAC-SHA256 (210000 итераций и случайная соль); API не возвращает пароль или хеш. Токен действует 24 часа, хранится в памяти сервера и сбрасывается после его перезапуска. Выход удаляет токен; для следующего входа требуется сервер. Это учебная реализация, без восстановления пароля и ограничения частоты запросов.

## API пользователей

JSON: `{"login":"student","password":"secret123","email":"student@example.com"}`.

| Метод | Путь | Результат |
|---|---|---|
| POST | /api/auth/register | Создать пользователя, вернуть token и user; 201 |
| POST | /api/auth/login | Проверить логин и пароль, вернуть token и user |
| POST | /api/auth/logout | Завершить сессию; 204 |
| POST | /api/users | CRUD Create, создать пользователя; 201 |
| GET | /api/users | CRUD Read, список с текущим пользователем |
| GET | /api/users/{id} | Получить пользователя |
| PUT | /api/users/{id} | CRUD Update, заменить логин, пароль и почту |
| DELETE | /api/users/{id} | CRUD Delete; 204 |

Для GET/PUT/DELETE и выхода нужен заголовок `Authorization: Bearer <token>`. Пользователь может читать, изменять и удалять только свой аккаунт. Регистрация и POST /users публичные. Конфликт логина/почты — 409, неверные данные — 400, неверный пароль/токен — 401, чужой аккаунт — 403, отсутствующая запись — 404. При удалении аккаунта его сессии прекращаются.

Пример проверки в PowerShell:

```powershell
$body = @{login='student'; password='secret123'; email='student@example.com'} | ConvertTo-Json
$session = Invoke-RestMethod http://localhost:8080/api/auth/register -Method Post -ContentType 'application/json' -Body $body
$headers = @{Authorization="Bearer $($session.token)"}
Invoke-RestMethod http://localhost:8080/api/users -Headers $headers
```

## Книги и локальная база

Дополнительная сущность `books`: id, title, author, year. Три примера создаются в H2 автоматически. `GET /api/books` доступен до входа и возвращает JSON-массив. Локальная таблица `books` создаётся через SQLiteOpenHelper, без Room. Синхронизация работает вне UI-потока, запись выполняется в транзакции. Экран библиотеки доступен после авторизации.

Проверка кеша: войдите, дождитесь «Синхронизировано книг: 3», остановите сервер и нажмите «Обновить с сервера». Книги остаются на экране. Можно проверить SQLite через Android Studio → App Inspection → Database Inspector.

Если эмулятор показывает `timeout` при обращении к 10.0.2.2, выполните `adb reverse tcp:8080 tcp:8080` (ADB находится в Android SDK/platform-tools), затем задайте в приложении `http://127.0.0.1:8080`.
