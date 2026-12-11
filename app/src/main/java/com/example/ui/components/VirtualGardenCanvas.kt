package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlantStage

@Composable
fun VirtualGardenCanvas(
    stage: PlantStage,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "garden_sway")
    val swayAngle by infinite.animateFloat(
        initialValue = -3.2f,
        targetValue = 3.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val sunGlow by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun"
    )
    val stageScale by animateFloatAsState(
        targetValue = 0.65f + (stage.stageNumber * 0.06f),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 200f),
        label = "stage_scale"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
    ) {
        val w = size.width
        val h = size.height
        val centerX = w / 2f

        // Warm sun glow in corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE082).copy(alpha = 0.55f * sunGlow),
                    Color.Transparent
                ),
                center = Offset(w * 0.82f, h * 0.22f),
                radius = w * 0.28f
            ),
            radius = w * 0.28f,
            center = Offset(w * 0.82f, h * 0.22f)
        )

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = Offset(centerX - 74f, h * 0.88f),
            size = Size(148f, 20f)
        )

        // Terracotta pot
        val potTopY = h * 0.68f
        val potBottomY = h * 0.90f
        val potPath = Path().apply {
            moveTo(centerX - 56f, potTopY)
            lineTo(centerX + 56f, potTopY)
            lineTo(centerX + 42f, potBottomY)
            lineTo(centerX - 42f, potBottomY)
            close()
        }
        drawPath(
            path = potPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE07A5F), Color(0xFFB8523A)),
                startY = potTopY,
                endY = potBottomY
            )
        )
        // Pot rim
        drawRoundRect(
            color = Color(0xFFEA8C72),
            topLeft = Offset(centerX - 64f, potTopY - 14f),
            size = Size(128f, 18f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Rich soil
        drawOval(
            color = Color(0xFF4E342E),
            topLeft = Offset(centerX - 48f, potTopY - 10f),
            size = Size(96f, 14f)
        )

        val soilY = potTopY - 4f

        // Swaying botanical plant anchored at soilY
        rotate(degrees = swayAngle * stageScale, pivot = Offset(centerX, soilY)) {
            when (stage) {
                PlantStage.SEED -> {
                    // Hopeful seed nestled in soil with tiny moisture droplets
                    drawOval(
                        color = Color(0xFF8D6E63),
                        topLeft = Offset(centerX - 14f, soilY - 14f),
                        size = Size(28f, 18f)
                    )
                    drawCircle(
                        color = Color(0xFF81D4FA),
                        radius = 5f,
                        center = Offset(centerX - 24f, soilY - 24f)
                    )
                    drawCircle(
                        color = Color(0xFF4FC3F7),
                        radius = 4f,
                        center = Offset(centerX + 20f, soilY - 30f)
                    )
                }

                PlantStage.SMALL_SPROUT -> {
                    drawStem(centerX, soilY, soilY - 52f, strokeWidth = 7f)
                    drawLeaf(Offset(centerX, soilY - 48f), -40f, 34f, 16f, Color(0xFF66BB6A))
                    drawLeaf(Offset(centerX, soilY - 46f), 40f, 34f, 16f, Color(0xFF81C784))
                }

                PlantStage.YOUNG_PLANT -> {
                    drawStem(centerX, soilY, soilY - 92f, strokeWidth = 9f)
                    drawLeaf(Offset(centerX, soilY - 42f), -45f, 44f, 20f, Color(0xFF4CAF50))
                    drawLeaf(Offset(centerX, soilY - 50f), 45f, 44f, 20f, Color(0xFF66BB6A))
                    drawLeaf(Offset(centerX, soilY - 84f), -30f, 36f, 16f, Color(0xFF81C784))
                    drawLeaf(Offset(centerX, soilY - 88f), 32f, 36f, 16f, Color(0xFF81C784))
                }

                PlantStage.GROWING_PLANT -> {
                    drawStem(centerX, soilY, soilY - 122f, strokeWidth = 11f)
                    drawLeaf(Offset(centerX, soilY - 40f), -50f, 52f, 24f, Color(0xFF388E3C))
                    drawLeaf(Offset(centerX, soilY - 48f), 50f, 52f, 24f, Color(0xFF43A047))
                    drawLeaf(Offset(centerX, soilY - 80f), -40f, 48f, 21f, Color(0xFF4CAF50))
                    drawLeaf(Offset(centerX, soilY - 86f), 42f, 48f, 21f, Color(0xFF66BB6A))
                    drawLeaf(Offset(centerX, soilY - 116f), -25f, 38f, 18f, Color(0xFF81C784))
                    drawLeaf(Offset(centerX, soilY - 118f), 25f, 38f, 18f, Color(0xFF81C784))
                }

                PlantStage.FLOWERING_PLANT -> {
                    drawStem(centerX, soilY, soilY - 134f, strokeWidth = 12f)
                    drawLeaf(Offset(centerX, soilY - 40f), -52f, 54f, 24f, Color(0xFF2E7D32))
                    drawLeaf(Offset(centerX, soilY - 48f), 52f, 54f, 24f, Color(0xFF388E3C))
                    drawLeaf(Offset(centerX, soilY - 82f), -42f, 50f, 22f, Color(0xFF4CAF50))
                    drawLeaf(Offset(centerX, soilY - 88f), 42f, 50f, 22f, Color(0xFF66BB6A))
                    drawBlossom(Offset(centerX - 36f, soilY - 108f), 14f, Color(0xFFFF80AB))
                    drawBlossom(Offset(centerX + 36f, soilY - 102f), 13f, Color(0xFFFFB74D))
                    drawBlossom(Offset(centerX, soilY - 138f), 18f, Color(0xFFFF4081))
                }

                PlantStage.MATURE_GARDEN -> {
                    // Lush main tree/shrub with companion shoots, flowers, and glowing fruits
                    drawStem(centerX - 36f, soilY, soilY - 64f, strokeWidth = 7f)
                    drawLeaf(Offset(centerX - 36f, soilY - 60f), -35f, 34f, 15f, Color(0xFF66BB6A))
                    drawStem(centerX + 38f, soilY, soilY - 58f, strokeWidth = 7f)
                    drawLeaf(Offset(centerX + 38f, soilY - 54f), 35f, 32f, 15f, Color(0xFF81C784))

                    drawStem(centerX, soilY, soilY - 144f, strokeWidth = 13f)
                    drawLeaf(Offset(centerX, soilY - 42f), -56f, 58f, 26f, Color(0xFF2E7D32))
                    drawLeaf(Offset(centerX, soilY - 46f), 56f, 58f, 26f, Color(0xFF388E3C))
                    drawLeaf(Offset(centerX, soilY - 84f), -46f, 54f, 24f, Color(0xFF43A047))
                    drawLeaf(Offset(centerX, soilY - 90f), 46f, 54f, 24f, Color(0xFF4CAF50))
                    drawLeaf(Offset(centerX, soilY - 124f), -30f, 44f, 20f, Color(0xFF66BB6A))
                    drawLeaf(Offset(centerX, soilY - 126f), 30f, 44f, 20f, Color(0xFF66BB6A))

                    // Flowers + fruits
                    drawBlossom(Offset(centerX - 42f, soilY - 110f), 15f, Color(0xFFFF80AB))
                    drawBlossom(Offset(centerX + 42f, soilY - 108f), 15f, Color(0xFF40C4FF))
                    drawBlossom(Offset(centerX, soilY - 148f), 19f, Color(0xFFFF4081))
                    // Fruits
                    drawCircle(color = Color(0xFFFF7043), radius = 10f, center = Offset(centerX - 24f, soilY - 68f))
                    drawCircle(color = Color(0xFFFFCA28), radius = 10f, center = Offset(centerX + 24f, soilY - 72f))
                }
            }
        }
    }
}

private fun DrawScope.drawStem(x: Float, startY: Float, endY: Float, strokeWidth: Float) {
    drawLine(
        color = Color(0xFF2E7D32),
        start = Offset(x, startY),
        end = Offset(x, endY),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawLeaf(
    anchor: Offset,
    angleDeg: Float,
    length: Float,
    width: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = anchor) {
        val path = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticTo(anchor.x - width, anchor.y - length * 0.5f, anchor.x, anchor.y - length)
            quadraticTo(anchor.x + width, anchor.y - length * 0.5f, anchor.x, anchor.y)
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawBlossom(center: Offset, radius: Float, petalColor: Color) {
    for (i in 0 until 5) {
        rotate(degrees = i * 72f, pivot = center) {
            drawOval(
                color = petalColor,
                topLeft = Offset(center.x - radius * 0.45f, center.y - radius * 1.15f),
                size = Size(radius * 0.9f, radius * 0.95f)
            )
        }
    }
    drawCircle(color = Color(0xFFFFEB3B), radius = radius * 0.42f, center = center)
}
