package com.stillfocus.app.ui.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumFocusSetupScreen(
    selectedMinutes: Int,
    selectedSubject: String,
    strictMode: Boolean,
    shieldReady: Boolean,
    onMinutesChange: (Int) -> Unit,
    onSubjectChange: (String) -> Unit,
    onStrictChange: (Boolean) -> Unit,
    onStart: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenStudioOptions: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    val minuteOptions = listOf(15, 25, 45, 60, 90)
    val subjectOptions = listOf(
        "General" to stringResource(R.string.subject_general),
        "Study" to stringResource(R.string.premium_subject_study),
        "Deep Work" to stringResource(R.string.premium_subject_deep),
        "Reading" to stringResource(R.string.premium_subject_reading),
        "Exam" to stringResource(R.string.premium_subject_exam),
        "No phone" to stringResource(R.string.premium_subject_nophone)
    )

    PremiumPage(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.premium_start_focus),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = stringResource(R.string.premium_focus_setup_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            PremiumStatusBanner(
                title = stringResource(if (shieldReady) R.string.premium_shield_ready else R.string.premium_shield_needs_setup),
                subtitle = stringResource(
                    if (shieldReady) R.string.premium_shield_active_sub else R.string.premium_shield_needs_setup_sub
                ),
                status = if (shieldReady) ShieldStatus.Protected else ShieldStatus.NeedsSetup,
                onClick = onOpenPermissions
            )

            PremiumSectionTitle(stringResource(R.string.premium_duration_title))

            PremiumCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    minuteOptions.forEach { minutes ->
                        PremiumModeChip(
                            label = stringResource(R.string.focus_min_short_fmt, minutes),
                            selected = selectedMinutes == minutes,
                            onClick = { onMinutesChange(minutes) }
                        )
                    }
                }
            }

            PremiumSectionTitle(stringResource(R.string.premium_focus_name_title))

            PremiumCard {
                OutlinedTextField(
                    value = selectedSubject,
                    onValueChange = onSubjectChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.premium_focus_name_label)) },
                    placeholder = { Text(stringResource(R.string.premium_focus_name_hint)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surface,
                        unfocusedContainerColor = cs.surface,
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = extras.hairlineBorder
                    )
                )

                Spacer(Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    subjectOptions.forEach { (raw, label) ->
                        PremiumModeChip(
                            label = label,
                            selected = selectedSubject == raw || selectedSubject == label,
                            onClick = { onSubjectChange(raw) }
                        )
                    }
                }
            }

            PremiumCard(tint = extras.matchaSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.premium_strict_mode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = stringResource(R.string.premium_strict_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = strictMode,
                        onCheckedChange = onStrictChange
                    )
                }
            }

            PremiumPrimaryButton(
                text = stringResource(R.string.premium_begin_fmt, selectedMinutes),
                onClick = onStart,
                enabled = selectedSubject.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )

            PremiumSecondaryButton(
                text = stringResource(R.string.premium_studio_options),
                onClick = onOpenStudioOptions,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
