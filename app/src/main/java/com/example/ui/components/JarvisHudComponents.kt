package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.testTag
import com.example.localization.AppStrings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepAzure
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AssistantPhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisHudBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(VoidBlack, DeepSpaceNavy, VoidBlack)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.8f, size.height * 0.12f),
                radius = size.width * 0.7f
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.8f, size.height * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(QuantumViolet.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.85f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.15f, size.height * 0.85f)
        )
        val step = 72f
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = ElectricBlue.copy(alpha = 0.03f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = ElectricBlue.copy(alpha = 0.03f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}

@Composable
fun JarvisGlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color = ElectricBlue,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else Modifier
            ),
        shape = shape,
        color = GlassNavy.copy(alpha = 0.74f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.50f),
                    GlassBorder.copy(alpha = 0.35f),
                    QuantumViolet.copy(alpha = 0.30f)
                )
            )
        ),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun JarvisAiCoreOrb(
    phase: AssistantPhase,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    onClick: (() -> Unit)? = null
) {
    val speed = when (phase) {
        AssistantPhase.IDLE -> 1f
        AssistantPhase.LISTENING -> 1.6f
        AssistantPhase.THINKING -> 3.0f
        AssistantPhase.SPEAKING -> 2.0f
    }

    val infinite = rememberInfiniteTransition(label = "jarvis_core")
    val rot1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween((14000 / speed).toInt(), easing = LinearEasing)
        ),
        label = "rot1"
    )
    val rot2 by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween((9000 / speed).toInt(), easing = LinearEasing)
        ),
        label = "rot2"
    )
    val rot3 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween((5500 / speed).toInt(), easing = LinearEasing)
        ),
        label = "rot3"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween((2200 / speed).toInt(), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween((3000 / speed).toInt(), easing = LinearEasing)
        ),
        label = "sweep"
    )

    val coreColor = when (phase) {
        AssistantPhase.IDLE -> ElectricBlue
        AssistantPhase.LISTENING -> EmeraldTelemetry
        AssistantPhase.THINKING -> QuantumViolet
        AssistantPhase.SPEAKING -> CyanGlow
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val animAmp = amplitude.coerceIn(0f, 1f)
            val dynamicScale = (pulse + animAmp * 0.14f).coerceAtMost(1.18f)

            // 1. Halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.45f + animAmp * 0.25f),
                        DeepAzure.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * dynamicScale
                ),
                radius = radius * dynamicScale,
                center = center
            )

            // 2. Rotating 72-tick HUD compass ring
            val tickOuter = radius * 0.94f
            for (i in 0 until 72) {
                val angleRad = Math.toRadians(rot1.toDouble() + (360.0 * i / 72.0))
                val isMajor = i % 6 == 0
                val len = if (isMajor) radius * 0.10f else radius * 0.045f
                val start = Offset(
                    center.x + (tickOuter - len) * cos(angleRad).toFloat(),
                    center.y + (tickOuter - len) * sin(angleRad).toFloat()
                )
                val end = Offset(
                    center.x + tickOuter * cos(angleRad).toFloat(),
                    center.y + tickOuter * sin(angleRad).toFloat()
                )
                drawLine(
                    color = if (isMajor) CyanGlow.copy(alpha = 0.85f) else coreColor.copy(alpha = 0.35f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // 3. Outer sweep-gradient arc ring
            val r2 = radius * 0.80f
            listOf(100f to 70f, 220f to 50f).forEach { (start, sweepAngle) ->
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(coreColor.copy(alpha = 0.2f), coreColor, CyanGlow),
                        center = center
                    ),
                    startAngle = rot2 + start,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - r2, center.y - r2),
                    size = androidx.compose.ui.geometry.Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            // 4. Inner sweep-gradient arc ring
            val r3 = radius * 0.65f
            listOf(30f to 110f, 200f to 40f, 280f to 60f).forEach { (start, sweepAngle) ->
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(CyanGlow.copy(alpha = 0.25f), coreColor, Color.White.copy(alpha = 0.7f)),
                        center = center
                    ),
                    startAngle = rot3 + start,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - r3, center.y - r3),
                    size = androidx.compose.ui.geometry.Size(r3 * 2f, r3 * 2f),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
            }

            // 5. Orbiting nodes during THINKING
            if (phase == AssistantPhase.THINKING) {
                val orbitR = radius * 0.72f
                for (i in 0 until 3) {
                    val a = 2.0 * PI * (sweep + i / 3.0)
                    val p = Offset(
                        center.x + orbitR * cos(a).toFloat(),
                        center.y + orbitR * sin(a).toFloat()
                    )
                    drawCircle(CyanGlow, radius = 4.5f, center = p)
                    drawCircle(coreColor.copy(alpha = 0.35f), radius = 10f, center = p)
                }
            }

            // 6. Harmonic radial wave ring during LISTENING / SPEAKING
            if (phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING) {
                val points = 96
                val waveBase = radius * 0.50f
                val waveAmp = (2.5f + animAmp * 11f)
                val wavePath = Path()
                for (i in 0..points) {
                    val a = 2.0 * PI * i / points
                    val wobble = sin(a * 6.0 + sweep * 2.0 * PI * 2.0).toFloat() * waveAmp
                    val rr = waveBase + wobble
                    val x = center.x + rr * cos(a).toFloat()
                    val y = center.y + rr * sin(a).toFloat()
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                wavePath.close()
                drawPath(wavePath, CyanGlow.copy(alpha = 0.85f), style = Stroke(width = 2.4f))
            }

            // 7. Glowing nucleus
            val nucleusR = radius * 0.36f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, CyanGlow, coreColor, DeepAzure),
                    center = center,
                    radius = nucleusR
                ),
                radius = nucleusR,
                center = center
            )
            drawCircle(
                color = CyanGlow.copy(alpha = 0.65f),
                radius = nucleusR,
                center = center,
                style = Stroke(width = 1.6f)
            )
        }
    }
}

@Composable
fun JarvisVoiceWaveform(
    amplitude: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricBlue
) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val phaseShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 900 else 2800, easing = LinearEasing)
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val midY = size.height / 2f
        val effectiveAmp = if (active) (amplitude.coerceIn(0.15f, 1f) * midY * 0.85f) else midY * 0.14f

        for (layer in 0..2) {
            val path = Path()
            val freq = 2.2f + layer * 1.1f
            val layerAmp = effectiveAmp * (1f - layer * 0.24f)
            val step = 6f
            var x = 0f
            while (x <= size.width) {
                val normX = x / size.width
                val envelope = sin(normX * PI).toFloat()
                val y = midY + sin(normX * freq * 2f * PI + phaseShift + layer * 0.9f).toFloat() * layerAmp * envelope
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            drawPath(
                path = path,
                color = accentColor.copy(alpha = 0.85f - layer * 0.25f),
                style = Stroke(width = 3.2f - layer * 0.7f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun JarvisStatusPill(
    phase: AssistantPhase,
    label: String,
    modifier: Modifier = Modifier
) {
    val dotColor = when (phase) {
        AssistantPhase.IDLE -> EmeraldTelemetry
        AssistantPhase.LISTENING -> ElectricBlue
        AssistantPhase.THINKING -> AmberAlert
        AssistantPhase.SPEAKING -> CyanGlow
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun JarvisModuleTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ElectricBlue
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun StorageStatusBanner(
    strings: AppStrings,
    isPending: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = (if (isPending) AmberAlert else EmeraldTelemetry).copy(alpha = 0.1f),
        border = BorderStroke(
            1.dp,
            (if (isPending) AmberAlert else accent).copy(alpha = 0.35f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isPending) Icons.Default.Storage else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isPending) AmberAlert else EmeraldTelemetry,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isPending) strings.localStorageSaving else strings.localStorageReady,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPending) AmberAlert else EmeraldTelemetry
                )
            }
            TextButton(
                onClick = onRefresh,
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("sync_collections_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = strings.initStarterData,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(strings.initStarterData, style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }
    }
}

