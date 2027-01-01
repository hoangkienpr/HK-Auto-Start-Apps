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

$apkPath = "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkPath)) {
    Write-Host "[LOI] Khong tim thay file APK build ra trong app\build\outputs\apk\release\!" -ForegroundColor Red
    exit 1
}

$tagName = "v$Version"
$apkTargetName = "HK-AutoStartApps-$tagName.apk"

# Ensure release directory exists
if (-not (Test-Path "release")) {
    New-Item -ItemType Directory -Path "release" | Out-Null
}

$releaseAssetPath = "release\$apkTargetName"
Copy-Item $apkPath $releaseAssetPath -Force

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

Write-Host "Dang xoa tag/release cu tren GitHub neu ton tai..." -ForegroundColor Yellow
gh release delete $tagName --repo hoangkienpr/HK-Auto-Start-Apps-release --yes 2>$null

Write-Host "Dang tao GitHub Release va upload APK len repo release..." -ForegroundColor Yellow
$assetArg = "$releaseAssetPath#$apkTargetName"

gh release create $tagName $assetArg --repo hoangkienpr/HK-Auto-Start-Apps-release --title "$tagName" --notes "$Notes" --target main
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Tao GitHub Release that bai! (Kiem tra lai gh auth)" -ForegroundColor Red
    exit 1
}

Write-Host "Dang push version.json len repo release (Isolated Git)..." -ForegroundColor Yellow
cd release
if (-not (Test-Path ".git")) {
    git init 2>$null
}
git remote remove release-origin 2>$null
git remote add release-origin https://github.com/hoangkienpr/HK-Auto-Start-Apps-release.git
git checkout -b main 2>$null
git add version.json README.md
$commitMsg = "Release v{0}: {1}" -f $Version, $Notes
git commit -m $commitMsg 2>$null
git push -f release-origin main
cd ..

Write-Host "========================================" -ForegroundColor Green
Write-Host "RELEASE HOAN TAT VA UPLOAD THANH CONG!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
