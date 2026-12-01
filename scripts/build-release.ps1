<#
.SYNOPSIS
    Builds and verifies a signed release APK locally using keystore.properties or RELEASE_* env vars.
#>
$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $ProjectRoot

try {
    if (-not $env:JAVA_HOME) {
        $jbr = "C:\Program Files\Android\Android Studio\jbr"
        if (Test-Path "$jbr\bin\java.exe") {
            $env:JAVA_HOME = $jbr
            $env:PATH = "$jbr\bin;$env:PATH"
        }
    }

    $propsPath = Join-Path $ProjectRoot "keystore.properties"
    if (-not (Test-Path $propsPath) -and -not $env:RELEASE_KEYSTORE_PATH) {
        Write-Host "No keystore.properties found. Generating a persistent local release keystore..." -ForegroundColor Yellow
        & (Join-Path $PSScriptRoot "generate-release-keystore.ps1")
    }

    Write-Host "Building signed release APK..." -ForegroundColor Cyan
    & .\gradlew.bat assembleRelease --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle assembleRelease failed with exit code $LASTEXITCODE"
    }

    $releaseDir = Join-Path $ProjectRoot "app\build\outputs\apk\release"
    $apk = Get-ChildItem -Path $releaseDir -Filter "*.apk" | Select-Object -First 1
    if (-not $apk) {
        throw "No release APK found in $releaseDir"
    }

    # Verify APK signature with apksigner if Android SDK build-tools is present
    $sdkDir = $null
    $localProps = Join-Path $ProjectRoot "local.properties"
    if (Test-Path $localProps) {
        $sdkLine = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkLine) {
            $sdkDir = ($sdkLine -replace '^sdk\.dir=', '') -replace '\\:', ':' -replace '\\\\', '\'
        }
    }
    if (-not $sdkDir -and $env:ANDROID_HOME) { $sdkDir = $env:ANDROID_HOME }

    if ($sdkDir -and (Test-Path (Join-Path $sdkDir "build-tools"))) {
        $apksigner = Get-ChildItem -Path (Join-Path $sdkDir "build-tools") -Recurse -Filter "apksigner.bat" |
            Sort-Object FullName | Select-Object -Last 1
        if ($apksigner) {
            Write-Host "`nVerifying APK signature with $($apksigner.FullName)..." -ForegroundColor Cyan
            & $apksigner.FullName verify --verbose --print-certs $apk.FullName
            if ($LASTEXITCODE -ne 0) {
                throw "apksigner verification failed!"
            }
        }
    }

    $hash = (Get-FileHash -Path $apk.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
    $sumsPath = Join-Path $releaseDir "SHA256SUMS.txt"
    "$hash  $($apk.Name)" | Set-Content -Path $sumsPath -Encoding ASCII

    Write-Host "`nRelease build complete:" -ForegroundColor Green
    Write-Host "  APK:      $($apk.FullName)"
    Write-Host "  SHA-256:  $hash"
    Write-Host "  Sums:     $sumsPath"
} finally {
    Pop-Location
}
