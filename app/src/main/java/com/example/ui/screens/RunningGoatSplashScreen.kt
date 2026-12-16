package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBirrTapColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated GOAT startup loading screen featuring a galloping golden goat
 * running smoothly from the left edge to the right edge of the screen.
 */
@Composable
fun RunningGoatSplashScreen(
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val transition = rememberInfiniteTransition(label = "running_goat_splash")

    // Goat runs smoothly from left (-0.15) to right (1.15) across the full screen width
    val runProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "goat_run_x",
    )

    // Articulated galloping stride phase (0..2π)
    val stridePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "goat_stride",
    )

    val gold = extended.gold
    val goldGlow = extended.goldGlow
    val emerald = extended.emerald
    val trackBg = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("running_goat_loading_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 6.sp,
                color = extended.gold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (language == AppLanguage.AMHARIC) {
                    "ታፕ ያድርጉ • ሳንቲም ያግኙ • ያውጡ"
                } else {
                    "Tap • Earn • Withdraw"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Full-width track where the goat sprints from left edge to right edge
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.78f
                    val goatScale = (h * 0.0086f).coerceIn(0.85f, 1.35f)
                    val goatWidthPx = 110f * goatScale

                    // Map runProgress 0..1 from just off the left edge to just past the right edge
                    val goatCenterX = -goatWidthPx * 0.6f + runProgress * (w + goatWidthPx * 1.2f)
                    val bounceY = -kotlin.math.abs(sin(stridePhase)) * (11f * goatScale)
                    val pitchDeg = sin(stridePhase - 0.5f) * 5.5f

                    // Subtle golden radial spotlight following the running goat
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                gold.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset(goatCenterX, groundY - 38f * goatScale),
                            radius = 96f * goatScale,
                        ),
                        radius = 96f * goatScale,
                        center = Offset(goatCenterX, groundY - 38f * goatScale),
                    )

                    // Ground runway track bar (fills left-to-right behind the sprinting goat)
                    val trackLeft = 24.dp.toPx()
                    val trackWidth = (w - 48.dp.toPx()).coerceAtLeast(1f)
                    val trackHeight = 6.dp.toPx()
                    drawRoundRect(
                        color = trackBg.copy(alpha = 0.5f),
                        topLeft = Offset(trackLeft, groundY + 6.dp.toPx()),
                        size = Size(trackWidth, trackHeight),
                        cornerRadius = CornerRadius(trackHeight, trackHeight),
                    )
                    val fillFraction = ((goatCenterX - trackLeft) / trackWidth).coerceIn(0f, 1f)
                    if (fillFraction > 0.01f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(emerald, gold, goldGlow),
                                startX = trackLeft,
                                endX = trackLeft + trackWidth * fillFraction,
                            ),
                            topLeft = Offset(trackLeft, groundY + 6.dp.toPx()),
                            size = Size(trackWidth * fillFraction, trackHeight),
                            cornerRadius = CornerRadius(trackHeight, trackHeight),
                        )
                    }

                    // Dynamic speed lines & golden dust puffs trailing behind the hooves
                    drawDustAndSpeedTrail(
                        goatCenterX = goatCenterX,
                        groundY = groundY,
                        scale = goatScale,
                        stridePhase = stridePhase,
                        gold = gold,
                        emerald = emerald,
                    )

                    // Ground shadow beneath the leaping goat
                    val shadowScale = 1f - (kotlin.math.abs(sin(stridePhase)) * 0.24f)
                    drawOval(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(
                            goatCenterX - 36f * goatScale * shadowScale,
                            groundY - 2f * goatScale,
                        ),
                        size = Size(72f * goatScale * shadowScale, 8f * goatScale),
                    )

                    // Articulated running goat facing right
                    withTransform({
                        translate(left = goatCenterX, top = groundY - 46f * goatScale + bounceY)
                        rotate(degrees = pitchDeg, pivot = Offset.Zero)
                    }) {
                        drawRunningGoatFigure(
                            scale = goatScale,
                            stridePhase = stridePhase,
                            bodyColor = goldGlow,
                            accentColor = gold,
                            hornColor = Color(0xFFFFF8E1),
                            hoofColor = Color(0xFF2B1D00),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = if (language == AppLanguage.AMHARIC) {
                    "GOAT በመክፈት ላይ..."
                } else {
                    "Loading GOAT..."
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = extended.goldText,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

private fun DrawScope.drawDustAndSpeedTrail(
    goatCenterX: Float,
    groundY: Float,
    scale: Float,
    stridePhase: Float,
    gold: Color,
    emerald: Color,
) {
    // 3 golden speed wind streaks trailing left of the goat
    val streakOffsets = listOf(
        Triple(-62f, -44f, 34f),
        Triple(-78f, -28f, 46f),
        Triple(-56f, -14f, 26f),
    )
    streakOffsets.forEachIndexed { idx, (dx, dy, len) ->
        val pulse = 0.35f + 0.45f * kotlin.math.abs(sin(stridePhase + idx * 0.9f))
        drawLine(
            color = if (idx == 1) emerald.copy(alpha = pulse * 0.7f) else gold.copy(alpha = pulse),
            start = Offset(goatCenterX + (dx - len) * scale, groundY + dy * scale),
            end = Offset(goatCenterX + dx * scale, groundY + dy * scale),
            strokeWidth = 2.8f * scale,
            cap = StrokeCap.Round,
        )
    }

    // Kicked-up dust / golden sparkle puffs behind hooves
    for (i in 0..3) {
        val phase = ((stridePhase / (2f * PI.toFloat())) + i * 0.25f) % 1f
        val puffX = goatCenterX - (28f + phase * 62f) * scale
        val puffY = groundY - (4f + sin(phase * PI.toFloat()) * 16f) * scale
        val radius = (3.5f + (1f - phase) * 4.5f) * scale
        val alpha = ((1f - phase) * 0.65f).coerceIn(0f, 1f)
        drawCircle(
            color = if (i % 2 == 0) gold.copy(alpha = alpha) else emerald.copy(alpha = alpha * 0.85f),
            radius = radius,
            center = Offset(puffX, puffY),
        )
    }
}

private fun DrawScope.drawRunningGoatFigure(
    scale: Float,
    stridePhase: Float,
    bodyColor: Color,
    accentColor: Color,
    hornColor: Color,
    hoofColor: Color,
) {
    val backLegFarSwing = sin(stridePhase + PI.toFloat()) * 24f
    val backLegNearSwing = sin(stridePhase + PI.toFloat() + 0.75f) * 24f
    val frontLegFarSwing = sin(stridePhase + 0.75f) * 26f
    val frontLegNearSwing = sin(stridePhase) * 26f

    // Far-side legs (slightly darker accent for depth)
    drawArticulatedLeg(
        hipX = -24f * scale,
        hipY = 6f * scale,
        swingDeg = backLegFarSwing,
        scale = scale,
        color = accentColor.copy(alpha = 0.78f),
        hoofColor = hoofColor,
        isFront = false,
    )
    drawArticulatedLeg(
        hipX = 20f * scale,
        hipY = 5f * scale,
        swingDeg = frontLegFarSwing,
        scale = scale,
        color = accentColor.copy(alpha = 0.78f),
        hoofColor = hoofColor,
        isFront = true,
    )

    // Upward flicking goat tail
    val tailWag = sin(stridePhase * 2f) * 4f * scale
    val tailPath = Path().apply {
        moveTo(-30f * scale, -8f * scale)
        quadraticTo(-42f * scale, -18f * scale + tailWag, -38f * scale, -24f * scale + tailWag)
    }
    drawPath(
        path = tailPath,
        color = bodyColor,
        style = Stroke(width = 6f * scale, cap = StrokeCap.Round),
    )

    // Torso (sleek athletic running body)
    val torsoPath = Path().apply {
        moveTo(-30f * scale, -6f * scale)
        cubicTo(
            -26f * scale, -22f * scale,
            16f * scale, -24f * scale,
            28f * scale, -12f * scale,
        )
        cubicTo(
            34f * scale, -2f * scale,
            28f * scale, 12f * scale,
            16f * scale, 12f * scale,
        )
        cubicTo(
            2f * scale, 11f * scale,
            -12f * scale, 10f * scale,
            -24f * scale, 12f * scale,
        )
        cubicTo(
            -34f * scale, 11f * scale,
            -35f * scale, 2f * scale,
            -30f * scale, -6f * scale,
        )
        close()
    }
    drawPath(
        path = torsoPath,
        brush = Brush.linearGradient(
            colors = listOf(accentColor, bodyColor),
            start = Offset(-32f * scale, 12f * scale),
            end = Offset(30f * scale, -22f * scale),
        ),
    )

    // Neck + proud forward-charging head
    val headBob = cos(stridePhase) * 2.5f * scale
    val neckHeadPath = Path().apply {
        moveTo(16f * scale, -14f * scale)
        lineTo(30f * scale, -32f * scale + headBob)
        lineTo(44f * scale, -32f * scale + headBob)
        // Snout
        lineTo(54f * scale, -22f * scale + headBob)
        lineTo(50f * scale, -16f * scale + headBob)
        // Chin / Jaw
        lineTo(38f * scale, -17f * scale + headBob)
        lineTo(27f * scale, 4f * scale)
        close()
    }
    drawPath(path = neckHeadPath, color = bodyColor)

    // Iconic GOAT beard under the chin
    val beardPath = Path().apply {
        moveTo(43f * scale, -17f * scale + headBob)
        lineTo(46f * scale, -8f * scale + headBob)
        lineTo(37f * scale, -14f * scale + headBob)
        close()
    }
    drawPath(path = beardPath, color = hornColor)

    // Sweeping curved goat horns
    val hornOuter = Path().apply {
        moveTo(35f * scale, -31f * scale + headBob)
        quadraticTo(28f * scale, -49f * scale + headBob, 12f * scale, -44f * scale + headBob)
    }
    val hornInner = Path().apply {
        moveTo(39f * scale, -31f * scale + headBob)
        quadraticTo(34f * scale, -46f * scale + headBob, 20f * scale, -42f * scale + headBob)
    }
    drawPath(
        path = hornOuter,
        color = hornColor,
        style = Stroke(width = 4.6f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = hornInner,
        color = accentColor,
        style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Perked ear
    val earPath = Path().apply {
        moveTo(33f * scale, -29f * scale + headBob)
        lineTo(24f * scale, -26f * scale + headBob)
        lineTo(31f * scale, -22f * scale + headBob)
        close()
    }
    drawPath(path = earPath, color = accentColor)

    // Bright eye
    drawCircle(
        color = hoofColor,
        radius = 2.2f * scale,
        center = Offset(42.5f * scale, -25.5f * scale + headBob),
    )

    // Near-side legs (bright golden foreground)
    drawArticulatedLeg(
        hipX = -20f * scale,
        hipY = 7f * scale,
        swingDeg = backLegNearSwing,
        scale = scale,
        color = bodyColor,
        hoofColor = hoofColor,
        isFront = false,
    )
    drawArticulatedLeg(
        hipX = 23f * scale,
        hipY = 6f * scale,
        swingDeg = frontLegNearSwing,
        scale = scale,
        color = bodyColor,
        hoofColor = hoofColor,
        isFront = true,
    )
}

private fun DrawScope.drawArticulatedLeg(
    hipX: Float,
    hipY: Float,
    swingDeg: Float,
    scale: Float,
    color: Color,
    hoofColor: Color,
    isFront: Boolean,
) {
    val upperRad = Math.toRadians(swingDeg.toDouble())
    val kneeBend = if (isFront) {
        if (swingDeg < 0f) -26.0 else 18.0
    } else {
        if (swingDeg > 0f) 28.0 else -16.0
    }
    val lowerRad = Math.toRadians(swingDeg.toDouble() + kneeBend)

    val upperLen = 19f * scale
    val lowerLen = 18f * scale

    val kneeX = hipX + (sin(upperRad) * upperLen).toFloat()
    val kneeY = hipY + (cos(upperRad) * upperLen).toFloat()
    val footX = kneeX + (sin(lowerRad) * lowerLen).toFloat()
    val footY = kneeY + (cos(lowerRad) * lowerLen).toFloat()

    // Upper leg
    drawLine(
        color = color,
        start = Offset(hipX, hipY),
        end = Offset(kneeX, kneeY),
        strokeWidth = 6.2f * scale,
        cap = StrokeCap.Round,
    )
    // Lower leg
    drawLine(
        color = color,
        start = Offset(kneeX, kneeY),
        end = Offset(footX, footY),
        strokeWidth = 4.6f * scale,
        cap = StrokeCap.Round,
    )
    // Hoof
    drawCircle(
        color = hoofColor,
        radius = 3.2f * scale,
        center = Offset(footX, footY),
    )
}
