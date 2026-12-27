package com.nabdaldhikr.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nabdaldhikr.app.R
import com.nabdaldhikr.app.ui.components.CategoryCard
import com.nabdaldhikr.app.ui.components.EightPointStarWatermark
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.AppIcons
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.AzkarViewModel
import java.util.Calendar

data class CategoryItem(val id: String, val nameAr: String, val nameEn: String, val icon: ImageVector)

private data class CategoryFilter(
    val id: String,
    val label: String,
    val categoryIds: Set<String>
)

private val categoryFilters = listOf(
    CategoryFilter("all", "الكل", emptySet()),
    CategoryFilter(
        "daily",
        "الورد اليومي",
        setOf("morning_azkar", "evening_azkar", "sleep_azkar", "wakeup_azkar", "general_azkar")
    ),
    CategoryFilter(
        "prayer",
        "الصلاة والمسجد",
        setOf("wudu_azkar", "after_prayer", "adhan_azkar", "mosque_enter", "mosque_exit", "istikhara")
    ),
    CategoryFilter(
        "calm",
        "السكينة والدعاء",
        setOf("study_azkar", "worry_azkar", "distress_azkar", "debt_rizq_azkar", "anger_azkar", "quran_duas", "ruqyah", "sick_dua")
    ),
    CategoryFilter(
        "life",
        "الحياة اليومية",
        setOf(
            "home_enter", "home_exit", "restroom_enter", "restroom_exit",
            "food_azkar", "travel_azkar", "clothing_azkar", "rain_azkar",
            "wind_azkar", "thunder_azkar", "sneezing_azkar", "market_dua", "majlis_azkar"
        )
    )
)

val categoriesList = listOf(
    CategoryItem("morning_azkar", "أذكار الصباح", "Morning Azkar", AppIcons.WbSunny),
    CategoryItem("evening_azkar", "أذكار المساء", "Evening Azkar", AppIcons.Nightlight),
    CategoryItem("sleep_azkar", "أذكار النوم", "Sleep Azkar", AppIcons.Bedtime),
    CategoryItem("wakeup_azkar", "أذكار الاستيقاظ", "Wakeup Azkar", AppIcons.Alarm),
    CategoryItem("after_prayer", "أذكار بعد الصلاة", "After Prayer Azkar", AppIcons.Mosque),
    CategoryItem("adhan_azkar", "أذكار الأذان", "Adhan Azkar", AppIcons.VolumeUp),
    CategoryItem("mosque_enter", "دعاء دخول المسجد", "Enter Mosque Dua", AppIcons.DoorFront),
    CategoryItem("mosque_exit", "دعاء الخروج من المسجد", "Exit Mosque Dua", AppIcons.DoorBack),
    CategoryItem("home_enter", "دعاء دخول المنزل", "Enter Home Dua", Icons.Outlined.Home),
    CategoryItem("home_exit", "دعاء الخروج من المنزل", "Exit Home Dua", Icons.AutoMirrored.Outlined.ExitToApp),
    CategoryItem("restroom_enter", "دعاء دخول الخلاء", "Enter Restroom Dua", AppIcons.Wc),
    CategoryItem("restroom_exit", "دعاء الخروج من الخلاء", "Exit Restroom Dua", AppIcons.CleanHands),
    CategoryItem("food_azkar", "أذكار الطعام", "Food Azkar", AppIcons.Restaurant),
    CategoryItem("travel_azkar", "أذكار السفر", "Travel Azkar", AppIcons.Flight),
    CategoryItem("clothing_azkar", "دعاء لبس الثوب", "Clothing Dua", AppIcons.Checkroom),
    CategoryItem("anger_azkar", "أذكار الغضب", "Anger Azkar", AppIcons.SentimentDissatisfied),
    CategoryItem("worry_azkar", "دعاء الهم والحزن", "Worry Dua", AppIcons.SentimentNeutral),
    CategoryItem("distress_azkar", "دعاء الكرب", "Distress Dua", AppIcons.Healing),
    CategoryItem("istikhara", "دعاء الاستخارة", "Istikhara Dua", Icons.Outlined.Star),
    CategoryItem("rain_azkar", "دعاء المطر", "Rain Dua", AppIcons.WaterDrop),
    CategoryItem("wind_azkar", "دعاء الريح", "Wind Dua", AppIcons.Air),
    CategoryItem("thunder_azkar", "ذكر الرعد", "Thunder Dua", AppIcons.Thunderstorm),
    CategoryItem("sneezing_azkar", "دعاء العطاس", "Sneezing Dua", AppIcons.Sick),
    CategoryItem("quran_duas", "أدعية قرآنية", "Quran Duas", AppIcons.MenuBook),
    CategoryItem("ruqyah", "الرقية الشرعية", "Ruqyah", AppIcons.Shield),
    CategoryItem("general_azkar", "أذكار متنوعة", "General Azkar", AppIcons.AutoAwesome),
    CategoryItem("market_dua", "دعاء السوق", "Market Dua", AppIcons.Storefront),
    CategoryItem("sick_dua", "دعاء المريض", "Sick Dua", AppIcons.LocalHospital),
    CategoryItem("study_azkar", "أدعية المذاكرة وطلب العلم", "Study & Knowledge Duas", AppIcons.School),
    CategoryItem("wudu_azkar", "أذكار الوضوء", "Ablution (Wudu) Azkar", AppIcons.CleanHands),
    CategoryItem("debt_rizq_azkar", "دعاء الرزق وقضاء الدين", "Provision & Debt Relief", AppIcons.AccountBalanceWallet),
    CategoryItem("majlis_azkar", "كفارة المجلس والمصيبة", "Gathering & Calamity Duas", AppIcons.Forum)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    azkarViewModel: AzkarViewModel
) {
    val colors = NabdTheme.colors
    val counters by azkarViewModel.counters.collectAsState()
    var selectedFilterId by remember { mutableStateOf("all") }

    val timeGreeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> Triple("صباح النور والسكينة", "ابدأ أذكار الصباح", "morning_azkar")
            in 12..20 -> Triple("مساء الطمأنينة", "ابدأ أذكار المساء", "evening_azkar")
            else -> Triple("سكينة الليل", "ابدأ أذكار النوم", "sleep_azkar")
        }
    }

    val totalCompleted = remember(counters) {
        categoriesList.sumOf { azkarViewModel.getCategoryProgress(it.id, counters).first }
    }
    val totalCount = remember(counters) {
        categoriesList.sumOf { azkarViewModel.getCategoryProgress(it.id, counters).second }
    }

    val filteredCategories = remember(selectedFilterId) {
        val filter = categoryFilters.firstOrNull { it.id == selectedFilterId }
        if (filter == null || filter.id == "all") categoriesList
        else categoriesList.filter { it.id in filter.categoryIds }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "شعار التطبيق",
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .border(0.8.dp, colors.borderGold, CircleShape)
                            )
                            Text(
                                text = "نبض الذكر",
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = colors.gold,
                                letterSpacing = 0.sp
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate("favorites") }) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "المفضلة",
                                tint = colors.gold,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { navController.navigate("settings") }) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "الإعدادات",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
                )
                SubtleTopHairline(color = colors.border)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(padding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    DailyWerdHeroCard(
                        greeting = timeGreeting.first,
                        ctaLabel = timeGreeting.second,
                        totalCompleted = totalCompleted,
                        totalCount = totalCount,
                        onStartWerd = { navController.navigate("azkar/${timeGreeting.third}") }
                    )
                }

                item(span = { GridItemSpan(2) }) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categoryFilters, key = { it.id }) { filter ->
                            val isSelected = selectedFilterId == filter.id
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) colors.goldSoft else colors.surface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSelected) colors.gold else colors.border
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedFilterId = filter.id }
                            ) {
                                Text(
                                    text = filter.label,
                                    fontFamily = PlexArabicFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) colors.gold else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                items(filteredCategories, key = { it.id }) { item ->
                    val progress = azkarViewModel.getCategoryProgress(item.id, counters)
                    CategoryCard(
                        item = item,
                        progress = progress,
                        onClick = { navController.navigate("azkar/${item.id}") }
                    )
                }
            }

            // شريط الأدوات العائم الثابت والمتزن بدلاً من الأزرار النابضة
            HomeFloatingDock(
                onTasbihClick = { navController.navigate("tasbih") },
                onQiblaClick = { navController.navigate("qibla") },
                onSearchClick = { navController.navigate("search") },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun DailyWerdHeroCard(
    greeting: String,
    ctaLabel: String,
    totalCompleted: Int,
    totalCount: Int,
    onStartWerd: () -> Unit
) {
    val colors = NabdTheme.colors
    val progress = if (totalCount > 0) (totalCompleted.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val isDone = totalCount > 0 && totalCompleted >= totalCount

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(0.8.dp, colors.borderGold),
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            EightPointStarWatermark(
                color = colors.gold,
                modifier = Modifier
                    .size(164.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 34.dp, y = (-34).dp)
            )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = greeting,
                            fontFamily = PlexArabicFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.goldMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDone) colors.completedSoft else colors.bgElevated,
                            border = BorderStroke(0.6.dp, if (isDone) colors.completed.copy(alpha = 0.45f) else colors.border)
                        ) {
                            Text(
                                text = "$totalCompleted / $totalCount",
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDone) colors.completed else colors.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkPrimary,
                        letterSpacing = 0.sp
                    )

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (isDone) colors.completed else colors.gold,
                        trackColor = colors.track
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onStartWerd,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.onGold
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                text = ctaLabel,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun HomeFloatingDock(
    onTasbihClick: () -> Unit,
    onQiblaClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NabdTheme.colors

    Surface(
        modifier = modifier.shadow(
            elevation = if (colors.isDark) 6.dp else 4.dp,
            shape = RoundedCornerShape(30.dp),
            ambientColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = if (colors.isDark) 0.4f else 0.08f),
            spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.10f)
        ),
        shape = RoundedCornerShape(30.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, if (colors.isDark) colors.borderGold else colors.border)
    ) {
        Row(
            modifier = Modifier
                .height(54.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionItem(
                label = "المسبحة",
                onClick = onTasbihClick,
                icon = {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawCircle(
                            color = colors.gold,
                            radius = size.minDimension / 2.4f,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawCircle(
                            color = colors.gold,
                            radius = 2.4.dp.toPx()
                        )
                    }
                }
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(colors.border)
            )

            DockActionItem(
                label = "القبلة",
                onClick = onQiblaClick,
                icon = {
                    Canvas(modifier = Modifier.size(19.dp)) {
                        val r = size.minDimension / 2.2f
                        drawCircle(
                            color = colors.gold,
                            radius = r,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        val needle = Path().apply {
                            moveTo(center.x, center.y - r * 0.68f)
                            lineTo(center.x + r * 0.25f, center.y)
                            lineTo(center.x, center.y + r * 0.52f)
                            lineTo(center.x - r * 0.25f, center.y)
                            close()
                        }
                        drawPath(needle, color = colors.gold)
                        val kSize = 3.5.dp.toPx()
                        drawRoundRect(
                            color = colors.surfaceElevated,
                            topLeft = Offset(center.x - kSize / 2f, center.y - kSize / 2f),
                            size = Size(kSize, kSize),
                            cornerRadius = CornerRadius(1.dp.toPx())
                        )
                    }
                }
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(colors.border)
            )

            DockActionItem(
                label = "بحث",
                onClick = onSearchClick,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "بحث",
                        tint = colors.gold,
                        modifier = Modifier.size(19.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun DockActionItem(
    label: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val colors = NabdTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        icon()
        Text(
            text = label,
            fontFamily = PlexArabicFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.inkPrimary
        )
    }
}
