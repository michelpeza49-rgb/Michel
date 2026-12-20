package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GameRepository
import com.example.data.local.GameSettings
import com.example.data.local.MissionRecordEntity
import com.example.data.local.PlayerProfileEntity
import com.example.game.audio.TacticalAudioEngine
import com.example.game.engine.BattleSimulation
import com.example.game.engine.MapGenerator
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.GameSessionConfig
import com.example.game.model.GraphicsQuality
import com.example.game.model.MatchOutcome
import com.example.game.model.MissionCatalog
import com.example.game.model.MissionSpec
import com.example.game.model.OperatorSpec
import com.example.game.model.WeaponSpec
import com.example.game.network.LanMultiplayerManager
import com.example.game.network.RemoteLanPlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppRoute {
    MAIN_MENU,
    MISSIONS,
    ARSENAL,
    OPERATORS,
    SETTINGS,
    IN_GAME
}

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    val audioEngine = TacticalAudioEngine()
    val lanManager = LanMultiplayerManager()

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val unlockedWeapons: StateFlow<Set<String>> = repository.unlockedWeaponsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), setOf(WeaponSpec.M4_VALKYRIE.id, WeaponSpec.KR9_VIPER.id))

    val missionRecords: StateFlow<Map<Int, MissionRecordEntity>> = repository.missionRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val settings: StateFlow<GameSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val lanState: StateFlow<RemoteLanPlayerState> = lanManager.remoteState

    private val _currentRoute = MutableStateFlow(AppRoute.MAIN_MENU)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.STORY)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedMap = MutableStateFlow(GameMap.ABANDONED_CITY)
    val selectedMap: StateFlow<GameMap> = _selectedMap.asStateFlow()

    private val _activeSimulation = MutableStateFlow<BattleSimulation?>(null)
    val activeSimulation: StateFlow<BattleSimulation?> = _activeSimulation.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private var rewardsRecordedForMatch = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            settings.collect { s ->
                audioEngine.updateSettings(s.musicEnabled, s.sfxEnabled, s.musicVolume, s.sfxVolume)
            }
        }
    }

    fun navigateTo(route: AppRoute) {
        _currentRoute.value = route
    }

    fun selectModeAndOpenMissions(mode: GameMode) {
        _selectedMode.value = mode
        _currentRoute.value = AppRoute.MISSIONS
    }

    fun selectMap(map: GameMap) {
        _selectedMap.value = map
    }

    fun launchMissionOneNow() {
        val m1 = MissionCatalog.missions.first()
        startGame(mode = GameMode.STORY, map = m1.map, mission = m1)
    }

    fun startGame(
        mode: GameMode,
        map: GameMap,
        mission: MissionSpec? = null,
        useLan: Boolean = false
    ) {
        val currentProfile = profile.value
        val currentSettings = settings.value
        val op = OperatorSpec.fromId(currentProfile.selectedOperatorId)
        val primary = WeaponSpec.fromId(currentProfile.selectedWeaponId)
        val secondary = if (primary == WeaponSpec.KR9_VIPER) WeaponSpec.M4_VALKYRIE else WeaponSpec.KR9_VIPER

        val config = GameSessionConfig(
            mode = mode,
            map = map,
            mission = mission,
            operator = op,
            primaryWeapon = primary,
            secondaryWeapon = secondary,
            quality = currentSettings.graphicsQuality,
            aimSensitivity = currentSettings.aimSensitivity,
            isLanMultiplayer = useLan || lanState.value.connected,
            lanStatusText = lanState.value.statusMessage
        )

        viewModelScope.launch(Dispatchers.Default) {
            val scene = MapGenerator.generate(map)
            val sim = BattleSimulation(
                config = config,
                scene = scene,
                audio = audioEngine,
                lanManager = if (config.isLanMultiplayer) lanManager else null
            )
            rewardsRecordedForMatch = false
            _activeSimulation.value = sim
            _currentRoute.value = AppRoute.IN_GAME
            audioEngine.startCombatMusic()
        }
    }

    fun onMatchOutcomeObserved(outcome: MatchOutcome) {
        val sim = _activeSimulation.value ?: return
        if ((outcome == MatchOutcome.VICTORY || outcome == MatchOutcome.DEFEAT) && !rewardsRecordedForMatch) {
            rewardsRecordedForMatch = true
            val hud = sim.hudState.value
            viewModelScope.launch {
                repository.recordMatchResult(
                    mode = sim.config.mode,
                    missionId = sim.config.mission?.id,
                    victory = outcome == MatchOutcome.VICTORY,
                    kills = hud.kills,
                    score = hud.score,
                    waveReached = hud.wave,
                    earnedXp = hud.earnedXp,
                    earnedCredits = hud.earnedCredits,
                    earnedStars = hud.earnedStars
                )
            }
        }
    }

    fun replayCurrentMatch() {
        val sim = _activeSimulation.value ?: return
        rewardsRecordedForMatch = false
        sim.resetMatch()
        audioEngine.startCombatMusic()
    }

    fun exitGameToMenu(target: AppRoute = AppRoute.MAIN_MENU) {
        audioEngine.stopMusic()
        _activeSimulation.value = null
        _currentRoute.value = target
    }

    fun selectOperator(op: OperatorSpec) {
        viewModelScope.launch {
            if (profile.value.level >= op.unlockLevel) {
                repository.selectOperator(op)
                _statusToast.value = "${op.callsign} sélectionné"
            } else {
                _statusToast.value = "Niveau ${op.unlockLevel} requis pour ${op.callsign}"
            }
        }
    }

    fun onWeaponAction(weapon: WeaponSpec) {
        viewModelScope.launch {
            if (weapon.id in unlockedWeapons.value) {
                repository.equipWeapon(weapon)
                _statusToast.value = "${weapon.displayName} équipé"
            } else {
                val ok = repository.unlockAndEquipWeapon(weapon)
                _statusToast.value = if (ok) {
                    "${weapon.displayName} débloqué et équipé !"
                } else {
                    "Crédits insuffisants (${weapon.unlockCost} requis)"
                }
            }
        }
    }

    fun clearToast() {
        _statusToast.value = null
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { repository.updateGraphicsQuality(quality) }
    }

    fun setAimSensitivity(v: Float) {
        viewModelScope.launch { repository.updateAimSensitivity(v) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateMusicEnabled(enabled) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateSfxEnabled(enabled) }
    }

    fun setMusicVolume(v: Float) {
        viewModelScope.launch { repository.updateMusicVolume(v) }
    }

    fun setSfxVolume(v: Float) {
        viewModelScope.launch { repository.updateSfxVolume(v) }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
        lanManager.stop()
    }
}
