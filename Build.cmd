@echo off
setlocal
cd /d "%~dp0" || exit /b 1
call gradlew.bat --console=plain :app:assembleDebug %*
if errorlevel 1 exit /b 1
set "APK=%~dp0app\build\outputs\apk\debug\app-debug.apk"
if defined ANDROID_HOME (
    call "%ANDROID_HOME%\build-tools\35.0.0\apksigner.bat" verify --verbose "%APK%" || exit /b 1
)
echo APK ready: %APK%
