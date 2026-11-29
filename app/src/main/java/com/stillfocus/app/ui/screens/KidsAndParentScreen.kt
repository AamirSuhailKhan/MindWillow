package com.stillfocus.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.stillfocus.app.AppIconCache
import com.stillfocus.app.AppUsageInfo
import com.stillfocus.app.InstalledAppInfo
import com.stillfocus.app.PinVerifyResult
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.core.FAMILY_LINK_PKG
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun KidsModeScreen(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    usageList: List<AppUsageInfo>,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val parentConfig = snap.parentConfig
    val usageMap = remember(usageList) { usageList.associateBy { it.pkg } }
    val appMap = remember(apps) { apps.associateBy { it.pkg } }
    val approvedPackages = remember(parentConfig.approvedApps, appMap) {
        parentConfig.approvedApps.filter { it != context.packageName }.sorted()
    }
    var showUnlockDialog by remember { mutableStateOf(false) }

    val ytKidsIntent = remember { context.packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mode_kids_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.kids_headline), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.kids_subhead), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (parentConfig.allowYouTubeKids) {
            item {
                BotanicalCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("YouTube Kids", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = stringResource(R.string.kids_yt_disclaimer_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val launch = ytKidsIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$YOUTUBE_KIDS_PKG".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launch) }
                                .onFailure { onNotice("Install official YouTube Kids from Google Play") }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (ytKidsIntent != null) stringResource(R.string.kids_open_yt_kids) else stringResource(R.string.kids_install_yt_kids))
                    }
                }
            }
        }

        if (approvedPackages.isEmpty()) {
            item {
                BotanicalCard {
                    Text(stringResource(R.string.kids_no_apps), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(approvedPackages, key = { it }) { pkg ->
                val info = appMap[pkg]
                val installedAi = runCatching { context.packageManager.getApplicationInfo(pkg, 0) }.getOrNull()
                val friendlyFallback = when (pkg) {
                    YOUTUBE_KIDS_PKG -> "YouTube Kids"
                    "com.google.android.apps.kids.familylink" -> "Google Family Link"
                    else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
                val label = info?.label ?: installedAi?.let {
                    context.packageManager.getApplicationLabel(it).toString()
                } ?: friendlyFallback
                val canLaunch = info != null || installedAi != null
                val limitMin = parentConfig.appLimitsMin[pkg] ?: 0
                val usedMin = ((usageMap[pkg]?.ms ?: 0L) / 60_000L).toInt()
                val iconBitmap by produceState<Bitmap?>(initialValue = null, pkg) {
                    value = withContext(Dispatchers.IO) { AppIconCache.getBitmap(context, pkg) }
                }

                BotanicalCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap!!.asImageBitmap(),
                                contentDescription = label,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val capText = when {
                                !canLaunch -> "Not installed"
                                limitMin > 0 -> "${usedMin}m / ${limitMin}m today"
                                else -> "Approved app"
                            }
                            Text(capText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            enabled = canLaunch,
                            onClick = {
                                val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                if (launch != null) {
                                    runCatching { context.startActivity(launch) }
                                } else {
                                    onNotice("App not installed")
                                }
                            }
                        ) { Text(if (canLaunch) "Open" else "Missing") }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { showUnlockDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.kids_parent_unlock))
            }
        }
    }

    if (showUnlockDialog) {
        ParentPinDialog(
            store = store,
            biometricAllowed = parentConfig.biometricEnabled,
            onDismiss = { showUnlockDialog = false },
            onAuthenticated = {
                showUnlockDialog = false
                store.updateParentConfigAsync { it.copy(kidsModeActive = false) }
                onNotice("Exited Kids Mode")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ParentAreaContent(
    store: Store,
    snap: StoreSnapshot,
    apps: List<InstalledAppInfo>,
    permitted: Boolean,
    usageAllowed: Boolean,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val parentConfig = snap.parentConfig
    var unlocked by remember { mutableStateOf(!snap.parentPinSet) }
    var showPinPrompt by remember { mutableStateOf(false) }
    var showSetupPin by remember { mutableStateOf(false) }
    var newRecoveryDisplay by remember { mutableStateOf<String?>(null) }
    var showSchoolPicker by remember { mutableStateOf(false) }
    var showBedtimePicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BotanicalCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.parent_area_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.parent_pin_disclaimer), style = MaterialTheme.typography.bodySmall)
            if (snap.parentPinSet && !unlocked) {
                Button(onClick = { showPinPrompt = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.parent_pin_enter))
                }
            }
        }

        if (!snap.parentPinSet || unlocked) {
            BotanicalCard {
                Text(stringResource(R.string.parent_age_title), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        UserAgeContext.UNKNOWN to stringResource(R.string.parent_age_unknown),
                        UserAgeContext.UNDER_18 to stringResource(R.string.parent_age_under18),
                        UserAgeContext.ADULT_18_PLUS to stringResource(R.string.parent_age_adult)
                    ).forEach { (ctx, label) ->
                        FilterChip(
                            selected = parentConfig.ageContext == ctx,
                            onClick = {
                                store.updateParentConfigAsync { it.copy(ageContext = ctx) }
                                onNotice("Age profile: $label")
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            BotanicalCard {
                Text("Caregiver Lock & Recovery", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { showSetupPin = true }, modifier = Modifier.weight(1f)) {
                        Text(if (snap.parentPinSet) "Change PIN" else stringResource(R.string.parent_pin_setup))
                    }
                    if (snap.parentPinSet && unlocked) {
                        OutlinedButton(
                            onClick = { unlocked = false },
                            modifier = Modifier.weight(1f)
                        ) { Text("Lock area") }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    AccessibleSwitchRow(
                        label = stringResource(R.string.parent_pin_biometric),
                        checked = parentConfig.biometricEnabled
                    ) { enabled ->
                        store.updateParentConfigAsync { it.copy(biometricEnabled = enabled) }
                    }
                }
                AccessibleSwitchRow(
                    label = stringResource(R.string.mode_kids_title),
                    subtitle = stringResource(R.string.kids_subhead),
                    checked = parentConfig.kidsModeActive
                ) { active ->
                    if (active && !snap.parentPinSet) {
                        showSetupPin = true
                        onNotice("Set a Parent PIN first before activating Kids Mode")
                    } else {
                        store.updateParentConfigAsync { it.copy(kidsModeActive = active) }
                    }
                }
            }

            BotanicalCard {
                Text(stringResource(R.string.parent_yt_kids_guide_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.parent_yt_kids_guide_body), style = MaterialTheme.typography.bodySmall)
                AccessibleSwitchRow("Allow YouTube Kids in Kids Mode", parentConfig.allowYouTubeKids) { enabled ->
                    store.updateParentConfigAsync { it.copy(allowYouTubeKids = enabled) }
                }
                AccessibleSwitchRow("Mark YouTube Kids Approved Content review complete", parentConfig.youtubeKidsGuidedDone) { done ->
                    store.updateParentConfigAsync { it.copy(youtubeKidsGuidedDone = done) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val launch = context.packageManager.getLaunchIntentForPackage(YOUTUBE_KIDS_PKG)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$YOUTUBE_KIDS_PKG".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launch) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("YouTube Kids") }
                    OutlinedButton(
                        onClick = {
                            val launch = context.packageManager.getLaunchIntentForPackage(FAMILY_LINK_PKG)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$FAMILY_LINK_PKG".toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launch) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Family Link") }
                }
            }

            BotanicalCard {
                Text("Kids Browser, Schedules & Health", style = MaterialTheme.typography.titleMedium)
                AccessibleSwitchRow("Restrict unapproved browsers in Kids Mode", parentConfig.restrictBrowser) { v ->
                    store.updateParentConfigAsync { it.copy(restrictBrowser = v) }
                }
                AccessibleSwitchRow("Safe Browsing adult/unsafe filter", parentConfig.safeBrowsing) { v ->
                    store.updateParentConfigAsync { it.copy(safeBrowsing = v) }
                }
                AccessibleSwitchRow(
                    label = "School-time schedule (${"%02d:%02d".format(parentConfig.schoolStartMin / 60, parentConfig.schoolStartMin % 60)}–${"%02d:%02d".format(parentConfig.schoolEndMin / 60, parentConfig.schoolEndMin % 60)})",
                    checked = parentConfig.schoolEnabled
                ) { v ->
                    store.updateParentConfigAsync { it.copy(schoolEnabled = v) }
                }
                OutlinedButton(onClick = { showSchoolPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Configure School-Time hours")
                }
                AccessibleSwitchRow(
                    label = "Bedtime lock (${"%02d:%02d".format(parentConfig.bedtimeStartMin / 60, parentConfig.bedtimeStartMin % 60)}–${"%02d:%02d".format(parentConfig.bedtimeEndMin / 60, parentConfig.bedtimeEndMin % 60)})",
                    checked = parentConfig.bedtimeEnabled
                ) { v ->
                    store.updateParentConfigAsync { it.copy(bedtimeEnabled = v) }
                }
                OutlinedButton(onClick = { showBedtimePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Configure Bedtime hours")
                }
                Text(
                    text = "Permission Health: Accessibility=${if (permitted) "OK" else "OFF"} · Usage=${if (usageAllowed) "OK" else "OFF"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BotanicalCard {
                Text("Parent-Approved Apps (${parentConfig.approvedApps.size})", style = MaterialTheme.typography.titleMedium)
                apps.take(25).forEach { app ->
                    val approved = app.pkg in parentConfig.approvedApps
                    val cap = parentConfig.appLimitsMin[app.pkg] ?: 0
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextSet = if (approved) parentConfig.approvedApps - app.pkg else parentConfig.approvedApps + app.pkg
                                    store.updateParentConfigAsync { it.copy(approvedApps = nextSet) }
                                }
                        ) {
                            Text(
                                text = if (approved) "✓ ${app.label}" else "○ ${app.label}",
                                modifier = Modifier.weight(1f),
                                fontWeight = if (approved) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (approved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(if (cap > 0) "${cap}m/d" else "", style = MaterialTheme.typography.bodySmall)
                        }
                        if (approved) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "No cap", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (m, l) ->
                                    FilterChip(
                                        selected = cap == m,
                                        onClick = {
                                            store.updateParentConfigAsync { pc ->
                                                val nextMap = pc.appLimitsMin.toMutableMap()
                                                if (m <= 0) nextMap.remove(app.pkg) else nextMap[app.pkg] = m
                                                pc.copy(appLimitsMin = nextMap)
                                            }
                                        },
                                        label = { Text(l) }
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        store.grantParentExceptionAsync(app.pkg, 15)
                                        onNotice("Granted 15m exception for ${app.label}")
                                    },
                                    label = { Text("+15m pass") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinPrompt) {
        ParentPinDialog(
            store = store,
            biometricAllowed = parentConfig.biometricEnabled,
            onDismiss = { showPinPrompt = false },
            onAuthenticated = {
                unlocked = true
                showPinPrompt = false
            }
        )
    }

    if (showSetupPin) {
        SetupPinDialog(
            onDismiss = { showSetupPin = false },
            onConfirmPin = { pin ->
                val recovery = store.vault.setParentPin(pin)
                if (recovery != null) {
                    newRecoveryDisplay = recovery
                    showSetupPin = false
                    unlocked = true
                    store.refreshSnapshotAsync()
                } else {
                    onNotice("Use 4–8 numeric digits")
                }
            }
        )
    }

    newRecoveryDisplay?.let { rec ->
        AlertDialog(
            onDismissRequest = { newRecoveryDisplay = null },
            title = { Text("Save Parent Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keep this code offline to reset a forgotten Parent PIN:", style = MaterialTheme.typography.bodySmall)
                    SelectionContainer {
                        Text(rec, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("FocusUp Parent Recovery", rec))
                        onNotice("Recovery code copied")
                    }) { Text(stringResource(R.string.access_copy)) }
                }
            },
            confirmButton = {
                Button(onClick = { newRecoveryDisplay = null }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (showSchoolPicker) {
        SimpleRangeDialog(
            title = "School-Time Hours",
            initStart = parentConfig.schoolStartMin,
            initEnd = parentConfig.schoolEndMin,
            onDismiss = { showSchoolPicker = false },
            onConfirm = { s, e ->
                store.updateParentConfigAsync { it.copy(schoolStartMin = s, schoolEndMin = e, schoolEnabled = true) }
                showSchoolPicker = false
            }
        )
    }

    if (showBedtimePicker) {
        SimpleRangeDialog(
            title = "Bedtime Lock Hours",
            initStart = parentConfig.bedtimeStartMin,
            initEnd = parentConfig.bedtimeEndMin,
            onDismiss = { showBedtimePicker = false },
            onConfirm = { s, e ->
                store.updateParentConfigAsync { it.copy(bedtimeStartMin = s, bedtimeEndMin = e, bedtimeEnabled = true) }
                showBedtimePicker = false
            }
        )
    }
}

@Composable
fun ParentPinDialog(
    store: Store,
    biometricAllowed: Boolean,
    onDismiss: () -> Unit,
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryCodeInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    val canUseBio = remember(biometricAllowed) {
        if (!biometricAllowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@remember false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        } else true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (recoveryMode) stringResource(R.string.parent_pin_forgot) else stringResource(R.string.parent_pin_enter)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!recoveryMode) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text(stringResource(R.string.parent_pin_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (canUseBio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        OutlinedButton(
                            onClick = {
                                val prompt = BiometricPrompt.Builder(context)
                                    .setTitle("FocusUp Parent Unlock")
                                    .setNegativeButton("Use PIN", ContextCompat.getMainExecutor(context)) { _, _ -> }
                                    .build()
                                prompt.authenticate(
                                    CancellationSignal(),
                                    ContextCompat.getMainExecutor(context),
                                    object : BiometricPrompt.AuthenticationCallback() {
                                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                                            onAuthenticated()
                                        }
                                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                                            errorMsg = errString?.toString().orEmpty()
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.parent_pin_biometric)) }
                    }
                    TextButton(onClick = { recoveryMode = true; errorMsg = "" }) {
                        Text(stringResource(R.string.parent_pin_forgot))
                    }
                } else {
                    OutlinedTextField(
                        value = recoveryCodeInput,
                        onValueChange = { recoveryCodeInput = it },
                        label = { Text("Recovery code (e.g. AB34-CD56-...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPinInput = it },
                        label = { Text("New 4–8 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!recoveryMode) {
                        when (val res = store.vault.verifyParentPin(pinInput)) {
                            PinVerifyResult.Success, PinVerifyResult.NotConfigured -> onAuthenticated()
                            is PinVerifyResult.Wrong -> errorMsg = "Wrong PIN (${res.attemptsRemaining} tries left before cooldown)"
                            is PinVerifyResult.LockedOut -> errorMsg = "Too many attempts. Wait ${res.remainingSeconds}s."
                        }
                    } else {
                        val (res, _) = store.vault.resetPinWithRecovery(recoveryCodeInput, newPinInput)
                        when (res) {
                            PinVerifyResult.Success -> onAuthenticated()
                            is PinVerifyResult.LockedOut -> errorMsg = "Locked out for ${res.remainingSeconds}s."
                            else -> errorMsg = "Invalid recovery code or PIN (4–8 digits required)."
                        }
                    }
                }
            ) { Text(stringResource(R.string.parent_pin_unlock)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.parent_pin_setup)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.parent_pin_disclaimer), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin1 = it },
                    label = { Text(stringResource(R.string.parent_pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin2 = it },
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPin(pin1) },
                enabled = pin1.length in 4..8 && pin1 == pin2
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleRangeDialog(
    title: String,
    initStart: Int,
    initEnd: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var pickingStart by remember { mutableStateOf(true) }
    val startPicker = rememberTimePickerState(initStart / 60, initStart % 60, is24Hour = true)
    val endPicker = rememberTimePickerState(initEnd / 60, initEnd % 60, is24Hour = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = pickingStart,
                        onClick = { pickingStart = true },
                        label = { Text("Start %02d:%02d".format(startPicker.hour, startPicker.minute)) }
                    )
                    FilterChip(
                        selected = !pickingStart,
                        onClick = { pickingStart = false },
                        label = { Text("End %02d:%02d".format(endPicker.hour, endPicker.minute)) }
                    )
                }
                if (pickingStart) TimePicker(state = startPicker) else TimePicker(state = endPicker)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = startPicker.hour * 60 + startPicker.minute
                    val e = endPicker.hour * 60 + endPicker.minute
                    if (s != e) onConfirm(s, e)
                }
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
