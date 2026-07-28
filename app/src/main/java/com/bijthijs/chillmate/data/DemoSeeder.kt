package com.bijthijs.chillmate.data

import com.bijthijs.chillmate.domain.AftercareMood
import com.bijthijs.chillmate.domain.ChillTrigger
import java.util.Calendar

/**
 * Play Store screenshot seeding — port of the iOS DemoSeeder. Populates a demo
 * profile and a realistic three-month spread of nights so screenshots show a
 * lived-in app. Runs ONLY when MainActivity is launched with the boolean extra
 * `demo_seed` (or action OPEN_DEMO_SEED), so it can never execute for a real
 * user:
 *   adb shell am start -n com.bijthijs.chillmate/.MainActivity --ez demo_seed true
 */
object DemoSeeder {

    suspend fun seed(app: com.bijthijs.chillmate.ChillMateApplication) {
        val db = app.database
        if (db.userProfileDao().getProfile() != null) return // never clobber real data

        val now = System.currentTimeMillis()
        fun at(dayOffset: Int, hour: Int, minute: Int = 0): Long {
            val c = Calendar.getInstance()
            c.timeInMillis = now
            c.add(Calendar.DAY_OF_YEAR, dayOffset)
            c.set(Calendar.HOUR_OF_DAY, hour)
            c.set(Calendar.MINUTE, minute)
            c.set(Calendar.SECOND, 0)
            return c.timeInMillis
        }

        db.userProfileDao().upsert(
            UserProfile(
                name = "Sam",
                dateOfBirth = at(-365 * 29, 12),
                isOnPrep = true,
                prepStartDate = at(-210, 9),
                weightKg = 76.0,
                heightCm = 178.0
            )
        )

        suspend fun tracked(
            offset: Int,
            substances: List<String>,
            triggers: List<ChillTrigger>,
            partners: Int,
            condom: Boolean,
            penetrated: Boolean,
            location: String,
            sleep: Double = 5.5,
            mood: AftercareMood = AftercareMood.OKAY
        ) {
            val start = at(offset, 23, 0)
            val end = at(offset + 1, 4, 0)
            val partnerRecords = (0 until partners).map {
                SexPartnerRecord(
                    theyWerePenetrated = penetrated,
                    userWasPenetrated = penetrated
                )
            }
            db.nightEntryDao().upsert(
                NightEntry(
                    date = start, startDate = start, endDate = end,
                    hadSex = true, partnerCount = partners, usedCondom = condom,
                    wasPenetrated = penetrated,
                    partnerDetailsJson = NightEntry.encodePartners(partnerRecords),
                    substancesJson = encodeStringList(substances),
                    triggerTagsJson = encodeStringList(triggers.map { it.rawValue }),
                    sleptYet = true, sleepHours = sleep, locationName = location,
                    aftercareDrankWater = true, aftercareAteFood = sleep > 5,
                    aftercareMood = mood.rawValue, createdAt = start
                )
            )
        }

        suspend fun rest(offset: Int, sleep: Double, mood: AftercareMood, hadSex: Boolean = false, food: Boolean = true, note: String = "") {
            val start = at(offset, 23, 30)
            db.nightEntryDao().upsert(
                NightEntry(
                    date = start, startDate = start, endDate = at(offset + 1, 6, 30),
                    hadSex = hadSex, usedCondom = true, sleptYet = true, sleepHours = sleep,
                    aftercareDrankWater = true, aftercareAteFood = food,
                    aftercareMood = mood.rawValue, note = note, createdAt = start
                )
            )
        }

        suspend fun skipped(offset: Int) {
            val date = at(offset, 23, 0)
            db.nightEntryDao().upsert(NightEntry(date = date, skippedNight = true, createdAt = date))
        }

        rest(-2, 7.8, AftercareMood.GROUNDED, note = "Quiet night in. Early sleep, felt clear.")
        skipped(-3)
        rest(-5, 7.2, AftercareMood.OKAY, hadSex = true, note = "Date night, home early and rested.")
        rest(-8, 6.6, AftercareMood.OKAY, food = false)
        skipped(-9)
        tracked(-12, listOf("MDMA", "GHB"), listOf(ChillTrigger.PARTY, ChillTrigger.CELEBRATION), 1, false, true, "Friend's place")
        tracked(-18, listOf("Ketamine", "Cocaine"), listOf(ChillTrigger.HORNY, ChillTrigger.APP_DATE), 2, true, false, "App date")
        tracked(-25, listOf("MDMA"), listOf(ChillTrigger.PARTY), 1, true, false, "House party")
        tracked(-30, listOf("GHB", "3MMC"), listOf(ChillTrigger.HORNY, ChillTrigger.INVITED), 1, false, true, "Home")
        tracked(-37, listOf("Cocaine"), listOf(ChillTrigger.STRESS, ChillTrigger.APP_DATE), 1, true, false, "App date")
        tracked(-44, listOf("MDMA", "Ketamine"), listOf(ChillTrigger.CELEBRATION), 1, true, false, "Club night")
        tracked(-51, listOf("GHB"), listOf(ChillTrigger.HORNY), 1, true, true, "Home")
        tracked(-58, listOf("3MMC", "Cocaine"), listOf(ChillTrigger.PARTY, ChillTrigger.SOCIAL_PRESSURE), 2, true, false, "Friend's place")
        tracked(-65, listOf("MDMA"), listOf(ChillTrigger.CELEBRATION, ChillTrigger.PLANNED), 1, true, false, "Festival")
        rest(-6, 7.0, AftercareMood.GROUNDED)
        rest(-15, 6.9, AftercareMood.OKAY)
        skipped(-20)
        skipped(-33)

        db.journalDao().upsert(
            JournalEntry(
                date = at(-12, 12),
                rememberClearly = "Good music, good people. Lost track of time a bit.",
                feelsGoodAbout = "I checked in with myself and drank water.",
                createdAt = at(-12, 12)
            )
        )

        app.prefs.setString(AppPrefs.Keys.country, "Netherlands")
        app.prefs.setLong(AppPrefs.Keys.lastDailyRecoveryScore, 72L)
    }
}
