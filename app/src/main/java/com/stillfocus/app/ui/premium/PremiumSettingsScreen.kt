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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R

@Composable
fun PremiumSettingsScreen(
    simpleView: Boolean,
    reduceMotion: Boolean,
    darkModeLabel: String,
    useDynamicColor: Boolean = false,
    accountabilityPartnerName: String? = null,
    onSimpleViewChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit = {},
    onAccountabilityClick: () -> Unit = {},
    onAppearanceClick: () -> Unit,
    onBackupClick: () -> Unit,
    onParentControlsClick: () -> Unit,
    onSupportClick: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme

    PremiumPage(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text(
                    text = stringResource(R.string.more_back),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.nav_more),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = stringResource(R.string.premium_more_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            PremiumSectionTitle(stringResource(R.string.premium_more_exp_title))

            PremiumCard {
                SettingsSwitchRow(
                    title = stringResource(R.string.pref_easy_view),
                    subtitle = stringResource(R.string.pref_easy_view_desc),
                    checked = simpleView,
                    onCheckedChange = onSimpleViewChange
                )
                Spacer(Modifier.height(14.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.pref_reduce_motion),
                    subtitle = stringResource(R.string.pref_reduce_motion_desc),
                    checked = reduceMotion,
                    onCheckedChange = onReduceMotionChange
                )
                Spacer(Modifier.height(14.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.dynamic_color_title),
                    subtitle = stringResource(R.string.dynamic_color_subtitle),
                    checked = useDynamicColor,
                    onCheckedChange = onDynamicColorChange
                )
            }

            PremiumSectionTitle(stringResource(R.string.premium_more_account_title))

            PremiumCard {
                SettingsActionRow(
                    title = stringResource(R.string.accountability_partner),
                    subtitle = accountabilityPartnerName?.let {
                        stringResource(R.string.accountability_partner_sharing_fmt, it)
                    } ?: stringResource(R.string.accountability_partner_subtitle),
                    onClick = onAccountabilityClick
                )
                Spacer(Modifier.height(12.dp))
                SettingsActionRow(
                    title = stringResource(R.string.premium_more_appearance),
                    subtitle = darkModeLabel,
                    onClick = onAppearanceClick
                )
                Spacer(Modifier.height(12.dp))
                SettingsActionRow(
                    title = stringResource(R.string.premium_more_backup),
                    subtitle = stringResource(R.string.premium_more_backup_sub),
                    onClick = onBackupClick
                )
                Spacer(Modifier.height(12.dp))
                SettingsActionRow(
                    title = stringResource(R.string.premium_more_parent),
                    subtitle = stringResource(R.string.premium_more_parent_sub),
                    onClick = onParentControlsClick
                )
                Spacer(Modifier.height(12.dp))
                SettingsActionRow(
                    title = stringResource(R.string.premium_more_support),
                    subtitle = stringResource(R.string.premium_more_support_sub),
                    onClick = onSupportClick
                )
            }

            PremiumSecondaryButton(
                text = stringResource(R.string.premium_more_all_settings),
                onClick = onOpenAllSettings,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        PremiumSecondaryButton(
            text = stringResource(R.string.premium_action_open),
            onClick = onClick
        )
    }
}
