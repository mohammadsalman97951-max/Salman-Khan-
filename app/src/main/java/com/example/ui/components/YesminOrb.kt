package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.YesminStatus
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SoftRose
import com.example.ui.theme.StatusExecuting
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun YesminOrb(
    status: YesminStatus,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 200.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    YesminStatus.THINKING -> 2200
                    YesminStatus.LISTENING -> 4200
                    YesminStatus.SPEAKING -> 3200
                    YesminStatus.EXECUTING -> 2600
                    YesminStatus.READY -> 9000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == YesminStatus.READY) 2200 else 850,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f),
        label = "smooth_rms"
    )

    val primaryGlow = when (status) {
        YesminStatus.READY -> NeonCyan
        YesminStatus.LISTENING -> NeonCyan
        YesminStatus.THINKING -> ElectricPurple
        YesminStatus.SPEAKING -> SoftRose
        YesminStatus.EXECUTING -> StatusExecuting
    }

    val secondaryGlow = when (status) {
        YesminStatus.SPEAKING -> ElectricPurple
        YesminStatus.THINKING -> NeonCyan
        else -> ElectricPurple
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .testTag("yesmin_ai_orb")
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.34f),
                        secondaryGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * pulse
                ),
                radius = maxRadius * pulse,
                center = center
            )

            // Circular voice waveform bars
            val barCount = 44
            val baseWaveRadius = maxRadius * 0.63f
            for (i in 0 until barCount) {
                val angleRad = (i.toFloat() / barCount) * 2f * PI.toFloat()
                val dynamicAmp = when (status) {
                    YesminStatus.LISTENING -> 6f + smoothRms * 28f * (0.6f + 0.4f * sin(angleRad * 4 + wavePhase))
                    YesminStatus.SPEAKING -> 10f + 16f * (0.5f + 0.5f * sin(angleRad * 5 + wavePhase * 2f))
                    YesminStatus.THINKING -> 8f + 10f * (0.5f + 0.5f * sin(angleRad * 3 - wavePhase * 2f))
                    YesminStatus.EXECUTING -> 9f + 9f * (0.5f + 0.5f * cos(angleRad * 6 + wavePhase))
                    YesminStatus.READY -> 4f + 4f * (0.5f + 0.5f * sin(angleRad * 2 + wavePhase))
                }
                val start = Offset(
                    x = center.x + cos(angleRad) * baseWaveRadius,
                    y = center.y + sin(angleRad) * baseWaveRadius
                )
                val end = Offset(
                    x = center.x + cos(angleRad) * (baseWaveRadius + dynamicAmp),
                    y = center.y + sin(angleRad) * (baseWaveRadius + dynamicAmp)
                )
                val barColor = if (i % 2 == 0) primaryGlow else secondaryGlow
                drawLine(
                    color = barColor.copy(alpha = if (status == YesminStatus.READY) 0.55f else 0.9f),
                    start = start,
                    end = end,
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
            }

            // Rotating holographic neon arcs
            rotate(degrees = rotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(primaryGlow, Color.Transparent, secondaryGlow, Color.Transparent)
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }

            rotate(degrees = -rotation * 1.4f, pivot = center) {
                val innerInset = maxRadius * 0.16f
                drawArc(
                    color = secondaryGlow.copy(alpha = 0.7f),
                    startAngle = 35f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - innerInset * 2,
                        size.height - innerInset * 2
                    ),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
            }
        }

        // Core Portrait Avatar inside the glowing orb
        Image(
            painter = painterResource(id = R.drawable.yesmin_avatar),
            contentDescription = "YESMIN AI Companion Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(orbSize * 0.54f)
                .clip(CircleShape)
                .border(2.5.dp, primaryGlow, CircleShape)
        )
    }
}
