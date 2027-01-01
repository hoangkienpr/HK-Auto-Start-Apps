@echo off
chcp 65001 > nul
echo ========================================
echo PUSH SOURCE CODE TO HK-Auto-Start-Apps
echo ========================================

cd /d "%~dp0\.."
git add .
set /p commit_msg="Nhap noi dung commit (Enter de dung mac dinh 'Update source code'): "
if "%commit_msg%"=="" set commit_msg=Update source code

git commit -m "%commit_msg%"
git push origin HEAD

echo ========================================
echo DA PUSH SOURCE CODE THANH CONG!
echo ========================================
pause
