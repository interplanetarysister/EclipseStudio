package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccentKey
import com.example.data.model.AssetStatus
import com.example.ui.theme.AuroraSuccess
import com.example.ui.theme.AuroraSuccessContainer
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PenumbraSurface
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.VoidBackground
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

fun accentColorFor(key: AccentKey): Color = when (key) {
    AccentKey.CORONA -> CoronaAmber
    AccentKey.PULSAR -> PulsarCyan
    AccentKey.NEBULA -> NebulaRose
    AccentKey.AURORA -> AuroraSuccess
}

@DrawableRes
fun templateDrawableFor(key: String): Int = when (key) {
    "img_template_solar" -> R.drawable.img_template_solar
    "img_template_medical" -> R.drawable.img_template_medical
    "img_template_stem" -> R.drawable.img_template_stem
    else -> R.drawable.img_eclipse_hero
}

fun formatCurrencyCompact(amount: Double): String = when {
    amount >= 1_000_000 -> "$${String.format("%.1fM", amount / 1_000_000)}"
    amount >= 1_000 -> "$${String.format("%.1fk", amount / 1_000)}"
    else -> "$${amount.toInt()}"
}

fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}

@Composable
fun StarfieldBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val stars = remember {
        val rng = Random(42)
        List(70) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.7f + rng.nextFloat() * 1.6f)
        }
    }
    val drift by rememberInfiniteTransition(label = "starfield").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .drawBehind {
                // Top-right warm coronal haze
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CoronaAmber.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.75f,
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                )
                // Bottom-left pulsar dust glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PulsarCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.88f),
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.12f, size.height * 0.88f),
                )
                stars.forEachIndexed { idx, (fx, fy, r) ->
                    val twinkle = 0.25f + 0.5f * ((sin((drift * 6.28f) + idx) + 1f) / 2f)
                    drawCircle(
                        color = if (idx % 9 == 0) PulsarCyan.copy(alpha = twinkle * 0.65f)
                        else Color.White.copy(alpha = twinkle * 0.45f),
                        radius = r,
                        center = Offset(fx * size.width, fy * size.height),
                    )
                }
            },
        content = content,
    )
}

@Composable
fun EclipseProgressRing(
    progressFraction: Float,
    percentLabel: String,
    accent: Color = CoronaAmber,
    size: Dp = 112.dp,
    strokeWidth: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "eclipse_progress",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f + 6f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            // Soft outer corona glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                    radius = this.size.minDimension / 2f,
                ),
            )
            // Track ring
            drawArc(
                color = OrbitalBorder,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            // Progress coronal arc
            val sweep = animated * 360f
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to accent.copy(alpha = 0.65f),
                        0.5f to accent,
                        1f to Color.White,
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
                // Diamond ring flare dot at tip
                val rad = Math.toRadians((-90f + sweep).toDouble())
                val cx = this.size.width / 2f + (arcSize.width / 2f) * cos(rad).toFloat()
                val cy = this.size.height / 2f + (arcSize.height / 2f) * sin(rad).toFloat()
                drawCircle(color = accent.copy(alpha = 0.45f), radius = sw * 1.4f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = sw * 0.48f, center = Offset(cx, cy))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = percentLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "FUNDED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AstralSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DeepOrbitSurface.copy(alpha = 0.92f),
    borderColor: Color = OrbitalBorder,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp,
        ) { Box(content = content) }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 2.dp,
        ) { Box(content = content) }
    }
}

@Composable
fun StatusPill(
    status: AssetStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (status) {
        AssetStatus.DRAFT -> PenumbraSurface to MaterialTheme.colorScheme.onSurfaceVariant
        AssetStatus.READY -> EclipseGoldContainer to CoronaAmber
        AssetStatus.SHARED -> AuroraSuccessContainer to AuroraSuccess
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(fg, CircleShape),
            )
            Text(
                text = status.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun OrbitalLoader(
    message: String,
    progress: Float? = null,
    modifier: Modifier = Modifier,
) {
    val angle by rememberInfiniteTransition(label = "orbit_loader").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "angle",
    )
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = OrbitalBorder, style = Stroke(4.dp.toPx()))
                drawArc(
                    color = CoronaAmber,
                    startAngle = angle,
                    sweepAngle = if (progress != null) (progress.coerceIn(0.05f, 1f) * 360f) else 95f,
                    useCenter = false,
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(color = PulsarCyan.copy(alpha = 0.7f), radius = 10.dp.toPx())
            }
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (progress != null) {
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = CoronaAmber,
            )
        }
    }
}

@Composable
fun EmptyOrbitState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(PenumbraSurface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CoronaAmber,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
