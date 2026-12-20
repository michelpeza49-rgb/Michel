package com.example.game.engine

import com.example.game.audio.TacticalAudioEngine
import com.example.game.model.GameHudState
import com.example.game.model.GameMode
import com.example.game.model.GameSessionConfig
import com.example.game.model.MatchOutcome
import com.example.game.model.RadarBlip
import com.example.game.model.WeaponSpec
import com.example.game.network.LanMultiplayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class SoldierArchetype {
    SCOUT, RIFLEMAN, HEAVY, COMMANDER_BOSS, ALLY_BOT, LAN_REMOTE_PLAYER
}

data class SoldierEntity(
    val id: Int,
    val isEnemy: Boolean,
    val archetype: SoldierArchetype,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var yawRad: Float = 0f,
    var hp: Float,
    val maxHp: Float,
    var speed: Float,
    var scale: Float = 1.0f,
    var walkPhase: Float = 0f,
    var fireCooldownSec: Float = 0.8f,
    var strafeDir: Float = 1f,
    var strafeTimer: Float = 1.5f,
    var hitFlashSec: Float = 0f,
    var recoilKick: Float = 0f,
    var isDead: Boolean = false
)

data class BarrelEntity(
    val id: Int,
    val x: Float,
    val z: Float,
    var hp: Float = 45f,
    var exploded: Boolean = false
)

enum class PickupKind { HEALTH, AMMO, ARMOR }

data class PickupEntity(
    val id: Int,
    val kind: PickupKind,
    val x: Float,
    val z: Float,
    var spinAngle: Float = 0f,
    var collected: Boolean = false
)

data class GrenadeEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuseSec: Float = 1.65f,
    var exploded: Boolean = false
)

enum class ParticleKind { FIRE, SMOKE, SPARK, MUZZLE, TRACER }

data class ParticleEntity(
    val kind: ParticleKind,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    var size: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var endX: Float = 0f,
    var endY: Float = 0f,
    var endZ: Float = 0f
)

data class DynamicLight(
    var x: Float,
    var y: Float,
    var z: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    var life: Float
)

class BattleSimulation(
    val config: GameSessionConfig,
    val scene: GeneratedMapScene,
    private val audio: TacticalAudioEngine,
    private val lanManager: LanMultiplayerManager? = null
) {
    private val rng = Random(System.currentTimeMillis())

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    // Player state
    var playerX = scene.playerSpawn.first
    var playerY = 0f
    var playerZ = scene.playerSpawn.second
    var playerVy = 0f
    var playerYawRad = 0f // 0 looks toward -Z
    var cameraYawRad = 0f
    var cameraPitchRad = 0.22f
    var playerWalkPhase = 0f
    var playerRecoilOffset = 0f
    var playerHitFlash = 0f
    var cameraShake = 0f

    private var hp: Float = config.operator.maxHp.toFloat()
    private val maxHp: Float = config.operator.maxHp.toFloat()
    private var armor: Float = config.operator.maxArmor.toFloat()
    private val maxArmor: Float = config.operator.maxArmor.toFloat()
    private var stamina: Float = 1f

    // Weapons
    private var usingPrimary = true
    private var primaryMag = config.primaryWeapon.magSize
    private var primaryReserve = config.primaryWeapon.reserveAmmo
    private var secondaryMag = config.secondaryWeapon.magSize
    private var secondaryReserve = config.secondaryWeapon.reserveAmmo
    private var grenades = 3
    private var fireTimerSec = 0f
    private var reloadTimerSec = 0f
    private var isReloading = false

    // Inputs from Compose Touch Layer (volatile for lock-free thread visibility)
    @Volatile var inputMoveX = 0f
    @Volatile var inputMoveY = 0f
    @Volatile var inputSprinting = false
    @Volatile var inputAiming = false
    @Volatile var inputFiring = false
    @Volatile private var pendingJump = false
    @Volatile private var pendingReload = false
    @Volatile private var pendingGrenade = false
    @Volatile private var pendingWeaponSwitch = false

    // World entities (accessed on GL render thread during tick + render)
    val soldiers = ArrayList<SoldierEntity>(24)
    val barrels = ArrayList<BarrelEntity>(12)
    val pickups = ArrayList<PickupEntity>(16)
    val activeGrenades = ArrayList<GrenadeEntity>(6)
    val particles = ArrayList<ParticleEntity>(320)
    val dynamicLights = ArrayList<DynamicLight>(6)

    // Objective relay
    var relayExists = config.mission?.hasCommsRelayObjective == true
    var relayHp = 260f
    val relayMaxHp = 260f
    var relayDestroyed = !relayExists

    // Match tracking
    var outcome: MatchOutcome = MatchOutcome.PLAYING
        private set
    private var currentWave = 1
    private val totalWaves = when (config.mode) {
        GameMode.STORY -> config.mission?.waves ?: 3
        GameMode.SURVIVAL -> 99
        GameMode.TRAINING -> 1
        GameMode.MULTIPLAYER -> 1
    }
    private var kills = 0
    private var headshots = 0
    private var shotsFired = 0
    private var shotsHit = 0
    private var score = 0
    private var allyKills = 0
    private var enemyTeamKills = 0
    private var elapsedTimeSec = 0f
    private var waveTransitionTimer = 0f
    private var statusBanner = ""
    private var statusBannerTimer = 0f
    private var hitMarkerAlpha = 0f
    private var killConfirmAlpha = 0f
    private var damageFlashAlpha = 0f
    private var nextEntityId = 1
    private var hudPublishAccum = 0f
    private var ambientSmokeAccum = 0f
    private var trainingRespawnTimer = 0f
    private var lanSyncAccum = 0f
    private var fpsEstimate = 60

    init {
        resetMatch()
    }

    fun resetMatch() {
        playerX = scene.playerSpawn.first
        playerY = 0f
        playerZ = scene.playerSpawn.second
        playerVy = 0f
        playerYawRad = 0f
        cameraYawRad = 0f
        cameraPitchRad = 0.20f
        hp = maxHp
        armor = maxArmor
        stamina = 1f
        usingPrimary = true
        primaryMag = config.primaryWeapon.magSize
        primaryReserve = config.primaryWeapon.reserveAmmo
        secondaryMag = config.secondaryWeapon.magSize
        secondaryReserve = config.secondaryWeapon.reserveAmmo
        grenades = 3
        isReloading = false
        reloadTimerSec = 0f
        fireTimerSec = 0f

        soldiers.clear()
        barrels.clear()
        pickups.clear()
        activeGrenades.clear()
        particles.clear()
        dynamicLights.clear()

        scene.initialBarrels.forEachIndexed { idx, b ->
            barrels.add(BarrelEntity(id = idx + 1, x = b.x, z = b.z))
        }

        relayExists = config.mission?.hasCommsRelayObjective == true
        relayHp = relayMaxHp
        relayDestroyed = !relayExists

        outcome = MatchOutcome.PLAYING
        currentWave = 1
        kills = 0
        headshots = 0
        shotsFired = 0
        shotsHit = 0
        score = 0
        allyKills = 0
        enemyTeamKills = 0
        elapsedTimeSec = 0f
        waveTransitionTimer = 0f
        hitMarkerAlpha = 0f
        killConfirmAlpha = 0f
        damageFlashAlpha = 0f

        spawnInitialModeEntities()
        publishHud()
    }

    private fun spawnInitialModeEntities() {
        when (config.mode) {
            GameMode.STORY -> {
                spawnWave(1)
                showBanner("${config.mission?.codeName ?: "MISSION"} : VAGUE 1/$totalWaves", 3.0f)
            }
            GameMode.SURVIVAL -> {
                spawnWave(1)
                showBanner("SURVIE : VAGUE 1 EN APPROCHE", 3.0f)
            }
            GameMode.TRAINING -> {
                spawnTrainingTargets()
                showBanner("ZONE D'ENTRAÎNEMENT — MUNITIONS ILLIMITÉES", 3.2f)
            }
            GameMode.MULTIPLAYER -> {
                spawnMultiplayerSquads()
                showBanner(
                    if (config.isLanMultiplayer) "MULTIJOUEUR LAN ACTIF"
                    else "ESCARMOUCHE 4v4 — OBJECTIF 20 ÉLIMINATIONS",
                    3.2f
                )
            }
        }
    }

    private fun activeWeapon(): WeaponSpec =
        if (usingPrimary) config.primaryWeapon else config.secondaryWeapon

    private fun getCurrentMag(): Int = if (usingPrimary) primaryMag else secondaryMag
    private fun setCurrentMag(v: Int) {
        if (usingPrimary) primaryMag = v else secondaryMag = v
    }

    private fun getCurrentReserve(): Int = if (usingPrimary) primaryReserve else secondaryReserve
    private fun setCurrentReserve(v: Int) {
        if (usingPrimary) primaryReserve = v else secondaryReserve = v
    }

    fun addCameraLook(deltaYawDeg: Float, deltaPitchDeg: Float) {
        if (outcome != MatchOutcome.PLAYING) return
        val sens = config.aimSensitivity * (if (inputAiming) 0.55f else 1.0f)
        cameraYawRad += (deltaYawDeg * 0.0042f * sens)
        cameraPitchRad = Math3D.clamp(cameraPitchRad + deltaPitchDeg * 0.0034f * sens, -0.35f, 0.85f)
    }

    fun requestJump() { pendingJump = true }
    fun requestReload() { pendingReload = true }
    fun requestGrenade() { pendingGrenade = true }
    fun requestWeaponSwitch() { pendingWeaponSwitch = true }

    fun setPaused(paused: Boolean) {
        if (outcome == MatchOutcome.VICTORY || outcome == MatchOutcome.DEFEAT) return
        outcome = if (paused) MatchOutcome.PAUSED else MatchOutcome.PLAYING
        publishHud()
    }

    fun finishTraining() {
        if (config.mode == GameMode.TRAINING && outcome == MatchOutcome.PLAYING) {
            triggerVictory()
        }
    }

    fun step(rawDt: Float, currentFps: Int) {
        fpsEstimate = currentFps
        if (outcome != MatchOutcome.PLAYING) return

        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedTimeSec += dt

        // Decay screen feedback
        hitMarkerAlpha = max(0f, hitMarkerAlpha - dt * 3.8f)
        killConfirmAlpha = max(0f, killConfirmAlpha - dt * 2.2f)
        damageFlashAlpha = max(0f, damageFlashAlpha - dt * 2.5f)
        playerHitFlash = max(0f, playerHitFlash - dt * 5f)
        playerRecoilOffset = max(0f, playerRecoilOffset - dt * 0.14f)
        cameraShake = max(0f, cameraShake - dt * 2.8f)
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) statusBanner = ""
        }

        handlePlayerActions(dt)
        updatePlayerMovement(dt)
        updatePickups(dt)
        updateGrenades(dt)
        updateSoldiers(dt)
        updateParticles(dt)
        updateDynamicLights(dt)
        emitAmbientMapSmoke(dt)
        updateMissionProgress(dt)

        if (config.isLanMultiplayer && lanManager != null) {
            lanSyncAccum += dt
            if (lanSyncAccum >= 0.06f) {
                lanSyncAccum = 0f
                lanManager.sendLocalState(playerX, playerY, playerZ, playerYawRad, hp.toInt(), kills)
                syncRemoteLanPlayer()
            }
        }

        hudPublishAccum += dt
        if (hudPublishAccum >= 0.033f) {
            hudPublishAccum = 0f
            publishHud()
        }
    }

    private fun handlePlayerActions(dt: Float) {
        if (pendingWeaponSwitch) {
            pendingWeaponSwitch = false
            usingPrimary = !usingPrimary
            isReloading = false
            reloadTimerSec = 0f
            audio.playReload()
        }

        if (pendingReload) {
            pendingReload = false
            startReload()
        }

        if (pendingGrenade) {
            pendingGrenade = false
            if (grenades > 0) {
                grenades--
                val dirX = sin(cameraYawRad)
                val dirZ = -cos(cameraYawRad)
                val pitchUp = (0.38f - cameraPitchRad * 0.6f).coerceIn(0.15f, 0.75f)
                activeGrenades.add(
                    GrenadeEntity(
                        x = playerX + dirX * 0.6f,
                        y = playerY + 1.45f,
                        z = playerZ + dirZ * 0.6f,
                        vx = dirX * 14.5f,
                        vy = 7.5f + pitchUp * 6f,
                        vz = dirZ * 14.5f
                    )
                )
            }
        }

        if (isReloading) {
            reloadTimerSec += dt * config.operator.reloadSpeedMult
            val needed = activeWeapon().reloadMs / 1000f
            if (reloadTimerSec >= needed) {
                completeReload()
            }
        }

        fireTimerSec = max(0f, fireTimerSec - dt)
        if (inputFiring && !isReloading && fireTimerSec <= 0f) {
            if (getCurrentMag() > 0) {
                firePlayerWeapon()
            } else {
                startReload()
            }
        }
    }

    private fun startReload() {
        val w = activeWeapon()
        if (isReloading) return
        if (getCurrentMag() >= w.magSize) return
        if (config.mode != GameMode.TRAINING && getCurrentReserve() <= 0) return
        isReloading = true
        reloadTimerSec = 0f
        audio.playReload()
    }

    private fun completeReload() {
        val w = activeWeapon()
        val needed = w.magSize - getCurrentMag()
        if (config.mode == GameMode.TRAINING) {
            setCurrentMag(w.magSize)
        } else {
            val taken = min(needed, getCurrentReserve())
            setCurrentMag(getCurrentMag() + taken)
            setCurrentReserve(getCurrentReserve() - taken)
        }
        isReloading = false
        reloadTimerSec = 0f
    }

    private fun firePlayerWeapon() {
        val w = activeWeapon()
        setCurrentMag(getCurrentMag() - 1)
        fireTimerSec = w.fireRateMs / 1000f
        shotsFired++
        playerRecoilOffset = (playerRecoilOffset + w.recoilKick * 2.5f).coerceAtMost(0.28f)
        cameraShake = (cameraShake + w.recoilKick * 3.5f).coerceAtMost(0.35f)
        audio.playWeaponFire(w)

        // Face aim direction immediately when shooting
        playerYawRad = cameraYawRad

        // Muzzle position in world space
        val fwdX = sin(cameraYawRad)
        val fwdZ = -cos(cameraYawRad)
        val rightX = cos(cameraYawRad)
        val rightZ = sin(cameraYawRad)
        val muzzleX = playerX + rightX * 0.28f + fwdX * 0.85f
        val muzzleY = playerY + 1.32f
        val muzzleZ = playerZ + rightZ * 0.28f + fwdZ * 0.85f

        // Dynamic muzzle flash light & particle
        spawnDynamicLight(muzzleX, muzzleY, muzzleZ, 1.0f, 0.72f, 0.25f, 0.08f)
        spawnMuzzleFlash(muzzleX, muzzleY, muzzleZ)

        // Compute aim ray from camera center
        val camPos = computeCameraPosition()
        val cosP = cos(cameraPitchRad)
        val baseDirX = sin(cameraYawRad) * cosP
        val baseDirY = -sin(cameraPitchRad)
        val baseDirZ = -cos(cameraYawRad) * cosP

        val spreadBase = (if (inputAiming) w.adsSpread else w.hipSpread) / config.operator.accuracyMult
        val outHeadshot = BooleanArray(1)

        repeat(w.pelletCount) {
            val sx = baseDirX + (rng.nextFloat() - 0.5f) * spreadBase
            val sy = baseDirY + (rng.nextFloat() - 0.5f) * spreadBase
            val sz = baseDirZ + (rng.nextFloat() - 0.5f) * spreadBase
            val len = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.001f)
            val dx = sx / len
            val dy = sy / len
            val dz = sz / len

            // 1. Check wall/obstacle distance
            var closestDist = w.range
            var hitPointX = camPos[0] + dx * closestDist
            var hitPointY = camPos[1] + dy * closestDist
            var hitPointZ = camPos[2] + dz * closestDist
            var hitEnvironment = false

            if (dy < -0.001f) {
                val tGround = -camPos[1] / dy
                if (tGround in 0.5f..closestDist) {
                    closestDist = tGround
                    hitPointX = camPos[0] + dx * tGround
                    hitPointY = 0.05f
                    hitPointZ = camPos[2] + dz * tGround
                    hitEnvironment = true
                }
            }

            for (box in scene.colliders) {
                val t = Math3D.intersectRayAabb(camPos[0], camPos[1], camPos[2], dx, dy, dz, box, closestDist)
                if (t > 1.2f && t < closestDist) {
                    closestDist = t
                    hitPointX = camPos[0] + dx * t
                    hitPointY = camPos[1] + dy * t
                    hitPointZ = camPos[2] + dz * t
                    hitEnvironment = true
                }
            }

            // 2. Check explosive barrels
            var hitBarrel: BarrelEntity? = null
            for (barrel in barrels) {
                if (barrel.exploded) continue
                val box = Aabb(barrel.x - 0.55f, 0f, barrel.z - 0.55f, barrel.x + 0.55f, 1.4f, barrel.z + 0.55f)
                val t = Math3D.intersectRayAabb(camPos[0], camPos[1], camPos[2], dx, dy, dz, box, closestDist)
                if (t > 1.0f && t < closestDist) {
                    closestDist = t
                    hitBarrel = barrel
                    hitEnvironment = false
                    hitPointX = camPos[0] + dx * t
                    hitPointY = camPos[1] + dy * t
                    hitPointZ = camPos[2] + dz * t
                }
            }

            // 3. Check objective relay tower
            var hitRelay = false
            if (relayExists && !relayDestroyed) {
                val rx = scene.relayPosition.first
                val rz = scene.relayPosition.second
                val box = Aabb(rx - 1.1f, 0f, rz - 1.1f, rx + 1.1f, 4.2f, rz + 1.1f)
                val t = Math3D.intersectRayAabb(camPos[0], camPos[1], camPos[2], dx, dy, dz, box, closestDist)
                if (t > 1.0f && t < closestDist) {
                    closestDist = t
                    hitRelay = true
                    hitBarrel = null
                    hitEnvironment = false
                    hitPointX = camPos[0] + dx * t
                    hitPointY = camPos[1] + dy * t
                    hitPointZ = camPos[2] + dz * t
                }
            }

            // 4. Check enemy soldiers
            var hitSoldier: SoldierEntity? = null
            var wasHeadshot = false
            for (s in soldiers) {
                if (s.isDead || !s.isEnemy) continue
                val t = Math3D.intersectRaySoldier(
                    camPos[0], camPos[1], camPos[2], dx, dy, dz,
                    s.x, s.y, s.z, 0.58f * s.scale, 1.85f * s.scale, closestDist, outHeadshot
                )
                if (t > 1.0f && t < closestDist) {
                    closestDist = t
                    hitSoldier = s
                    wasHeadshot = outHeadshot[0]
                    hitBarrel = null
                    hitRelay = false
                    hitEnvironment = false
                    hitPointX = camPos[0] + dx * t
                    hitPointY = camPos[1] + dy * t
                    hitPointZ = camPos[2] + dz * t
                }
            }

            // Spawn tracer from muzzle to impact point
            spawnTracer(muzzleX, muzzleY, muzzleZ, hitPointX, hitPointY, hitPointZ, w.accentRgb)

            if (hitSoldier != null) {
                shotsHit++
                val dmg = if (wasHeadshot) (w.damage * 1.65f) else w.damage.toFloat()
                damageEnemy(hitSoldier, dmg, wasHeadshot, fromPlayer = true)
                spawnImpactSparks(hitPointX, hitPointY, hitPointZ, 1.0f, 0.25f, 0.2f)
            } else if (hitBarrel != null) {
                shotsHit++
                hitMarkerAlpha = 0.8f
                hitBarrel.hp -= w.damage
                spawnImpactSparks(hitPointX, hitPointY, hitPointZ, 1.0f, 0.75f, 0.2f)
                if (hitBarrel.hp <= 0f) {
                    detonateExplosion(hitBarrel.x, 0.6f, hitBarrel.z, radius = 6.8f, maxDamage = 135f, fromPlayer = true)
                    hitBarrel.exploded = true
                }
            } else if (hitRelay) {
                shotsHit++
                hitMarkerAlpha = 0.9f
                relayHp -= w.damage
                spawnImpactSparks(hitPointX, hitPointY, hitPointZ, 0.35f, 0.8f, 1.0f)
                if (relayHp <= 0f && !relayDestroyed) {
                    relayDestroyed = true
                    val rx = scene.relayPosition.first
                    val rz = scene.relayPosition.second
                    detonateExplosion(rx, 1.8f, rz, radius = 8.5f, maxDamage = 160f, fromPlayer = true)
                    score += 350
                    showBanner("RELAIS ENNEMI DÉTRUIT ! (+350 PTS)", 3.0f)
                }
            } else if (hitEnvironment) {
                spawnImpactSparks(hitPointX, hitPointY, hitPointZ, 0.95f, 0.85f, 0.55f)
            }
        }

        if (getCurrentMag() == 0) {
            startReload()
        }
    }

    private fun updatePlayerMovement(dt: Float) {
        val fwdX = sin(cameraYawRad)
        val fwdZ = -cos(cameraYawRad)
        val rightX = cos(cameraYawRad)
        val rightZ = sin(cameraYawRad)

        val moveMag = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        val canSprint = inputSprinting && !inputAiming && moveMag > 0.25f && stamina > 0.05f
        if (canSprint) {
            stamina = max(0f, stamina - dt * 0.24f)
        } else {
            stamina = min(1f, stamina + dt * 0.18f)
        }

        val baseSpeed = 6.4f * config.operator.moveSpeedMult
        val speedMult = when {
            inputAiming -> 0.62f
            canSprint -> 1.48f
            else -> 1.0f
        }
        val speed = baseSpeed * speedMult

        // inputMoveY: positive is UP on joystick (forward)
        val worldMoveX = (fwdX * inputMoveY + rightX * inputMoveX)
        val worldMoveZ = (fwdZ * inputMoveY + rightZ * inputMoveX)
        val len = sqrt(worldMoveX * worldMoveX + worldMoveZ * worldMoveZ)

        if (len > 0.05f) {
            val nx = worldMoveX / max(1f, len)
            val nz = worldMoveZ / max(1f, len)
            val nextX = playerX + nx * speed * dt
            val nextZ = playerZ + nz * speed * dt
            val resolved = resolveObstacleCollision(playerX, playerZ, nextX, nextZ, 0.55f)
            playerX = resolved.first
            playerZ = resolved.second
            playerWalkPhase += dt * (if (canSprint) 14f else 9.5f) * min(1f, len)

            // Rotate character toward aim when firing/aiming, else toward movement
            val targetYaw = if (inputAiming || inputFiring) {
                cameraYawRad
            } else {
                atan2(nx, -nz)
            }
            playerYawRad = lerpAngle(playerYawRad, targetYaw, dt * 12f)
        } else if (inputAiming || inputFiring) {
            playerYawRad = lerpAngle(playerYawRad, cameraYawRad, dt * 15f)
        }

        // Jump physics
        if (pendingJump) {
            pendingJump = false
            if (playerY <= 0.02f) {
                playerVy = 8.6f
                spawnDust(playerX, 0.1f, playerZ)
            }
        }
        if (playerY > 0f || playerVy > 0f) {
            playerVy -= 22f * dt
            playerY += playerVy * dt
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                spawnDust(playerX, 0.1f, playerZ)
            }
        }
    }

    private fun updatePickups(dt: Float) {
        val iter = pickups.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (p.collected) {
                iter.remove()
                continue
            }
            p.spinAngle += dt * 110f
            val distSq = Math3D.distSqXZ(playerX, playerZ, p.x, p.z)
            if (distSq < 1.6f * 1.6f) {
                p.collected = true
                when (p.kind) {
                    PickupKind.HEALTH -> {
                        hp = min(maxHp, hp + 42f)
                        showBanner("+42 SANTÉ RÉCUPÉRÉE", 1.8f)
                    }
                    PickupKind.AMMO -> {
                        primaryReserve += config.primaryWeapon.magSize * 2
                        secondaryReserve += config.secondaryWeapon.magSize * 2
                        grenades = min(5, grenades + 1)
                        showBanner("+MUNITIONS & +1 GRENADE", 1.8f)
                    }
                    PickupKind.ARMOR -> {
                        armor = min(maxArmor, armor + 35f)
                        showBanner("+35 ARMURE TACTIQUE", 1.8f)
                    }
                }
                audio.playPickup()
                iter.remove()
            }
        }
    }

    private fun updateGrenades(dt: Float) {
        val iter = activeGrenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.fuseSec -= dt
            g.vy -= 18f * dt
            g.x += g.vx * dt
            g.y += g.vy * dt
            g.z += g.vz * dt
            if (g.y <= 0.15f) {
                g.y = 0.15f
                g.vy = -g.vy * 0.35f
                g.vx *= 0.65f
                g.vz *= 0.65f
            }
            if (g.fuseSec <= 0f) {
                detonateExplosion(g.x, g.y + 0.3f, g.z, radius = 7.2f, maxDamage = 150f, fromPlayer = true)
                iter.remove()
            }
        }
    }

    private fun detonateExplosion(
        ex: Float, ey: Float, ez: Float,
        radius: Float, maxDamage: Float, fromPlayer: Boolean
    ) {
        audio.playExplosion()
        cameraShake = max(cameraShake, 0.55f)
        spawnDynamicLight(ex, ey + 1.0f, ez, 1.0f, 0.55f, 0.15f, 0.42f)

        val pMult = config.quality.particleMultiplier
        val fireCount = (24 * pMult).toInt().coerceAtLeast(8)
        val smokeCount = (18 * pMult).toInt().coerceAtLeast(6)

        repeat(fireCount) {
            val ang = rng.nextFloat() * 6.283f
            val spd = 2.5f + rng.nextFloat() * 8.5f
            particles.add(
                ParticleEntity(
                    kind = ParticleKind.FIRE,
                    x = ex, y = ey, z = ez,
                    vx = cos(ang) * spd,
                    vy = 2.0f + rng.nextFloat() * 7.5f,
                    vz = sin(ang) * spd,
                    life = 0.45f + rng.nextFloat() * 0.35f,
                    maxLife = 0.75f,
                    size = 0.8f + rng.nextFloat() * 1.1f,
                    r = 1.0f, g = 0.45f + rng.nextFloat() * 0.45f, b = 0.10f
                )
            )
        }
        repeat(smokeCount) {
            val ang = rng.nextFloat() * 6.283f
            val spd = 1.0f + rng.nextFloat() * 3.8f
            particles.add(
                ParticleEntity(
                    kind = ParticleKind.SMOKE,
                    x = ex + (rng.nextFloat() - 0.5f) * 1.2f,
                    y = ey + 0.3f,
                    z = ez + (rng.nextFloat() - 0.5f) * 1.2f,
                    vx = cos(ang) * spd,
                    vy = 1.8f + rng.nextFloat() * 3.5f,
                    vz = sin(ang) * spd,
                    life = 1.4f + rng.nextFloat() * 1.0f,
                    maxLife = 2.4f,
                    size = 1.3f + rng.nextFloat() * 1.4f,
                    r = 0.24f, g = 0.24f, b = 0.26f
                )
            )
        }

        // Splash damage to enemies
        for (s in soldiers) {
            if (s.isDead) continue
            val d = Math3D.dist3D(ex, ey, ez, s.x, s.y + 0.9f, s.z)
            if (d < radius && s.isEnemy) {
                val dmg = maxDamage * (1f - d / radius)
                damageEnemy(s, dmg, wasHeadshot = false, fromPlayer = fromPlayer)
            }
        }
        // Splash damage to relay
        if (relayExists && !relayDestroyed) {
            val rx = scene.relayPosition.first
            val rz = scene.relayPosition.second
            val d = Math3D.dist3D(ex, ey, ez, rx, 1.0f, rz)
            if (d < radius) {
                relayHp -= maxDamage * (1f - d / radius)
                if (relayHp <= 0f) {
                    relayDestroyed = true
                    score += 350
                    showBanner("RELAIS ENNEMI DÉTRUIT ! (+350 PTS)", 3.0f)
                }
            }
        }
        // Splash damage to player
        val pd = Math3D.dist3D(ex, ey, ez, playerX, playerY + 0.9f, playerZ)
        if (pd < radius * 0.85f) {
            val dmg = maxDamage * 0.45f * (1f - pd / radius)
            applyPlayerDamage(dmg)
        }
    }

    private fun updateSoldiers(dt: Float) {
        val iter = soldiers.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            if (s.isDead) {
                iter.remove()
                continue
            }
            s.hitFlashSec = max(0f, s.hitFlashSec - dt)
            s.recoilKick = max(0f, s.recoilKick - dt * 0.2f)

            if (s.archetype == SoldierArchetype.LAN_REMOTE_PLAYER) continue

            // Find nearest target (player or ally/enemy)
            var targetX = playerX
            var targetZ = playerZ
            var targetIsPlayer = true
            var targetAlly: SoldierEntity? = null

            if (s.isEnemy) {
                var bestDistSq = Math3D.distSqXZ(s.x, s.z, playerX, playerZ)
                for (other in soldiers) {
                    if (!other.isDead && !other.isEnemy && other.archetype == SoldierArchetype.ALLY_BOT) {
                        val dSq = Math3D.distSqXZ(s.x, s.z, other.x, other.z)
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq
                            targetX = other.x
                            targetZ = other.z
                            targetIsPlayer = false
                            targetAlly = other
                        }
                    }
                }
            } else {
                // Allied AI bot seeks nearest enemy
                var bestDistSq = Float.MAX_VALUE
                var foundEnemy: SoldierEntity? = null
                for (other in soldiers) {
                    if (!other.isDead && other.isEnemy) {
                        val dSq = Math3D.distSqXZ(s.x, s.z, other.x, other.z)
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq
                            foundEnemy = other
                        }
                    }
                }
                if (foundEnemy != null) {
                    targetX = foundEnemy.x
                    targetZ = foundEnemy.z
                    targetIsPlayer = false
                    targetAlly = foundEnemy
                } else {
                    // Follow near player
                    targetX = playerX + 3f
                    targetZ = playerZ + 3f
                }
            }

            val dx = targetX - s.x
            val dz = targetZ - s.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirZ = dz / dist

            s.yawRad = lerpAngle(s.yawRad, atan2(dirX, -dirZ), dt * 8f)

            // Strafe & tactical range behavior
            s.strafeTimer -= dt
            if (s.strafeTimer <= 0f) {
                s.strafeTimer = 1.2f + rng.nextFloat() * 1.8f
                s.strafeDir = if (rng.nextBoolean()) 1f else -1f
            }

            val preferredMin = if (s.archetype == SoldierArchetype.SCOUT) 6.5f else 11.5f
            val preferredMax = if (s.archetype == SoldierArchetype.SCOUT) 13f else 22f
            val perpX = -dirZ * s.strafeDir
            val perpZ = dirX * s.strafeDir

            var moveX = perpX * 0.55f
            var moveZ = perpZ * 0.55f
            if (dist > preferredMax) {
                moveX += dirX
                moveZ += dirZ
            } else if (dist < preferredMin) {
                moveX -= dirX * 0.7f
                moveZ -= dirZ * 0.7f
            }

            val mLen = sqrt(moveX * moveX + moveZ * moveZ)
            if (mLen > 0.05f) {
                val mx = (moveX / mLen) * s.speed * dt
                val mz = (moveZ / mLen) * s.speed * dt
                val res = resolveObstacleCollision(s.x, s.z, s.x + mx, s.z + mz, 0.55f * s.scale)
                s.x = res.first
                s.z = res.second
                s.walkPhase += dt * 8.5f
            }

            // Firing logic (check line-of-sight against walls)
            s.fireCooldownSec -= dt
            if (s.fireCooldownSec <= 0f && dist < 38f) {
                val hasLos = hasLineOfSight(s.x, 1.35f, s.z, targetX, 1.25f, targetZ)
                if (hasLos && (s.isEnemy || targetAlly != null)) {
                    s.recoilKick = 0.14f
                    val cadence = when (s.archetype) {
                        SoldierArchetype.COMMANDER_BOSS -> 0.42f
                        SoldierArchetype.HEAVY -> 0.55f
                        SoldierArchetype.SCOUT -> 0.65f
                        else -> 0.95f
                    }
                    s.fireCooldownSec = cadence + rng.nextFloat() * 0.45f

                    val spread = 0.075f
                    val aimDx = dirX + (rng.nextFloat() - 0.5f) * spread
                    val aimDz = dirZ + (rng.nextFloat() - 0.5f) * spread
                    val endX = s.x + aimDx * min(dist + 2f, 28f)
                    val endZ = s.z + aimDz * min(dist + 2f, 28f)

                    val muzzleX = s.x + dirX * 0.75f
                    val muzzleZ = s.z + dirZ * 0.75f
                    val tracerRgb = if (s.isEnemy) floatArrayOf(1f, 0.32f, 0.18f) else floatArrayOf(0.3f, 0.85f, 1.0f)
                    spawnTracer(muzzleX, 1.32f, muzzleZ, endX, 1.15f, endZ, tracerRgb)
                    spawnMuzzleFlash(muzzleX, 1.32f, muzzleZ)

                    if (s.isEnemy) {
                        audio.playEnemyFire()
                        val hitChance = (1.0f - (dist / 42f)).coerceIn(0.28f, 0.82f)
                        if (rng.nextFloat() < hitChance) {
                            if (targetIsPlayer) {
                                val dmg = when (s.archetype) {
                                    SoldierArchetype.COMMANDER_BOSS -> 14f
                                    SoldierArchetype.HEAVY -> 11f
                                    else -> 8f
                                }
                                applyPlayerDamage(dmg)
                            } else if (targetAlly != null) {
                                targetAlly.hp -= 14f
                                targetAlly.hitFlashSec = 0.14f
                                if (targetAlly.hp <= 0f) {
                                    targetAlly.isDead = true
                                    enemyTeamKills++
                                }
                            }
                        }
                    } else if (targetAlly != null) {
                        // Allied bot fires at enemy
                        if (rng.nextFloat() < 0.6f) {
                            damageEnemy(targetAlly, 16f, wasHeadshot = false, fromPlayer = false)
                        }
                    }
                } else {
                    s.fireCooldownSec = 0.35f
                }
            }
        }
    }

    private fun damageEnemy(enemy: SoldierEntity, dmg: Float, wasHeadshot: Boolean, fromPlayer: Boolean) {
        if (enemy.isDead) return
        enemy.hp -= dmg
        enemy.hitFlashSec = 0.16f
        if (fromPlayer) {
            hitMarkerAlpha = 1f
            audio.playHitMarker(isKill = enemy.hp <= 0f)
        }
        if (enemy.hp <= 0f) {
            enemy.isDead = true
            if (fromPlayer) {
                kills++
                if (wasHeadshot) headshots++
                allyKills++
                killConfirmAlpha = 1f
                score += when (enemy.archetype) {
                    SoldierArchetype.COMMANDER_BOSS -> 500
                    SoldierArchetype.HEAVY -> 180
                    else -> 100
                } + if (wasHeadshot) 40 else 0
            } else {
                allyKills++
            }
            // Spawn death smoke burst & supply pickup chance
            spawnImpactSparks(enemy.x, 1.0f, enemy.z, 1.0f, 0.5f, 0.15f)
            if (rng.nextFloat() < 0.45f) {
                val kind = when (rng.nextInt(3)) {
                    0 -> PickupKind.HEALTH
                    1 -> PickupKind.AMMO
                    else -> PickupKind.ARMOR
                }
                pickups.add(PickupEntity(id = nextEntityId++, kind = kind, x = enemy.x, z = enemy.z))
            }
        }
    }

    private fun applyPlayerDamage(dmg: Float) {
        if (outcome != MatchOutcome.PLAYING) return
        var remaining = dmg
        if (armor > 0f) {
            val absorbed = min(armor, remaining * 0.65f)
            armor -= absorbed
            remaining -= absorbed
        }
        hp -= remaining
        playerHitFlash = 0.22f
        damageFlashAlpha = 0.85f
        cameraShake = max(cameraShake, 0.25f)

        if (hp <= 0f) {
            hp = 0f
            if (config.mode == GameMode.TRAINING) {
                hp = maxHp
                armor = maxArmor
                showBanner("BOUCLIER RÉINITIALISÉ (ENTRAÎNEMENT)", 2.0f)
            } else {
                outcome = MatchOutcome.DEFEAT
                audio.playDefeat()
                audio.stopMusic()
                publishHud()
            }
        }
    }

    private fun updateMissionProgress(dt: Float) {
        val enemiesAlive = soldiers.count { !it.isDead && it.isEnemy }

        when (config.mode) {
            GameMode.STORY -> {
                if (enemiesAlive == 0) {
                    if (currentWave < totalWaves) {
                        waveTransitionTimer += dt
                        if (waveTransitionTimer >= 2.2f) {
                            waveTransitionTimer = 0f
                            currentWave++
                            spawnWave(currentWave)
                            val msg = if (currentWave == totalWaves && config.mission?.hasBoss == true) {
                                "ALERTE : COMMANDANT ENNEMI EN APPROCHE !"
                            } else {
                                "VAGUE $currentWave/$totalWaves ENGAGÉE !"
                            }
                            showBanner(msg, 3.0f)
                        }
                    } else if (relayDestroyed) {
                        triggerVictory()
                    }
                }
            }
            GameMode.SURVIVAL -> {
                if (enemiesAlive == 0) {
                    waveTransitionTimer += dt
                    if (waveTransitionTimer >= 2.5f) {
                        waveTransitionTimer = 0f
                        currentWave++
                        spawnWave(currentWave)
                        // Drop bonus supply crate at center
                        pickups.add(PickupEntity(id = nextEntityId++, kind = PickupKind.AMMO, x = 0f, z = 8f))
                        pickups.add(PickupEntity(id = nextEntityId++, kind = PickupKind.HEALTH, x = 2.5f, z = 8f))
                        showBanner("SURVIE — VAGUE $currentWave !", 2.8f)
                    }
                }
            }
            GameMode.TRAINING -> {
                if (enemiesAlive < 3) {
                    trainingRespawnTimer += dt
                    if (trainingRespawnTimer >= 2.0f) {
                        trainingRespawnTimer = 0f
                        spawnTrainingTargets()
                    }
                }
            }
            GameMode.MULTIPLAYER -> {
                if (allyKills >= 20) {
                    triggerVictory()
                } else if (enemyTeamKills >= 20) {
                    outcome = MatchOutcome.DEFEAT
                    audio.playDefeat()
                    audio.stopMusic()
                    publishHud()
                } else if (enemiesAlive < 3) {
                    waveTransitionTimer += dt
                    if (waveTransitionTimer >= 2.0f) {
                        waveTransitionTimer = 0f
                        val sp = scene.enemySpawns[rng.nextInt(scene.enemySpawns.size)]
                        soldiers.add(createEnemy(SoldierArchetype.RIFLEMAN, sp.first, sp.second, 1.0f))
                    }
                }
            }
        }
    }

    private fun triggerVictory() {
        outcome = MatchOutcome.VICTORY
        audio.playVictory()
        audio.stopMusic()
        publishHud()
    }

    private fun spawnWave(waveNum: Int) {
        val hpMult = (config.mission?.enemyHpMultiplier ?: 1.0f) * (1f + (waveNum - 1) * 0.12f)
        val count = when (config.mode) {
            GameMode.SURVIVAL -> (3 + waveNum * 2).coerceAtMost(14)
            else -> 3 + waveNum
        }

        for (i in 0 until count) {
            val sp = scene.enemySpawns[i % scene.enemySpawns.size]
            val jx = sp.first + (rng.nextFloat() - 0.5f) * 4f
            val jz = sp.second + (rng.nextFloat() - 0.5f) * 4f
            val arch = when {
                waveNum == totalWaves && config.mission?.hasBoss == true && i == 0 -> SoldierArchetype.COMMANDER_BOSS
                i % 4 == 3 -> SoldierArchetype.HEAVY
                i % 3 == 1 -> SoldierArchetype.SCOUT
                else -> SoldierArchetype.RIFLEMAN
            }
            soldiers.add(createEnemy(arch, jx, jz, hpMult))
        }
    }

    private fun spawnTrainingTargets() {
        val spots = listOf(-12f to -14f, 0f to -18f, 12f to -14f, -8f to -24f)
        spots.forEachIndexed { idx, (tx, tz) ->
            if (soldiers.count { !it.isDead && it.isEnemy } < 4) {
                val arch = if (idx == 1) SoldierArchetype.HEAVY else SoldierArchetype.RIFLEMAN
                soldiers.add(createEnemy(arch, tx, tz, 0.75f))
            }
        }
    }

    private fun spawnMultiplayerSquads() {
        // 3 allied bots + 4 enemy bots
        listOf(-7f to 24f, 7f to 24f, 0f to 20f).forEach { (ax, az) ->
            soldiers.add(
                SoldierEntity(
                    id = nextEntityId++,
                    isEnemy = false,
                    archetype = SoldierArchetype.ALLY_BOT,
                    x = ax, y = 0f, z = az,
                    hp = 120f, maxHp = 120f, speed = 4.6f
                )
            )
        }
        repeat(4) { i ->
            val sp = scene.enemySpawns[i % scene.enemySpawns.size]
            soldiers.add(createEnemy(SoldierArchetype.RIFLEMAN, sp.first, sp.second, 1.0f))
        }
    }

    private fun syncRemoteLanPlayer() {
        val remote = lanManager?.remoteState?.value ?: return
        if (!remote.connected) return
        val existing = soldiers.firstOrNull { it.archetype == SoldierArchetype.LAN_REMOTE_PLAYER }
        if (existing != null) {
            existing.x = remote.x
            existing.y = remote.y
            existing.z = remote.z
            existing.yawRad = remote.yawRad
        } else {
            soldiers.add(
                SoldierEntity(
                    id = nextEntityId++,
                    isEnemy = false,
                    archetype = SoldierArchetype.LAN_REMOTE_PLAYER,
                    x = remote.x, y = remote.y, z = remote.z,
                    hp = 120f, maxHp = 120f, speed = 5f
                )
            )
        }
    }

    private fun createEnemy(arch: SoldierArchetype, x: Float, z: Float, hpMult: Float): SoldierEntity {
        val baseHp = when (arch) {
            SoldierArchetype.SCOUT -> 65f
            SoldierArchetype.RIFLEMAN -> 90f
            SoldierArchetype.HEAVY -> 165f
            SoldierArchetype.COMMANDER_BOSS -> 360f
            else -> 90f
        }
        val spd = when (arch) {
            SoldierArchetype.SCOUT -> 5.4f
            SoldierArchetype.HEAVY -> 3.0f
            SoldierArchetype.COMMANDER_BOSS -> 3.6f
            else -> 4.0f
        }
        val scale = when (arch) {
            SoldierArchetype.COMMANDER_BOSS -> 1.28f
            SoldierArchetype.HEAVY -> 1.12f
            else -> 1.0f
        }
        val finalHp = baseHp * hpMult
        return SoldierEntity(
            id = nextEntityId++,
            isEnemy = true,
            archetype = arch,
            x = x, y = 0f, z = z,
            hp = finalHp, maxHp = finalHp,
            speed = spd,
            scale = scale,
            fireCooldownSec = 0.6f + rng.nextFloat() * 0.9f
        )
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            if (p.kind != ParticleKind.TRACER) {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (p.kind == ParticleKind.SPARK) {
                    p.vy -= 14f * dt
                } else if (p.kind == ParticleKind.SMOKE) {
                    p.size += dt * 0.85f
                    p.vx *= 0.96f
                    p.vz *= 0.96f
                }
            }
        }
    }

    private fun updateDynamicLights(dt: Float) {
        val iter = dynamicLights.iterator()
        while (iter.hasNext()) {
            val l = iter.next()
            l.life -= dt
            if (l.life <= 0f) iter.remove()
        }
    }

    private fun emitAmbientMapSmoke(dt: Float) {
        ambientSmokeAccum += dt
        val interval = 0.25f / config.quality.particleMultiplier.coerceAtLeast(0.4f)
        if (ambientSmokeAccum >= interval && particles.size < 260) {
            ambientSmokeAccum = 0f
            // Ambient battlefield smoke plume in background
            particles.add(
                ParticleEntity(
                    kind = ParticleKind.SMOKE,
                    x = -18f + (rng.nextFloat() - 0.5f) * 1.5f,
                    y = 2.4f,
                    z = -17f + (rng.nextFloat() - 0.5f) * 1.5f,
                    vx = 0.4f,
                    vy = 1.6f + rng.nextFloat(),
                    vz = 0.2f,
                    life = 2.2f,
                    maxLife = 2.2f,
                    size = 1.6f,
                    r = 0.26f, g = 0.26f, b = 0.28f
                )
            )
        }
    }

    private fun spawnDynamicLight(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, life: Float) {
        if (dynamicLights.size >= config.quality.maxDynamicLights) {
            if (dynamicLights.isNotEmpty()) dynamicLights.removeAt(0)
        }
        if (config.quality.maxDynamicLights > 0) {
            dynamicLights.add(DynamicLight(x, y, z, r, g, b, life))
        }
    }

    private fun spawnMuzzleFlash(x: Float, y: Float, z: Float) {
        particles.add(
            ParticleEntity(
                kind = ParticleKind.MUZZLE,
                x = x, y = y, z = z,
                vx = 0f, vy = 0f, vz = 0f,
                life = 0.07f, maxLife = 0.07f,
                size = 0.65f,
                r = 1.0f, g = 0.82f, b = 0.35f
            )
        )
    }

    private fun spawnTracer(
        sx: Float, sy: Float, sz: Float,
        ex: Float, ey: Float, ez: Float,
        rgb: FloatArray
    ) {
        particles.add(
            ParticleEntity(
                kind = ParticleKind.TRACER,
                x = sx, y = sy, z = sz,
                vx = 0f, vy = 0f, vz = 0f,
                life = 0.09f, maxLife = 0.09f,
                size = 0.08f,
                r = rgb[0], g = rgb[1], b = rgb[2],
                endX = ex, endY = ey, endZ = ez
            )
        )
    }

    private fun spawnImpactSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float) {
        val count = (6 * config.quality.particleMultiplier).toInt().coerceAtLeast(2)
        repeat(count) {
            particles.add(
                ParticleEntity(
                    kind = ParticleKind.SPARK,
                    x = x, y = y, z = z,
                    vx = (rng.nextFloat() - 0.5f) * 6f,
                    vy = 1.5f + rng.nextFloat() * 4f,
                    vz = (rng.nextFloat() - 0.5f) * 6f,
                    life = 0.25f, maxLife = 0.25f,
                    size = 0.18f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun spawnDust(x: Float, y: Float, z: Float) {
        repeat(4) {
            particles.add(
                ParticleEntity(
                    kind = ParticleKind.SMOKE,
                    x = x + (rng.nextFloat() - 0.5f) * 0.5f,
                    y = y,
                    z = z + (rng.nextFloat() - 0.5f) * 0.5f,
                    vx = (rng.nextFloat() - 0.5f) * 2f,
                    vy = 0.7f,
                    vz = (rng.nextFloat() - 0.5f) * 2f,
                    life = 0.45f, maxLife = 0.45f,
                    size = 0.48f,
                    r = 0.55f, g = 0.52f, b = 0.46f
                )
            )
        }
    }

    private fun resolveObstacleCollision(
        oldX: Float, oldZ: Float,
        newX: Float, newZ: Float,
        radius: Float
    ): Pair<Float, Float> {
        val limit = scene.arenaHalfSize - 1.0f
        var rx = Math3D.clamp(newX, -limit, limit)
        var rz = Math3D.clamp(newZ, -limit, limit)

        for (box in scene.colliders) {
            if (box.containsXZ(rx, oldZ, radius)) rx = oldX
            if (box.containsXZ(rx, rz, radius)) rz = oldZ
        }
        return rx to rz
    }

    private fun hasLineOfSight(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float
    ): Boolean {
        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        val nx = dx / dist
        val ny = dy / dist
        val nz = dz / dist
        for (box in scene.colliders) {
            val t = Math3D.intersectRayAabb(ax, ay, az, nx, ny, nz, box, dist)
            if (t in 0.2f..(dist - 0.4f)) return false
        }
        return true
    }

    fun computeCameraPosition(): FloatArray {
        val dist = if (inputAiming) 2.55f else 4.35f
        val shoulderOffset = if (inputAiming) 0.72f else 0.56f
        val height = if (inputAiming) 1.72f else 2.05f

        val fwdX = sin(cameraYawRad) * cos(cameraPitchRad)
        val fwdY = -sin(cameraPitchRad)
        val fwdZ = -cos(cameraYawRad) * cos(cameraPitchRad)

        val rightX = cos(cameraYawRad)
        val rightZ = sin(cameraYawRad)

        val shakeX = if (cameraShake > 0f) (rng.nextFloat() - 0.5f) * cameraShake * 0.25f else 0f
        val shakeY = if (cameraShake > 0f) (rng.nextFloat() - 0.5f) * cameraShake * 0.25f else 0f

        val cx = playerX + rightX * shoulderOffset - fwdX * dist + shakeX
        val cy = max(0.65f, playerY + height - fwdY * dist + shakeY)
        val cz = playerZ + rightZ * shoulderOffset - fwdZ * dist
        return floatArrayOf(cx, cy, cz)
    }

    fun computeCameraLookTarget(camPos: FloatArray): FloatArray {
        val fwdX = sin(cameraYawRad) * cos(cameraPitchRad)
        val fwdY = -sin(cameraPitchRad)
        val fwdZ = -cos(cameraYawRad) * cos(cameraPitchRad)
        return floatArrayOf(camPos[0] + fwdX * 20f, camPos[1] + fwdY * 20f, camPos[2] + fwdZ * 20f)
    }

    private fun showBanner(text: String, duration: Float) {
        statusBanner = text
        statusBannerTimer = duration
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return a + diff * t.coerceIn(0f, 1f)
    }

    private fun publishHud() {
        val w = activeWeapon()
        val enemiesAlive = soldiers.count { !it.isDead && it.isEnemy }
        val objective = when (config.mode) {
            GameMode.STORY -> when {
                relayExists && !relayDestroyed -> "Détruire le Relais Ennemi & Vague $currentWave/$totalWaves"
                currentWave == totalWaves && config.mission?.hasBoss == true -> "Vaincre le Commandant & Forces ($enemiesAlive)"
                else -> "Éliminer la vague $currentWave/$totalWaves ($enemiesAlive restants)"
            }
            GameMode.SURVIVAL -> "Survivre à la vague $currentWave ($enemiesAlive hostiles)"
            GameMode.TRAINING -> "Entraînement libre — Cibles actives : $enemiesAlive"
            GameMode.MULTIPLAYER -> "Escarmouche : Alliés $allyKills / 20 — Ennemis $enemyTeamKills / 20"
        }

        // Radar blips rotated relative to player camera yaw
        val radarRange = 36f
        val cosY = cos(-cameraYawRad)
        val sinY = sin(-cameraYawRad)
        val blips = ArrayList<RadarBlip>(20)
        for (s in soldiers) {
            if (s.isDead) continue
            val dx = s.x - playerX
            val dz = s.z - playerZ
            val rx = (dx * cosY - dz * sinY) / radarRange
            val rz = (dx * sinY + dz * cosY) / radarRange
            val clampedLen = sqrt(rx * rx + rz * rz)
            val nx = if (clampedLen > 1f) rx / clampedLen else rx
            val nz = if (clampedLen > 1f) rz / clampedLen else rz
            val kind = when {
                !s.isEnemy -> RadarBlip.BlipKind.ALLY
                s.archetype == SoldierArchetype.COMMANDER_BOSS -> RadarBlip.BlipKind.BOSS
                else -> RadarBlip.BlipKind.ENEMY
            }
            blips.add(RadarBlip(nx, nz, kind))
        }
        if (relayExists && !relayDestroyed) {
            val dx = scene.relayPosition.first - playerX
            val dz = scene.relayPosition.second - playerZ
            val rx = ((dx * cosY - dz * sinY) / radarRange).coerceIn(-0.95f, 0.95f)
            val rz = ((dx * sinY + dz * cosY) / radarRange).coerceIn(-0.95f, 0.95f)
            blips.add(RadarBlip(rx, rz, RadarBlip.BlipKind.OBJECTIVE))
        }
        for (p in pickups) {
            if (p.collected) continue
            val dx = p.x - playerX
            val dz = p.z - playerZ
            val rx = ((dx * cosY - dz * sinY) / radarRange).coerceIn(-0.95f, 0.95f)
            val rz = ((dx * sinY + dz * cosY) / radarRange).coerceIn(-0.95f, 0.95f)
            blips.add(RadarBlip(rx, rz, RadarBlip.BlipKind.PICKUP))
        }

        val acc = if (shotsFired > 0) ((shotsHit.toFloat() / shotsFired) * 100f).toInt().coerceIn(0, 100) else 100
        val reloadNeeded = (w.reloadMs / 1000f).coerceAtLeast(0.1f)

        val earnedXp: Int
        val earnedCredits: Int
        val earnedStars: Int
        if (outcome == MatchOutcome.VICTORY) {
            earnedXp = (config.mission?.rewardXp ?: 140) + kills * 12 + headshots * 10
            earnedCredits = (config.mission?.rewardCredits ?: 180) + kills * 15
            earnedStars = when {
                hp >= maxHp * 0.65f && acc >= 35 -> 3
                hp >= maxHp * 0.30f -> 2
                else -> 1
            }
        } else {
            earnedXp = kills * 8
            earnedCredits = kills * 10
            earnedStars = 0
        }

        _hudState.value = GameHudState(
            hp = hp.toInt(),
            maxHp = maxHp.toInt(),
            armor = armor.toInt(),
            maxArmor = maxArmor.toInt(),
            stamina = stamina,
            ammoInMag = getCurrentMag(),
            magSize = w.magSize,
            reserveAmmo = if (config.mode == GameMode.TRAINING) 999 else getCurrentReserve(),
            grenades = grenades,
            activeWeapon = w,
            isAiming = inputAiming,
            isSprinting = inputSprinting && stamina > 0.05f,
            isReloading = isReloading,
            reloadProgress = if (isReloading) (reloadTimerSec / reloadNeeded).coerceIn(0f, 1f) else 0f,
            kills = kills,
            headshots = headshots,
            score = score,
            wave = currentWave,
            totalWaves = totalWaves,
            enemiesAlive = enemiesAlive,
            allyKills = allyKills,
            enemyTeamKills = enemyTeamKills,
            objectiveText = objective,
            relayHpPct = if (relayExists && !relayDestroyed) (relayHp / relayMaxHp).coerceIn(0f, 1f) else null,
            elapsedSeconds = elapsedTimeSec.toInt(),
            fpsEstimate = fpsEstimate,
            hitMarkerAlpha = hitMarkerAlpha,
            killConfirmAlpha = killConfirmAlpha,
            damageFlashAlpha = damageFlashAlpha,
            statusBanner = statusBanner,
            radarBlips = blips,
            outcome = outcome,
            earnedXp = earnedXp,
            earnedCredits = earnedCredits,
            earnedStars = earnedStars,
            accuracyPct = acc
        )
    }
}
