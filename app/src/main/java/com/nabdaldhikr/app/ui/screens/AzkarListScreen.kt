package com.nabdaldhikr.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.AzkarViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarListScreen(
    categoryId: String,
    navController: NavController,
    azkarViewModel: AzkarViewModel
) {
    val colors = NabdTheme.colors
    val category = azkarViewModel.getCategory(categoryId) ?: return
    val counters by azkarViewModel.counters.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    val progress = azkarViewModel.getCategoryProgress(categoryId, counters)
    val categoryFraction by animateFloatAsState(
        targetValue = if (progress.second > 0) (progress.first.toFloat() / progress.second.toFloat()).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "CategoryTopProgress"
    )
    val isAllDone = progress.second > 0 && progress.first >= progress.second

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Text(
                            text = category.nameAr,
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkPrimary,
                            letterSpacing = 0.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = colors.inkPrimary
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isAllDone) colors.completedSoft else colors.surface,
                            border = BorderStroke(
                                0.8.dp,
                                if (isAllDone) colors.completed.copy(alpha = 0.45f) else colors.border
                            )
                        ) {
                            Text(
                                text = "${progress.first}/${progress.second}",
                                fontFamily = PlexArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (isAllDone) colors.completed else colors.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "إعادة ضبط",
                                tint = colors.inkSecondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
                )
                LinearProgressIndicator(
                    progress = { categoryFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = if (isAllDone) colors.completed else colors.gold,
                    trackColor = colors.border
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(category.azkarList, key = { _, azkar -> azkar.id }) { index, azkar ->
                val remaining = azkarViewModel.getRemainingCount(categoryId, azkar.id, counters)
                val isCompleted = remaining == 0
                val ringFraction = if (azkar.repetition > 0) {
                    ((azkar.repetition - remaining).toFloat() / azkar.repetition.toFloat()).coerceIn(0f, 1f)
                } else 1f

                Surface(
                    onClick = { navController.navigate("azkar_detail/$categoryId/$index") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        0.8.dp,
                        if (isCompleted) colors.completed.copy(alpha = 0.4f) else colors.border
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!azkar.timing.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.goldSoft,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = azkar.timing,
                                        fontFamily = PlexArabicFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.gold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = azkar.text,
                                fontFamily = AmiriFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 34.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isCompleted) colors.inkPrimary.copy(alpha = 0.62f) else colors.inkPrimary,
                                letterSpacing = 0.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = azkar.source,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.sp,
                                color = if (isCompleted) colors.inkMuted else colors.goldMuted
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = if (isCompleted) colors.completed.copy(alpha = 0.25f) else colors.track,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                if (ringFraction > 0f) {
                                    drawArc(
                                        color = if (isCompleted) colors.completed else colors.gold,
                                        startAngle = -90f,
                                        sweepAngle = 360f * ringFraction,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isCompleted) colors.completedSoft else colors.bgElevated,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "مكتمل",
                                            tint = colors.completed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = remaining.toString(),
                                            fontFamily = PlexArabicFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.gold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showResetDialog) {
            Dialog(onDismissRequest = { showResetDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(0.8.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = "إعادة ضبط الأذكار",
                            fontFamily = PlexArabicFontFamily,
                            color = colors.inkPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "هل أنت متأكد من تصفير جميع العدادات لهذه الفئة؟",
                            fontFamily = PlexArabicFontFamily,
                            color = colors.inkSecondary,
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showResetDialog = false }) {
                                Text(
                                    text = "إلغاء",
                                    fontFamily = PlexArabicFontFamily,
                                    color = colors.inkSecondary,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    azkarViewModel.resetCategory(categoryId)
                                    showResetDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.dangerSoft,
                                    contentColor = colors.danger
                                ),
                                border = BorderStroke(0.8.dp, colors.danger.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "تصفير",
                                    fontFamily = PlexArabicFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
