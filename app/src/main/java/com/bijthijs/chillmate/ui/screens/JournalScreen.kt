package com.bijthijs.chillmate.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bijthijs.chillmate.data.encodeStringList
import com.bijthijs.chillmate.util.ImageStore
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.ChillMateApplication
import com.bijthijs.chillmate.data.JournalEntry
import com.bijthijs.chillmate.ui.ChillTextField
import com.bijthijs.chillmate.ui.PrimaryButton
import com.bijthijs.chillmate.ui.ScreenScaffold
import com.bijthijs.chillmate.ui.theme.ChillCard
import com.bijthijs.chillmate.ui.theme.ChillColors
import com.bijthijs.chillmate.ui.theme.SectionTitle
import com.bijthijs.chillmate.util.formatFullDate
import kotlinx.coroutines.launch

/**
 * Port of JournalView: guided reflection prompts with photos. [historySelector]
 * is the segmented Calendar/Journal switch injected by the History tab.
 */
@Composable
fun JournalScreen(historySelector: (@Composable () -> Unit)? = null) {
    val app = LocalContext.current.applicationContext as ChillMateApplication
    val scope = rememberCoroutineScope()
    val entries by app.database.journalDao().observeAll().collectAsState(initial = emptyList())

    // Keep device-search shortcuts in sync (port of SpotlightService indexing).
    val indexContext = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(entries) {
        com.bijthijs.chillmate.service.SearchIndexService.refreshJournalIndex(indexContext, entries)
    }

    var composing by remember { mutableStateOf(false) }
    var rememberClearly by remember { mutableStateOf("") }
    var uncomfortable by remember { mutableStateOf("") }
    var consentConcerns by remember { mutableStateOf("") }
    var regrets by remember { mutableStateOf("") }
    var feelsGood by remember { mutableStateOf("") }
    var photoPaths by remember { mutableStateOf(listOf<String>()) }

    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageStore.save(context, uri)?.let { photoPaths = photoPaths + it }
        }
    }

    ScreenScaffold(
        title = if (historySelector != null) "History" else "Journal",
        subtitle = "Gentle questions, honest answers."
    ) {
        historySelector?.invoke()
        if (!composing) {
            PrimaryButton("New reflection", onClick = { composing = true })
        } else {
            SectionTitle("New reflection")
            ChillTextField(rememberClearly, { rememberClearly = it }, "What do you remember clearly?", singleLine = false)
            ChillTextField(uncomfortable, { uncomfortable = it }, "Any uncomfortable moments?", singleLine = false)
            ChillTextField(consentConcerns, { consentConcerns = it }, "Any consent concerns?", singleLine = false)
            ChillTextField(regrets, { regrets = it }, "Anything you regret?", singleLine = false)
            ChillTextField(feelsGood, { feelsGood = it }, "What feels good to remember?", singleLine = false)

            if (photoPaths.isNotEmpty()) {
                Row {
                    photoPaths.forEach { path ->
                        ImageStore.load(path)?.let { bitmap ->
                            androidx.compose.foundation.Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        ImageStore.delete(path)
                                        photoPaths = photoPaths - path
                                    }
                            )
                        }
                    }
                }
                Text("Tap a photo to remove it.", color = ChillColors.tertiaryText, fontSize = 11.sp)
            }
            Text(
                "+ Add photo",
                color = ChillColors.secondaryBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable {
                    photoPicker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            )

            PrimaryButton(
                "Save reflection",
                tint = ChillColors.mint,
                onClick = {
                    val entry = JournalEntry(
                        rememberClearly = rememberClearly.trim(),
                        uncomfortableMoments = uncomfortable.trim(),
                        consentConcerns = consentConcerns.trim(),
                        regrets = regrets.trim(),
                        feelsGoodAbout = feelsGood.trim(),
                        photoPathsJson = encodeStringList(photoPaths)
                    )
                    scope.launch {
                        app.database.journalDao().upsert(entry)
                        rememberClearly = ""; uncomfortable = ""; consentConcerns = ""
                        regrets = ""; feelsGood = ""; photoPaths = emptyList()
                        composing = false
                    }
                }
            )
            Text(
                "Cancel",
                color = ChillColors.tertiaryText,
                fontSize = 13.sp,
                modifier = Modifier.clickable { composing = false }
            )
        }

        SectionTitle("Past reflections")
        if (entries.isEmpty()) {
            Text(
                "No reflections yet. Writing things down within a day or two keeps memories honest.",
                color = ChillColors.secondaryText,
                fontSize = 13.sp
            )
        }
        entries.forEach { entry ->
            ChillCard {
                Row {
                    Text(
                        formatFullDate(entry.date),
                        color = ChillColors.text,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Delete",
                        color = ChillColors.iconRed,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                com.bijthijs.chillmate.data.RecentlyDeletedStore.record(
                                    app.prefs, "Journal", formatFullDate(entry.date),
                                    entry.rememberClearly.ifEmpty { "Reflection" }.take(80)
                                )
                                entry.photoPaths.forEach { ImageStore.delete(it) }
                                app.database.journalDao().delete(entry)
                            }
                        }
                    )
                }
                JournalField("Remember clearly", entry.rememberClearly)
                JournalField("Uncomfortable moments", entry.uncomfortableMoments)
                JournalField("Consent concerns", entry.consentConcerns)
                JournalField("Regrets", entry.regrets)
                JournalField("Feels good about", entry.feelsGoodAbout)
                if (entry.photoPaths.isNotEmpty()) {
                    Row {
                        entry.photoPaths.forEach { path ->
                            ImageStore.load(path)?.let { bitmap ->
                                androidx.compose.foundation.Image(
                                    bitmap = bitmap,
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalField(label: String, value: String) {
    if (value.isBlank()) return
    Text(label.uppercase(), color = ChillColors.tertiaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Text(value, color = ChillColors.secondaryText, fontSize = 13.sp)
}
