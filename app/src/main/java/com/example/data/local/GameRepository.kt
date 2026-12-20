package com.example.data.local

import android.content.Context
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.OperatorSpec
import com.example.game.model.WeaponSpec
import com.example.game.model.xpRequiredForLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(
    private val dao: GameDao,
    private val settingsStore: SettingsDataStore
) {
    constructor(context: Context) : this(
        dao = GameDatabase.getInstance(context).gameDao(),
        settingsStore = SettingsDataStore(context.applicationContext)
    )

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map {
        it ?: PlayerProfileEntity()
    }

    val unlockedWeaponsFlow: Flow<Set<String>> = dao.observeUnlockedWeapons().map { list ->
        val set = list.map { it.weaponId }.toMutableSet()
        set.add(WeaponSpec.M4_VALKYRIE.id)
        set.add(WeaponSpec.KR9_VIPER.id)
        set
    }

    val missionRecordsFlow: Flow<Map<Int, MissionRecordEntity>> = dao.observeMissionRecords().map { list ->
        list.associateBy { it.missionId }
    }

    val settingsFlow: Flow<GameSettings> = settingsStore.settingsFlow

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val weapons = dao.getUnlockedWeaponsOnce().map { it.weaponId }.toSet()
        if (WeaponSpec.M4_VALKYRIE.id !in weapons) {
            dao.insertUnlockedWeapon(UnlockedWeaponEntity(WeaponSpec.M4_VALKYRIE.id))
        }
        if (WeaponSpec.KR9_VIPER.id !in weapons) {
            dao.insertUnlockedWeapon(UnlockedWeaponEntity(WeaponSpec.KR9_VIPER.id))
        }
    }

    suspend fun selectOperator(operator: OperatorSpec) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.level >= operator.unlockLevel) {
            dao.upsertProfile(current.copy(selectedOperatorId = operator.id))
        }
    }

    suspend fun equipWeapon(weapon: WeaponSpec) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = dao.getUnlockedWeaponsOnce().map { it.weaponId }.toSet()
        if (weapon.id in unlocked || weapon.unlockCost == 0) {
            dao.upsertProfile(current.copy(selectedWeaponId = weapon.id))
        }
    }

    suspend fun unlockAndEquipWeapon(weapon: WeaponSpec): Boolean {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = dao.getUnlockedWeaponsOnce().map { it.weaponId }.toSet()
        if (weapon.id in unlocked) {
            dao.upsertProfile(current.copy(selectedWeaponId = weapon.id))
            return true
        }
        if (current.credits >= weapon.unlockCost) {
            dao.insertUnlockedWeapon(UnlockedWeaponEntity(weapon.id))
            dao.upsertProfile(
                current.copy(
                    credits = current.credits - weapon.unlockCost,
                    selectedWeaponId = weapon.id
                )
            )
            return true
        }
        return false
    }

    suspend fun recordMatchResult(
        mode: GameMode,
        missionId: Int?,
        victory: Boolean,
        kills: Int,
        score: Int,
        waveReached: Int,
        earnedXp: Int,
        earnedCredits: Int,
        earnedStars: Int
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        var newXp = current.xp + earnedXp
        var newLevel = current.level
        while (newXp >= xpRequiredForLevel(newLevel)) {
            newXp -= xpRequiredForLevel(newLevel)
            newLevel++
        }

        val updatedProfile = current.copy(
            level = newLevel,
            xp = newXp,
            credits = current.credits + earnedCredits,
            totalKills = current.totalKills + kills,
            totalMissionsWon = current.totalMissionsWon + if (victory) 1 else 0,
            survivalBestWave = if (mode == GameMode.SURVIVAL) {
                maxOf(current.survivalBestWave, waveReached)
            } else current.survivalBestWave
        )
        dao.upsertProfile(updatedProfile)

        if (mode == GameMode.STORY && missionId != null && victory) {
            val prev = dao.getMissionRecordOnce(missionId)
            dao.upsertMissionRecord(
                MissionRecordEntity(
                    missionId = missionId,
                    completed = true,
                    stars = maxOf(prev?.stars ?: 0, earnedStars),
                    bestScore = maxOf(prev?.bestScore ?: 0, score)
                )
            )
        }
    }

    suspend fun updateGraphicsQuality(quality: GraphicsQuality) = settingsStore.setGraphicsQuality(quality)
    suspend fun updateAimSensitivity(value: Float) = settingsStore.setAimSensitivity(value)
    suspend fun updateMusicEnabled(enabled: Boolean) = settingsStore.setMusicEnabled(enabled)
    suspend fun updateSfxEnabled(enabled: Boolean) = settingsStore.setSfxEnabled(enabled)
    suspend fun updateMusicVolume(vol: Float) = settingsStore.setMusicVolume(vol)
    suspend fun updateSfxVolume(vol: Float) = settingsStore.setSfxVolume(vol)
}
