package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ArsenalScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionSelectScreen
import com.example.ui.screens.OperatorsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AmberCommand
import com.example.ui.theme.MichelWarTheme
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            MichelWarTheme {
                MichelWarApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavTabItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun MichelWarApp(viewModel: MainViewModel) {
    val route by viewModel.currentRoute.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val unlockedWeapons by viewModel.unlockedWeapons.collectAsStateWithLifecycle()
    val missionRecords by viewModel.missionRecords.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedMap by viewModel.selectedMap.collectAsStateWithLifecycle()
    val activeSimulation by viewModel.activeSimulation.collectAsStateWithLifecycle()
    val lanState by viewModel.lanState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.statusToast.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (route == AppRoute.IN_GAME && activeSimulation != null) {
        GamePlayScreen(
            simulation = activeSimulation!!,
            onMatchOutcome = { viewModel.onMatchOutcomeObserved(it) },
            onReplay = { viewModel.replayCurrentMatch() },
            onExitToMenu = { viewModel.exitGameToMenu() }
        )
        return
    }

    if (route != AppRoute.MAIN_MENU) {
        BackHandler {
            viewModel.navigateTo(AppRoute.MAIN_MENU)
        }
    }

    val navItems = remember {
        listOf(
            NavTabItem(AppRoute.MAIN_MENU, "Quartier", Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem(AppRoute.MISSIONS, "Missions", Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTabItem(AppRoute.ARSENAL, "Arsenal", Icons.Filled.Build, Icons.Outlined.Build),
            NavTabItem(AppRoute.OPERATORS, "Opérateurs", Icons.Filled.Person, Icons.Outlined.Person),
            NavTabItem(AppRoute.SETTINGS, "Options", Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = TacticalObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = TacticalSurface) {
                        navItems.forEach { item ->
                            val selected = route == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TacticalObsidian,
                                    selectedTextColor = AmberCommand,
                                    indicatorColor = AmberCommand,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${item.route.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = TacticalSurface) {
                        navItems.forEach { item ->
                            val selected = route == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TacticalObsidian,
                                    selectedTextColor = AmberCommand,
                                    indicatorColor = AmberCommand,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.route.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (route) {
                        AppRoute.MAIN_MENU -> MainMenuScreen(
                            profile = profile,
                            onPlayMissionOne = { viewModel.launchMissionOneNow() },
                            onSelectMode = { viewModel.selectModeAndOpenMissions(it) },
                            onOpenArsenal = { viewModel.navigateTo(AppRoute.ARSENAL) },
                            onOpenOperators = { viewModel.navigateTo(AppRoute.OPERATORS) }
                        )
                        AppRoute.MISSIONS -> MissionSelectScreen(
                            selectedMode = selectedMode,
                            selectedMap = selectedMap,
                            profile = profile,
                            missionRecords = missionRecords,
                            lanState = lanState,
                            localIp = remember { viewModel.lanManager.getLocalIpAddress() },
                            onSelectMode = { viewModel.selectModeAndOpenMissions(it) },
                            onSelectMap = { viewModel.selectMap(it) },
                            onStartMission = { m -> viewModel.startGame(com.example.game.model.GameMode.STORY, m.map, m) },
                            onStartModeOnMap = { mode, map, useLan -> viewModel.startGame(mode, map, null, useLan) },
                            onHostLan = { viewModel.lanManager.startHost() },
                            onJoinLan = { ip -> viewModel.lanManager.connectToHost(ip) }
                        )
                        AppRoute.ARSENAL -> ArsenalScreen(
                            profile = profile,
                            unlockedWeaponIds = unlockedWeapons,
                            onWeaponAction = { viewModel.onWeaponAction(it) }
                        )
                        AppRoute.OPERATORS -> OperatorsScreen(
                            profile = profile,
                            onSelectOperator = { viewModel.selectOperator(it) }
                        )
                        AppRoute.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onSetGraphicsQuality = { viewModel.setGraphicsQuality(it) },
                            onSetAimSensitivity = { viewModel.setAimSensitivity(it) },
                            onSetMusicEnabled = { viewModel.setMusicEnabled(it) },
                            onSetSfxEnabled = { viewModel.setSfxEnabled(it) },
                            onSetMusicVolume = { viewModel.setMusicVolume(it) },
                            onSetSfxVolume = { viewModel.setSfxVolume(it) }
                        )
                        AppRoute.IN_GAME -> {}
                    }
                }
            }
        }
    }
}
