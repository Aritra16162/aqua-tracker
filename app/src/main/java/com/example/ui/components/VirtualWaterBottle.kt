package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AquaDeepBlue
import com.example.ui.theme.AquaPrimaryBlue
import com.example.ui.theme.AquaSecondaryCyan
import com.example.ui.theme.AquaSuccessGreen
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun VirtualWaterBottle(
    progress: Float,
    percentage: Int,
    goalCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedTarget = progress.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "bottle_fill"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bottle_waves")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val sparklePulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_pulse"
    )

    val outlineColor = MaterialTheme.colorScheme.outline
    val glassBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Box(
        modifier = modifier.size(width = 132.dp, height = 210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val capW = w * 0.36f
            val capH = h * 0.08f
            val capLeft = (w - capW) / 2f
            val neckTop = capH + h * 0.015f
            val bodyTop = h * 0.21f
            val bodyLeft = w * 0.14f
            val bodyRight = w * 0.86f
            val bodyBottom = h * 0.94f
            val bodyW = bodyRight - bodyLeft
            val bodyH = bodyBottom - bodyTop

            // Bottle cap
            drawRoundRect(
                color = if (goalCompleted) AquaSuccessGreen else AquaDeepBlue,
                topLeft = Offset(capLeft, h * 0.02f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(12f, 12f)
            )

            // Bottle silhouette path
            val bottlePath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(bodyLeft, bodyTop, bodyRight, bodyBottom),
                        topLeft = CornerRadius(26f, 26f),
                        topRight = CornerRadius(26f, 26f),
                        bottomLeft = CornerRadius(22f, 22f),
                        bottomRight = CornerRadius(22f, 22f)
                    )
                )
                // Neck connector
                addRoundRect(
                    RoundRect(
                        rect = Rect(w * 0.34f, neckTop, w * 0.66f, bodyTop + 10f),
                        topLeft = CornerRadius(8f, 8f),
                        topRight = CornerRadius(8f, 8f)
                    )
                )
            }

            // Glass background
            drawPath(path = bottlePath, color = glassBg)

            // Clip inside body for water waves
            val bodyClipPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(bodyLeft + 3f, bodyTop + 3f, bodyRight - 3f, bodyBottom - 3f),
                        topLeft = CornerRadius(24f, 24f),
                        topRight = CornerRadius(24f, 24f),
                        bottomLeft = CornerRadius(20f, 20f),
                        bottomRight = CornerRadius(20f, 20f)
                    )
                )
            }

            if (animatedFill > 0.005f) {
                clipPath(bodyClipPath) {
                    val waterTop = bodyBottom - (bodyH * animatedFill)
                    val amplitude = if (animatedFill >= 0.99f) 3f else 8f

                    // Back wave
                    val backWave = Path().apply {
                        moveTo(bodyLeft, bodyBottom)
                        lineTo(bodyLeft, waterTop)
                        var x = bodyLeft
                        while (x <= bodyRight + 4f) {
                            val relX = (x - bodyLeft) / bodyW
                            val y = waterTop + sin(relX * 2f * PI.toFloat() + wavePhase + 1.4f) * amplitude
                            lineTo(x, y)
                            x += 4f
                        }
                        lineTo(bodyRight, bodyBottom)
                        close()
                    }
                    drawPath(
                        path = backWave,
                        color = (if (goalCompleted) AquaSuccessGreen else AquaSecondaryCyan).copy(alpha = 0.45f)
                    )

                    // Front wave
                    val frontWave = Path().apply {
                        moveTo(bodyLeft, bodyBottom)
                        lineTo(bodyLeft, waterTop)
                        var x = bodyLeft
                        while (x <= bodyRight + 4f) {
                            val relX = (x - bodyLeft) / bodyW
                            val y = waterTop + sin(relX * 2.3f * PI.toFloat() - wavePhase) * amplitude
                            lineTo(x, y)
                            x += 4f
                        }
                        lineTo(bodyRight, bodyBottom)
                        close()
                    }
                    drawPath(
                        path = frontWave,
                        brush = Brush.verticalGradient(
                            colors = if (goalCompleted) {
                                listOf(AquaSecondaryCyan, AquaSuccessGreen)
                            } else {
                                listOf(AquaSecondaryCyan, AquaPrimaryBlue, AquaDeepBlue)
                            },
                            startY = waterTop,
                            endY = bodyBottom
                        )
                    )

                    // Rising subtle bubbles
                    val bubbleTravel = (wavePhase / (2f * PI.toFloat()))
                    listOf(0.28f, 0.55f, 0.74f).forEachIndexed { idx, bx ->
                        val by = bodyBottom - ((bubbleTravel + idx * 0.33f) % 1f) * (bodyH * animatedFill)
                        if (by > waterTop + 8f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.35f),
                                radius = (3f + idx * 1.3f),
                                center = Offset(bodyLeft + bodyW * bx, by)
                            )
                        }
                    }
                }
            }

            // Highlight glass reflection
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(bodyLeft + 14f, bodyTop + 20f),
                end = Offset(bodyLeft + 14f, bodyBottom - 26f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )

            // Measurement ticks on right side
            listOf(0.25f, 0.5f, 0.75f).forEach { tick ->
                val ty = bodyBottom - bodyH * tick
                drawLine(
                    color = outlineColor.copy(alpha = 0.55f),
                    start = Offset(bodyRight - 16f, ty),
                    end = Offset(bodyRight - 4f, ty),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }

            // Bottle outline
            drawPath(
                path = bottlePath,
                color = if (goalCompleted) AquaSuccessGreen else outlineColor,
                style = Stroke(width = 3.5f)
            )

            // Completion celebration sparkles
            if (goalCompleted) {
                val sparkleColor = AquaSuccessGreen.copy(alpha = sparklePulse)
                listOf(
                    Offset(w * 0.1f, h * 0.28f),
                    Offset(w * 0.92f, h * 0.34f),
                    Offset(w * 0.88f, h * 0.18f),
                    Offset(w * 0.12f, h * 0.65f)
                ).forEach { pos ->
                    drawCircle(color = sparkleColor, radius = 5f, center = pos)
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (animatedFill > 0.55f) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (goalCompleted) "Full!" else "Filled",
                style = MaterialTheme.typography.labelSmall,
                color = if (animatedFill > 0.55f) Color.White.copy(alpha = 0.9f)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
