package com.nabdaldhikr.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.SettingsViewModel
import com.nabdaldhikr.app.viewmodel.TasbihDhikr
import com.nabdaldhikr.app.viewmodel.TasbihViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    navController: NavController,
    viewModel: TasbihViewModel,
    settingsViewModel: SettingsViewModel
) {
    val colors = NabdTheme.colors
    val dhikrList by viewModel.dhikrList.collectAsState()
    val selectedIndex by viewModel.selectedIndex.collectAsState()
    val vibrationEnabled by settingsViewModel.vibrationEnabled.collectAsState()

    val currentDhikr = if (dhikrList.isNotEmpty()) {
        dhikrList[selectedIndex.coerceIn(0, maxOf(0, dhikrList.lastIndex))]
    } else {
        TasbihDhikr("default", "سبحان الله", 33, 0)
    }

    val totalCount = dhikrList.sumOf { it.count }
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    var showCustomDialog by remember { mutableStateOf(false) }
    var dhikrText by remember { mutableStateOf("") }
    var dhikrTarget by remember { mutableStateOf("33") }

    var dialScale by remember { mutableFloatStateOf(1f) }
    val animatedDialScale by animateFloatAsState(
        targetValue = dialScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "TasbihDialScale"
    )

    val handleIncrement = {
        dialScale = 0.96f
        viewModel.increment()
        if (vibrationEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        coroutineScope.launch {
            delay(95)
            dialScale = 1f
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "المسبحة الإلكترونية",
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
                        IconButton(onClick = { viewModel.reset() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تصفير الذكر الحالي",
                                tint = colors.inkSecondary
                            )
                        }
                        IconButton(onClick = { showCustomDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "إضافة ذكر مخصص",
                                tint = colors.gold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
                )
                SubtleTopHairline(color = colors.border)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(padding)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { handleIncrement() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.7f))

            Text(
                text = currentDhikr.text,
                fontFamily = AmiriFontFamily,
                fontSize = 30.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                color = colors.gold,
                textAlign = TextAlign.Center,
                letterSpacing = 0.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(34.dp))

            val progressRatio = if (currentDhikr.target > 0) {
                (currentDhikr.count.toFloat() / currentDhikr.target.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val isTargetDone = progressRatio >= 1f

            val animatedProgressRatio by animateFloatAsState(
                targetValue = progressRatio,
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                label = "TasbihArcAnimation"
            )

            val tickCount = currentDhikr.target.coerceIn(12, 60)
            val accentColor = if (isTargetDone) colors.completed else colors.gold

            Box(
                modifier = Modifier
                    .size(244.dp)
                    .graphicsLayer {
                        scaleX = animatedDialScale
                        scaleY = animatedDialScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerRadius = size.minDimension / 2f - 2.dp.toPx()
                    val innerTickRadius = outerRadius - 6.dp.toPx()
                    val arcRadius = outerRadius - 14.dp.toPx()

                    // تدريجات المسبحة الدقيقة
                    for (i in 0 until tickCount) {
                        val angleRad = (-90.0 + (360.0 / tickCount) * i) * PI / 180.0
                        val cosA = cos(angleRad).toFloat()
                        val sinA = sin(angleRad).toFloat()
                        val activeTick = (i.toFloat() / tickCount) < animatedProgressRatio
                        drawLine(
                            color = if (activeTick) accentColor.copy(alpha = 0.9f) else colors.border,
                            start = Offset(center.x + innerTickRadius * cosA, center.y + innerTickRadius * sinA),
                            end = Offset(center.x + outerRadius * cosA, center.y + outerRadius * sinA),
                            strokeWidth = if (activeTick) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val arcStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

                    drawArc(
                        color = colors.track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke
                    )

                    if (animatedProgressRatio > 0f) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgressRatio * 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = arcStroke
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(0.8.dp, if (isTargetDone) colors.completed.copy(alpha = 0.55f) else colors.borderGold),
                    modifier = Modifier.size(198.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = currentDhikr.count.toString(),
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 58.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = "/ ${currentDhikr.target}",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isTargetDone) colors.completed else colors.goldMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "انقر في أي مكان للتسبيح",
                fontFamily = PlexArabicFontFamily,
                fontSize = 12.sp,
                color = colors.inkMuted
            )

            Spacer(modifier = Modifier.weight(0.9f))

            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(0.8.dp, colors.border)
            ) {
                Text(
                    text = "المجموع الكلي: $totalCount",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(dhikrList, key = { _, item -> item.id }) { index, item ->
                    val isSelected = selectedIndex == index
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) colors.goldSoft else colors.surface,
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) colors.gold else colors.border
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.selectDhikr(index) }
                    ) {
                        Text(
                            text = item.text,
                            fontFamily = PlexArabicFontFamily,
                            color = if (isSelected) colors.gold else colors.inkSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = colors.surfaceElevated,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "ذكر مخصص",
                    fontFamily = PlexArabicFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = dhikrText,
                        onValueChange = { dhikrText = it },
                        placeholder = { Text("نص الذكر", color = colors.inkMuted) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.gold,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.inkPrimary,
                            unfocusedTextColor = colors.inkPrimary,
                            cursorColor = colors.gold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = dhikrTarget,
                        onValueChange = { dhikrTarget = it.filter { c -> c.isDigit() } },
                        label = { Text("عدد العدات", color = colors.inkSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.gold,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.inkPrimary,
                            unfocusedTextColor = colors.inkPrimary,
                            cursorColor = colors.gold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val countValue = dhikrTarget.toIntOrNull() ?: 33
                    if (dhikrText.isNotBlank()) {
                        viewModel.addCustomDhikr(dhikrText, countValue)
                        showCustomDialog = false
                        dhikrText = ""
                        dhikrTarget = "33"
                    }
                }) {
                    Text("إضافة", fontFamily = PlexArabicFontFamily, color = colors.gold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("إلغاء", fontFamily = PlexArabicFontFamily, color = colors.inkSecondary)
                }
            }
        )
    }
}
