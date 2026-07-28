package com.bijthijs.chillmate.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bijthijs.chillmate.domain.AftercareMood
import com.bijthijs.chillmate.domain.AftercareSymptom
import com.bijthijs.chillmate.domain.AdministrationRoute
import com.bijthijs.chillmate.domain.ChangeReason
import com.bijthijs.chillmate.domain.ChillTrigger
import com.bijthijs.chillmate.domain.CombinationTiming
import com.bijthijs.chillmate.domain.PrepSchedule
import com.bijthijs.chillmate.domain.ProfileSex
import com.bijthijs.chillmate.domain.RedoseDecision
import com.bijthijs.chillmate.domain.SexualOrientation
import com.bijthijs.chillmate.domain.SexualRole
import com.bijthijs.chillmate.domain.SleepMood
import com.bijthijs.chillmate.domain.StdResultStatus
import com.bijthijs.chillmate.domain.fromRaw
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Room ports of the SwiftData models. Dates are epoch milliseconds; list-typed
 * fields are stored as JSON strings exactly like the iOS models store JSON Data.
 */

private val json = Json { ignoreUnknownKeys = true }

fun encodeStringList(values: List<String>): String = json.encodeToString(values)
fun decodeStringList(data: String): List<String> =
    runCatching { json.decodeFromString<List<String>>(data) }.getOrDefault(emptyList())

@Serializable
data class ProfileMedication(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dosage: String = "",
    val takenAtMillis: Long = System.currentTimeMillis(),
    val effectiveHours: Double = 8.0
)

@Serializable
data class SexPartnerRecord(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phoneNumber: String = "",
    val theyWerePenetrated: Boolean = false,
    val userWasPenetrated: Boolean = false
) {
    val displayName: String
        get() = name.trim().ifEmpty { "Unnamed person" }
}

@Serializable
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val dateOfBirth: Long = 0L,
    val sex: String = ProfileSex.PREFER_NOT_TO_SAY.rawValue,
    val sexualOrientation: String = SexualOrientation.PREFER_NOT_TO_SAY.rawValue,
    val sexualRole: String = SexualRole.PREFER_NOT_TO_SAY.rawValue,
    val isOnPrep: Boolean = false,
    val prepStartDate: Long = 0L,
    val prepSchedule: String = PrepSchedule.DAILY.rawValue,
    val weightKg: Double = 75.0,
    val heightCm: Double = 175.0,
    val homeAddress: String = "",
    val medicationsJson: String = "[]",
    val profileImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val medications: List<ProfileMedication>
        get() = runCatching { json.decodeFromString<List<ProfileMedication>>(medicationsJson) }
            .getOrDefault(emptyList())

    fun withMedications(values: List<ProfileMedication>): UserProfile =
        copy(medicationsJson = json.encodeToString(values))
}

@Serializable
@Entity(tableName = "night_entries")
data class NightEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: Long = System.currentTimeMillis(),
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis(),
    val hadSex: Boolean = false,
    val partnerCount: Int = 1,
    val usedCondom: Boolean = false,
    val wasPenetrated: Boolean = false,
    val partnerDetailsJson: String = "[]",
    val skippedNight: Boolean = false,
    val substancesJson: String = "[]",
    val injectionSubstancesJson: String = "[]",
    val triggerTagsJson: String = "[]",
    val changeReasonsJson: String = "[]",
    val reportedMemoryGap: Boolean = false,
    val memorySafeNow: Boolean = false,
    val memoryInjuries: Boolean = false,
    val memoryConsentConcern: Boolean = false,
    val memoryNeedsHelp: Boolean = false,
    val memoryNotes: String = "",
    val sleptYet: Boolean = false,
    val sleepHours: Double = 0.0,
    val locationName: String = "",
    val locationLatitude: Double? = null,
    val locationLongitude: Double? = null,
    val note: String = "",
    val aftercareCompletedAt: Long? = null,
    val aftercareSleepRecorded: Boolean = false,
    val aftercareSleepHours: Double = 0.0,
    val aftercareDrankWater: Boolean = false,
    val aftercareAteFood: Boolean = false,
    val aftercareFoodNote: String = "",
    val aftercareSymptomsJson: String = "[]",
    val aftercareMood: String = AftercareMood.OKAY.rawValue,
    val aftercareFeeling: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val substances: List<String> get() = decodeStringList(substancesJson)
    val injectionSubstances: List<String> get() = decodeStringList(injectionSubstancesJson)

    val partnerDetails: List<SexPartnerRecord>
        get() = runCatching { json.decodeFromString<List<SexPartnerRecord>>(partnerDetailsJson) }
            .getOrDefault(emptyList())

    val triggerTags: List<ChillTrigger>
        get() = decodeStringList(triggerTagsJson).mapNotNull { fromRaw<ChillTrigger>(it) }

    val changeReasons: List<ChangeReason>
        get() = decodeStringList(changeReasonsJson).mapNotNull { fromRaw<ChangeReason>(it) }

    val aftercareSymptoms: List<AftercareSymptom>
        get() = decodeStringList(aftercareSymptomsJson).mapNotNull { fromRaw<AftercareSymptom>(it) }

    val isTrackedEvent: Boolean get() = hadSex && !skippedNight

    val partnerSummary: String
        get() {
            val count = maxOf(partnerDetails.size, maxOf(1, partnerCount))
            return "$count ${if (count == 1) "person" else "people"}"
        }

    val sleepSummary: String
        get() = if (!sleptYet) "Sleep not yet logged"
        else "${SleepMood(sleepHours).emoji} ${formatHours(sleepHours)} h sleep"

    val saferSexSummary: String
        get() {
            if (!hadSex || skippedNight) return "No sex recorded"
            val condomText = if (usedCondom) "Condom used" else "No condom"
            val penetrationText = if (wasPenetrated) "penetrated" else "not penetrated"
            return "$condomText, $penetrationText"
        }

    val suggestsPepConcern: Boolean
        get() = hadSex && !skippedNight &&
            (!usedCondom || wasPenetrated || partnerDetails.any { it.userWasPenetrated })

    /** PEP is most effective within 72 hours of exposure. */
    val pepDeadline: Long get() = startDate + 72L * 60 * 60 * 1000

    companion object {
        fun encodePartners(values: List<SexPartnerRecord>): String = json.encodeToString(values)
        fun formatHours(value: Double): String =
            if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)
    }
}

@Serializable
@Entity(tableName = "std_test_records")
data class StdTestRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val testDate: Long = System.currentTimeMillis(),
    val oralResult: String = StdResultStatus.PENDING.rawValue,
    val genitalResult: String = StdResultStatus.PENDING.rawValue,
    val analResult: String = StdResultStatus.PENDING.rawValue,
    val foundStisJson: String = "[]",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * Optional photo of the result document (iOS 4.0.0 resultPhotoData).
     * Android stores a private-images path like journal photos rather than an
     * inline blob; the file lives under files/images so Auto Backup covers it.
     */
    val resultPhotoPath: String? = null
) {
    val foundStis: List<String> get() = decodeStringList(foundStisJson)

    val resultsDueDate: Long get() = testDate + 7L * 24 * 60 * 60 * 1000

    val hasPositiveResult: Boolean
        get() = listOf(oralResult, genitalResult, analResult)
            .any { it == StdResultStatus.POSITIVE.rawValue }
}

@Serializable
@Entity(tableName = "drug_dose_timers")
data class DrugDoseTimerRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val substanceName: String,
    val startedAt: Long = System.currentTimeMillis(),
    val durationHours: Double = 2.0,
    val administrationRoute: String = AdministrationRoute.SWALLOWED.rawValue,
    val personName: String = "",
    val doseNote: String = "",
    val redoseDecision: String = RedoseDecision.UNDECIDED.rawValue,
    val redoseDecisionAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val endsAt: Long get() = startedAt + (durationHours * 60 * 60 * 1000).toLong()

    fun effectProgress(at: Long): Double {
        val total = maxOf(60_000L, endsAt - startedAt).toDouble()
        val elapsed = maxOf(0L, at - startedAt).toDouble()
        return (elapsed / total).coerceIn(0.0, 1.0)
    }

    /** Mid-window nudge asking whether the user redosed or paused. */
    fun redoseNudgeIsActive(at: Long): Boolean {
        val progress = effectProgress(at)
        return endsAt > at && progress >= 0.40
    }
}

@Serializable
@Entity(tableName = "safer_session_plans")
data class SaferSessionPlan(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val plannedDate: Long = System.currentTimeMillis(),
    val endingDate: Long = System.currentTimeMillis() + 4L * 60 * 60 * 1000,
    val sleepChecked: Boolean = false,
    val hydrationChecked: Boolean = false,
    val medicationInteractionChecked: Boolean = false,
    val medicationNotes: String = "",
    val plannedSubstanceLimits: String = "",
    val emergencyContactReady: Boolean = false,
    val transportPlanned: Boolean = false,
    val transportPlan: String = "",
    val condomsPacked: Boolean = false,
    val lubePacked: Boolean = false,
    val prepTaken: Boolean = false,
    val dontMixAcknowledged: Boolean = false,
    val partnerModeEnabled: Boolean = false,
    val sharedSafetyPlan: String = "",
    val agreedBoundaries: String = "",
    val groupMemberNamesJson: String = "[]",
    val groupCheckInMinutes: Int = 90,
    val aftercareReminderForEveryone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val groupMemberNames: List<String> get() = decodeStringList(groupMemberNamesJson)

    val completedCount: Int
        get() = listOf(
            sleepChecked, hydrationChecked, medicationInteractionChecked,
            emergencyContactReady, transportPlanned, condomsPacked,
            lubePacked, prepTaken, dontMixAcknowledged
        ).count { it }

    companion object {
        const val TOTAL_CHECKS = 9
    }
}

@Serializable
@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: Long = System.currentTimeMillis(),
    val rememberClearly: String = "",
    val uncomfortableMoments: String = "",
    val consentConcerns: String = "",
    val regrets: String = "",
    val feelsGoodAbout: String = "",
    val photoPathsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
) {
    val photoPaths: List<String> get() = decodeStringList(photoPathsJson)
}

@Serializable
@Entity(tableName = "risk_check_records")
data class RiskCheckRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val medicationText: String = "",
    val timing: String = CombinationTiming.SAME_SESSION.rawValue,
    val substanceNamesJson: String = "[]",
    val warningsJson: String = "[]",
    // iOS: three named risk-dimension labels shown as pills on each saved check.
    val serotoninLevel: String = "",
    val dehydrationLevel: String = "",
    val stimulantLevel: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val substanceNames: List<String> get() = decodeStringList(substanceNamesJson)
    val warnings: List<String> get() = decodeStringList(warningsJson)
}
