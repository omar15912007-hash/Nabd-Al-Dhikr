package com.nabdaldhikr.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabdaldhikr.app.ui.screens.CategoryItem
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily

@Composable
fun CategoryCard(
    item: CategoryItem,
    progress: Pair<Int, Int>,
    onClick: () -> Unit
) {
    val colors = NabdTheme.colors
    val isCompleted = progress.second > 0 && progress.first >= progress.second
    val progressFloat = if (progress.second > 0) {
        (progress.first.toFloat() / progress.second.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progressFloat,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "CategoryProgress"
    )

    val borderColor = if (isCompleted) colors.completed.copy(alpha = 0.45f) else colors.border
    val accentColor = if (isCompleted) colors.completed else colors.gold
    val accentSoft = if (isCompleted) colors.completedSoft else colors.goldSoft

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(0.8.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentSoft)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.nameAr,
                        tint = accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (isCompleted) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.completedSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "مكتمل",
                            tint = colors.completed,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.bgElevated,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "${progress.first}/${progress.second}",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (progress.first > 0) colors.gold else colors.inkMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.nameAr,
                    fontFamily = PlexArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start,
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = colors.track,
                        size = size,
                        cornerRadius = corner
                    )
                    if (animatedProgress > 0f) {
                        val fillWidth = size.width * animatedProgress
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(x = size.width - fillWidth, y = 0f),
                            size = Size(width = fillWidth, height = size.height),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }
    }
}
