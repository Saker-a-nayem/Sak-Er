package com.naim.jarvis.ui.core

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------- Palette ----------
private val Void = Color(0xFF020813)
private val DeepBlue = Color(0xFF0A2A6B)
private val Electric = Color(0xFF00B4FF)
private val Ice = Color(0xFF9FE6FF)
private val White = Color(0xFFEAF9FF)

enum class CoreState(val label: String) {
    IDLE("প্রস্তুত"),
    LISTENING("শুনছি…"),
    THINKING("ভাবছি…"),
    SPEAKING("বলছি…")
}

/**
 * Animated AI Core.
 * @param state   current assistant state (changes speed + intensity)
 * @param level   0f..1f mic / voice amplitude, used while LISTENING or SPEAKING
 */
@Composable
fun AiCore(
    state: CoreState,
    modifier: Modifier = Modifier,
    level: Float = 0f
) {
    // Speed and glow depend on state
    val speed = when (state) {
        CoreState.IDLE -> 1f
        CoreState.LISTENING -> 1.6f
        CoreState.THINKING -> 3.2f
        CoreState.SPEAKING -> 2f
    }
    val glowBase = when (state) {
        CoreState.IDLE -> 0.45f
        CoreState.LISTENING -> 0.7f
        CoreState.THINKING -> 0.85f
        CoreState.SPEAKING -> 0.8f
    }

    val infinite = rememberInfiniteTransition(label = "core")

    val rot1 by infinite.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween((14000 / speed).toInt(), easing = LinearEasing)),
        label = "rot1"
    )
    val rot2 by infinite.animateFloat(
        360f, 0f,
        infiniteRepeatable(tween((9000 / speed).toInt(), easing = LinearEasing)),
        label = "rot2"
    )
    val rot3 by infinite.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween((5500 / speed).toInt(), easing = LinearEasing)),
        label = "rot3"
    )
    val pulse by infinite.animateFloat(
        0.92f, 1.08f,
        infiniteRepeatable(
            tween((2200 / speed).toInt(), easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val sweep by infinite.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween((3000 / speed).toInt(), easing = LinearEasing)),
        label = "sweep"
    )

    val animLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "level"
    )
    val glow by animateFloatAsState(glowBase, tween(600), label = "glow")

    Canvas(modifier = modifier.aspectRatio(1f)) {
        val c = center
        val r = size.minDimension / 2f

        drawHalo(c, r, glow, pulse, animLevel)
        drawTicks(c, r * 0.92f, rot1)
        drawArcRing(c, r * 0.80f, rot2, 3.dp.toPx(), listOf(100f to 70f, 220f to 50f))
        drawArcRing(c, r * 0.66f, rot3, 2.dp.toPx(), listOf(30f to 110f, 200f to 40f, 280f to 60f))
        if (state == CoreState.THINKING) drawOrbit(c, r * 0.72f, sweep)
        if (state == CoreState.LISTENING || state == CoreState.SPEAKING) {
            drawWaveRing(c, r * 0.50f, sweep, animLevel)
        }
        drawNucleus(c, r * 0.38f * pulse, glow)
    }
}

// ---------- Drawing helpers ----------

private fun DrawScope.drawHalo(c: Offset, r: Float, glow: Float, pulse: Float, level: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Electric.copy(alpha = glow * 0.55f + level * 0.25f),
                DeepBlue.copy(alpha = glow * 0.25f),
                Color.Transparent
            ),
            center = c,
            radius = r * pulse * (1f + level * 0.12f)
        ),
        radius = r * pulse * (1f + level * 0.12f),
        center = c
    )
}

private fun DrawScope.drawTicks(c: Offset, radius: Float, angle: Float) {
    rotate(angle, pivot = c) {
        val count = 72
        for (i in 0 until count) {
            val a = 2 * PI * i / count
            val long = i % 6 == 0
            val len = if (long) 14.dp.toPx() else 6.dp.toPx()
            val start = Offset(
                c.x + (radius - len) * cos(a).toFloat(),
                c.y + (radius - len) * sin(a).toFloat()
            )
            val end = Offset(
                c.x + radius * cos(a).toFloat(),
                c.y + radius * sin(a).toFloat()
            )
            drawLine(
                color = if (long) Ice.copy(alpha = 0.9f) else Electric.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (long) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/** Draws several arc segments (startAngle to sweepAngle) on a rotating ring. */
private fun DrawScope.drawArcRing(
    c: Offset,
    radius: Float,
    angle: Float,
    stroke: Float,
    segments: List<Pair<Float, Float>>
) {
    rotate(angle, pivot = c) {
        segments.forEach { (start, sweepAngle) ->
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Electric.copy(alpha = 0.2f), Electric, Ice),
                    center = c
                ),
                startAngle = start,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawOrbit(c: Offset, radius: Float, t: Float) {
    for (i in 0 until 3) {
        val a = 2 * PI * (t + i / 3f)
        val p = Offset(
            c.x + radius * cos(a).toFloat(),
            c.y + radius * sin(a).toFloat()
        )
        drawCircle(Ice, radius = 5.dp.toPx(), center = p)
        drawCircle(Electric.copy(alpha = 0.35f), radius = 11.dp.toPx(), center = p)
    }
}

private fun DrawScope.drawWaveRing(c: Offset, radius: Float, t: Float, level: Float) {
    val points = 120
    val amp = (4f + level * 16f).dp.toPx()
    val path = androidx.compose.ui.graphics.Path()
    for (i in 0..points) {
        val a = 2 * PI * i / points
        val wobble = sin(a * 6 + t * 2 * PI * 2).toFloat() * amp
        val rr = radius + wobble
        val x = c.x + rr * cos(a).toFloat()
        val y = c.y + rr * sin(a).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, Ice.copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawNucleus(c: Offset, radius: Float, glow: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(White, Ice, Electric, DeepBlue),
            center = c,
            radius = radius
        ),
        radius = radius,
        center = c
    )
    drawCircle(
        color = Ice.copy(alpha = 0.6f * glow),
        radius = radius,
        center = c,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

// ---------- Demo screen ----------

@Composable
fun JarvisHomeScreen(
    state: CoreState = CoreState.IDLE,
    level: Float = 0f,
    onCoreTap: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Void, Color(0xFF031230), Void))
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AiCore(
            state = state,
            level = level,
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple(onCoreTap)
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = "জার্ভিস বাংলা",
            color = White,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = state.label,
            color = Electric,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(
        Modifier.clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    )
