param(
    [string]$Version = "",
    [int]$VersionCode = 0,
    [string]$Notes = ""
)

# Navigate to project root (parent of tool directory)
Set-Location "$PSScriptRoot\.."

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "BUILD & RELEASE HK-AutoStartApps" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

if ([string]::IsNullOrEmpty($Version)) {
    $Version = Read-Host "Nhap Version Name (vd: 1.0.1)"
}
if ([string]::IsNullOrEmpty($VersionCode) -or $VersionCode -eq 0) {
    $vCodeStr = Read-Host "Nhap Version Code (vd: 2)"
    $VersionCode = [int]$vCodeStr
}
if ([string]::IsNullOrEmpty($Notes)) {
    $Notes = Read-Host "Nhap ghi chu release"
}

Write-Host "Dang build Release APK..." -ForegroundColor Yellow
& .\gradlew.bat assembleRelease
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Build APK that bai!" -ForegroundColor Red
    exit 1
}

$apkPath = "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkPath)) {
    Write-Host "[LOI] Khong tim thay file APK build ra!" -ForegroundColor Red
    exit 1
}

$tagName = "v$Version"
$apkTargetName = "HK-AutoStartApps-$tagName.apk"

# Ensure release directory and README exist so release repo is never empty (prevents 404)
if (-not (Test-Path "release")) {
    New-Item -ItemType Directory -Path "release" | Out-Null
}
$readmePath = "release\README.md"
if (-not (Test-Path $readmePath)) {
    "# HK AutoStartApps Releases" | Out-File -FilePath $readmePath -Encoding utf8
}

Write-Host "Dang khoi tao va day commit dau tien len repo release..." -ForegroundColor Yellow
cd release
git init
git remote remove release-origin 2>$null
git remote add release-origin https://github.com/hoangkienpr/HK-Auto-Start-Apps-release.git
git checkout -b main 2>$null
git add README.md
git commit -m "Initialize release repo" 2>$null
git push -u release-origin main
cd ..

Write-Host "Dang tao GitHub Release tren repo HK-Auto-Start-Apps-release..." -ForegroundColor Yellow
$releaseAsset = "$apkPath#$apkTargetName"

gh release create $tagName $releaseAsset --repo hoangkienpr/HK-Auto-Start-Apps-release --title "$tagName" --notes "$Notes"
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Tao GitHub Release that bai! (Kiem tra lai gh auth)" -ForegroundColor Red
    exit 1
}

# Generate version.json
$jsonContent = @"
{
  "versionCode": $VersionCode,
  "versionName": "$Version",
  "apkUrl": "https://github.com/hoangkienpr/HK-Auto-Start-Apps-release/releases/download/$tagName/$apkTargetName",
  "releaseNotes": "$Notes"
}
"@

[IO.File]::WriteAllText("release\version.json", $jsonContent, [Text.UTF8Encoding]::new($false))

Write-Host "Dang push version.json len repo release..." -ForegroundColor Yellow
cd release
git add version.json
git commit -m "Update version.json for $tagName"
git push -f release-origin main
cd ..

Write-Host "========================================" -ForegroundColor Green
Write-Host "RELEASE HOAN TAT VA UPLOAD THANH CONG!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
