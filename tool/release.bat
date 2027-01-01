@echo off
chcp 65001 > nul
echo ========================================
echo BUILD & RELEASE HK-AutoStartApps-release
echo ========================================

cd /d "%~dp0\.."

set /p vname="Nhap Version Name (vd: 1.0.1): "
if "%vname%"=="" set vname=1.0.1

set /p vcode="Nhap Version Code (vd: 2): "
if "%vcode%"=="" set vcode=2

set /p notes="Nhap ghi chu release: "
if "%notes%"=="" set notes=Cap nhat phien ban moi.

echo Dang build Release APK...
call gradlew assembleRelease

if errorlevel 1 (
    echo [LOI] Build APK that bai!
    pause
    exit /b %errorlevel%
)

echo Build thanh cong!
if not exist release mkdir release

set "apk_name=HK-AutoStartApps-v%vname%.apk"
copy /y "app\build\outputs\apk\release\app-release.apk" "release\%apk_name%"

echo Tao file version.json...
(
echo {
echo   "versionCode": %vcode%,
echo   "versionName": "%vname%",
echo   "apkUrl": "https://raw.githubusercontent.com/hoangkienpr/HK-Auto-Start-Apps-release/main/release/%apk_name%",
echo   "releaseNotes": "%notes%"
echo }
) > "release\version.json"

echo Dang push len repo release...
git add release/
git commit -m "Release v%vname% (Code %vcode%): %notes%"
git push release-origin HEAD:main

echo ========================================
echo RELEASE HOAN TAT VA DAY LEN GITHUB THANH CONG!
echo ========================================
pause
