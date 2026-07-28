package com.bijthijs.chillmate.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ChillDarkColorScheme = darkColorScheme(
    primary = ChillColors.primary,
    onPrimary = Color.White,
    secondary = ChillColors.mint,
    onSecondary = Color(0xFF06281E),
    tertiary = ChillColors.secondaryBlue,
    background = ChillColors.darkBackground,
    onBackground = ChillColors.text,
    surface = ChillColors.surfaceDark,
    onSurface = ChillColors.text,
    surfaceVariant = ChillColors.surfaceDark,
    onSurfaceVariant = ChillColors.secondaryText,
    error = ChillColors.red
)

@Composable
fun ChillMateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChillDarkColorScheme,
        content = content
    )
}

/**
 * The iOS glassSurface, ported: EVERY container uses ONE uniform frosted
 * surface — per-call [tint] is accepted for source compatibility but, exactly
 * like the iOS GlassSurfaceModifier, deliberately not rendered. States are
 * shown by borders and checkmarks, not surface colors. The border is a
 * top-lit gradient stroke so interactive cards read as raised glass.
 */
@Composable
fun ChillCard(
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified, // kept for call-site compatibility; not rendered
    interactive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val highContrast = ThemeStyle.highContrast.value
    val hazeState = com.bijthijs.chillmate.ui.LocalHazeState.current
    // Real backdrop blur (ultraThinMaterial equivalent) when a blur source is
    // available and not in high-contrast mode; Haze uses RenderEffect on
    // API 31+ and a translucent scrim below that.
    val surfaceModifier =
        if (hazeState != null && !highContrast) {
            Modifier.hazeEffect(state = hazeState) {
                backgroundColor = ChillColors.darkBackground
                tints = listOf(dev.chrisbanes.haze.HazeTint(Color(0x7010131C)))
                blurRadius = 22.dp
                noiseFactor = 0.03f
            }
        } else {
            Modifier.background(if (highContrast) Color(0xF60C0E16) else Color(0x8F10131C))
        }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            // ultraThinMaterial-over-dark approximation / real blur when available.
            .then(surfaceModifier)
            .border(
                width = if (highContrast) 1.2.dp else if (interactive) 0.9.dp else 0.6.dp,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    when {
                        highContrast ->
                            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.45f))
                        interactive ->
                            listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f))
                        else ->
                            listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.12f))
                    }
                ),
                shape = shape
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = com.bijthijs.chillmate.ui.L10n.t(text),
        modifier = modifier.padding(top = 8.dp),
        color = ChillColors.text,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
}
