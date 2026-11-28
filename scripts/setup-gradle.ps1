$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$version='8.13'
$base="https://services.gradle.org/distributions/gradle-$version-bin.zip"
$dest=Join-Path $env:TEMP "stillfocus-gradle-$version"
New-Item -ItemType Directory -Force $dest | Out-Null
$zip=Join-Path $dest 'gradle.zip'
Invoke-WebRequest $base -OutFile $zip
$expected=(Invoke-RestMethod "$base.sha256").ToString().Trim().ToLowerInvariant()
if((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected){throw 'Gradle checksum mismatch'}
Expand-Archive -Path $zip -DestinationPath $dest -Force
& (Join-Path $dest "gradle-$version\bin\gradle.bat") wrapper --gradle-version $version --distribution-type bin
if($LASTEXITCODE -ne 0){throw 'Gradle wrapper generation failed. Ensure JDK 17+ and Android SDK 36 are installed.'}
$wrapper='gradle/wrapper/gradle-wrapper.properties'
Add-Content -Path $wrapper -Value "distributionSha256Sum=$expected"
Write-Host 'Wrapper created. Run .\gradlew.bat :app:assembleDebug'
