# Build debug APK locally on Windows (ASCII only: Windows PowerShell 5.1 reads UTF-8 without BOM as ANSI).
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-local.ps1
$ErrorActionPreference = 'Stop'

$app = Split-Path -Parent $PSScriptRoot
$ws = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $app))  # default-workspace
$tools = Join-Path $ws '.cache\android-tools'
$jdkRoot = Join-Path $tools 'jdk21'
$sdk = Join-Path $tools 'android-sdk'
$gradleHome = Join-Path $tools 'gradle-home'

# jdk21 may be the JDK home itself (contains bin\java.exe) or wrap one more folder.
if (Test-Path (Join-Path $jdkRoot 'bin\java.exe')) {
  $jdkHome = $jdkRoot
} else {
  $jdkHome = (Get-ChildItem -LiteralPath $jdkRoot -Directory -ErrorAction Stop | Select-Object -First 1).FullName
}
$env:JAVA_HOME = $jdkHome
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:GRADLE_USER_HOME = $gradleHome
$env:ANDROID_USER_HOME = Join-Path $tools 'android-user'
# Keep the same signing key across updates: restore the backed-up debug keystore if the tool cache is gone.
$ksBackup = Join-Path $app 'signing\debug.keystore'
$ksLive = Join-Path $env:ANDROID_USER_HOME 'debug.keystore'
if ((Test-Path $ksBackup) -and -not (Test-Path $ksLive)) {
  New-Item -ItemType Directory -Force -Path $env:ANDROID_USER_HOME | Out-Null
  Copy-Item -LiteralPath $ksBackup -Destination $ksLive -Force
}
$tmpDir = Join-Path $tools 'tmp'
New-Item -ItemType Directory -Force -Path $tmpDir | Out-Null
$env:TEMP = $tmpDir
$env:TMP = $tmpDir
$env:TMPDIR = $tmpDir
$env:Path = (Join-Path $jdkHome 'bin') + ';' + $env:Path

Push-Location $app
try {
  node scripts/bundle-web.mjs
  if ($LASTEXITCODE -ne 0) { throw 'bundle-web failed' }
  & 'D:\npx.cmd' cap sync android
  if ($LASTEXITCODE -ne 0) { throw 'cap sync failed' }

  Push-Location (Join-Path $app 'android')
  try {
    & .\gradlew.bat assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { throw 'gradle build failed' }
  } finally { Pop-Location }

  $apk = Join-Path $app 'android\app\build\outputs\apk\debug\app-debug.apk'
  $out = Join-Path $app 'out'
  New-Item -ItemType Directory -Force -Path $out | Out-Null
  Copy-Item -LiteralPath $apk -Destination (Join-Path $out 'starlily-debug.apk') -Force
  Write-Output ('APK: ' + (Join-Path $out 'starlily-debug.apk'))
} finally { Pop-Location }
