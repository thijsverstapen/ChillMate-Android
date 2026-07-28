package com.bijthijs.chillmate.service

import android.content.Context
import com.google.ai.edge.aicore.GenerativeModel
import com.google.ai.edge.aicore.generationConfig

/**
 * Android counterpart of OnDeviceAffirmationService.swift, using on-device
 * Gemini Nano through AICore instead of Apple's FoundationModels.
 *
 * Same safety stance as iOS: the model is NEVER used for medical, dosage, or
 * substance advice — only short, gentle affirmations. Every failure path
 * (unsupported device, AICore missing, generation error) returns null so the
 * caller falls back to the curated pool. Nothing leaves the device.
 */
object AffirmationAiService {

    private fun instructions(language: String) = """
        You write very short, warm affirmations for ChillMate, a private wellbeing
        and harm-reduction companion used by adults (18+) who track how they feel
        and their own wellbeing goals.

        Rules you must always follow:
        - Each affirmation is one or two short sentences, under 140 characters.
        - Gentle, encouraging, non-judgmental, and in the second person ("you").
        - Never give medical, dosage, drug, treatment, or diagnostic advice.
        - Never name or refer to specific substances.
        - Never make promises about outcomes or recovery.
        - Keep a calm, grounding tone; assume the reader may be having a hard day.
        - Write entirely in $language.
    """.trimIndent()

    /**
     * Generates up to [count] fresh affirmations on-device, or null when
     * Gemini Nano is unavailable so callers keep the curated static pool.
     */
    suspend fun generateAffirmations(context: Context, count: Int, languageCode: String): List<String>? {
        val language = when (languageCode.lowercase().take(2)) {
            "nl" -> "Dutch"
            "es" -> "Spanish"
            "de" -> "German"
            "fr" -> "French"
            else -> "English"
        }

        return try {
            val model = GenerativeModel(
                generationConfig = generationConfig {
                    this.context = context.applicationContext
                    temperature = 0.7f
                    topK = 16
                    maxOutputTokens = 512
                }
            )
            try {
                val prompt = instructions(language) +
                    "\n\nWrite $count distinct affirmations. Put each one on its own line " +
                    "with no numbering, quotes, or bullet characters."
                val response = model.generateContent(prompt)
                val lines = response.text
                    ?.lines()
                    ?.map { cleanLine(it) }
                    ?.filter { it.isNotEmpty() && it.length <= 200 }
                    .orEmpty()
                if (lines.isEmpty()) null else lines.take(count)
            } finally {
                model.close()
            }
        } catch (t: Throwable) {
            // Device without AICore / Gemini Nano, or generation failed.
            null
        }
    }

    /**
     * Port of the iOS generateWeeklyReflection: a two-to-three-sentence,
     * on-device weekly reflection written from this week's counts alone.
     * Returns null when Gemini Nano is unavailable — the section is then
     * simply hidden, exactly like iOS without FoundationModels.
     */
    suspend fun generateWeeklyReflection(
        context: Context,
        chillCount: Int,
        substanceLogCount: Int,
        journalCount: Int,
        memoryGapCount: Int,
        averageSleepHours: Double?,
        languageCode: String
    ): String? {
        val language = when (languageCode.lowercase().take(2)) {
            "nl" -> "Dutch"
            "es" -> "Spanish"
            "de" -> "German"
            "fr" -> "French"
            else -> "English"
        }
        val sleepLine = averageSleepHours
            ?.let { "Average sleep on logged nights: ${String.format(java.util.Locale.US, "%.1f", it)} hours." }
            ?: "No sleep data recorded."

        val instructions = """
            You write a short weekly reflection for ChillMate, a private wellbeing
            and harm-reduction companion used by adults (18+).

            Rules you must always follow:
            - Two or three short sentences, under 320 characters in total.
            - Warm, non-judgmental, second person ("you"). Notice patterns without praise or blame.
            - Never give medical, dosage, drug, treatment, or diagnostic advice.
            - Never name or refer to specific substances.
            - Never make promises about outcomes or recovery.
            - Write entirely in $language.
        """.trimIndent()

        val prompt = """
            $instructions

            Write this week's reflection from these numbers alone:
            - Nights logged with a session: $chillCount
            - Nights that included substance use: $substanceLogCount
            - Journal entries written: $journalCount
            - Memory gaps reported: $memoryGapCount
            - $sleepLine
            Reply with plain text only: no headings, bullets, or quotes.
        """.trimIndent()

        return try {
            val model = GenerativeModel(
                generationConfig = generationConfig {
                    this.context = context.applicationContext
                    temperature = 0.6f
                    topK = 16
                    maxOutputTokens = 256
                }
            )
            try {
                val text = model.generateContent(prompt).text?.trim().orEmpty()
                if (text.isEmpty() || text.length > 600) null else text
            } finally {
                model.close()
            }
        } catch (t: Throwable) {
            null
        }
    }

    /** Strips stray leading bullets / numbering / quotes the model may emit. */
    private fun cleanLine(raw: String): String {
        var line = raw.trim()
        while (line.isNotEmpty() && line.first() in "-•*0123456789.)\"' ") {
            line = line.drop(1).trim()
        }
        return line.trim('"', '\'')
    }
}
