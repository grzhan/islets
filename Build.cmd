@echo off
setlocal
set "JAVA_HOME=E:\Flink\jdk-21"
set "ANDROID_HOME=E:\PicoDev\AndroidSDK"
set "ANDROID_USER_HOME=E:\PicoDev\android-user"
set "GRADLE_USER_HOME=E:\PicoDev\gradle-cache"
set "TEMP=E:\PicoDev\temp"
set "TMP=%TEMP%"
set "PATH=%JAVA_HOME%\bin;D:\platform-tools;%PATH%"
cd /d "%~dp0" || exit /b 1
call E:\PicoDev\gradle-8.10.2\bin\gradle.bat -I local-output.gradle --console=plain --max-workers=8 -Pkotlin.incremental=false :app:assembleDebug %*
if errorlevel 1 exit /b 1
set "APK=E:\PicoDev\build\Islets\app\outputs\apk\debug\app-debug.apk"
call "%ANDROID_HOME%\build-tools\35.0.0\apksigner.bat" verify --verbose "%APK%" || exit /b 1
copy /y "%APK%" "%~dp0..\Islets-debug.apk" >nul || exit /b 1
echo APK ready: %~dp0..\Islets-debug.apk


