# Задание 1

EditText передаёт каждое изменение в TextView через TextWatcher. Над полем текст мятного цвета на тёмно-синем фоне, в самом поле — тёмно-синий. Состояние сохраняется при повороте экрана.

## Запуск Android

Откройте эту папку в Android Studio.

1. Установите Android SDK Platform 35 и Build-Tools 34.0.0 через SDK Manager.
2. Для Gradle выберите JDK 17 (Settings → Build Tools → Gradle → Gradle JDK).
3. Дождитесь Gradle Sync. При первой сборке нужен интернет.
4. Запустите `app` на эмуляторе или устройстве с Android 8.0 (API 26) и выше.

Используются Kotlin 2.1.0, Android Gradle Plugin 8.7.3, Gradle Wrapper 8.9. Интерфейс без Compose и сторонних UI-библиотек. `local.properties` создаётся Android Studio под ваш SDK.

Сборка из PowerShell в этой папке:

```powershell
.\gradlew.bat assembleDebug
```

Готовый APK лежит в `artifacts/app-debug.apk`. Это отладочная сборка.
