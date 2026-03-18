package eu.exerlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue1 = Color(0xFF1d4ed8)
private val Blue2 = Color(0xFF2563eb)
private val Blue3 = Color(0xFF3b82f6)
private val Blue4 = Color(0xFF93c5fd)

@Composable
fun ExerLogLogo(modifier: Modifier = Modifier, iconHeight: Dp = 56.dp) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BarChartIcon(height = iconHeight)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "exerlog",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Box(
                    modifier = Modifier
                        .offset(y = (-3).dp)
                        .background(Blue1, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = ".eu",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Blue4,
                            letterSpacing = 0.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
            Text(
                text = "TRACK YOUR PROGRESS",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}

@Composable
private fun BarChartIcon(height: Dp) {
    val barWidth = height * 0.18f
    val barGap = height * 0.12f
    val totalWidth = barWidth * 4 + barGap * 3

    // Heights as fractions of max (40, 68, 100, 130 out of 130)
    val heightFractions = listOf(0.308f, 0.523f, 0.769f, 1.0f)
    val brushes = listOf(
        Brush.verticalGradient(listOf(Blue3.copy(alpha = 0.9f), Blue4.copy(alpha = 0.9f))),
        Brush.verticalGradient(listOf(Blue2.copy(alpha = 0.9f), Blue3.copy(alpha = 0.9f))),
        Brush.verticalGradient(listOf(Blue1.copy(alpha = 0.95f), Blue2.copy(alpha = 0.95f))),
        Brush.verticalGradient(listOf(Blue1, Blue1))
    )

    Canvas(modifier = Modifier.size(totalWidth, height)) {
        val bw = barWidth.toPx()
        val bg = barGap.toPx()
        val mh = height.toPx()
        val radius = CornerRadius(4.dp.toPx() * 0.3f)

        // Bars
        heightFractions.forEachIndexed { i, frac ->
            val barH = mh * frac
            val x = i * (bw + bg)
            val y = mh - barH
            drawRoundRect(
                brush = brushes[i],
                topLeft = Offset(x, y),
                size = Size(bw, barH),
                cornerRadius = radius
            )
        }

        // Trend line connecting bar tops (center x of each bar)
        val points = heightFractions.mapIndexed { i, frac ->
            Offset(i * (bw + bg) + bw / 2f, mh * (1f - frac))
        }
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = path,
            color = Blue4.copy(alpha = 0.7f),
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(4.dp.toPx(), 3.dp.toPx())
                )
            )
        )

        // Circle at top of last bar
        drawCircle(
            color = Blue4.copy(alpha = 0.95f),
            radius = 3.dp.toPx(),
            center = points.last()
        )
    }
}
