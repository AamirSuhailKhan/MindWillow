package com.stillfocus.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.ui.components.BotanicalCard
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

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
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.overlay_brand),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (pagerState.currentPage < 2) {
                TextButton(onClick = onComplete) {
                    Text(stringResource(R.string.intro_skip))
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OnboardingEmblem(page = page)
                Spacer(Modifier.height(28.dp))
                Text(
                    text = titles[page],
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(14.dp))
                BotanicalCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = bodies[page],
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < 2) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onComplete()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    text = if (pagerState.currentPage < 2) stringResource(R.string.intro_next)
                    else stringResource(R.string.intro_start),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun OnboardingEmblem(page: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = Modifier.size(136.dp)) {
        drawCircle(color = container, radius = size.minDimension / 2f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        when (page) {
            0 -> {
                val leaf = Path().apply {
                    moveTo(cx - 18.dp.toPx(), cy + 20.dp.toPx())
                    cubicTo(cx - 28.dp.toPx(), cy - 12.dp.toPx(), cx + 4.dp.toPx(), cy - 32.dp.toPx(), cx + 24.dp.toPx(), cy - 22.dp.toPx())
                    cubicTo(cx + 28.dp.toPx(), cy + 12.dp.toPx(), cx + 2.dp.toPx(), cy + 28.dp.toPx(), cx - 18.dp.toPx(), cy + 20.dp.toPx())
                }
                drawPath(leaf, color = primary)
                drawLine(
                    color = container,
                    start = Offset(cx - 12.dp.toPx(), cy + 14.dp.toPx()),
                    end = Offset(cx + 14.dp.toPx(), cy - 12.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            1 -> {
                drawCircle(
                    color = primary,
                    radius = 28.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 5.dp.toPx())
                )
                drawCircle(color = tertiary, radius = 10.dp.toPx(), center = Offset(cx, cy))
            }
            else -> {
                val shield = Path().apply {
                    moveTo(cx, cy - 30.dp.toPx())
                    lineTo(cx + 24.dp.toPx(), cy - 18.dp.toPx())
                    lineTo(cx + 20.dp.toPx(), cy + 10.dp.toPx())
                    lineTo(cx, cy + 30.dp.toPx())
                    lineTo(cx - 20.dp.toPx(), cy + 10.dp.toPx())
                    lineTo(cx - 24.dp.toPx(), cy - 18.dp.toPx())
                    close()
                }
                drawPath(shield, color = primary, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}
