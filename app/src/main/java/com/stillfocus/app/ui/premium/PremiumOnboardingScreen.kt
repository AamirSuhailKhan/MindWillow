package com.stillfocus.app.ui.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.R
import com.stillfocus.app.ui.theme.LocalFocusExtras

private data class OnboardingPage(
    val titleRes: Int,
    val bodyRes: Int,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumOnboardingScreen(
    onFinish: () -> Unit,
    currentGoalMinutes: Int = 120,
    onGoalSelect: (Int) -> Unit = {},
    currentLang: String = LocaleHelper.LANG_SYSTEM,
    onLanguageSelect: (String) -> Unit = {},
    reduceMotion: Boolean = false
) {
    val pages = listOf(
        OnboardingPage(
            titleRes = R.string.premium_onb_1_title,
            bodyRes = R.string.premium_onb_1_body,
            icon = Icons.Default.Spa
        ),
        OnboardingPage(
            titleRes = R.string.premium_onb_2_title,
            bodyRes = R.string.premium_onb_2_body,
            icon = Icons.Default.Shield
        ),
        OnboardingPage(
            titleRes = R.string.premium_onb_3_title,
            bodyRes = R.string.premium_onb_3_body,
            icon = Icons.Default.Timer
        ),
        OnboardingPage(
            titleRes = R.string.premium_onb_4_title,
            bodyRes = R.string.premium_onb_4_body,
            icon = Icons.Default.CheckCircle
        )
    )

    var page by remember { mutableIntStateOf(0) }
    val current = pages[page]
    val cs = MaterialTheme.colorScheme
    val extras = LocalFocusExtras.current

    PremiumPage(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (i == page) 28.dp else 9.dp, height = 9.dp)
                            .background(
                                color = if (i == page) cs.primary else extras.hairlineBorder,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(Modifier.height(36.dp))

            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(196.dp)) {
                    drawCircle(
                        color = extras.matchaSoft,
                        radius = size.minDimension / 2f
                    )
                    drawCircle(
                        color = cs.primary.copy(alpha = 0.2f),
                        radius = size.minDimension / 2.3f,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                if (reduceMotion) {
                    Icon(
                        imageVector = current.icon,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(84.dp)
                    )
                } else {
                    AnimatedContent(
                        targetState = current.icon,
                        label = "onboarding_icon"
                    ) { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(current.titleRes),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(current.bodyRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            if (page == 0) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.onboarding_lang_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                val langs = listOf(
                    LocaleHelper.LANG_EN to stringResource(R.string.lang_en),
                    LocaleHelper.LANG_HI to stringResource(R.string.lang_hi),
                    LocaleHelper.LANG_SYSTEM to stringResource(R.string.lang_system)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    langs.forEach { (code, label) ->
                        FilterChip(
                            selected = currentLang == code,
                            onClick = { if (currentLang != code) onLanguageSelect(code) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = cs.onPrimary
                            )
                        )
                    }
                }
            } else if (page == 2) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.onboarding_goal_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(60, 120, 180, 240).forEach { mins ->
                        FilterChip(
                            selected = currentGoalMinutes == mins,
                            onClick = { onGoalSelect(mins) },
                            label = { Text(stringResource(R.string.focus_min_short_fmt, mins)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = cs.onPrimary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(24.dp))

            PremiumPrimaryButton(
                text = if (page == pages.lastIndex) {
                    stringResource(R.string.premium_onb_start)
                } else {
                    stringResource(R.string.premium_onb_continue)
                },
                onClick = { if (page == pages.lastIndex) onFinish() else page++ },
                modifier = Modifier.fillMaxWidth()
            )

            if (page < pages.lastIndex) {
                Spacer(Modifier.height(10.dp))
                PremiumSecondaryButton(
                    text = stringResource(R.string.intro_skip),
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
