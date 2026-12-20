package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.game.model.OperatorSpec
import com.example.game.model.WeaponSpec

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val callsign: String = "MICHEL",
    val level: Int = 1,
    val xp: Int = 0,
    val credits: Int = 400,
    val selectedOperatorId: String = OperatorSpec.MICHEL.id,
    val selectedWeaponId: String = WeaponSpec.M4_VALKYRIE.id,
    val secondaryWeaponId: String = WeaponSpec.KR9_VIPER.id,
    val totalKills: Int = 0,
    val totalMissionsWon: Int = 0,
    val survivalBestWave: Int = 0
)

@Entity(tableName = "unlocked_weapons")
data class UnlockedWeaponEntity(
    @PrimaryKey val weaponId: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mission_records")
data class MissionRecordEntity(
    @PrimaryKey val missionId: Int,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0
)
