package com.nabdaldhikr.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.nabdaldhikr.app.BuildConfig
import com.nabdaldhikr.app.R
import com.nabdaldhikr.app.reminder.ReminderScheduler
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.AppIcons
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.updater.AppUpdateDialog
import com.nabdaldhikr.app.updater.AppUpdateManager
import com.nabdaldhikr.app.updater.UpdateInfo
import com.nabdaldhikr.app.updater.UpdateState
import com.nabdaldhikr.app.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

private val TickFractions = floatArrayOf(0.25f, 0.5f, 0.75f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel
) {
    val colors = NabdTheme.colors
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val fontScale by viewModel.fontScale.collectAsState()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsState()
    val reminderEnabled by viewModel.reminderEnabled.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateDialogInfo by remember { mutableStateOf<UpdateInfo?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setReminderEnabled(true)
            ReminderScheduler.schedule(context, true)
        }
    }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = colors.onGold,
        checkedTrackColor = colors.gold,
        uncheckedThumbColor = colors.inkSecondary,
        uncheckedTrackColor = colors.track,
        uncheckedBorderColor = colors.border
    )

    val itemColors = ListItemDefaults.colors(
        containerColor = Color.Transparent,
        headlineColor = colors.inkPrimary,
        supportingColor = colors.inkSecondary,
        leadingIconColor = colors.gold
    )

    val triggerUpdateCheck: () -> Unit = {
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            coroutineScope.launch {
                when (val state = AppUpdateManager.checkForUpdate()) {
                    is UpdateState.UpdateAvailable -> {
                        isCheckingUpdate = false
                        updateDialogInfo = state.info
                    }
                    is UpdateState.UpToDate -> {
                        isCheckingUpdate = false
                        snackbarHostState.showSnackbar("تطبيقك محدث إلى أحدث إصدار متاح بالفعل (v${BuildConfig.VERSION_NAME})")
                    }
                    is UpdateState.Error -> {
                        isCheckingUpdate = false
                        snackbarHostState.showSnackbar("تعذر التحقق: ${state.message}")
                    }
                    else -> isCheckingUpdate = false
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.inkPrimary,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "الإعدادات",
                            fontFamily = AmiriFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkPrimary,
                            letterSpacing = 0.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = colors.inkPrimary)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SettingsGroup(title = "المظهر والقراءة") {
                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("الوضع الليلي", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text(
                            text = if (isDarkMode) "ليالي المحراب (مفعّل)" else "مخطوطة النهار (مفعّل)",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.sp
                        )
                    },
                    leadingContent = { Icon(AppIcons.DarkMode, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) },
                            colors = switchColors
                        )
                    }
                )

                SubtleTopHairline(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(AppIcons.FontDownload, contentDescription = null, tint = colors.gold)
                            Text("حجم الخط", fontFamily = PlexArabicFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.inkPrimary)
                        }
                        Text(
                            text = "${(fontScale * 100).toInt()}%",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.gold
                        )
                    }

                    // معاينة مباشرة لحجم خط القراءة
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.bgElevated,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                            fontFamily = AmiriFontFamily,
                            fontSize = 18.sp,
                            lineHeight = 32.sp,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                            letterSpacing = 0.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    Slider(
                        value = fontScale,
                        onValueChange = { viewModel.setFontScale(it) },
                        valueRange = 0.8f..1.6f,
                        steps = 3,
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(colors.gold, CircleShape)
                                    .border(2.dp, colors.surface, CircleShape)
                            )
                        },
                        track = { _ ->
                            val fraction = ((fontScale - 0.8f) / (1.6f - 0.8f)).coerceIn(0f, 1f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val r = CornerRadius(h / 2f, h / 2f)
                                drawRoundRect(color = colors.track, size = size, cornerRadius = r)
                                val activeWidth = w * fraction
                                if (activeWidth > 0f) {
                                    val activeLeft = if (isRtl) w - activeWidth else 0f
                                    drawRoundRect(
                                        color = colors.gold,
                                        topLeft = Offset(activeLeft, 0f),
                                        size = Size(activeWidth, h),
                                        cornerRadius = r
                                    )
                                }
                                for (sf in TickFractions) {
                                    if (sf > fraction) {
                                        val tickX = if (isRtl) w * (1f - sf) else w * sf
                                        drawCircle(
                                            color = colors.gold.copy(alpha = 0.45f),
                                            radius = 2.dp.toPx(),
                                            center = Offset(tickX, h / 2f)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            SettingsGroup(title = "التفاعل والتذكير") {
                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("الاهتزاز", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text("اهتزاز لطيف عند نقر العداد", fontFamily = PlexArabicFontFamily, fontSize = 12.sp)
                    },
                    leadingContent = { Icon(AppIcons.Vibration, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = { viewModel.setVibrationEnabled(it) },
                            colors = switchColors
                        )
                    }
                )

                SubtleTopHairline(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("التذكير بالأذكار", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text("إشعار يومي لأذكار الصباح والمساء", fontFamily = PlexArabicFontFamily, fontSize = 12.sp)
                    },
                    leadingContent = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        viewModel.setReminderEnabled(true)
                                        ReminderScheduler.schedule(context, true)
                                    } else {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    viewModel.setReminderEnabled(false)
                                    ReminderScheduler.schedule(context, false)
                                }
                            },
                            colors = switchColors
                        )
                    }
                )
            }

            SettingsGroup(title = "عن التطبيق والتحديثات") {
                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("نبض الذكر", fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.sp)
                    },
                    supportingContent = {
                        Text(
                            text = "الإصدار v${BuildConfig.VERSION_NAME}\nالمصدر المعتمد: كتاب حصن المسلم",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        )
                    },
                    leadingContent = {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "شعار نبض الذكر",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(0.8.dp, colors.borderGold, CircleShape)
                        )
                    }
                )

                SubtleTopHairline(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    colors = itemColors,
                    modifier = Modifier.clickable(enabled = !isCheckingUpdate, onClick = triggerUpdateCheck),
                    headlineContent = {
                        Text("التحقق من وجود تحديثات", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text(
                            text = if (isCheckingUpdate) "جاري فحص خوادم التحديث..."
                            else "تحديث التطبيق وتثبيته من داخل البرنامج",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.sp
                        )
                    },
                    leadingContent = { Icon(AppIcons.SystemUpdate, contentDescription = null, tint = colors.gold) },
                    trailingContent = {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = colors.gold,
                                strokeWidth = 2.dp
                            )
                        } else {
                            OutlinedButton(
                                onClick = triggerUpdateCheck,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, colors.gold),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("فحص الآن", fontFamily = PlexArabicFontFamily, color = colors.gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.navigationBarsPadding().height(12.dp))
        }

        updateDialogInfo?.let { info ->
            AppUpdateDialog(
                updateInfo = info,
                onDismiss = { updateDialogInfo = null }
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = NabdTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = PlexArabicFontFamily,
            color = colors.goldMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border)
        ) {
            Column(content = content)
        }
    }
}
