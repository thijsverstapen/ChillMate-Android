package com.bijthijs.chillmate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.ui.theme.ChillColors

/** Simple rounded bar chart, standing in for the iOS Swift Charts views. */
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    tint: Color = ChillColors.primary,
    modifier: Modifier = Modifier
) {
    val maxValue = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val gap = 6.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            values.forEachIndexed { index, value ->
                val barHeight = (value / maxValue) * (size.height - 4.dp.toPx())
                val left = index * (barWidth + gap)
                // Faint track so empty days still read as slots.
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(barWidth / 3)
                )
                if (value > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(tint, tint.copy(alpha = 0.55f)),
                            startY = size.height - barHeight
                        ),
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 3)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    label,
                    color = ChillColors.tertiaryText,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

/** Score ring: the daily recovery score as an arc, like the iOS hero ring. */
@Composable
fun ScoreRing(
    score: Int,
    label: String,
    emoji: String,
    modifier: Modifier = Modifier,
    size: Int = 108
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.height(size.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(size.dp)) {
            val stroke = 10.dp.toPx()
            val diameter = kotlin.math.min(this.size.width, this.size.height) - stroke
            val topLeft = Offset(
                (this.size.width - diameter) / 2,
                (this.size.height - diameter) / 2
            )
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(ChillColors.primary, ChillColors.secondaryBlue, ChillColors.mint, ChillColors.primary)
                ),
                startAngle = -90f,
                sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Text(
                "$emoji $score",
                color = ChillColors.text,
                fontSize = 20.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Black
            )
            Text(label, color = ChillColors.tertiaryText, fontSize = 11.sp)
        }
    }
}

/** Horizontal proportion bar for ranked lists (substances, triggers). */
@Composable
fun ProportionBar(fraction: Float, tint: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.07f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(tint, tint.copy(alpha = 0.6f))),
            size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
    }
}
