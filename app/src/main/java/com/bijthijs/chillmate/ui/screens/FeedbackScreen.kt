package com.bijthijs.chillmate.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bijthijs.chillmate.ui.ChipFlowRow
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle

/** Port of FeedbackView: composes an email to the developer via the user's mail app. */
@Composable
fun FeedbackScreen(navController: NavController) {
    val context = LocalContext.current
    var topic by remember { mutableStateOf("Bug") }
    var message by remember { mutableStateOf("") }

    ScreenScaffold(
        title = "Feedback",
        subtitle = "Report a bug, share an idea, or ask a question. Your app version is added automatically.",
        onBack = { navController.popBackStack() }
    ) {
        SectionTitle("Topic")
        ChipFlowRow(
            options = listOf("Bug", "Idea", "Question", "Other"),
            isSelected = { it == topic },
            onToggle = { topic = it }
        )

        SectionTitle("Message")
        ChillTextField(message, { message = it }, "What would you like to share?", singleLine = false)

        PrimaryButton("Send via email", enabled = message.isNotBlank(), onClick = {
            val body = buildString {
                appendLine(message.trim())
                appendLine()
                appendLine("----------")
                appendLine("Topic: $topic")
                appendLine("App: ChillMate Android 1.0")
                appendLine("Android: ${Build.VERSION.RELEASE}")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("chillmate@icloud.com"))
                putExtra(Intent.EXTRA_SUBJECT, "ChillMate feedback ($topic)")
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(Intent.createChooser(intent, "Send feedback"))
        })
        Text(
            "Opens your own email app — nothing is sent in the background.",
            color = ChillColors.tertiaryText,
            fontSize = 12.sp
        )
    }
}
