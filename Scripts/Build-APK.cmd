@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0..\Source-Code\Android"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
call gradlew.bat --no-daemon --max-workers 2 clean assembleDebug lintDebug
if errorlevel 1 goto fail
set "APK=%CD%\app\build\outputs\apk\debug\app-debug.apk"
call "%ANDROID_HOME%\build-tools\35.0.0\apksigner.bat" verify --verbose "%APK%"
if errorlevel 1 goto fail
if not exist "..\..\APK" mkdir "..\..\APK"
copy /Y "%APK%" "..\..\APK\TengerAI-local-debug.apk"
echo APK хавтсанд шинэ хувилбар бэлэн боллоо.
pause
exit /b 0
:fail
echo Бүтээхэд алдаа гарлаа. JDK 17, Android SDK 35, Build Tools 35.0.0 суусан эсэхийг шалгана уу.
pause
exit /b 1
