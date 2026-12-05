<#
.SYNOPSIS
    Safe-by-default owner diagnostic and manual acceptance helper for MindWillow (com.stillfocus.app).

.DESCRIPTION
    Run ONLY manually on the owner's Windows workstation with a connected physical test phone.
    Defaults to -Scenario StatusOnly (strictly read-only inspection of device identity, package
    version/signing provenance, Accessibility service state, and sanitized FocusShield/StrictMode logs).

    Potentially disruptive test loops (such as -Scenario ReopenStress, which invokes `adb shell am force-stop`
    and `adb shell monkey` ONLY on an explicit user-chosen -TargetPackage) require explicit opt-in via
    -AllowTargetForceStop and never run automatically.

    NEVER executes: pm clear, credential resets, caregiver PIN bypasses, device reboot, or automated
    modification of Android security/accessibility settings.
    Overlay detection in logs is heuristic ONLY; the owner must review video/screen visually before
    recording PASS/FAIL.
#>
[CmdletBinding(SupportsShouldProcess = $true)]
param(
    [ValidateSet('StatusOnly', 'ReopenStress', 'LogsOnly')]
    [string]$Scenario = 'StatusOnly',

    [string]$Serial = '',

    [string]$TargetPackage = '',

    [string]$ExpectedApkPath = '',

    [ValidateRange(1, 50)]
    [int]$Reopens = 30,

    [ValidateRange(500, 10000)]
    [int]$DelayMs = 1500,

    [switch]$AllowTargetForceStop
)

$ErrorActionPreference = 'Stop'
$AppId = 'com.stillfocus.app'
$adb = (Get-Command adb -ErrorAction Stop).Source

$connected = @(& $adb devices | Where-Object { $_ -match '^(\S+)\s+device$' } | ForEach-Object { $Matches[1] })
if (-not [string]::IsNullOrWhiteSpace($Serial)) {
    if ($connected -notcontains $Serial) {
        throw "Requested device serial '$Serial' is not connected in 'device' state. Connected: $($connected -join ', ')"
    }
    $targetSerial = $Serial
} elseif ($connected.Count -eq 1) {
    $targetSerial = $connected[0]
} else {
    throw "Connect exactly one authorized Android device or specify -Serial. Found ($($connected.Count)): $($connected -join ', ')"
}

function Invoke-Adb {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$AdbArgs)
    & $adb -s $targetSerial @AdbArgs
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$repoRoot = Split-Path $PSScriptRoot -Parent
$outDir = Join-Path $repoRoot "artifacts\device-gate\$stamp"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

# 1. Verify device identity, MindWillow package, and APK provenance (read-only)
$deviceModel = (Invoke-Adb shell getprop ro.product.model | Out-String).Trim()
$androidRel = (Invoke-Adb shell getprop ro.build.version.release | Out-String).Trim()
$sdkInt = (Invoke-Adb shell getprop ro.build.version.sdk | Out-String).Trim()

$pkgList = (Invoke-Adb shell pm list packages $AppId | Out-String).Trim()
if ($pkgList -notmatch [regex]::Escape("package:$AppId")) {
    throw "MindWillow ($AppId) is not installed on device $targetSerial ($deviceModel)."
}

$pkgDump = (Invoke-Adb shell dumpsys package $AppId | Select-String 'versionName|versionCode|signatures|signingKeySets|lastUpdateTime' | Out-String)
$accSetting = (Invoke-Adb shell settings get secure enabled_accessibility_services | Out-String).Trim()
$accBound = (Invoke-Adb shell dumpsys accessibility | Select-String -Pattern 'FocusAccessibility|FocusShield|Bound|Crashed' | Out-String)

$apkShaInfo = ''
if (-not [string]::IsNullOrWhiteSpace($ExpectedApkPath) -and (Test-Path $ExpectedApkPath)) {
    $hash = (Get-FileHash -Path $ExpectedApkPath -Algorithm SHA256).Hash
    $apkShaInfo = "ExpectedLocalApk=$ExpectedApkPath`nExpectedLocalApkSha256=$hash`n"
}

$provenance = @"
TimestampLocal=$(Get-Date -Format o)
Scenario=$Scenario
DeviceSerial=$targetSerial
DeviceModel=$deviceModel
AndroidRelease=$androidRel
AndroidSdk=$sdkInt
PackageId=$AppId
${apkShaInfo}EnabledAccessibilityServicesMatchesStillFocus=$($accSetting -match 'stillfocus')
--- Package Summary ---
$pkgDump
--- Accessibility Summary ---
$accBound
"@
$provenance | Out-File -FilePath "$outDir\provenance.txt" -Encoding utf8
Write-Host "Device verified: $deviceModel (Android $androidRel / SDK $sdkInt) [$targetSerial]"
Write-Host "Provenance written to: $outDir\provenance.txt"

# 2. Sanitized log snapshot (restricted strictly to FocusShield, StrictMode, and AndroidRuntime errors — no private UI text dumps)
if ($Scenario -eq 'StatusOnly' -or $Scenario -eq 'LogsOnly') {
    Invoke-Adb logcat -d -s FocusShield:* StrictMode:* AndroidRuntime:E | Out-File -FilePath "$outDir\sanitized-logcat.txt" -Encoding utf8
    Write-Host "Sanitized diagnostics saved to: $outDir\sanitized-logcat.txt"
    Write-Host "Outcome: READ_ONLY_STATUS_CAPTURED (no disruptive actions executed; Accessibility bound state must be inspected visually on device)."
    return
}

# 3. ReopenStress scenario (requires explicit target package + explicit -AllowTargetForceStop + ShouldProcess)
if ([string]::IsNullOrWhiteSpace($TargetPackage)) {
    throw "ReopenStress requires -TargetPackage (e.g., com.JindoBlu.FourPlayers)."
}
if ($TargetPackage -eq $AppId) {
    throw "Refusing to force-stop MindWillow ($AppId) itself to avoid destructive state interruption."
}
if ($accSetting -notmatch 'stillfocus') {
    throw 'MindWillow AccessibilityService is not currently enabled. Enable it manually on-device first.'
}

$targetCheck = (Invoke-Adb shell pm list packages $TargetPackage | Out-String).Trim()
if ($targetCheck -notmatch [regex]::Escape("package:$TargetPackage")) {
    throw "Target package '$TargetPackage' is not installed on device $targetSerial."
}

if (-not $AllowTargetForceStop) {
    throw @"
SAFETY GUARD: -Scenario ReopenStress executes disruptive commands on '$TargetPackage':
  1. 'adb shell am force-stop $TargetPackage' ($Reopens times) — terminates active state in that target app.
  2. 'adb shell monkey -p $TargetPackage -c android.intent.category.LAUNCHER 1' — launches the target app.
  3. 'adb shell screenrecord /sdcard/device-gate.mp4' — records screen temporarily and pulls/deletes the temp file.
Re-run with -AllowTargetForceStop only after manually activating your timed/mode restriction in MindWillow.
"@
}

if (-not $PSCmdlet.ShouldProcess("$targetSerial -> $TargetPackage ($Reopens launch cycles)", 'Run disruptive reopen stress test (am force-stop + monkey + screenrecord)')) {
    return
}

$recSeconds = [Math]::Min(180, [int](($Reopens * ($DelayMs + 1200)) / 1000) + 25)
$recJob = Start-Job {
    param($a, $sId, $sec)
    & $a -s $sId shell screenrecord --time-limit $sec /sdcard/device-gate.mp4
} -ArgumentList $adb, $targetSerial, $recSeconds

Invoke-Adb logcat -c
$logJob = Start-Job {
    param($a, $sId, $file)
    & $a -s $sId logcat -s FocusShield:* StrictMode:* AndroidRuntime:E > $file
} -ArgumentList $adb, $targetSerial, "$outDir\sanitized-logcat.txt"

$results = for ($i = 1; $i -le $Reopens; $i++) {
    Invoke-Adb shell am force-stop $TargetPackage | Out-Null
    Invoke-Adb shell monkey -p $TargetPackage -c android.intent.category.LAUNCHER 1 | Out-Null
    Start-Sleep -Milliseconds $DelayMs
    $dump = (Invoke-Adb shell dumpsys window windows) -join "`n"
    $overlay = $false
    foreach ($block in ($dump -split 'Window #')) {
        if ($block -match 'com\.stillfocus\.app' -and $block -match 'ACCESSIBILITY_OVERLAY') {
            $overlay = $true
            break
        }
    }
    $line = "{0:d2}  {1}  heuristic_overlay_window={2}" -f $i, (Get-Date -Format 'HH:mm:ss.fff'), $overlay
    Write-Host $line
    Add-Content -Path "$outDir\reopen-log.txt" -Value $line -Encoding utf8
    [pscustomobject]@{ Iteration = $i; HeuristicOverlayWindow = $overlay }
}

$prevPref = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
Invoke-Adb shell pkill -INT screenrecord 2>$null | Out-Null
$ErrorActionPreference = $prevPref
Start-Sleep -Seconds 3
Stop-Job $logJob -ErrorAction SilentlyContinue
Remove-Job $logJob -Force -ErrorAction SilentlyContinue
Wait-Job $recJob -Timeout 10 | Out-Null
Stop-Job $recJob -ErrorAction SilentlyContinue
Remove-Job $recJob -Force -ErrorAction SilentlyContinue

Invoke-Adb pull /sdcard/device-gate.mp4 "$outDir\device-gate.mp4"
$ErrorActionPreference = 'Continue'
Invoke-Adb shell rm /sdcard/device-gate.mp4 2>$null | Out-Null
$ErrorActionPreference = $prevPref

$detectedCount = @($results | Where-Object HeuristicOverlayWindow).Count
$summary = @"
Iterations=$Reopens
HeuristicOverlayWindowCount=$detectedCount
Verdict=MANUAL_VIDEO_REVIEW_REQUIRED
Reason=Window dumpsys alone cannot distinguish blocking overlay from other app overlays or confirm zero content flash or touch-through; inspect $outDir\device-gate.mp4 frame-by-frame before assigning PASS/FAIL.
"@
$summary | Out-File -FilePath "$outDir\outcome-summary.txt" -Encoding utf8

Write-Host "Heuristic overlay windows observed: $detectedCount / $Reopens"
Write-Host "Evidence saved to: $outDir"
Write-Host "IMPORTANT: Verdict is MANUAL_VIDEO_REVIEW_REQUIRED — inspect device-gate.mp4 visually to verify zero content flash, zero touch-through, and exact restriction message."
