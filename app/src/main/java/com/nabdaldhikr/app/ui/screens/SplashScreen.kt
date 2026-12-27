package com.nabdaldhikr.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nabdaldhikr.app.R
import com.nabdaldhikr.app.ui.components.EightPointStarWatermark
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.NabdTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(navController: NavController) {
    val colors = NabdTheme.colors
    val contentAlpha = remember { Animatable(0f) }
    val contentScale = remember { Animatable(0.96f) }
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        }
        launch {
            contentScale.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
        }
        launch {
            delay(250)
            lineProgress.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        }
        delay(1700)
        navController.navigate("home") {
            popUpTo("splash") { inclusive = true }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.Center
    ) {
        EightPointStarWatermark(
            color = colors.gold,
            modifier = Modifier.size(340.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = contentAlpha.value
                    scaleX = contentScale.value
                    scaleY = contentScale.value
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(148.dp)
                    .border(1.dp, colors.borderGold, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "شعار نبض الذكر",
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "نبض الذكر",
                fontFamily = AmiriFontFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = colors.gold,
                letterSpacing = 0.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "ليطمئن قلبك بذكر الله",
                fontFamily = AmiriFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = colors.inkSecondary,
                letterSpacing = 0.sp
            )

            Spacer(modifier = Modifier.height(34.dp))

            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(colors.track)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(lineProgress.value)
                        .clip(RoundedCornerShape(1.dp))
                        .background(colors.gold)
                )
            }
        }
    }
}
