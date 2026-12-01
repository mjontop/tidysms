<#
.SYNOPSIS
    Generates a persistent 4096-bit RSA release keystore (release.keystore) and keystore.properties
    for signing local and GitHub Actions release builds of Tidy SMS.
#>
param(
    [string]$KeystoreFile = "release.keystore",
    [string]$Alias = "tidysms",
    [int]$ValidityDays = 10000,
    [switch]$Force
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$KeystorePath = Join-Path $ProjectRoot $KeystoreFile
$PropsPath = Join-Path $ProjectRoot "keystore.properties"

function Find-Keytool {
    $cmd = Get-Command "keytool" -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $candidates = @(
        "$env:JAVA_HOME\bin\keytool.exe",
        "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"
    )
    foreach ($c in $candidates) {
        if ($c -and (Test-Path $c)) { return $c }
    }
    throw "keytool not found. Install JDK 17+ or Android Studio, or set JAVA_HOME."
}

function New-RandomPassword {
    $bytes = New-Object byte[] 24
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    return [Convert]::ToBase64String($bytes) -replace '[^a-zA-Z0-9]', ''
}

if ((Test-Path $KeystorePath) -and -not $Force) {
    Write-Host "Release keystore already exists at: $KeystorePath" -ForegroundColor Yellow
    Write-Host "Pass -Force to overwrite (WARNING: changing keys prevents upgrading existing installs)." -ForegroundColor Yellow
    exit 0
}

$Keytool = Find-Keytool
$StorePassword = New-RandomPassword
$KeyPassword = $StorePassword

Write-Host "Generating 4096-bit RSA PKCS12 release keystore at $KeystorePath..." -ForegroundColor Cyan

& $Keytool -genkeypair -v `
    -keystore $KeystorePath `
    -storetype PKCS12 `
    -alias $Alias `
    -keyalg RSA `
    -keysize 4096 `
    -validity $ValidityDays `
    -storepass $StorePassword `
    -keypass $KeyPassword `
    -dname "CN=Tidy SMS, OU=Open Source, O=Tidy SMS, L=Global, ST=Global, C=US"

if ($LASTEXITCODE -ne 0) {
    throw "keytool failed with exit code $LASTEXITCODE"
}

$propsLines = @(
    "storeFile=$KeystoreFile"
    "storePassword=$StorePassword"
    "keyAlias=$Alias"
    "keyPassword=$KeyPassword"
)
[System.IO.File]::WriteAllLines($PropsPath, $propsLines, (New-Object System.Text.UTF8Encoding($false)))

Write-Host "`nGenerated $PropsPath (gitignored)." -ForegroundColor Green

$CertInfo = & $Keytool -list -v -keystore $KeystorePath -storepass $StorePassword -alias $Alias
$Sha256Line = $CertInfo | Select-String -Pattern "SHA256:" | Select-Object -First 1

$Base64Keystore = [Convert]::ToBase64String([IO.File]::ReadAllBytes($KeystorePath))

Write-Host "`n=== Release Signing Summary ===" -ForegroundColor Cyan
if ($Sha256Line) { Write-Host $Sha256Line.Line.Trim() }
Write-Host "`nTo sign GitHub Releases with this exact same key, add these 4 GitHub Repository Secrets:" -ForegroundColor Yellow
Write-Host "  RELEASE_KEY_ALIAS             = $Alias"
Write-Host "  RELEASE_KEYSTORE_PASSWORD     = $StorePassword"
Write-Host "  RELEASE_KEY_PASSWORD          = $KeyPassword"
Write-Host "  RELEASE_KEYSTORE_BASE64       = <see below>"
Write-Host "`n--- BEGIN RELEASE_KEYSTORE_BASE64 ---" -ForegroundColor DarkGray
Write-Host $Base64Keystore
Write-Host "--- END RELEASE_KEYSTORE_BASE64 ---" -ForegroundColor DarkGray
