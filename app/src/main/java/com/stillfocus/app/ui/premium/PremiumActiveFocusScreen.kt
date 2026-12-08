package com.stillfocus.app.ui.premium

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.bootCount
import com.stillfocus.core.SessionExitPolicy
import com.stillfocus.core.StrictExitProof
import com.stillfocus.core.TransitionAction
import java.util.UUID

@Composable
fun PremiumActiveFocusScreen(
    subject: String,
    remainingLabel: String,
    progress: Float,
    blockedAppsCount: Int,
    strictMode: Boolean,
    kidsLocked: Boolean,
    sessionId: Long,
    nowTickMs: Long,
    isPaused: Boolean,
    isStopwatch: Boolean,
    onPauseResume: () -> Unit,
    onFinish: (StrictExitProof?) -> Unit,
    onOpenShield: () -> Unit,
    onOpenStudioOptions: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var confirmFinish by remember { mutableStateOf(false) }
    var strictIssuedAt by remember { mutableLongStateOf(0L) }
    var strictIssuedElapsed by remember { mutableLongStateOf(0L) }
    var unlockAt by remember { mutableLongStateOf(0L) }
    var unlockElapsed by remember { mutableLongStateOf(0L) }
    var stopTargetSessionId by remember { mutableLongStateOf(0L) }

    val requestStop = {
        val now = System.currentTimeMillis()
        val nowEl = SystemClock.elapsedRealtime()
        val delayMs = if (strictMode) SessionExitPolicy.STRICT_EXIT_DELAY_MS else 0L
        strictIssuedAt = now
        strictIssuedElapsed = nowEl
        stopTargetSessionId = sessionId
        unlockAt = now + delayMs
        unlockElapsed = nowEl + delayMs
        confirmFinish = true
    }

    val exitDecision = SessionExitPolicy.evaluateTermination(
        strictMode = strictMode,
        kidsLocked = kidsLocked,
        parentAuthenticated = false,
        unlockAtWallMs = unlockAt,
        nowWallMs = nowTickMs
    )

    PremiumPage(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = subject.ifBlank { stringResource(R.string.focus_session_label_default) },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = stringResource(
                        if (strictMode) R.string.premium_active_strict else R.string.premium_active_gentle
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            PremiumFocusRing(
                progress = progress,
                minutesLabel = remainingLabel,
                subtitle = stringResource(
                    if (isPaused) R.string.premium_ring_paused else R.string.premium_ring_growing
                )
            )

            PremiumStatusBanner(
                title = pluralStringResource(R.plurals.premium_distractions_guarded, blockedAppsCount, blockedAppsCount),
                subtitle = stringResource(R.string.premium_guarding_session),
                status = ShieldStatus.Protected,
                onClick = onOpenShield
            )

            if (!isStopwatch) {
                PremiumCard(tint = cs.surface) {
                    PremiumProgressRow(
                        label = stringResource(R.string.premium_session_progress),
                        value = "${(progress * 100).toInt()}%",
                        progress = progress
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PremiumSecondaryButton(
                    text = stringResource(if (isPaused) R.string.premium_resume else R.string.premium_pause),
                    onClick = onPauseResume,
                    modifier = Modifier.weight(1f)
                )
                PremiumPrimaryButton(
                    text = stringResource(R.string.premium_finish),
                    onClick = requestStop,
                    modifier = Modifier.weight(1f)
                )
            }

            PremiumSecondaryButton(
                text = stringResource(R.string.premium_studio_options),
                onClick = onOpenStudioOptions,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (confirmFinish) {
        val nowEl = remember(nowTickMs) { SystemClock.elapsedRealtime() }
        val waitSecs = if (strictMode) {
            (((unlockElapsed - nowEl) + 999L) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text(stringResource(R.string.premium_finish_title)) },
            text = {
                val msg = if (waitSecs > 0L) {
                    pluralStringResource(R.plurals.focus_end_dialog_wait_fmt, waitSecs.toInt(), waitSecs.toInt())
                } else {
                    stringResource(R.string.premium_finish_body)
                }
                Text(msg)
            },
            confirmButton = {
                TextButton(
                    enabled = waitSecs == 0L && (exitDecision.allowedNow || kidsLocked),
                    onClick = {
                        confirmFinish = false
                        val proof = if (strictMode) {
                            StrictExitProof(
                                sessionId = stopTargetSessionId,
                                issuedAtWallMs = strictIssuedAt,
                                unlockAtWallMs = unlockAt,
                                issuedAtElapsedMs = strictIssuedElapsed,
                                unlockAtElapsedMs = unlockElapsed,
                                expectedAction = TransitionAction.FINISH_EARLY,
                                bootCount = bootCount(context),
                                nonce = UUID.randomUUID().toString()
                            )
                        } else {
                            null
                        }
                        onFinish(proof)
                    }
                ) {
                    Text(stringResource(R.string.premium_finish))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) {
                    Text(stringResource(R.string.premium_keep_going))
                }
            }
        )
    }
}

