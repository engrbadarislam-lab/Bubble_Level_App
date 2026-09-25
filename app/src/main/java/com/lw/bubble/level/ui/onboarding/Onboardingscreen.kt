package com.lw.bubble.level.ui.onboarding

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lw.bubble.level.R
import com.lw.bubble.level.ui.theme.LevelTheme
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * First-install flag. SharedPreferences (not DataStore) so AppNav can read it
 * synchronously the moment the splash finishes.
 */
object OnboardingStore {
    private const val PREFS = "onboarding"
    private const val KEY_DONE = "done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DONE, true).apply()
    }
}

private const val PAGE_COUNT = 3

/**
 * Three-page intro shown once, after the splash, on first install.
 *   1. Precise bubble level   2. Ruler + laser tools   3. Calibrate & save readings
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val c = LevelTheme.colors
    val context = LocalContext.current
    val pager = rememberPagerState { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val isLast = pager.currentPage == PAGE_COUNT - 1

    fun finish() {
        OnboardingStore.markDone(context)
        onFinished()
    }

    // Back steps to the previous page instead of leaving the app mid-intro.
    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .safeDrawingPadding(),
    ) {
        // Skip (hidden on the last page)
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLast) {
                Text(
                    stringResource(R.string.onb_skip),
                    color = c.textMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { finish() }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> OnboardingPage(
                    title = stringResource(R.string.onb_title_1),
                    body = stringResource(R.string.onb_body_1),
                ) { LevelArt() }
                1 -> OnboardingPage(
                    title = stringResource(R.string.onb_title_2),
                    body = stringResource(R.string.onb_body_2),
                ) { ToolsArt() }
                else -> OnboardingPage(
                    title = stringResource(R.string.onb_title_3),
                    body = stringResource(R.string.onb_body_3),
                ) { SaveArt() }
            }
        }

        // Dots + button
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(current = pager.currentPage, count = PAGE_COUNT)
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(c.accent, RoundedCornerShape(16.dp))
                    .clickable {
                        if (isLast) finish()
                        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (isLast) R.string.onb_get_started else R.string.onb_next),
                    color = c.background,          // dark text on lime
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun OnboardingPage(
    title: String,
    body: String,
    art: @Composable () -> Unit,
) {
    val c = LevelTheme.colors
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(280.dp)
                .background(c.surface, CircleShape)
                .border(1.dp, c.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) { art() }

        Spacer(Modifier.height(40.dp))
        Text(
            title,
            color = c.textPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            body,
            color = c.textMuted,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    val c = LevelTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val active = i == current
            val width by animateDpAsState(if (active) 28.dp else 8.dp, label = "dotW")
            val color by animateColorAsState(if (active) c.accent else c.outline, label = "dotC")
            Box(Modifier.width(width).height(8.dp).background(color, CircleShape))
        }
    }
}

// ---------------------------------------------------------------- page art

/** Page 1: bullseye with a gently wandering bubble that settles in the centre. */
@Composable
private fun LevelArt() {
    val c = LevelTheme.colors
    val ring = Color(0x8C3C5008)
    val t = rememberInfiniteTransition(label = "levelArt")
    val phase by t.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(Modifier.size(190.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(c.accent, r, center)
        listOf(0.35f, 0.65f).forEach {
            drawCircle(ring, r * it, center, style = Stroke(3.dp.toPx()))
        }
        drawLine(ring, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 3.dp.toPx())
        drawLine(ring, Offset(center.x, center.y - r), Offset(center.x, center.y + r), 3.dp.toPx())

        val drift = r * 0.22f * sin(phase)
        val bubble = Offset(center.x + drift, center.y - drift * 0.6f)
        drawCircle(c.bubbleGood, r * 0.18f, bubble)
        drawCircle(Color.White.copy(alpha = 0.5f), r * 0.06f,
            Offset(bubble.x - r * 0.06f, bubble.y - r * 0.06f))
    }
}

/** Page 2: a ruler with ticks and a sweeping laser line. */
@Composable
private fun ToolsArt() {
    val c = LevelTheme.colors
    val t = rememberInfiniteTransition(label = "toolsArt")
    val sweep by t.animateFloat(
        0.15f, 0.85f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    Canvas(Modifier.size(200.dp)) {
        // Ruler body
        val rulerTop = size.height * 0.52f
        val rulerH = size.height * 0.26f
        drawRoundRect(
            color = c.accent,
            topLeft = Offset(0f, rulerTop),
            size = Size(size.width, rulerH),
            cornerRadius = CornerRadius(10.dp.toPx()),
        )
        val tickColor = Color(0xFF3C5008)
        val ticks = 20
        for (i in 1 until ticks) {
            val x = size.width * i / ticks
            val len = when {
                i % 5 == 0 -> rulerH * 0.55f
                else -> rulerH * 0.28f
            }
            drawLine(tickColor, Offset(x, rulerTop), Offset(x, rulerTop + len),
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }

        // Laser line + beam dot
        val laserY = size.height * 0.28f
        drawLine(
            color = Color(0xFFFF3B3B),
            start = Offset(0f, laserY),
            end = Offset(size.width, laserY),
            strokeWidth = 3.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f)),
        )
        val dotX = size.width * sweep
        drawCircle(Color(0x55FF3B3B), 16.dp.toPx(), Offset(dotX, laserY))
        drawCircle(Color(0xFFFF3B3B), 6.dp.toPx(), Offset(dotX, laserY))
    }
}

/** Page 3: saved-reading cards with a check, for calibrate + records. */
@Composable
private fun SaveArt() {
    Column(
        Modifier.width(200.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReadingCard("X: 00.0°", "Y: 00.0°", highlighted = true)
        ReadingCard("X: 02.4°", "Y: 01.1°", highlighted = false)
        ReadingCard("X: 00.8°", "Y: 03.5°", highlighted = false)
    }
}

@Composable
private fun ReadingCard(x: String, y: String, highlighted: Boolean) {
    val c = LevelTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surfaceHi, RoundedCornerShape(12.dp))
            .border(
                if (highlighted) 1.5.dp else 1.dp,
                if (highlighted) c.accent else c.outline,
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(12.dp).background(
                if (highlighted) c.bubbleGood else c.outline, CircleShape
            )
        )
        Spacer(Modifier.width(10.dp))
        Text(x, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text(y, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}