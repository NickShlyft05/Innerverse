package com.innerverse.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.innerverse.app.ui.theme.LocalInnerverseColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarSeed(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val hasGoldTint: Boolean
)

/**
 * Full-screen atmospheric cosmic background with GPU-cached nebula gradients,
 * fine orbital meridian arcs, and crisp starfield. Uses drawWithCache so shaders
 * are allocated once per layout/theme change with zero continuous frame invalidation.
 */
@Composable
fun CosmicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalInnerverseColors.current
    val bgColor = MaterialTheme.colorScheme.background

    val stars = remember {
        List(42) { idx ->
            val a = ((idx * 73 + 19) % 100) / 100f
            val b = ((idx * 41 + 53) % 100) / 100f
            val r = if (idx % 7 == 0) 1.65f else if (idx % 3 == 0) 1.1f else 0.75f
            val alpha = if (idx % 5 == 0) 0.58f else 0.28f
            StarSeed(a, b, r, alpha, idx % 9 == 0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val upperNebula = Brush.radialGradient(
                    colors = listOf(
                        ext.violetFill.copy(alpha = if (ext.isDark) 0.16f else 0.08f),
                        ext.celestialAccent.copy(alpha = if (ext.isDark) 0.07f else 0.03f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.12f),
                    radius = (w * 0.88f).coerceAtLeast(1f)
                )
                val lowerAura = Brush.radialGradient(
                    colors = listOf(
                        ext.celestialAccent.copy(alpha = if (ext.isDark) 0.10f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.78f),
                    radius = (w * 0.75f).coerceAtLeast(1f)
                )
                val ringCenter = Offset(w * 0.88f, h * 0.14f)
                val arcAlpha = if (ext.isDark) 0.13f else 0.09f
                val goldArcColor = ext.goldAccent.copy(alpha = arcAlpha)
                val celestialArcColor = ext.celestialAccent.copy(alpha = arcAlpha * 0.9f)
                val innerStroke = Stroke(width = 1.dp.toPx())
                val outerStroke = Stroke(width = 0.8.dp.toPx())
                val starScale = if (ext.isDark) 1f else 0.35f

                onDrawBehind {
                    drawRect(brush = upperNebula)
                    drawRect(brush = lowerAura)
                    drawCircle(
                        color = goldArcColor,
                        radius = w * 0.42f,
                        center = ringCenter,
                        style = innerStroke
                    )
                    drawCircle(
                        color = celestialArcColor,
                        radius = w * 0.64f,
                        center = ringCenter,
                        style = outerStroke
                    )
                    stars.forEach { star ->
                        val tint = if (star.hasGoldTint) ext.goldText else ext.starColor
                        drawCircle(
                            color = tint.copy(alpha = (star.baseAlpha * starScale).coerceIn(0.05f, 0.7f)),
                            radius = star.radiusDp.dp.toPx(),
                            center = Offset(w * star.xFraction, h * star.yFraction)
                        )
                    }
                }
            },
        content = content
    )
}

/**
 * Translucent cosmic surface card with refined luminous hairline border.
 */
@Composable
fun CosmicGlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    goldHighlight: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalInnerverseColors.current
    val shape = RoundedCornerShape(22.dp)
    val borderBrush = when {
        goldHighlight -> Brush.linearGradient(
            listOf(
                ext.goldAccent.copy(alpha = 0.55f),
                ext.electricAccent.copy(alpha = 0.25f)
            )
        )
        accentBorder -> Brush.linearGradient(
            listOf(
                ext.electricAccent.copy(alpha = 0.45f),
                ext.celestialAccent.copy(alpha = 0.28f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                ext.glassBorder,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        shape = shape,
        color = ext.glassSurface,
        tonalElevation = if (ext.isDark) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun CosmicPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.VIOLET
) {
    val ext = LocalInnerverseColors.current
    val (bg, fg, border) = when (tone) {
        BadgeTone.VIOLET -> Triple(
            ext.violetFill.copy(alpha = if (ext.isDark) 0.22f else 0.10f),
            ext.highContrastVioletText,
            ext.electricAccent.copy(alpha = 0.35f)
        )
        BadgeTone.CELESTIAL -> Triple(
            ext.celestialAccent.copy(alpha = if (ext.isDark) 0.22f else 0.10f),
            ext.highContrastCelestialText,
            ext.celestialAccent.copy(alpha = 0.38f)
        )
        BadgeTone.GOLD -> Triple(
            ext.goldAccent.copy(alpha = if (ext.isDark) 0.18f else 0.12f),
            ext.goldText,
            ext.goldAccent.copy(alpha = 0.42f)
        )
        BadgeTone.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

enum class BadgeTone {
    VIOLET,
    CELESTIAL,
    GOLD,
    NEUTRAL
}

@Composable
fun InnerverseSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val ext = LocalInnerverseColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ext.goldText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

/**
 * Custom Canvas orbital ring displaying discovery progress with a golden orbiting node.
 */
@Composable
fun OrbitalProgressRing(
    progress: Float,
    centerPrimary: String,
    centerSecondary: String,
    size: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "orbital_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx + 5.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer hairline meridian
            drawCircle(
                color = ext.goldAccent.copy(alpha = 0.22f),
                radius = (this.size.minDimension / 2f) - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )

            // Base track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress sweep
            val sweep = (animatedProgress * 360f).coerceAtLeast(if (progress > 0f) 10f else 0f)
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ext.violetFill, ext.electricAccent, ext.celestialAccent, ext.goldAccent)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Orbiting golden star node
            val angleRad = ((-90f + sweep) * PI / 180.0)
            val radius = arcSize.width / 2f
            val cx = this.size.width / 2f + (radius * cos(angleRad)).toFloat()
            val cy = this.size.height / 2f + (radius * sin(angleRad)).toFloat()
            drawCircle(
                color = ext.goldAccent.copy(alpha = 0.32f),
                radius = 7.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ext.goldText,
                radius = 3.5.dp.toPx(),
                center = Offset(cx, cy)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerPrimary,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = centerSecondary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SpectrumBar(
    score: Float,
    lowLabel: String,
    highLabel: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val clamped = score.coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(0.06f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(ext.celestialAccent, ext.violetFill, ext.electricAccent)
                        )
                    )
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lowLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = highLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
