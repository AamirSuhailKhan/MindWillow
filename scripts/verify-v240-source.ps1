$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
# Use installed JDK 17 and Android SDK 36, with the existing debug keystore.
& .\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug :app:assembleAdfreeDebug :app:assembleMonetizedDebug --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Android build/test failed. Do not install.' }
& node --test backend/test/*.test.mjs
if ($LASTEXITCODE -ne 0) { throw 'Backend tests failed.' }
Get-FileHash app\build\outputs\apk\adfree\debug\app-adfree-debug.apk -Algorithm SHA256
Write-Host 'Build succeeded locally. Device acceptance is still required. Use existing signing identity before installing.'
