package com.nabdaldhikr.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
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
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.nabdaldhikr.app.BuildConfig
import com.nabdaldhikr.app.R
import com.nabdaldhikr.app.data.LocationPreferences
import com.nabdaldhikr.app.reminder.ReminderNotifier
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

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
    var isRefreshingLocation by remember { mutableStateOf(false) }
    var updateDialogInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var reminderPreview by remember { mutableStateOf(ReminderScheduler.getTodayReminderTimes(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setReminderEnabled(true)
            ReminderScheduler.schedule(context, true)
            reminderPreview = ReminderScheduler.getTodayReminderTimes(context)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshRegionLocation() {
        isRefreshingLocation = true
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        var label: String? = null
                        try {
                            @Suppress("DEPRECATION")
                            val geocoder = Geocoder(context, Locale("ar"))
                            @Suppress("DEPRECATION")
                            val addr = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                            if (addr != null) {
                                val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: ""
                                val country = addr.countryName ?: ""
                                label = listOf(city, country).filter { it.isNotBlank() }.joinToString("، ")
                                    .ifBlank { null }
                            }
                        } catch (_: Exception) {}
                        LocationPreferences.saveLocation(context, loc.latitude, loc.longitude, loc.altitude, label)
                        withContext(Dispatchers.Main) {
                            reminderPreview = ReminderScheduler.getTodayReminderTimes(context)
                            isRefreshingLocation = false
                            snackbarHostState.showSnackbar("تم تحديث مواقيت التذكير حسب موقعك")
                        }
                    }
                } else {
                    isRefreshingLocation = false
                    coroutineScope.launch { snackbarHostState.showSnackbar("تعذر تحديد الموقع الآن") }
                }
            }
            .addOnFailureListener {
                isRefreshingLocation = false
                coroutineScope.launch { snackbarHostState.showSnackbar("تعذر تحديد الموقع الآن") }
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) refreshRegionLocation()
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
                        snackbarHostState.showSnackbar("تطبيقك محدث إلى أحدث إصدار (v${BuildConfig.VERSION_NAME})")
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
                            text = if (isDarkMode) "ليالي المحراب" else "النهار الزمردي",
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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

            SettingsGroup(title = "التذكيرات والمنطقة") {
                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("التذكير اليومي", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = {
                        Text(
                            text = "حسب مواقيت ${reminderPreview.regionLabel}",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.sp
                        )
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

                SubtleTopHairline(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScheduleTimeCell("الصباح", reminderPreview.morningTime, colors)
                        ScheduleTimeCell("المساء", reminderPreview.eveningTime, colors)
                        ScheduleTimeCell("النوم", reminderPreview.sleepTime, colors)
                    }

                    Text(
                        text = "طريقة الحساب: ${reminderPreview.methodNameAr}. تُصفّر الأذكار يومياً عند الفجر بتوقيت منطقتك.",
                        fontFamily = PlexArabicFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp,
                        color = colors.inkMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (ReminderNotifier.canPostNotifications(context)) {
                                    ReminderNotifier.showReminder(context, "test")
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("تم إرسال إشعار تجريبي الآن")
                                    }
                                } else {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("فعّل إشعارات التطبيق من إعدادات الهاتف")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "تجربة الإشعار",
                                fontFamily = PlexArabicFontFamily,
                                color = colors.inkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED ||
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) refreshRegionLocation()
                                else locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            enabled = !isRefreshingLocation,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, colors.gold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (isRefreshingLocation) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = colors.gold,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "تحديث الموقع",
                                    fontFamily = PlexArabicFontFamily,
                                    color = colors.gold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text(
                        text = if (reminderPreview.isGpsVerified) "مربوط بموقع GPS" else "تقدير المنطقة الزمنية",
                        fontFamily = PlexArabicFontFamily,
                        fontSize = 11.5.sp,
                        color = if (reminderPreview.isGpsVerified) colors.completed else colors.inkSecondary
                    )
                }

                SubtleTopHairline(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("الاهتزاز", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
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
            }

            SettingsGroup(title = "التطبيق والتحديثات") {
                ListItem(
                    colors = itemColors,
                    headlineContent = {
                        Text("نبض الذكر", fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.sp)
                    },
                    supportingContent = {
                        Text(
                            text = "الإصدار v${BuildConfig.VERSION_NAME} • حصن المسلم",
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.sp
                        )
                    },
                    leadingContent = {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "شعار نبض الذكر",
                            modifier = Modifier
                                .size(40.dp)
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
                        Text("التحقق من التحديثات", fontFamily = PlexArabicFontFamily, fontWeight = FontWeight.Medium)
                    },
                    supportingContent = if (isCheckingUpdate) {
                        { Text("جاري الفحص...", fontFamily = PlexArabicFontFamily, fontSize = 12.sp) }
                    } else null,
                    leadingContent = { Icon(AppIcons.SystemUpdate, contentDescription = null, tint = colors.gold) },
                    trailingContent = {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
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
private fun ScheduleTimeCell(
    label: String,
    time: String,
    colors: com.nabdaldhikr.app.ui.theme.NabdPalette
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.bgElevated,
        border = BorderStroke(0.6.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlexArabicFontFamily,
                fontSize = 11.5.sp,
                color = colors.inkMuted
            )
            Text(
                text = time,
                fontFamily = PlexArabicFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.gold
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
