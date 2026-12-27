package com.nabdaldhikr.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.nabdaldhikr.app.ui.theme.NabdTheme

@Composable
fun GoldDivider(modifier: Modifier = Modifier) {
    val colors = NabdTheme.colors
    val goldColor = if (colors.isDark) colors.gold else Color(0xFFB89443)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val diamondHalf = 3.dp.toPx()
        val gap = diamondHalf + 6.dp.toPx()
        val strokePx = 1.dp.toPx()

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.65f)),
                startX = 0f,
                endX = (cx - gap).coerceAtLeast(1f)
            ),
            start = Offset(0f, cy),
            end = Offset((cx - gap).coerceAtLeast(0f), cy),
            strokeWidth = strokePx
        )

        val diamond = Path().apply {
            moveTo(cx, cy - diamondHalf)
            lineTo(cx + diamondHalf, cy)
            lineTo(cx, cy + diamondHalf)
            lineTo(cx - diamondHalf, cy)
            close()
        }
        drawPath(diamond, color = goldColor.copy(alpha = 0.8f))

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(goldColor.copy(alpha = 0.65f), Color.Transparent),
                startX = (cx + gap).coerceAtMost(size.width - 1f),
                endX = size.width
            ),
            start = Offset((cx + gap).coerceAtMost(size.width), cy),
            end = Offset(size.width, cy),
            strokeWidth = strokePx
        )
    }
}
