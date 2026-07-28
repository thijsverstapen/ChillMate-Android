package com.bijthijs.chillmate.ui.theme

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Port of DailyScorePalette (LiquidGlass.swift): the Adaptive backdrop's three
 * gradient stops interpolate with the daily recovery score. Always dark;
 * text stays white at every score.
 */
class DailyScorePalette(score: Int) {
    private val progress = score.coerceIn(0, 100) / 100.0

    val top = blend(0.06, 0.07, 0.09, 0.07, 0.08, 0.17)
    val middle = blend(0.10, 0.11, 0.16, 0.12, 0.14, 0.30)
    val lower = blend(0.09, 0.10, 0.16, 0.08, 0.25, 0.21)

    private fun blend(r0: Double, g0: Double, b0: Double, r1: Double, g1: Double, b1: Double) =
        Color(
            red = (r0 + (r1 - r0) * progress).toFloat(),
            green = (g0 + (g1 - g0) * progress).toFloat(),
            blue = (b0 + (b1 - b0) * progress).toFloat()
        )
}

/**
 * Port of ChillBackgroundStyle + DashboardBackdrop: a diagonal gradient (or a
 * dimmed photo) behind every screen. "Adaptive" shifts with the daily score.
 */
enum class ThemeStyle(val label: String, private val staticColors: List<Color>?) {
    ADAPTIVE("Adaptive", null), // colors come from DailyScorePalette(currentScore)
    LIQUID_PURPLE(
        "Liquid purple",
        listOf(
            ChillColors.darkBackground,
            ChillColors.primary.copy(alpha = 0.90f),
            ChillColors.mint.copy(alpha = 0.70f)
        )
    ),
    DUSK(
        "Dusk",
        listOf(
            ChillColors.darkBackground,
            ChillColors.surfaceDark,
            ChillColors.secondaryBlue.copy(alpha = 0.80f)
        )
    ),
    MINT_GLASS(
        "Mint glass",
        listOf(
            ChillColors.darkBackground,
            ChillColors.mint.copy(alpha = 0.60f),
            ChillColors.accentTeal.copy(alpha = 0.50f)
        )
    ),
    SUNRISE(
        "Sunrise",
        listOf(
            ChillColors.darkBackground,
            ChillColors.primary.copy(alpha = 0.80f),
            ChillColors.secondaryBlue.copy(alpha = 0.70f)
        )
    ),
    PHOTO("Photo", null); // rendered as a dimmed image by ScreenScaffold

    /** Diagonal gradient, like the iOS topLeading → bottomTrailing LinearGradient. */
    val brush: Brush
        get() {
            val colors = staticColors ?: DailyScorePalette(currentScore.intValue).let {
                listOf(it.top, it.middle, it.lower)
            }
            return Brush.linearGradient(
                colors = colors,
                start = Offset.Zero,
                end = Offset.Infinite
            )
        }

    companion object {
        /** Current style; set from prefs at the UI root. */
        val current = mutableStateOf(ADAPTIVE)

        /** Daily recovery score driving the Adaptive palette (iOS lastDailyRecoveryScore). */
        val currentScore = mutableIntStateOf(42)

        /** Path of the user's backdrop photo when the Photo style is selected. */
        val photoPath = mutableStateOf<String?>(null)

        /** Port of highContrastMode: flattens gradients and boosts surfaces. */
        val highContrast = mutableStateOf(false)

        /**
         * Port of the iOS 4.2.0 chillReducedMotion setting. When true (or when
         * the OS animator scale is 0), onboarding parallax, orbiting dots, the
         * swipe-hint nudge, and other decorative motion are stilled.
         */
        val reducedMotion = mutableStateOf(false)

        fun fromRaw(raw: String): ThemeStyle =
            entries.firstOrNull { it.name == raw } ?: ADAPTIVE
    }
}
