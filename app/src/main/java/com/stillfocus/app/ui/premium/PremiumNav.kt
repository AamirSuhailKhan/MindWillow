package com.stillfocus.app.ui.premium

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

data class PremiumTab(
    val titleRes: Int,
    val icon: ImageVector
)

val premiumTabs = listOf(
    PremiumTab(R.string.premium_nav_home, Icons.Default.Home),
    PremiumTab(R.string.nav_focus, Icons.Default.Timer),
    PremiumTab(R.string.nav_shield, Icons.Default.Shield),
    PremiumTab(R.string.nav_plan, Icons.Default.CalendarMonth),
    PremiumTab(R.string.nav_insights, Icons.Default.BarChart)
)

@Composable
fun PremiumBottomNav(
    selected: Int,
    useAdaptiveMenu: Boolean,
    overflowExpanded: Boolean,
    onOverflowToggle: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    val navTextStyle = MaterialTheme.typography.labelMedium
    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = cs.primary,
        selectedTextColor = cs.primary,
        indicatorColor = extras.matchaSoft,
        unselectedIconColor = cs.onSurfaceVariant,
        unselectedTextColor = cs.onSurfaceVariant
    )
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = extras.hairlineBorder, thickness = 1.dp)
            NavigationBar(
                containerColor = cs.surface,
                tonalElevation = 0.dp
            ) {
                if (useAdaptiveMenu) {
                    for (idx in 0..2) {
                        val tab = premiumTabs[idx]
                        val title = stringResource(tab.titleRes)
                        NavigationBarItem(
                            selected = selected == idx,
                            onClick = { onSelect(idx) },
                            icon = { Icon(tab.icon, contentDescription = title) },
                            label = { Text(title, style = navTextStyle, maxLines = 1, softWrap = false) },
                            colors = navColors
                        )
                    }
                    val moreLabel = stringResource(R.string.nav_more)
                    NavigationBarItem(
                        selected = selected == 3 || selected == 4,
                        onClick = { onOverflowToggle(true) },
                        icon = { Icon(Icons.Default.MoreHoriz, contentDescription = stringResource(R.string.nav_menu_desc)) },
                        label = { Text(moreLabel, style = navTextStyle, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                } else {
                    premiumTabs.forEachIndexed { index, tab ->
                        val title = stringResource(tab.titleRes)
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { onSelect(index) },
                            icon = { Icon(tab.icon, contentDescription = title) },
                            label = {
                                Text(
                                    text = title,
                                    style = navTextStyle,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = navColors
                        )
                    }
                }
            }
        }
        if (useAdaptiveMenu) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp)
            ) {
                DropdownMenu(
                    expanded = overflowExpanded,
                    onDismissRequest = { onOverflowToggle(false) }
                ) {
                    for (idx in 3..4) {
                        val dest = premiumTabs[idx]
                        DropdownMenuItem(
                            leadingIcon = { Icon(dest.icon, contentDescription = null) },
                            trailingIcon = if (selected == idx) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary) }
                            } else null,
                            text = { Text(stringResource(dest.titleRes)) },
                            onClick = {
                                onOverflowToggle(false)
                                onSelect(idx)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumRailNav(
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current
    val navTextStyle = MaterialTheme.typography.labelMedium
    NavigationRail(
        containerColor = cs.surface
    ) {
        Spacer(Modifier.height(8.dp))
        premiumTabs.forEachIndexed { index, tab ->
            val title = stringResource(tab.titleRes)
            NavigationRailItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = { Icon(tab.icon, contentDescription = title) },
                label = {
                    Text(
                        text = title,
                        style = navTextStyle,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = cs.primary,
                    selectedTextColor = cs.primary,
                    indicatorColor = extras.matchaSoft,
                    unselectedIconColor = cs.onSurfaceVariant,
                    unselectedTextColor = cs.onSurfaceVariant
                )
            )
        }
    }
}
