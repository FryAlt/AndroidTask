# Задания "Технологии кроссплатформенной разработки" Android (часть 2)

## Студент

**ФИО:** Власов Данила Игоревич

**Группа:** АУБПоз-23

## Функционал по заданиям

### Задание 1. Текстовое зеркало

- В [MainActivity](projects/Task1_TextMirror/app/src/main/java/ru/study/task1/MainActivity.kt) обработчик `TextWatcher` сразу копирует ввод в блок над полем.
- В поле текст тёмный, в блоке — мятный. При повороте экрана введённый текст сохраняется.

[Инструкция](projects/Task1_TextMirror/README.md) · [Скачать ZIP](delivery/Task1_TextMirror.zip)

### Задание 2. Калькулятор

- На [экране калькулятора](projects/Task2_Calculator/app/src/main/java/ru/study/task2/MainActivity.kt) есть цифры 0–9, четыре арифметических действия, кнопка результата и очистка ввода.
- [Калькулятор](projects/Task2_Calculator/app/src/main/java/ru/study/task2/Calculator.kt) выполняет действия последовательно, поддерживает дроби, проценты и повторное нажатие `=`.
- [Тесты](projects/Task2_Calculator/app/src/test/java/ru/study/task2/CalculatorTest.kt) проверяют вычисления, обработку деления на ноль и восстановление состояния.

[Инструкция](projects/Task2_Calculator/README.md) · [Скачать ZIP](delivery/Task2_Calculator.zip)

### Задание 3. Регистрация и авторизация

- [Android-клиент](projects/Task3_Accounts/android/app/src/main/java/ru/study/task3/MainActivity.kt) отправляет данные регистрации и входа на сервер для проверки.
- [Сервер Spring Boot](projects/Task3_Accounts/server/src/main/kotlin/ru/study/server/Application.kt) реализует CRUD по маршрутам `/api/users` и `/api/users/{id}`. Просматривать, изменять и удалять можно только свою учётную запись.
- В [базе H2](projects/Task3_Accounts/server/src/main/resources/schema.sql) хранятся логин, электронная почта и хеш пароля PBKDF2.

[Запуск и описание API](projects/Task3_Accounts/README.md) · [Скачать ZIP](delivery/Task3_Accounts.zip)

### Задание 4. Библиотека

- [Сервер](projects/Task4_BookLibrary/server/src/main/kotlin/ru/study/server/Application.kt) отдаёт весь каталог книг по запросу `GET /api/books`.
- При запуске [приложение](projects/Task4_BookLibrary/android/app/src/main/java/ru/study/task4/MainActivity.kt) загружает каталог и сохраняет его в [SQLite](projects/Task4_BookLibrary/android/app/src/main/java/ru/study/task4/BookDatabase.kt).
- После входа пользователь видит названия, авторов и годы издания. Если обновление не удалось, на экране остаются сохранённые книги.

[Запуск и проверка локальной базы](projects/Task4_BookLibrary/README.md) · [Скачать ZIP](delivery/Task4_BookLibrary.zip)

## Запуск

Проекты написаны на Kotlin. Для сборки нужны Android Studio, Android SDK 35 и JDK 17. В заданиях 1 и 2 откройте папку проекта, в заданиях 3 и 4 — подпапку `android`.

Для заданий 3 и 4 сначала запустите соответствующий сервер из папки `server` командой `.\gradlew.bat bootRun`. Оба используют порт 8080, поэтому запускайте их по очереди. Адрес сервера для эмулятора — `http://10.0.2.2:8080`.

В каждом ZIP есть исходники и отладочный APK в папке `artifacts`. В архивах заданий 3 и 4 там же находится готовый `study-server.jar`.
