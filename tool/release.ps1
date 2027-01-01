param(
    [string]$Version = "",
    [int]$VersionCode = 0,
    [string]$Notes = ""
)

$rootPath = (Resolve-Path "$PSScriptRoot\..").Path
Set-Location $rootPath

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "BUILD & RELEASE HK-AutoStartApps" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Fetch latest release info from GitHub repo to display to user
Write-Host "Dang kiem tra phien ban hien tai tren GitHub..." -ForegroundColor Yellow
try {
    $latestRelease = gh release view --repo hoangkienpr/HK-AutoStartApps-release --json tagName,name 2>$null | ConvertFrom-Json
    if ($latestRelease -and $latestRelease.tagName) {
        Write-Host "=> Phien ban moi nhat tren GitHub hien tai: $($latestRelease.tagName)" -ForegroundColor Green
    } else {
        Write-Host "=> Chua co release nao tren GitHub (Ban dau tien)." -ForegroundColor DarkYellow
    }
} catch {
    Write-Host "=> Chua co release nao tren GitHub hoac khong ket noi duoc." -ForegroundColor DarkYellow
}

if ([string]::IsNullOrEmpty($Version)) {
    $Version = Read-Host "Nhap Version Name moi (vd: 1.0.2)"
}
if ([string]::IsNullOrEmpty($VersionCode) -or $VersionCode -eq 0) {
    $vCodeStr = Read-Host "Nhap Version Code moi (vd: 3)"
    $VersionCode = [int]$vCodeStr
}
if ([string]::IsNullOrEmpty($Notes)) {
    $Notes = Read-Host "Nhap ghi chu release (Enter de dung mac dinh)"
}
if ([string]::IsNullOrEmpty($Notes)) {
    $Notes = "Cập nhật phiên bản mới."
}

$apkPath = Join-Path $rootPath "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkPath)) {
    Write-Host "[LOI] Khong tim thay file APK build ra trong app\build\outputs\apk\release\!" -ForegroundColor Red
    exit 1
}

$tagName = "v$Version"
$apkTargetName = "HK-AutoStartApps-$tagName.apk"

# Ensure release directory exists
$releaseDir = Join-Path $rootPath "release"
if (-not (Test-Path $releaseDir)) {
    New-Item -ItemType Directory -Path $releaseDir | Out-Null
}

$releaseAssetPath = Join-Path $releaseDir $apkTargetName
Copy-Item $apkPath $releaseAssetPath -Force

# Generate version.json at root
$jsonContent = @"
{
  "versionCode": $VersionCode,
  "versionName": "$Version",
  "apkUrl": "https://github.com/hoangkienpr/HK-Auto-Start-Apps-release/releases/download/$tagName/$apkTargetName",
  "releaseNotes": "$Notes"
}
"@

$jsonPath = Join-Path $rootPath "version.json"
[IO.File]::WriteAllText($jsonPath, $jsonContent, [Text.UTF8Encoding]::new($false))

Write-Host "Dang xoa tag/release cu tren GitHub neu ton tai..." -ForegroundColor Yellow
gh release delete $tagName --repo hoangkienpr/HK-AutoStartApps-release --yes 2>$null

Write-Host "Dang tao GitHub Release va upload APK len repo release..." -ForegroundColor Yellow
$assetArg = "$releaseAssetPath#$apkTargetName"

gh release create $tagName $assetArg --repo hoangkienpr/HK-AutoStartApps-release --title "$tagName" --notes "$Notes"
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Tao GitHub Release that bai! (Kiem tar lai gh auth)" -ForegroundColor Red
    exit 1
}

Write-Host "Dang push version.json len repo release..." -ForegroundColor Yellow
git init 2>$null
git remote remove release-origin 2>$null
git remote add release-origin https://github.com/hoangkienpr/HK-Auto-Start-Apps-release.git
git checkout -b main 2>$null
git add version.json 2>$null
$commitMsg = "Release v{0}: {1}" -f $Version, $Notes
git commit -m $commitMsg 2>$null
git push -f release-origin main

Write-Host "========================================" -ForegroundColor Green
Write-Host "RELEASE HOAN TAT VA UPLOAD THANH CONG!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
