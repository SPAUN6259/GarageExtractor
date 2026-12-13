# Garage Extractor (Android)

Приложение копирует `Garage.dat` из:

`/storage/emulated/0/Android/data/com.hutchgames.cccg/files/Garage.dat`

в общую папку `Download`.

## Функции
- Автоматическая попытка найти файл.
- Выбор папки через системный диалог Android (если версия Android разрешает выбрать `Android/data`).
- Выбор самого файла через системный диалог.
- Копирование через Shizuku (если Shizuku запущен и выдал приложению разрешение).

Ограничения Android 11–16 могут блокировать системный файловый диалог. Shizuku не является root и не гарантирует доступ к `Android/data` на каждой прошивке. Приложение только копирует файл, исходник не меняется.

## Сборка APK через GitHub Actions

В репозитории уже есть workflow: `.github/workflows/build-apk.yml`.

1. Создайте пустой репозиторий на https://github.com/new
2. Назовите его, например, `GarageExtractor`. Для простоты выберите **Public** или **Private** — оба варианта подходят.
3. На странице репозитория нажмите **Add file → Upload files**.
4. Распакуйте этот ZIP на компьютере.
5. Загрузите **содержимое папки `GarageExtractor_GitHub`**, а не сам ZIP:
   - в корне GitHub должны оказаться `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `.gitignore`, `README.md` (или `README_RU.md`);
   - папки `app/` и `.github/`.
   - важно: `.github` — скрытая папка. Убедитесь, что она тоже загружена; внутри должен быть `workflows/build-apk.yml`.
6. Нажмите **Commit changes**.
7. Откройте вкладку **Actions**. Workflow `Build Android APK` должен запуститься автоматически.
8. Дождитесь зелёной отметки успешной сборки. Откройте запуск workflow и внизу страницы найдите **Artifacts**.
9. Скачайте `GarageExtractor-debug-apk`. Внутри будет `app-debug.apk`.

Если workflow не запустился автоматически: **Actions → Build Android APK → Run workflow**.

## Установка APK
Перенесите `app-debug.apk` на телефон и откройте его. Android может попросить разрешить установку приложений из используемого файлового менеджера/браузера.

## Shizuku
Установите Shizuku только из официального источника: https://shizuku.rikka.app/
Запустите его способом, который поддерживает ваш Android (часто — через Wireless debugging), затем откройте Garage Extractor и нажмите **«Скопировать через Shizuku»**. Подтвердите запрос разрешения.

## Технические параметры
- Min SDK: 26 (Android 8.0)
- Compile SDK: 35
- Target SDK: 28
- Version: 1.1
