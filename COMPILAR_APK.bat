@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME (
  if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
)
call gradlew.bat :app:assembleDebug
if errorlevel 1 exit /b 1
if not exist "entrega" mkdir "entrega"
copy /y "app\build\outputs\apk\debug\app-debug.apk" "entrega\CloiShop.apk"
echo APK generado en entrega\CloiShop.apk
endlocal
