# Volna

[English version](README.md)

Volna — музыкальный проигрыватель для Android на Kotlin, Jetpack Compose и Media3. Это папка проекта для Android Studio.

## Возможности

- Музыка из выбранных папок и подпапок. Библиотеку можно обновить или убрать из неё папку, не удаляя файлы.
- Полный и мини-плеер с паузой, перемоткой, очередью, переключением, повтором и случайным порядком для локальных треков. Media3 отвечает за фон и системные кнопки.
- Top 100 по реальным прослушиваниям и 12 встроенных радиостанций. Англоязычные станции идут первыми.
- Английский или русский интерфейс, тёмная и светлая темы. В настройках указаны контакты разработчика.
- Очередь и позиция восстанавливаются без автозапуска звука.

## Запуск И Сборка

Нужны Android SDK 36 и JDK 17 либо встроенный Gradle JDK Android Studio. Открой эту папку в Android Studio. Если Gradle не находит SDK, проверь значение `sdk.dir` в локальном файле `local.properties`.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

Для установки debug-сборки на тестовое устройство используй Run в Android Studio. В macOS/Linux используй `./gradlew` вместо `gradlew.bat`.

Gradle создаёт release-файл `app/build/outputs/apk/release/app-release.apk`. Актуальная локальная копия — `releases/Volna-1.0.0-android.apk`; она не обновляется автоматически. Версия **1.0.0 (сборка 1)**, пакет `dev.viktoryarmarkin.volna.kotlin`. В APK входят ARM64, ARMv7, x86 и x86_64; нужен Android 7.0 (API 24) или новее. Подпись выполнена ключом разработки.

## Архитектура

Исходники: `app/src/main/java/dev/viktoryarmarkin/volna`.

| Блок | Назначение |
| --- | --- |
| Model (`models`) | Хранит состояние библиотеки и плеера, правила подсчёта и каталог радио. `models/services` отвечает за хранилище, доступ к папкам и Media3. |
| View (`views`) | Экраны Compose читают `StateFlow` моделей и передают действия контроллеру. |
| Controller (`controllers/AppController.kt`) | Передаёт команды пользователя. Собственного наблюдаемого состояния у него нет. |

`VolnaApplication` создаёт общие объекты приложения, `MainActivity` запускает Compose. Звуком управляет сервис. Слоя ViewModel нет. Надписи находятся в `app/src/main/res/values/strings.xml` и `app/src/main/res/values-ru/strings.xml`.

## Проверки И Ограничения

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Результаты на 27 ноября 2026 года: 18 модульных тестов и 11 тестов на эмуляторе прошли; Android Lint сообщил о 0 ошибках и 26 предупреждениях. Полная проверка release APK на физическом телефоне не зафиксирована. Android-тесты не проверяют доступность радиопотоков.

[Каталог радио](app/src/main/java/dev/viktoryarmarkin/volna/models/RadioCatalog.kt) содержит адреса потоков и ссылки на логотипы. Доступность зависит от сети и вещателя. Перед выпуском в магазине нужно проверить подпись и условия использования сторонних потоков и логотипов.

