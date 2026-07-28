package com.bijthijs.chillmate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device smoke tests (run with `./gradlew connectedDebugAndroidTest` on an
 * emulator or device with a fresh install — onboarding must be showing).
 * The Android counterpart of ChillMateUITests.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboarding_showsWelcomeAndSafetyFraming() {
        // Splash takes ~1.5 s; wait for onboarding content.
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("Welcome to ChillMate")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Welcome to ChillMate").assertIsDisplayed()
        // The harm-reduction framing and restore option must be present up front.
        composeRule.onNodeWithText("Before we start").assertIsDisplayed()
        composeRule.onNodeWithText("Already used ChillMate?").assertIsDisplayed()
    }

    @Test
    fun onboarding_nextRequiresAName() {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("Next")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        // Type a name; Next should then advance to the identity step.
        composeRule.onNodeWithText("First name or nickname").performTextInput("Alex")
        composeRule.onNodeWithText("Next").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("Orientation")
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
