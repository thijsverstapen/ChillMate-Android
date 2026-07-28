package com.bijthijs.chillmate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bijthijs.chillmate.ui.theme.ChillColors
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

/** Blur source shared between a screen's backdrop and its glass cards. */
val LocalHazeState = androidx.compose.runtime.compositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }

/**
 * PageHeader icon lookup, keyed by screen title (English source string), so every
 * ScreenScaffold gets the iOS-style tinted icon badge without call-site changes.
 */
private val headerIcons: Map<String, Pair<ImageVector, Color>> = mapOf(
    "Log a night" to (Icons.Filled.Bedtime to ChillColors.mint),
    "Calendar" to (Icons.Filled.CalendarMonth to ChillColors.secondaryBlue),
    "Journal" to (Icons.Filled.MenuBook to ChillColors.iconPurple),
    "Safe route home" to (Icons.Filled.NearMe to ChillColors.secondaryBlue),
    "Care tools" to (Icons.Filled.Favorite to ChillColors.iconPink),
    "Drug timers" to (Icons.Filled.Timer to ChillColors.primary),
    "Drug info" to (Icons.Filled.MedicalServices to ChillColors.secondaryBlue),
    "Combination risk" to (Icons.Filled.Science to ChillColors.iconAmber),
    "STI tests" to (Icons.Filled.FavoriteBorder to ChillColors.iconPink),
    "Aftercare" to (Icons.Filled.SelfImprovement to ChillColors.iconPurple),
    "Emergency" to (Icons.Filled.LocalHospital to ChillColors.iconRed),
    "Panic support" to (Icons.Filled.Emergency to ChillColors.iconRed),
    "Safer session plan" to (Icons.Filled.Checklist to ChillColors.mint),
    "Safety autopilot" to (Icons.Filled.AutoAwesome to ChillColors.secondaryBlue),
    "Boundaries" to (Icons.Filled.PanTool to ChillColors.mint),
    "Recovery mode" to (Icons.Filled.Spa to ChillColors.primary),
    "Craving delay" to (Icons.Filled.PauseCircle to ChillColors.primary),
    "Private insights" to (Icons.Filled.Insights to ChillColors.secondaryBlue),
    "Weekly reflection" to (Icons.Filled.EventNote to ChillColors.iconPurple),
    "Helper summary" to (Icons.Filled.Description to ChillColors.mint),
    "Checking info" to (Icons.Filled.Verified to ChillColors.secondaryBlue),
    "Emergency card" to (Icons.Filled.Badge to ChillColors.iconRed),
    "Support" to (Icons.Filled.SupportAgent to ChillColors.secondaryBlue),
    "Privacy" to (Icons.Filled.Lock to ChillColors.primary),
    "Security check" to (Icons.Filled.Shield to ChillColors.mint),
    "Privacy timeline" to (Icons.Filled.Timeline to ChillColors.iconTeal),
    "Recently deleted" to (Icons.Filled.Timeline to ChillColors.iconOrange),
    "Privacy Policy" to (Icons.Filled.PanTool to ChillColors.iconTeal),
    "Terms" to (Icons.Filled.Description to ChillColors.iconPurple),
    "Feedback" to (Icons.Filled.Email to ChillColors.iconTeal),
    "Support the developer" to (Icons.Filled.Favorite to ChillColors.iconPink),
    "Encrypted backup" to (Icons.Filled.Shield to ChillColors.iconTeal),
    "Settings" to (Icons.Filled.Settings to ChillColors.secondaryText),
    "Full timeline" to (Icons.Filled.Timeline to ChillColors.secondaryBlue),
    "Edit profile" to (Icons.Filled.Person to ChillColors.mint),
    "Welcome to ChillMate" to (Icons.Filled.Favorite to ChillColors.mint)
)

/** Scrolling page over the liquid-glass backdrop, with the iOS PageHeader. */
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = com.bijthijs.chillmate.ui.theme.ThemeStyle.current.value
    val highContrast = com.bijthijs.chillmate.ui.theme.ThemeStyle.highContrast.value
    val hazeState = androidx.compose.runtime.remember { dev.chrisbanes.haze.HazeState() }
    androidx.compose.runtime.CompositionLocalProvider(LocalHazeState provides hazeState) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Backdrop: dimmed photo (iOS "Photo" style) or the gradient brush.
        // Registered as the blur source for the glass cards above it.
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
        if (style == com.bijthijs.chillmate.ui.theme.ThemeStyle.PHOTO) {
            val path = com.bijthijs.chillmate.ui.theme.ThemeStyle.photoPath.value
            val bitmap = androidx.compose.runtime.remember(path) {
                path?.let { com.bijthijs.chillmate.util.ImageStore.load(it) }
            }
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // iOS dims photos with black 44% plus a top→bottom darkening gradient.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.44f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.52f))
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.bijthijs.chillmate.ui.theme.ThemeStyle.ADAPTIVE.brush)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (highContrast) Brush.verticalGradient(
                            listOf(Color(0xFF04050A), Color(0xFF04050A))
                        ) else style.brush
                    )
            )
        }
        } // end hazeSource backdrop

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            // Circular glass back chevron, like the iOS BackChevronButton.
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = L10n.t("Back"),
                    tint = ChillColors.text,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(Modifier.height(4.dp))
        }

        // PageHeader: tinted icon badge + large bold title + subtitle.
        Row(verticalAlignment = Alignment.CenterVertically) {
            val header = headerIcons[title]
            if (header != null) {
                val (icon, tint) = header
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(8.dp, RoundedCornerShape(14.dp), spotColor = tint.copy(alpha = 0.5f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.12f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = L10n.t(title),
                color = ChillColors.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (subtitle != null) {
            Text(
                text = L10n.t(subtitle),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }

        content()
        Spacer(modifier = Modifier.height(32.dp))
    }
    }
    }
}

/** Multi- or single-select pill row: glass unselected, tinted when selected. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlowRow(
    options: List<String>,
    isSelected: (String) -> Boolean,
    onToggle: (String) -> Unit,
    tint: Color = ChillColors.primary
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val selected = isSelected(option)
            Text(
                text = L10n.t(option),
                color = if (selected) contentColorFor(tint) else ChillColors.text.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) tint else Color.White.copy(alpha = 0.08f))
                    .border(
                        0.8.dp,
                        if (selected) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(50)
                    )
                    .clickable {
                        haptics.performHapticFeedback(
                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                        )
                        onToggle(option)
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = L10n.t(label), color = ChillColors.text, fontSize = 15.sp)
            if (subtitle != null) {
                Text(text = L10n.t(subtitle), color = ChillColors.tertiaryText, fontSize = 12.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = ChillColors.primary,
                checkedThumbColor = Color.White
            )
        )
    }
}

@Composable
fun ChillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(L10n.t(label)) },
        singleLine = singleLine,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ChillColors.text,
            unfocusedTextColor = ChillColors.text,
            focusedBorderColor = ChillColors.primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
            focusedLabelColor = ChillColors.mint,
            unfocusedLabelColor = ChillColors.tertiaryText,
            cursorColor = ChillColors.mint,
            unfocusedContainerColor = Color(0x5910131C),
            focusedContainerColor = Color(0x5910131C)
        )
    )
}

private fun contentColorFor(tint: Color): Color =
    if (tint.luminance() > 0.5f) ChillColors.darkBackground else Color.White

/**
 * Port of ChillPillButtonStyle: a capsule with the brand gradient (primary→mint)
 * for the default prominent button, a solid capsule for tinted prominent ones,
 * with a colored glow shadow. Same shape everywhere so buttons read as one family.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ChillColors.primary,
    enabled: Boolean = true
) {
    // Port of the iOS sensoryFeedback: a light tick on press.
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isBrand = tint == ChillColors.primary
    val background: Brush =
        if (isBrand) Brush.horizontalGradient(listOf(ChillColors.primary, ChillColors.mint))
        else Brush.horizontalGradient(listOf(tint, tint))
    val contentColor = if (!isBrand && tint.luminance() > 0.5f) ChillColors.darkBackground else Color.White

    Button(
        onClick = {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = RoundedCornerShape(50),
                spotColor = tint.copy(alpha = 0.6f)
            )
            .clip(RoundedCornerShape(50))
            .background(if (enabled) background else Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.10f))
            )),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContentColor = ChillColors.tertiaryText
        )
    ) {
        Text(
            L10n.t(text),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}

/** DataStore-backed string state: reads the pref, writes through on every change. */
@Composable
fun rememberPrefString(
    key: androidx.datastore.preferences.core.Preferences.Key<String>,
    default: String = ""
): Pair<String, (String) -> Unit> {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
        as com.bijthijs.chillmate.ChillMateApplication
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val stored by app.prefs.stringFlow(key, default).collectAsState(initial = default)
    var local by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<String?>(null)
    }
    val value = local ?: stored
    val setter: (String) -> Unit = { new ->
        local = new
        scope.launch { app.prefs.setString(key, new) }
    }
    return value to setter
}

/** DataStore-backed boolean state. */
@Composable
fun rememberPrefBool(
    key: androidx.datastore.preferences.core.Preferences.Key<Boolean>,
    default: Boolean = false
): Pair<Boolean, (Boolean) -> Unit> {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
        as com.bijthijs.chillmate.ChillMateApplication
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val stored by app.prefs.boolFlow(key, default).collectAsState(initial = default)
    var local by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Boolean?>(null)
    }
    val value = local ?: stored
    val setter: (Boolean) -> Unit = { new ->
        local = new
        scope.launch { app.prefs.setBool(key, new) }
    }
    return value to setter
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.28f), tint.copy(alpha = 0.12f))
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.30f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.55).dp))
    }
}
