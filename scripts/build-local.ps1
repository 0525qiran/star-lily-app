# 本机编译 debug APK（Windows）。需要先用 setup 脚本装好工具链。
# 用法： powershell -ExecutionPolicy Bypass -File scripts\build-local.ps1
$ErrorActionPreference = 'Stop'

$app = Split-Path -Parent $PSScriptRoot
$ws = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $app))  # default-workspace
$tools = Join-Path $ws '.cache\android-tools'
$jdkRoot = Join-Path $tools 'jdk21'
$sdk = Join-Path $tools 'android-sdk'
$gradleHome = Join-Path $tools 'gradle-home'

$jdk = Get-ChildItem -LiteralPath $jdkRoot -Directory -ErrorAction Stop | Select-Object -First 1
$env:JAVA_HOME = $jdk.FullName
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:GRADLE_USER_HOME = $gradleHome
$env:Path = (Join-Path $jdk.FullName 'bin') + ';' + $env:Path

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
