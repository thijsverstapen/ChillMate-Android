package com.bijthijs.chillmate.ui.screens

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.billing.TipStore
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/** Port of SupportDeveloperView: an optional tip via Play Billing. */
@Composable
fun TipJarScreen(navController: NavController) {
    val context = LocalContext.current
    val store = remember { TipStore(context.applicationContext) }
    val products by store.products.collectAsState()
    val loadState by store.loadState.collectAsState()
    val outcome by store.lastOutcome.collectAsState()

    var selectedId by remember { mutableStateOf("tip_coffee") }
    var dialogText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { store.connectAndLoad() }
    LaunchedEffect(outcome) {
        dialogText = when (val o = outcome) {
            is TipStore.Outcome.Success ->
                "Thank you 💜 Your tip means the world and helps keep ChillMate free and updated."
            is TipStore.Outcome.Failed ->
                o.message ?: "The tip could not be completed. Please try again."
            else -> null
        }
    }

    ScreenScaffold(
        title = "Support the developer",
        subtitle = "ChillMate is free for everyone. A tip is a small, completely optional way to say thanks.",
        onBack = { navController.popBackStack() }
    ) {
        ChillCard(tint = ChillColors.iconPink.copy(alpha = 0.10f)) {
            Text("Hey, thank you for using ChillMate 👋", color = ChillColors.text, fontWeight = FontWeight.Bold)
            Text(
                "I build ChillMate on my own, on late nights and weekends, because I wanted a calm, " +
                    "private place to look after yourself, with no judgment. It's completely free: no ads, " +
                    "nothing locked behind a paywall, and it will stay that way.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            Text(
                "If ChillMate has helped you feel a little safer or more in control, a small tip is a " +
                    "lovely way to say thanks. Every bit goes straight back into keeping the app running, " +
                    "updated, and free for everyone.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
            Text("Thijs 💜", color = ChillColors.mint, fontWeight = FontWeight.Black)
        }

        SectionTitle("Choose a tip")
        products.forEach { product ->
            val selected = product.id == selectedId
            ChillCard(
                tint = if (selected) ChillColors.primary.copy(alpha = 0.20f) else ChillColors.surfaceDark,
                modifier = Modifier.clickable { selectedId = product.id }
            ) {
                Row {
                    Text(
                        product.title,
                        color = ChillColors.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(product.price, color = ChillColors.text, fontWeight = FontWeight.Bold)
                }
                Text(product.detail, color = ChillColors.secondaryText, fontSize = 12.sp)
            }
        }

        when (loadState) {
            TipStore.LoadState.FAILED -> {
                Text(
                    "Tipping isn't available right now (Play Store not reachable). Everything in " +
                        "ChillMate stays free either way.",
                    color = ChillColors.tertiaryText,
                    fontSize = 12.sp
                )
                PrimaryButton("Retry", tint = ChillColors.surfaceDark, onClick = { store.connectAndLoad() })
            }
            else -> {
                val price = products.firstOrNull { it.id == selectedId }?.price ?: ""
                PrimaryButton(
                    if (loadState == TipStore.LoadState.LOADING) "Loading…" else "Leave a $price tip",
                    enabled = loadState == TipStore.LoadState.LOADED,
                    onClick = { (context as? Activity)?.let { store.purchase(it, selectedId) } }
                )
            }
        }

        Text(
            "Tips are a voluntary gift to the developer through the Play Store. They don't unlock any " +
                "features or content — everything in ChillMate stays free. Thank you for being here. 💜",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }

    if (dialogText != null) {
        AlertDialog(
            onDismissRequest = { dialogText = null },
            containerColor = ChillColors.surfaceDark,
            text = { Text(dialogText ?: "", color = ChillColors.text) },
            confirmButton = {
                TextButton(onClick = { dialogText = null }) { Text("Close") }
            }
        )
    }
}
