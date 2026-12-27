package com.nabdaldhikr.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nabdaldhikr.app.data.model.Azkar
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.viewmodel.AzkarViewModel

data class FavoriteItem(
    val categoryId: String,
    val azkar: Azkar,
    val categoryName: String,
    val indexInCategory: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    navController: NavController,
    azkarViewModel: AzkarViewModel
) {
    val colors = NabdTheme.colors
    val favorites by azkarViewModel.favorites.collectAsState()
    val categories by azkarViewModel.categories.collectAsState()

    val favoriteItems = remember(favorites, categories) {
        if (favorites.isEmpty()) emptyList()
        else buildList {
            categories.forEach { category ->
                category.azkarList.forEachIndexed { index, azkar ->
                    val key = "${category.id}_${azkar.id}"
                    if (favorites.contains(key)) {
                        add(FavoriteItem(category.id, azkar, category.nameAr, index))
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "المفضلة",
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
        if (favoriteItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .padding(padding)
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.goldSoft)
                        .border(0.8.dp, colors.borderGold, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "لا توجد أذكار مفضلة بعد",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "أضف الأذكار إلى المفضلة من شاشة قراءة الذكر",
                    fontFamily = PlexArabicFontFamily,
                    fontSize = 13.5.sp,
                    color = colors.inkSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoriteItems, key = { "${it.categoryId}_${it.azkar.id}" }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                navController.navigate("azkar_detail/${item.categoryId}/${item.indexInCategory}")
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(0.8.dp, colors.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.categoryName,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.goldMuted
                            )
                            Text(
                                text = item.azkar.text,
                                fontFamily = AmiriFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 34.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.inkPrimary,
                                letterSpacing = 0.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
