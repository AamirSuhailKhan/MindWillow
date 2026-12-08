package com.stillfocus.app.ui.premium

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumHomeScreen(
    todayMinutes: Int,
    activeSession: Boolean,
    shieldReady: Boolean,
    gardenCount: Int,
    blockedAppsCount: Int,
    quickModes: List<Pair<String, String>>,
    onQuickModeClick: (String) -> Unit,
    onOpenAllModes: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current

    PremiumPage(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground
                    )
                    Text(
                        text = stringResource(R.string.premium_home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.nav_more),
                        tint = cs.onBackground
                    )
                }
            }

            PremiumStatusBanner(
                title = when {
                    activeSession -> stringResource(R.string.premium_shield_active_title)
                    shieldReady -> stringResource(R.string.premium_shield_ready)
                    else -> stringResource(R.string.premium_shield_needs_setup)
                },
                subtitle = when {
                    activeSession -> stringResource(R.string.premium_shield_active_sub)
                    shieldReady -> pluralStringResource(R.plurals.premium_shield_ready_sub, blockedAppsCount, blockedAppsCount)
                    else -> stringResource(R.string.premium_shield_needs_setup_sub)
                },
                status = if (activeSession || shieldReady) ShieldStatus.Protected else ShieldStatus.NeedsSetup,
                onClick = if (shieldReady) onOpenShield else onOpenPermissions
            )

            PremiumHeroCard(
                title = if (activeSession) {
                    stringResource(R.string.premium_hero_active_title)
                } else {
                    stringResource(R.string.premium_hero_start_title)
                },
                subtitle = if (activeSession) {
                    stringResource(R.string.premium_hero_active_subtitle)
                } else {
                    stringResource(R.string.premium_hero_start_subtitle)
                },
                primaryText = if (activeSession) {
                    stringResource(R.string.premium_open_focus)
                } else {
                    stringResource(R.string.premium_start_focus)
                },
                onPrimaryClick = onStartFocus
            ) {
                Canvas(modifier = Modifier.size(84.dp)) {
                    drawCircle(PremiumColors.Matcha)
                    drawCircle(
                        PremiumColors.Honey,
                        radius = size.minDimension / 3.8f
                    )
                    drawCircle(
                        PremiumColors.Evergreen.copy(alpha = 0.28f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            PremiumSectionTitle(
                title = stringResource(R.string.premium_today_title),
                subtitle = stringResource(R.string.premium_today_sub)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PremiumMetricCard(
                    title = stringResource(R.string.premium_metric_focus),
                    value = stringResource(R.string.focus_min_short_fmt, todayMinutes),
                    caption = stringResource(R.string.premium_metric_focus_cap),
                    tint = extras.matchaSoft,
                    contentColor = cs.onSurface,
                    modifier = Modifier.weight(1f)
                )
                PremiumMetricCard(
                    title = stringResource(R.string.premium_metric_garden),
                    value = gardenCount.toString(),
                    caption = stringResource(R.string.premium_metric_garden_cap),
                    tint = extras.honeyTint,
                    contentColor = extras.honeyInk,
                    modifier = Modifier.weight(1f)
                )
            }

            if (quickModes.isNotEmpty()) {
                PremiumSectionTitle(
                    title = stringResource(R.string.premium_quick_modes_title),
                    action = stringResource(R.string.premium_quick_modes_all),
                    onActionClick = onOpenAllModes
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    quickModes.forEach { (id, label) ->
                        PremiumModeChip(
                            label = label,
                            selected = false,
                            onClick = { onQuickModeClick(id) }
                        )
                    }
                }
            }

            PremiumSectionTitle(
                title = stringResource(R.string.premium_quick_actions_title),
                subtitle = stringResource(R.string.premium_quick_actions_sub)
            )

            PremiumCard(tint = cs.surface) {
                QuickActionRow(
                    title = stringResource(R.string.premium_quick_modes_all),
                    subtitle = stringResource(R.string.modes_welcome_sub),
                    onClick = onOpenAllModes
                )
                Spacer(Modifier.height(10.dp))
                QuickActionRow(
                    title = stringResource(R.string.premium_action_plan),
                    subtitle = stringResource(R.string.premium_action_plan_sub),
                    onClick = onOpenPlan
                )
                Spacer(Modifier.height(10.dp))
                QuickActionRow(
                    title = stringResource(R.string.premium_action_insights),
                    subtitle = stringResource(R.string.premium_action_insights_sub),
                    onClick = onOpenInsights
                )
                Spacer(Modifier.height(10.dp))
                QuickActionRow(
                    title = stringResource(R.string.premium_action_shield),
                    subtitle = stringResource(R.string.premium_action_shield_sub),
                    onClick = onOpenShield
                )
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    PremiumCard(
        tint = cs.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
}

