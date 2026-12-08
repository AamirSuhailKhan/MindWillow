package com.stillfocus.app.ui.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

@Composable
fun PremiumShieldScreen(
    accessibilityReady: Boolean,
    usageAccessReady: Boolean,
    blockedAppsCount: Int,
    youtubeStudyActive: Boolean,
    strictModeDefault: Boolean,
    onOpenPermissions: () -> Unit,
    onChooseBlockedApps: () -> Unit,
    onOpenYouTubeStudy: () -> Unit,
    onToggleStrictDefault: (Boolean) -> Unit,
    onOpenKidsAndSafeApps: () -> Unit,
    onOpenAllShieldTools: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    val allReady = accessibilityReady && usageAccessReady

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
                    text = stringResource(R.string.nav_shield),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = stringResource(R.string.premium_shield_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            PremiumStatusBanner(
                title = stringResource(if (allReady) R.string.premium_shield_ready else R.string.premium_shield_needs_setup),
                subtitle = if (allReady) {
                    pluralStringResource(R.plurals.premium_shield_ready_sub, blockedAppsCount, blockedAppsCount)
                } else {
                    stringResource(R.string.premium_shield_needs_setup_sub)
                },
                status = if (allReady) ShieldStatus.Protected else ShieldStatus.NeedsSetup,
                onClick = onOpenPermissions
            )

            PremiumSectionTitle(stringResource(R.string.premium_blocked_apps_title))

            PremiumCard {
                Text(
                    text = pluralStringResource(R.plurals.premium_blocked_apps_selected, blockedAppsCount, blockedAppsCount),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = stringResource(R.string.premium_blocked_apps_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                PremiumPrimaryButton(
                    text = stringResource(R.string.premium_choose_apps),
                    onClick = onChooseBlockedApps,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PremiumSectionTitle(stringResource(R.string.premium_study_protection))

            PremiumCard(tint = extras.matchaSoft) {
                Text(
                    text = stringResource(R.string.premium_youtube_study_mode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = stringResource(R.string.premium_youtube_study_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                PremiumSecondaryButton(
                    text = stringResource(R.string.premium_youtube_channels_cta) +
                        if (youtubeStudyActive) " ✓" else "",
                    onClick = onOpenYouTubeStudy,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PremiumCard(tint = extras.honeyTint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.premium_strict_default),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extras.honeyInk
                        )
                        Text(
                            text = stringResource(R.string.premium_strict_default_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.honeyInk.copy(alpha = 0.84f)
                        )
                    }
                    Switch(
                        checked = strictModeDefault,
                        onCheckedChange = onToggleStrictDefault
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.strict_uninstall_guard_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = extras.honeyInk
                )
                Text(
                    text = stringResource(R.string.strict_uninstall_guard_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.honeyInk.copy(alpha = 0.84f)
                )
            }

            PremiumSectionTitle(stringResource(R.string.premium_safety_title))

            PremiumCard {
                Text(
                    text = stringResource(R.string.premium_safety_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = stringResource(R.string.premium_safety_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                PremiumSecondaryButton(
                    text = stringResource(R.string.premium_review_kids_safe),
                    onClick = onOpenKidsAndSafeApps,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PremiumSecondaryButton(
                text = stringResource(R.string.premium_all_shield_tools),
                onClick = onOpenAllShieldTools,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
