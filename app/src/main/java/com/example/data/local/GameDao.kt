package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM unlocked_weapons")
    fun observeUnlockedWeapons(): Flow<List<UnlockedWeaponEntity>>

    @Query("SELECT * FROM unlocked_weapons")
    suspend fun getUnlockedWeaponsOnce(): List<UnlockedWeaponEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnlockedWeapon(weapon: UnlockedWeaponEntity)

    @Query("SELECT * FROM mission_records ORDER BY missionId ASC")
    fun observeMissionRecords(): Flow<List<MissionRecordEntity>>

    @Query("SELECT * FROM mission_records WHERE missionId = :missionId")
    suspend fun getMissionRecordOnce(missionId: Int): MissionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissionRecord(record: MissionRecordEntity)
}
