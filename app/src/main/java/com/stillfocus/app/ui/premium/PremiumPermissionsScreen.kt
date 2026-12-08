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
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

@Composable
fun PremiumPermissionsScreen(
    accessibilityReady: Boolean,
    usageAccessReady: Boolean,
    notificationReady: Boolean,
    exactAlarmReady: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenExactAlarm: () -> Unit,
    onBack: (() -> Unit)? = null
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
            if (onBack != null) {
                TextButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Text(
                        text = stringResource(R.string.premium_back_overview),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
            Column {
                Text(
                    text = stringResource(R.string.premium_permissions_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = stringResource(R.string.premium_permissions_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            PermissionCard(
                icon = Icons.Default.Accessibility,
                title = stringResource(R.string.premium_perm_acc_title),
                body = stringResource(R.string.premium_accessibility_reason),
                ready = accessibilityReady,
                buttonText = stringResource(R.string.premium_perm_acc_btn),
                onClick = onOpenAccessibility
            )

            PermissionCard(
                icon = Icons.Default.Analytics,
                title = stringResource(R.string.premium_perm_usage_title),
                body = stringResource(R.string.premium_usage_reason),
                ready = usageAccessReady,
                buttonText = stringResource(R.string.premium_perm_usage_btn),
                onClick = onOpenUsageAccess
            )

            PermissionCard(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.premium_perm_notif_title),
                body = stringResource(R.string.premium_notifications_reason),
                ready = notificationReady,
                buttonText = stringResource(R.string.premium_perm_notif_btn),
                onClick = onOpenNotifications
            )

            PermissionCard(
                icon = Icons.Default.Schedule,
                title = stringResource(R.string.premium_perm_alarm_title),
                body = stringResource(R.string.premium_exact_alarm_reason),
                ready = exactAlarmReady,
                buttonText = stringResource(R.string.premium_perm_alarm_btn),
                onClick = onOpenExactAlarm
            )
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    body: String,
    ready: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    PremiumCard(
        tint = if (ready) extras.matchaSoft else cs.surface
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (ready) "$title ✓" else title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (!ready) {
                    Spacer(Modifier.height(14.dp))
                    PremiumPrimaryButton(
                        text = buttonText,
                        onClick = onClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
