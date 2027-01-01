@echo off
chcp 65001 > nul
echo ========================================
echo BUILD RELEASE APK (LOCAL)
echo ========================================

cd /d "%~dp0\.."
echo Dang build Release APK...
call gradlew.bat assembleRelease

if errorlevel 1 (
    echo [LOI] Build APK that bai!
    pause
    exit /b %errorlevel%
)

echo ========================================
echo BUILD THANH CONG!
echo File APK nam tai:
echo app\build\outputs\apk\release\app-release.apk
echo ========================================
pause
