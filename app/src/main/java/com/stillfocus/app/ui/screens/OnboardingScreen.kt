package com.stillfocus.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stillfocus.app.LocaleHelper
import com.stillfocus.app.R
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.CalmHorizonArt
import com.stillfocus.app.ui.components.FocusUpLogoMark
import com.stillfocus.app.ui.components.KidsGardenMeadowArt
import com.stillfocus.app.ui.components.SanctuaryHeroDeskArt
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.theme.LocalFocusExtras
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    currentGoalMinutes: Int = 120,
    onGoalSelect: (Int) -> Unit = {},
    currentLang: String = LocaleHelper.LANG_SYSTEM,
    onLanguageSelect: (String) -> Unit = {},
    reduceMotion: Boolean = false
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme

    val titles = listOf(
        stringResource(R.string.intro_title_1),
        stringResource(R.string.intro_title_2),
        stringResource(R.string.intro_title_3)
    )
    val bodies = listOf(
        stringResource(R.string.intro_sub_1),
        stringResource(R.string.intro_sub_2),
        stringResource(R.string.intro_sub_3)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FocusUpLogoMark(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.overlay_brand),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.primary
                )
            }
            if (pagerState.currentPage < 2) {
                TextButton(onClick = onComplete) {
                    Text(stringResource(R.string.intro_skip), color = cs.onSurfaceVariant)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SanctuaryOnboardingHero(page = page)
                Spacer(Modifier.height(24.dp))
                Text(
                    text = titles[page],
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                    color = cs.onBackground
                )
                Spacer(Modifier.height(12.dp))
                BotanicalCard(
                    containerColor = when (page) {
                        0 -> extras.matchaSoft
                        1 -> cs.surface
                        else -> extras.honeyTint
                    }
                ) {
                    Text(
                        text = bodies[page],
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = when (page) {
                            2 -> extras.honeyInk
                            else -> cs.onSurface
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (page == 0) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.onboarding_lang_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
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
                            val selected = currentLang == code
                            FilterChip(
                                selected = selected,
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
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.onboarding_goal_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(60, 120, 180, 240).forEach { mins ->
                            val selected = currentGoalMinutes == mins
                            FilterChip(
                                selected = selected,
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
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 26.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) cs.primary else extras.hairlineBorder)
                    )
                }
            }

            SanctuaryPrimaryButton(
                text = if (pagerState.currentPage < 2) stringResource(R.string.intro_next)
                else stringResource(R.string.intro_start),
                reduceMotion = reduceMotion,
                onClick = {
                    if (pagerState.currentPage < 2) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onComplete()
                    }
                }
            )
        }
    }
}

@Composable
private fun SanctuaryOnboardingHero(page: Int) {
    val extras = LocalFocusExtras.current
    val cs = MaterialTheme.colorScheme
    when (page) {
        0 -> {
            Surface(
                modifier = Modifier.size(164.dp),
                shape = CircleShape,
                color = extras.matchaSoft
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FocusUpLogoMark(size = 86.dp, badgeMode = false)
                }
            }
        }
        1 -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = cs.surfaceVariant
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 20.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SanctuaryHeroDeskArt(modifier = Modifier.width(210.dp).height(130.dp))
                }
            }
        }
        else -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = extras.skyTint
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KidsGardenMeadowArt(modifier = Modifier.height(92.dp))
                    CalmHorizonArt(accentColor = extras.skyInk, height = 56.dp)
                }
            }
        }
    }
}
