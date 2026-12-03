param(
    [Parameter(Mandatory = $true)][string]$TargetPackage,
    [int]$Reopens = 30,
    [int]$DelayMs = 1500
)
$ErrorActionPreference = 'Stop'
$adb = (Get-Command adb -ErrorAction Stop).Source
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$outDir = Join-Path (Split-Path $PSScriptRoot -Parent) "artifacts\device-gate\$stamp"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$devices = @(& $adb devices | Where-Object { $_ -match '\s+device$' })
if ($devices.Count -ne 1) { throw 'Connect exactly one authorized device.' }
if (-not (& $adb shell pm list packages com.stillfocus.app)) { throw 'FocusUp is not installed.' }
if (-not (& $adb shell pm list packages $TargetPackage)) { throw "Target $TargetPackage is not installed." }
$svc = & $adb shell settings get secure enabled_accessibility_services
if ($svc -notmatch 'stillfocus') { throw 'Accessibility service is not enabled.' }
& $adb shell dumpsys package com.stillfocus.app | Select-String 'versionName|versionCode' |
    Out-File "$outDir\provenance.txt"

$recSeconds = [Math]::Min(180, [int](($Reopens * ($DelayMs + 1200)) / 1000) + 25)
$recJob = Start-Job { param($a, $s) & $a shell screenrecord --time-limit $s /sdcard/device-gate.mp4 } -ArgumentList $adb, $recSeconds
& $adb logcat -c
$logJob = Start-Job { param($a, $f) & $a logcat -s FocusShield:* > $f } -ArgumentList $adb, "$outDir\focusshield-logcat.txt"

$results = for ($i = 1; $i -le $Reopens; $i++) {
    & $adb shell am force-stop $TargetPackage | Out-Null
    & $adb shell monkey -p $TargetPackage -c android.intent.category.LAUNCHER 1 | Out-Null
    Start-Sleep -Milliseconds $DelayMs
    $dump = (& $adb shell dumpsys window windows) -join "`n"
    $overlay = $false
    foreach ($b in ($dump -split 'Window #')) {
        if ($b -match 'com\.stillfocus\.app' -and $b -match 'ACCESSIBILITY_OVERLAY') { $overlay = $true; break }
    }
    $line = "{0:d2}  {1}  overlay={2}" -f $i, (Get-Date -Format 'HH:mm:ss.fff'), $overlay
    Write-Host $line
    Add-Content "$outDir\reopen-log.txt" $line
    [pscustomobject]@{ Iteration = $i; Overlay = $overlay }
}

$prevPref = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
& $adb shell pkill -INT screenrecord 2>$null | Out-Null
$ErrorActionPreference = $prevPref
Start-Sleep -Seconds 3
Stop-Job $logJob -ErrorAction SilentlyContinue
Remove-Job $logJob -Force -ErrorAction SilentlyContinue
Wait-Job $recJob -Timeout 10 | Out-Null
Stop-Job $recJob -ErrorAction SilentlyContinue
Remove-Job $recJob -Force -ErrorAction SilentlyContinue
& $adb pull /sdcard/device-gate.mp4 "$outDir\device-gate.mp4"
$ErrorActionPreference = 'Continue'
& $adb shell rm /sdcard/device-gate.mp4 2>$null | Out-Null
$ErrorActionPreference = $prevPref
$ok = @($results | Where-Object Overlay).Count
Write-Host "Overlay detected: $ok / $Reopens — evidence: $outDir"
Write-Host 'Decide final PASS/FAIL by reviewing the recording (Floating Pill is also an overlay-type window, so auto-check is best-effort).'
