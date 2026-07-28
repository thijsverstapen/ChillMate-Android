package com.bijthijs.chillmate.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.R
import com.bijthijs.chillmate.ui.theme.ChillColors
import kotlinx.coroutines.delay

/**
 * Cold-start splash using the real iOS splash painting, with the brand glyph
 * blooming over it — the FirstLaunchSplashView continuation.
 */
@Composable
fun LaunchSplash(onFinished: () -> Unit) {
    var bloomed by remember { mutableStateOf(false) }
    var fadingOut by remember { mutableStateOf(false) }

    val glyphScale by animateFloatAsState(
        targetValue = if (bloomed) 1f else 0.55f,
        animationSpec = tween(750),
        label = "splashScale"
    )
    val glyphAlpha by animateFloatAsState(
        targetValue = if (bloomed && !fadingOut) 1f else 0f,
        animationSpec = tween(if (fadingOut) 350 else 750),
        label = "splashAlpha"
    )
    val sceneAlpha by animateFloatAsState(
        targetValue = if (fadingOut) 0f else 1f,
        animationSpec = tween(350),
        label = "sceneAlpha"
    )

    LaunchedEffect(Unit) {
        bloomed = true
        delay(1_200)
        fadingOut = true
        delay(360)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChillColors.darkBackground)
            .alpha(sceneAlpha)
    ) {
        Image(
            painter = painterResource(R.drawable.chillmate_splash),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ChillColors.darkBackground.copy(alpha = 0.35f))
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.chillmate_glyph),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .scale(glyphScale)
                    .alpha(glyphAlpha)
            )
            Text(
                "ChillMate",
                color = ChillColors.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .alpha(glyphAlpha)
            )
        }
    }
}
