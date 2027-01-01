@echo off
chcp 65001 > nul
echo ========================================
echo BUILD & RELEASE HK-Auto-Start-Apps-release
echo ========================================

cd /d "%~dp0\.."
echo Dang build Release APK...
call gradlew assembleRelease

if errorlevel 1 (
    echo [LOI] Build APK that bai!
    pause
    exit /b %errorlevel%
)

echo Build thanh cong!
git add app/build/outputs/apk/release/app-release.apk
set /p rel_msg="Nhap ghi chu release (Enter de dung mac dinh 'New release APK'): "
if "%rel_msg%"=="" set rel_msg=New release APK

git commit -m "%rel_msg%"
git push release-origin HEAD

echo ========================================
echo RELEASE HOAN TAT!
echo ========================================
pause
