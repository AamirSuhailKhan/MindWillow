param([switch]$Install)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
Write-Host 'Build and test the current source, not an existing APK.'
if (Test-Path .git) { git rev-parse HEAD; git status --short }
& .\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Gradle verification failed. Do not install old artifacts.' }
& node --test backend/test/*.test.mjs
if ($LASTEXITCODE -ne 0) { throw 'Backend verification failed.' }
$apk = 'app\build\outputs\apk\adfree\debug\app-adfree-debug.apk'
Get-FileHash $apk -Algorithm SHA256
Get-Item $apk | Select-Object Length, LastWriteTime
if ($Install) {
    $adb = Get-Command adb -ErrorAction SilentlyContinue
    if ($null -eq $adb) { throw 'ADB unavailable; configure Android SDK platform-tools first.' }
    $devices = @(& adb devices | Where-Object { $_ -match '\s+device$' })
    if ($devices.Count -ne 1) { throw 'Connect exactly one authorized test device before installing.' }
    & adb install -r $apk
    if ($LASTEXITCODE -ne 0) { throw 'Install failed. Preserve existing phone data; do not uninstall.' }
    & adb shell monkey -p com.stillfocus.app -c android.intent.category.LAUNCHER 1
}
Write-Host 'Build results do not prove runtime acceptance. Follow RECOVERY_README_FIRST.md.'
