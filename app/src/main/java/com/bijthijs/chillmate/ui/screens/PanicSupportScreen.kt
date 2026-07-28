package com.bijthijs.chillmate.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/** Port of PanicSupportView: breathing circle, grounding, and fast escalation. */
@Composable
fun PanicSupportScreen(navController: NavController) {
    val context = LocalContext.current

    ScreenScaffold(
        title = "Panic support",
        subtitle = "You're not in danger from a feeling.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard {
            Text(
                "Bad trips, stimulant anxiety, and panic waves feel endless but always pass. " +
                    "Breathe with the circle: in as it grows, out as it shrinks.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            BreathingCircle()
        }

        SectionTitle("Ground yourself")
        ChillCard {
            listOf(
                "Name 5 things you can see, 4 you can touch, 3 you can hear.",
                "Drink some water slowly. Feel it going down.",
                "Change the setting: quieter room, less light, someone you trust.",
                "Cold water on your wrists or face resets the nervous system a little.",
                "Repeat: \"This is the substance. It wears off. I am safe.\""
            ).forEach {
                Text("• ${com.bijthijs.chillmate.ui.L10n.t(it)}", color = ChillColors.secondaryText, fontSize = 13.sp)
            }
        }

        SectionTitle("If it gets worse")
        val emergencyNumber = rememberEmergencyNumber()
        PrimaryButton("Call $emergencyNumber", tint = ChillColors.iconRed, onClick = {
            dial(context, emergencyNumber)
        })
        Text(
            "Chest pain, fainting, seizures, or someone who cannot be woken are 112 calls — " +
                "not something to sit out.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BreathingCircle() {
    val transition = rememberInfiniteTransition(label = "breathing")
    // 4 s in, 4 s out — a calm box-breathing rhythm.
    val scale by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(180.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(ChillColors.primary.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(ChillColors.mint.copy(alpha = 0.5f))
            )
        }
        Text(
            if (scale > 0.77f) "Breathe out…" else "Breathe in…",
            color = ChillColors.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )
    }
}
