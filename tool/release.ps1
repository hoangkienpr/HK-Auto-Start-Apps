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
    $latestRelease = gh release view --repo hoangkienpr/HK-Auto-Start-Apps-release --json tagName,name 2>$null | ConvertFrom-Json
    if ($latestRelease -and $latestRelease.tagName) {
        Write-Host "=> Phien ban moi nhat tren GitHub hien tai: $($latestRelease.tagName)" -ForegroundColor Green
    } else {
        Write-Host "=> Chua co release nao tren GitHub (Ban dau tien)." -ForegroundColor DarkYellow
    }
} catch {
    Write-Host "=> Chua co release nao tren GitHub hoac khong ket noi duoc." -ForegroundColor DarkYellow
}

if ([string]::IsNullOrEmpty($Version)) { $Version = Read-Host "Nhap Version Name (vd: 1.0.9)" }
if ($VersionCode -eq 0) { $VersionCode = [int](Read-Host "Nhap Version Code (vd: 10)") }
if ([string]::IsNullOrEmpty($Notes)) { $Notes = Read-Host "Nhap ghi chu release" }
if ([string]::IsNullOrEmpty($Notes)) { $Notes = "Cập nhật phiên bản mới." }

$bgPath = Join-Path $rootPath "app\build.gradle.kts"
if (Test-Path $bgPath) {
    Write-Host "Dang dong bo version v$Version (Code $VersionCode) vao app/build.gradle.kts..." -ForegroundColor Yellow
    $content = [IO.File]::ReadAllText($bgPath, [Text.UTF8Encoding]::new($false))
    $content = $content -replace 'versionCode\s*=\s*\d+', "versionCode = $VersionCode"
    $content = $content -replace 'versionName\s*=\s*"[^"]*"', ('versionName = "' + $Version + '"')
    [IO.File]::WriteAllText($bgPath, $content, [Text.UTF8Encoding]::new($false))
}

$apk = Join-Path $rootPath "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apk)) {
    Write-Host "Dang thu build Release APK qua gradlew..." -ForegroundColor Yellow
    & .\gradlew.bat assembleRelease 2>$null
}

if (-not (Test-Path $apk)) {
    Write-Host "[LOI] Khong tim thay file APK! Vui long build release APK trong Android Studio truoc khi chay release." -ForegroundColor Red
    exit 1
}

$tagName = "v$Version"
$apkTargetName = "HK-AutoStartApps-$tagName.apk"
$releaseDir = Join-Path $rootPath "release"
if (-not (Test-Path $releaseDir)) { New-Item -ItemType Directory -Path $releaseDir | Out-Null }
$target = Join-Path $releaseDir $apkTargetName
Copy-Item $apk $target -Force

# Generate version.json INSIDE release directory (root of release repo)
$apkDownloadUrl = "https://github.com/hoangkienpr/HK-Auto-Start-Apps-release/releases/download/{0}/{1}" -f $tagName, $apkTargetName
$json = '{ "versionCode": ' + $VersionCode + ', "versionName": "' + $Version + '", "apkUrl": "' + $apkDownloadUrl + '", "releaseNotes": "' + $Notes + '" }'
$jsonPath = Join-Path $releaseDir "version.json"
[IO.File]::WriteAllText($jsonPath, $json, [Text.UTF8Encoding]::new($false))

# Ensure release repo has README
$readme = Join-Path $releaseDir "README.md"
if (-not (Test-Path $readme)) { "# HK AutoStartApps Releases" | Out-File -FilePath $readme -Encoding utf8 }

# STEP 1: Push release repo content (version.json + README) FIRST so GitHub repo is never empty (prevents 404)
Write-Host "Dang day version.json va README len repo release..." -ForegroundColor Yellow
Set-Location $releaseDir
git init 2>$null
git remote remove release-origin 2>$null
git remote add release-origin https://github.com/hoangkienpr/HK-Auto-Start-Apps-release.git
git checkout -b main 2>$null
git add version.json README.md
$cMsgRel = 'Release v' + $Version + ': ' + $Notes
git commit -m $cMsgRel 2>$null
git push -f release-origin main
Set-Location $rootPath

# STEP 2: Create GitHub Release and upload APK
Write-Host "Dang tao GitHub Release va upload APK..." -ForegroundColor Yellow
gh release delete $tagName --repo hoangkienpr/HK-Auto-Start-Apps-release --yes 2>$null
$normalizedTarget = $target.Replace('\', '/')
gh release create $tagName "$normalizedTarget#$apkTargetName" --repo hoangkienpr/HK-Auto-Start-Apps-release --title "$tagName" --notes "$Notes"
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Tao GitHub Release that bai!" -ForegroundColor Red
    exit 1
}

# STEP 3: Push source version bump to origin
Write-Host "Dang push commit sync version len repo source..." -ForegroundColor Yellow
git add app/build.gradle.kts 2>$null
$cMsg1 = 'Bump version to v' + $Version + ' (Code ' + $VersionCode + ')'
git commit -m $cMsg1 2>$null
git push origin HEAD

Write-Host "========================================" -ForegroundColor Green
Write-Host "RELEASE HOAN TAT VA UPLOAD THANH CONG!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
