package com.nabdaldhikr.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.NabdPalette
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.SettingsViewModel
import com.nabdaldhikr.app.viewmodel.TasbihDhikr
import com.nabdaldhikr.app.viewmodel.TasbihViewModel
import kotlin.math.abs

private data class DhikrPreset(
    val text: String,
    val target: Int,
    val note: String
)

private val dhikrPresets = listOf(
    DhikrPreset("سبحان الله وبحمده", 100, "تُحطّ خطاياه وإن كانت مثل زبد البحر"),
    DhikrPreset("أستغفر الله العظيم وأتوب إليه", 100, "الاستغفار والتوبة اليومية"),
    DhikrPreset("اللهم صلِّ على محمد", 100, "من صلى عليّ واحدة صلى الله عليه عشراً"),
    DhikrPreset("لا حول ولا قوة إلا بالله", 33, "كنز من كنوز الجنة"),
    DhikrPreset("لا إله إلا أنت سبحانك إني كنت من الظالمين", 33, "دعاء ذي النون لتفريج الكرب"),
    DhikrPreset("حسبي الله ونعم الوكيل", 33, "التفويض والتوكل على الله")
)

private val quickTargets = listOf(33 to "33", 99 to "99", 100 to "100", 0 to "∞")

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

    val totalCount = dhikrList.sumOf {
        if (it.target > 0) (it.rounds * it.target) + (if (it.count == it.target && it.rounds > 0) 0 else it.count)
        else it.count
    }
    val view = LocalView.current

    var showAddSheet by remember { mutableStateOf(false) }
    var beadStep by remember { mutableIntStateOf(0) }
    val animatedBeadPhase by animateFloatAsState(
        targetValue = beadStep.toFloat(),
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "BeadSlide"
    )

    val isRoundCompleted = currentDhikr.target > 0 && currentDhikr.count >= currentDhikr.target
    val progressRatio = if (currentDhikr.target > 0) {
        (currentDhikr.count.toFloat() / currentDhikr.target.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "TasbihProgress"
    )

    val handleTap: () -> Unit = {
        beadStep++
        val finishedRound = viewModel.increment()
        if (vibrationEnabled) {
            view.performHapticFeedback(
                if (finishedRound) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "المسبحة",
                            fontFamily = AmiriFontFamily,
                            fontSize = 23.sp,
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
                        IconButton(onClick = { showAddSheet = true }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "إضافة ذكر جديد",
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
                    indication = null,
                    onClick = handleTap
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // نص الذكر المختار
            Text(
                text = currentDhikr.text,
                fontFamily = AmiriFontFamily,
                fontSize = 32.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                letterSpacing = 0.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            val noteText = currentDhikr.note
            if (!noteText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = noteText,
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 12.5.sp,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // العداد الرقمي الهادئ
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = currentDhikr.count.toString(),
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRoundCompleted) colors.completed else colors.gold
                )
                Text(
                    text = if (currentDhikr.target > 0) "/ ${currentDhikr.target}" else "مفتوح",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isRoundCompleted) colors.completed else colors.inkMuted,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }

            if (currentDhikr.rounds > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.completedSoft,
                    border = BorderStroke(0.8.dp, colors.completed.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "الدورة ${currentDhikr.rounds}",
                        fontFamily = PlexArabicFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.completed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // اختيار سريع للهدف (33، 99، 100، مفتوح)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickTargets.forEach { (value, label) ->
                    val isSelected = currentDhikr.target == value
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) colors.goldSoft else colors.surface,
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) colors.gold else colors.border
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.updateCurrentTarget(value) }
                    ) {
                        Text(
                            text = label,
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) colors.gold else colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // خيط المسبحة الفعلي بـ 9 حبات مجسّمة تنزلق مع كل نقرة
            MisbahaBeadCord(
                phase = animatedBeadPhase,
                colors = colors,
                isRoundCompleted = isRoundCompleted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            )

            if (currentDhikr.target > 0) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 40.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (isRoundCompleted) colors.completed else colors.gold,
                    trackColor = colors.track
                )
            }

            Spacer(modifier = Modifier.weight(0.65f))

            Text(
                text = "الإجمالي: $totalCount",
                fontFamily = PlexArabicFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.inkSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // شريط اختيار الأذكار + حذف الذكر المخصص عند تحديده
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
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.text,
                                fontFamily = PlexArabicFontFamily,
                                color = if (isSelected) colors.gold else colors.inkSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            if (isSelected && item.isCustom) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "حذف الذكر",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.deleteCustomDhikr(item.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddSheet) {
        AddDhikrBottomSheet(
            colors = colors,
            onDismiss = { showAddSheet = false },
            onAdd = { text, target, note ->
                viewModel.addCustomDhikr(text, target, note)
                showAddSheet = false
            }
        )
    }
}

/**
 * خيط مسبحة تفاعلي يرسم قوساً هادئاً بـ 9 حبات مجسّمة تنساب بانسيابية عند كل تسبيحة،
 * مع حبة شاهد ذهبية أكبر كل 33 عدة.
 */
@Composable
private fun MisbahaBeadCord(
    phase: Float,
    colors: NabdPalette,
    isRoundCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val startX = 0f
        val endX = w
        val cy = h * 0.56f
        val sag = h * 0.24f

        fun cordY(t: Float): Float {
            // Quadratic Bezier: P0=(0, cy-sag), P1=(w/2, cy+sag), P2=(w, cy-sag)
            val u = 1f - t
            return u * u * (cy - sag) + 2f * u * t * (cy + sag) + t * t * (cy - sag)
        }

        val cordPath = Path().apply {
            moveTo(startX, cy - sag)
            quadraticTo(w / 2f, cy + sag, endX, cy - sag)
        }
        drawPath(
            path = cordPath,
            color = colors.borderGold,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val visibleSlots = 9
        val fractional = phase - kotlin.math.floor(phase)
        val baseIndex = kotlin.math.floor(phase).toInt()
        val beadSpacing = 1f / (visibleSlots - 1)

        // رسم 11 حبة (مع هامش من الطرفين) لضمان دخول وخروج الحبات بسلاسة
        for (i in -1..visibleSlots) {
            val t = (i + fractional) * beadSpacing
            if (t < -0.06f || t > 1.06f) continue

            val bx = t * w
            val by = cordY(t.coerceIn(0f, 1f))
            val beadNumber = baseIndex + (visibleSlots - i)
            val isDividerBead = beadNumber > 0 && beadNumber % 33 == 0
            val distFromCenter = abs(t - 0.5f)
            val scale = (1.18f - distFromCenter * 0.55f).coerceIn(0.75f, 1.18f)
            val radius = (if (isDividerBead) 20.dp.toPx() else 16.dp.toPx()) * scale

            val bodyColor = when {
                isDividerBead -> if (colors.isDark) colors.gold else Color(0xFFC9A148)
                isRoundCompleted && distFromCenter < 0.08f -> colors.completed
                colors.isDark -> Color(0xFF1A3A2E)
                else -> Color(0xFF175B42)
            }
            val highlightColor = when {
                isDividerBead -> Color(0xFFF6E5B2)
                isRoundCompleted && distFromCenter < 0.08f -> Color(0xFFA6E0BE)
                colors.isDark -> Color(0xFF3E6F5C)
                else -> Color(0xFF3E8C6E)
            }
            val strokeColor = if (isDividerBead) colors.goldMuted else if (colors.isDark) colors.borderGold else Color(0xFF0E3E2D)

            // ظل خفيف أسفل الحبة
            drawCircle(
                color = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.14f),
                radius = radius * 0.96f,
                center = Offset(bx, by + 3.dp.toPx())
            )

            // جسم الحبة بتدرج دائري ناعم لإحساس الخامة الطبيعية
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightColor, bodyColor),
                    center = Offset(bx - radius * 0.3f, by - radius * 0.3f),
                    radius = radius * 1.45f
                ),
                radius = radius,
                center = Offset(bx, by)
            )

            drawCircle(
                color = strokeColor,
                radius = radius,
                center = Offset(bx, by),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDhikrBottomSheet(
    colors: NabdPalette,
    onDismiss: () -> Unit,
    onAdd: (text: String, target: Int, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dhikrText by remember { mutableStateOf("") }
    var dhikrNote by remember { mutableStateOf("") }
    var selectedTargetOption by remember { mutableIntStateOf(33) } // -1 = مخصص
    var customTargetInput by remember { mutableStateOf("50") }

    val targetOptions = listOf(
        33 to "33",
        99 to "99",
        100 to "100",
        1000 to "1000",
        0 to "مفتوح",
        -1 to "مخصص"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgElevated,
        contentColor = colors.inkPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.borderGold) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "إضافة ذكر جديد",
                fontFamily = AmiriFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                letterSpacing = 0.sp
            )

            // اقتراحات جاهزة بضغطة واحدة
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "اقتراحات جاهزة",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.goldMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dhikrPresets, key = { it.text }) { preset ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surface,
                            border = BorderStroke(0.8.dp, colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    dhikrText = preset.text
                                    selectedTargetOption = preset.target
                                    dhikrNote = preset.note
                                }
                        ) {
                            Text(
                                text = preset.text,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.5.sp,
                                color = colors.inkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // نص الذكر
            OutlinedTextField(
                value = dhikrText,
                onValueChange = { dhikrText = it },
                label = { Text("نص الذكر", fontFamily = PlexArabicFontFamily) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.gold,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.gold,
                    unfocusedLabelColor = colors.inkSecondary,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary,
                    cursorColor = colors.gold
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // اختيار العدد المستهدف
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "العدد المستهدف",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(targetOptions, key = { it.first }) { (value, label) ->
                        val isSelected = selectedTargetOption == value
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) colors.goldSoft else colors.surface,
                            border = BorderStroke(0.8.dp, if (isSelected) colors.gold else colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedTargetOption = value }
                        ) {
                            Text(
                                text = label,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) colors.gold else colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (selectedTargetOption == -1) {
                OutlinedTextField(
                    value = customTargetInput,
                    onValueChange = { customTargetInput = it.filter { c -> c.isDigit() } },
                    label = { Text("عدد العدات المخصص", fontFamily = PlexArabicFontFamily) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.gold,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.gold,
                        unfocusedLabelColor = colors.inkSecondary,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary,
                        cursorColor = colors.gold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ملاحظة أو فضل اختياري
            OutlinedTextField(
                value = dhikrNote,
                onValueChange = { dhikrNote = it },
                label = { Text("ملاحظة أو فضل (اختياري)", fontFamily = PlexArabicFontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.gold,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.gold,
                    unfocusedLabelColor = colors.inkSecondary,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary,
                    cursorColor = colors.gold
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val resolvedTarget = if (selectedTargetOption == -1) {
                        customTargetInput.toIntOrNull()?.coerceAtLeast(1) ?: 33
                    } else {
                        selectedTargetOption
                    }
                    onAdd(dhikrText, resolvedTarget, dhikrNote)
                },
                enabled = dhikrText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.gold,
                    contentColor = colors.onGold,
                    disabledContainerColor = colors.track,
                    disabledContentColor = colors.inkMuted
                )
            ) {
                Text(
                    text = "إضافة الذكر",
                    fontFamily = PlexArabicFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
