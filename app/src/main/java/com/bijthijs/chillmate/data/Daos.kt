package com.bijthijs.chillmate.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile LIMIT 1")
    fun observeProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile LIMIT 1")
    suspend fun getProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfile)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface NightEntryDao {
    @Query("SELECT * FROM night_entries ORDER BY date DESC")
    fun observeAll(): Flow<List<NightEntry>>

    @Query("SELECT * FROM night_entries WHERE id = :id")
    suspend fun byId(id: String): NightEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: NightEntry)

    @Delete
    suspend fun delete(entry: NightEntry)

    @Query("DELETE FROM night_entries")
    suspend fun deleteAll()
}

@Dao
interface StdTestDao {
    @Query("SELECT * FROM std_test_records ORDER BY testDate DESC")
    fun observeAll(): Flow<List<StdTestRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: StdTestRecord)

    @Delete
    suspend fun delete(record: StdTestRecord)

    @Query("DELETE FROM std_test_records")
    suspend fun deleteAll()
}

@Dao
interface DrugTimerDao {
    @Query("SELECT * FROM drug_dose_timers ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<DrugDoseTimerRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DrugDoseTimerRecord)

    @Update
    suspend fun update(record: DrugDoseTimerRecord)

    @Delete
    suspend fun delete(record: DrugDoseTimerRecord)

    @Query("DELETE FROM drug_dose_timers")
    suspend fun deleteAll()
}

@Dao
interface SaferSessionPlanDao {
    @Query("SELECT * FROM safer_session_plans ORDER BY plannedDate DESC")
    fun observeAll(): Flow<List<SaferSessionPlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: SaferSessionPlan)

    @Delete
    suspend fun delete(plan: SaferSessionPlan)

    @Query("DELETE FROM safer_session_plans")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun observeAll(): Flow<List<JournalEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntry)

    @Delete
    suspend fun delete(entry: JournalEntry)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAll()
}

@Dao
interface RiskCheckDao {
    @Query("SELECT * FROM risk_check_records ORDER BY createdAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<RiskCheckRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: RiskCheckRecord)

    @Query("DELETE FROM risk_check_records")
    suspend fun deleteAll()
}
