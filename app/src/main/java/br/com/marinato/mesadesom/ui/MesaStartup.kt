package br.com.marinato.mesadesom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.animation.ValueAnimator

private val brandBlue = Color(0xFF4285F4)
private val brandGreen = Color(0xFF34A853)
private val brandYellow = Color(0xFFFBBC05)
private val brandRed = Color(0xFFEA4335)

@Composable
internal fun MesaStartup(playIntro: Boolean, content: @Composable () -> Unit) {
    // Android 8+ exposes the system-wide animator setting.
    val context = LocalContext.current
    val animationsEnabled = remember(context) { ValueAnimator.areAnimatorsEnabled() }
    var showIntro by remember { mutableStateOf(playIntro && animationsEnabled) }

    BackHandler(enabled = showIntro) { showIntro = false }
    if (!playIntro || !animationsEnabled) {
        content()
    } else {
        Crossfade(
            targetState = showIntro,
            animationSpec = tween(durationMillis = 150),
            label = "MesaStartupTransition"
        ) { intro ->
            if (intro) StartupBrand(onFinished = { showIntro = false })
            else content()
        }
    }
}

private fun fraction(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun eased(time: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(fraction(time, start, end))

private fun faderPosition(time: Float, start: Float, overshoot: Float): Float {
    val p = fraction(time, 200f, 1250f)
    return if (p < .65f) {
        start + (overshoot - start) * FastOutSlowInEasing.transform(p / .65f)
    } else {
        overshoot * (1f - FastOutSlowInEasing.transform((p - .65f) / .35f))
    }
}

@Composable
private fun StartupBrand(onFinished: () -> Unit) {
    val timeline = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        timeline.animateTo(1350f, animationSpec = tween(1350, easing = LinearEasing))
        finish()
    }

    val left = remember {
        PathParser().parsePathString("M24 88V32Q24 25 31 25H40L60 55V79L44 55V95H31Q24 95 24 88Z").toPath()
    }
    val right = remember {
        PathParser().parsePathString("M60 55L80 25H89Q96 25 96 32V88Q96 95 89 95H76V55L60 79Z").toPath()
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier.size(144.dp).semantics { contentDescription = "Logotipo Mesa de Som" }
            ) {
                val time = timeline.value
                val m = eased(time, 0f, 650f)
                val fade = fraction(time, 200f, 400f)
                val yellowY = faderPosition(time, 25f, -12f)
                val redY = faderPosition(time, -25f, 10f)
                val factor = size.minDimension / 120f
                scale(factor, factor, pivot = Offset.Zero) {
                    drawRoundRect(Color.White, Offset(10f, 10f), Size(100f, 100f), CornerRadius(24f, 24f))
                    translate(left = -13f * (1f - m)) {
                        drawPath(left, brandBlue, alpha = m)
                    }
                    translate(left = 13f * (1f - m)) {
                        drawPath(right, brandGreen, alpha = m)
                    }
                    translate(top = yellowY) {
                        drawRoundRect(brandYellow, Offset(20f, 43f), Size(28f, 14f), CornerRadius(5f, 5f), alpha = fade)
                    }
                    translate(top = redY) {
                        drawRoundRect(brandRed, Offset(72f, 69f), Size(28f, 14f), CornerRadius(5f, 5f), alpha = fade)
                        drawRoundRect(Color.White, Offset(72f, 69f), Size(28f, 14f), CornerRadius(5f, 5f), alpha = fade, style = Stroke(width = 2f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "mesa de som.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    val p = eased(timeline.value, 780f, 1220f)
                    alpha = p
                    translationY = 8.dp.toPx() * (1f - p)
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "O som certo, na hora certa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer {
                    val p = eased(timeline.value, 950f, 1350f)
                    alpha = p
                    translationY = 8.dp.toPx() * (1f - p)
                }
            )
        }
    }
}
