package com.nabdaldhikr.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * زخرفة ربع الحزب الهندسية الهادئة (علامة مائية فائقة الخفة للبطاقات الرئيسية فقط)
 */
@Composable
fun EightPointStarWatermark(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val side = size.minDimension * 0.62f
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        val stroke = Stroke(width = 1.dp.toPx())
        val faintColor = color.copy(alpha = 0.045f)

        drawRect(
            color = faintColor,
            topLeft = topLeft,
            size = Size(side, side),
            style = stroke
        )
        rotate(degrees = 45f, pivot = center) {
            drawRect(
                color = faintColor,
                topLeft = topLeft,
                size = Size(side, side),
                style = stroke
            )
        }
        drawCircle(
            color = faintColor,
            radius = side * 0.34f,
            center = center,
            style = stroke
        )
    }
}

/**
 * خط فاصل معماري رفيع جداً
 */
@Composable
fun SubtleTopHairline(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(color)
    )
}
