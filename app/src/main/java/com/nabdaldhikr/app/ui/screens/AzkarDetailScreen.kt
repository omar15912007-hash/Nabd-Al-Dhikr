package com.nabdaldhikr.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.nabdaldhikr.app.ui.components.GoldDivider
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.AppIcons
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.AzkarViewModel
import com.nabdaldhikr.app.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarDetailScreen(
    categoryId: String,
    initialIndex: Int,
    navController: NavController,
    azkarViewModel: AzkarViewModel,
    settingsViewModel: SettingsViewModel
) {
    val colors = NabdTheme.colors
    val category = azkarViewModel.getCategory(categoryId) ?: return
    var currentIndex by remember {
        mutableIntStateOf(initialIndex.coerceIn(0, category.azkarList.lastIndex))
    }
    val currentAzkar = category.azkarList[currentIndex]

    val counters by azkarViewModel.counters.collectAsState()
    val remaining = azkarViewModel.getRemainingCount(categoryId, currentAzkar.id, counters)
    val isCompleted = remaining == 0
    val isFavorite = azkarViewModel.isFavorite(categoryId, currentAzkar.id)

    val vibrationEnabled by settingsViewModel.vibrationEnabled.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    var fontScaleDelta by remember { mutableFloatStateOf(0f) }
    var showCompletionDialog by remember { mutableStateOf(false) }

    var buttonScale by remember { mutableFloatStateOf(1f) }
    val animatedButtonScale by animateFloatAsState(
        targetValue = buttonScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "CounterButtonScale"
    )

    val moveToNext: () -> Unit = {
        if (currentIndex < category.azkarList.lastIndex) {
            currentIndex++
        } else {
            showCompletionDialog = true
        }
    }

    val moveToPrevious: () -> Unit = {
        if (currentIndex > 0) {
            currentIndex--
        }
    }

    val handleTap: () -> Unit = {
        if (!isCompleted) {
            buttonScale = 0.93f
            azkarViewModel.incrementCount(categoryId, currentAzkar.id)
            if (vibrationEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }

            if (remaining - 1 <= 0) {
                coroutineScope.launch {
                    delay(340)
                    buttonScale = 1f
                    moveToNext()
                }
            } else {
                coroutineScope.launch {
                    delay(110)
                    buttonScale = 1f
                }
            }
        } else {
            moveToNext()
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = category.nameAr,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "${currentIndex + 1} من ${category.azkarList.size}",
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 11.5.sp,
                                color = colors.inkMuted
                            )
                        }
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
                        IconButton(onClick = { azkarViewModel.toggleFavorite(categoryId, currentAzkar.id) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "المفضلة",
                                tint = if (isFavorite) colors.gold else colors.inkSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.bg)
                )
                SubtleTopHairline(color = colors.border)
            }
        },
        bottomBar = {
            Surface(
                color = colors.bgElevated,
                border = BorderStroke(0.8.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isCompleted) {
                        Text(
                            text = "انقر في أي مكان للعد",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 11.sp,
                            color = colors.inkMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = moveToPrevious,
                            enabled = currentIndex > 0,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = colors.inkPrimary,
                                disabledContentColor = colors.inkMuted.copy(alpha = 0.45f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "السابق",
                                fontFamily = PlexArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }

                        // العداد الدائري المثبت دائماً في الأسفل لسهولة الإبهام
                        val progressFraction = if (currentAzkar.repetition > 0) {
                            ((currentAzkar.repetition - remaining).toFloat() / currentAzkar.repetition.toFloat()).coerceIn(0f, 1f)
                        } else 1f

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(74.dp)
                                .graphicsLayer {
                                    scaleX = animatedButtonScale
                                    scaleY = animatedButtonScale
                                }
                                .clip(CircleShape)
                                .clickable(onClick = handleTap)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val arcStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = colors.track,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = arcStroke
                                )
                                drawArc(
                                    color = if (isCompleted) colors.completed else colors.gold,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progressFraction,
                                    useCenter = false,
                                    style = arcStroke
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isCompleted) colors.completed else colors.gold,
                                modifier = Modifier.size(62.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "مكتمل",
                                            tint = colors.onGold,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    } else {
                                        Text(
                                            text = remaining.toString(),
                                            fontFamily = PlexArabicFontFamily,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onGold
                                        )
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = moveToNext,
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.gold)
                        ) {
                            Text(
                                text = if (currentIndex < category.azkarList.lastIndex) "التالي" else "إنهاء",
                                fontFamily = PlexArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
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
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentAzkar.text,
                fontFamily = AmiriFontFamily,
                fontSize = (25 + fontScaleDelta).sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                lineHeight = (48 + fontScaleDelta * 1.8f).sp,
                color = colors.inkPrimary,
                letterSpacing = 0.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(26.dp))
            GoldDivider()
            Spacer(modifier = Modifier.height(24.dp))

            if (currentAzkar.virtue.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(0.8.dp, colors.border)
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(colors.gold)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "الفضل والأجر",
                                fontFamily = PlexArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.gold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = currentAzkar.virtue,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = (13.5f + fontScaleDelta * 0.4f).sp,
                                color = colors.inkPrimary,
                                lineHeight = 23.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            Text(
                text = "المصدر: ${currentAzkar.source}",
                fontFamily = PlexArabicFontFamily,
                fontSize = 12.5.sp,
                color = colors.goldMuted,
                textAlign = TextAlign.Center
            )

            if (currentAzkar.hadithNumber.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "رقم الحديث: ${currentAzkar.hadithNumber}",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 12.sp,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // شريط الأدوات الهادئ (تكبير/تصغير الخط، نسخ، مشاركة)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuietToolPill(
                    label = "A+",
                    enabled = fontScaleDelta < 8f,
                    onClick = { if (fontScaleDelta < 8f) fontScaleDelta += 2f }
                )
                QuietToolPill(
                    label = "A-",
                    enabled = fontScaleDelta > -4f,
                    onClick = { if (fontScaleDelta > -4f) fontScaleDelta -= 2f }
                )
                QuietToolPill(
                    label = "نسخ",
                    icon = AppIcons.ContentCopy,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(
                            "ذكر نبض الذكر",
                            "${currentAzkar.text}\n\n[المصدر: ${currentAzkar.source}]"
                        )
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ الذكر", Toast.LENGTH_SHORT).show()
                    }
                )
                QuietToolPill(
                    label = "مشاركة",
                    icon = Icons.Filled.Share,
                    onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "من تطبيق نبض الذكر\n\n${currentAzkar.text}\n\nالمصدر: ${currentAzkar.source}\n${if (currentAzkar.virtue.isNotBlank()) "الفضل: ${currentAzkar.virtue}" else ""}"
                            )
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الذكر عبر"))
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCompletionDialog) {
        Dialog(
            onDismissRequest = { showCompletionDialog = false },
            properties = DialogProperties(dismissOnClickOutside = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.completedSoft)
                            .border(1.dp, colors.completed.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "مكتمل",
                            tint = colors.completed,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "الحمد لله رب العالمين",
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.gold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "أتممت جميع أذكار «${category.nameAr}».\nتقبل الله طاعتكم ورزقكم بركتها.",
                        fontFamily = PlexArabicFontFamily,
                        fontSize = 14.sp,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                azkarViewModel.resetCategory(categoryId)
                                currentIndex = 0
                                showCompletionDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, colors.borderGold)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "إعادة",
                                fontFamily = PlexArabicFontFamily,
                                color = colors.gold,
                                fontSize = 13.5.sp
                            )
                        }

                        Button(
                            onClick = {
                                showCompletionDialog = false
                                navController.popBackStack()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onGold
                            )
                        ) {
                            Text(
                                text = "تم",
                                fontFamily = PlexArabicFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuietToolPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = NabdTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surface,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) colors.inkSecondary else colors.inkMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontFamily = PlexArabicFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colors.inkSecondary else colors.inkMuted.copy(alpha = 0.5f)
            )
        }
    }
}
