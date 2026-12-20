package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.BattleSimulation
import com.example.game.engine.WarGLSurfaceView
import com.example.game.model.GameHudState
import com.example.game.model.GameMode
import com.example.game.model.MatchOutcome
import com.example.game.model.RadarBlip
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberCommand
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sqrt

@Composable
fun GamePlayScreen(
    simulation: BattleSimulation,
    onMatchOutcome: (MatchOutcome) -> Unit,
    onReplay: () -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud by simulation.hudState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember(simulation) {
        WarGLSurfaceView(context, simulation, simulation.config.quality)
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    if (simulation.outcome == MatchOutcome.PLAYING) {
                        simulation.setPaused(true)
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    LaunchedEffect(hud.outcome) {
        if (hud.outcome == MatchOutcome.VICTORY || hud.outcome == MatchOutcome.DEFEAT) {
            onMatchOutcome(hud.outcome)
        }
    }

    BackHandler {
        when (hud.outcome) {
            MatchOutcome.PLAYING -> simulation.setPaused(true)
            MatchOutcome.PAUSED -> simulation.setPaused(false)
            MatchOutcome.VICTORY, MatchOutcome.DEFEAT -> onExitToMenu()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        // 1. Live 3D OpenGL Viewport
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Full-screen Touch Look Area (Right/Upper region drag rotates camera smoothly)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(simulation) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastPos = down.position
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed) {
                                val dx = change.position.x - lastPos.x
                                val dy = change.position.y - lastPos.y
                                lastPos = change.position
                                simulation.addCameraLook(dx, dy)
                            }
                        } while (event.changes.any { it.id == down.id && it.pressed })
                    }
                }
        )

        // 3. Damage Vignette Flash
        if (hud.damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                AlertCrimson.copy(alpha = (hud.damageFlashAlpha * 0.45f).coerceIn(0f, 0.5f))
                            )
                        )
                    )
            )
        }

        // 4. Center Crosshair & Hitmarker
        CrosshairOverlay(
            isAiming = hud.isAiming,
            hitMarkerAlpha = hud.hitMarkerAlpha,
            killConfirmAlpha = hud.killConfirmAlpha,
            modifier = Modifier.align(Alignment.Center)
        )

        // 5. Top Tactical HUD (Radar, Objectives, Score, Pause)
        TopTacticalHud(
            hud = hud,
            mode = simulation.config.mode,
            isLan = simulation.config.isLanMultiplayer,
            onPause = { simulation.setPaused(true) },
            onFinishTraining = { simulation.finishTraining() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        // 6. Mid-Screen Tactical Banner
        if (hud.statusBanner.isNotBlank()) {
            Surface(
                color = TacticalObsidian.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, AmberCommand),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 104.dp)
            ) {
                Text(
                    text = hud.statusBanner,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGlow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 7. Bottom Left: Vitals + Virtual Joystick
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            VitalsCard(hud = hud)
            Spacer(Modifier.height(10.dp))
            VirtualJoystick(
                onMove = { mx, my ->
                    simulation.inputMoveX = mx
                    simulation.inputMoveY = my
                }
            )
        }

        // 8. Bottom Right: Ammo Readout + Ergonomic Action Buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 14.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            AmmoCard(
                hud = hud,
                onSwitchWeapon = { simulation.requestWeaponSwitch() }
            )
            Spacer(Modifier.height(10.dp))

            // Secondary Row: Sprint / Aim / Jump
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TacticalToggleButton(
                    label = "COURIR",
                    active = hud.isSprinting,
                    accent = SignalEmerald,
                    onClick = { simulation.inputSprinting = !simulation.inputSprinting },
                    modifier = Modifier.testTag("btn_sprint")
                )
                TacticalToggleButton(
                    label = "VISER",
                    active = hud.isAiming,
                    accent = TacticalCyan,
                    onClick = { simulation.inputAiming = !simulation.inputAiming },
                    modifier = Modifier.testTag("btn_aim")
                )
                TacticalTapButton(
                    label = "SAUTER",
                    accent = AmberGlow,
                    onClick = { simulation.requestJump() },
                    modifier = Modifier.testTag("btn_jump")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Primary Row: Grenade / Reload / Hold-to-Fire
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TacticalTapButton(
                    label = "GREN (${hud.grenades})",
                    accent = AlertCrimson,
                    onClick = { simulation.requestGrenade() },
                    modifier = Modifier.testTag("btn_grenade")
                )
                TacticalTapButton(
                    label = "RECH.",
                    accent = TextPrimary,
                    onClick = { simulation.requestReload() },
                    modifier = Modifier.testTag("btn_reload")
                )
                FireHoldButton(
                    onFiringChanged = { firing -> simulation.inputFiring = firing },
                    modifier = Modifier.testTag("btn_fire")
                )
            }
        }

        // 9. Pause / Victory / Defeat Modals
        when (hud.outcome) {
            MatchOutcome.PAUSED -> PauseOverlay(
                mapName = simulation.scene.map.displayName,
                qualityLabel = simulation.config.quality.label,
                onResume = { simulation.setPaused(false) },
                onRestart = onReplay,
                onExit = onExitToMenu
            )
            MatchOutcome.VICTORY, MatchOutcome.DEFEAT -> MatchOutcomeModal(
                hud = hud,
                isVictory = hud.outcome == MatchOutcome.VICTORY,
                onReplay = onReplay,
                onExit = onExitToMenu
            )
            MatchOutcome.PLAYING -> {}
        }
    }
}

@Composable
private fun TopTacticalHud(
    hud: GameHudState,
    mode: GameMode,
    isLan: Boolean,
    onPause: () -> Unit,
    onFinishTraining: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Mini-Radar + FPS
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MiniRadar(blips = hud.radarBlips)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${hud.fpsEstimate} FPS",
                style = MaterialTheme.typography.labelSmall,
                color = SignalEmerald
            )
        }

        Spacer(Modifier.width(8.dp))

        // Objective Bar
        Surface(
            color = TacticalObsidian.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, TacticalBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLan) {
                        Icon(Icons.Default.Wifi, contentDescription = "LAN", tint = TacticalCyan, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = hud.objectiveText,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow,
                        textAlign = TextAlign.Center
                    )
                }
                if (hud.relayHpPct != null) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { hud.relayHpPct },
                        color = AlertCrimson,
                        trackColor = TacticalSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Score + Pause
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = TacticalObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, TacticalBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("${hud.kills} ELIM", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("${hud.score} PTS", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    }
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TacticalObsidian.copy(alpha = 0.82f))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                        .testTag("btn_pause")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = TextPrimary)
                }
            }
            if (mode == GameMode.TRAINING) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    onClick = onFinishTraining,
                    color = SignalEmerald,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_finish_training")
                ) {
                    Text(
                        text = "TERMINER",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalObsidian,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniRadar(blips: List<RadarBlip>) {
    Canvas(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(TacticalObsidian.copy(alpha = 0.82f))
            .border(1.5.dp, TacticalCyan.copy(alpha = 0.6f), CircleShape)
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.width * 0.45f

        drawCircle(
            color = TacticalCyan.copy(alpha = 0.18f),
            radius = r * 0.55f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f)
        )
        // Player FOV cone pointing UP
        val conePath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - r * 0.45f, cy - r * 0.85f)
            lineTo(cx + r * 0.45f, cy - r * 0.85f)
            close()
        }
        drawPath(conePath, color = TacticalCyan.copy(alpha = 0.14f))

        // Blips
        for (b in blips) {
            val bx = cx + b.normX * r
            val by = cy + b.normZ * r
            val color = when (b.kind) {
                RadarBlip.BlipKind.ENEMY -> AlertCrimson
                RadarBlip.BlipKind.BOSS -> AmberGlow
                RadarBlip.BlipKind.ALLY -> TacticalCyan
                RadarBlip.BlipKind.OBJECTIVE -> AmberCommand
                RadarBlip.BlipKind.PICKUP -> SignalEmerald
            }
            val rad = if (b.kind == RadarBlip.BlipKind.BOSS || b.kind == RadarBlip.BlipKind.OBJECTIVE) 5.5f else 4.0f
            drawCircle(color = color, radius = rad, center = Offset(bx, by))
        }
        // Center player arrow
        drawCircle(color = Color.White, radius = 4.5f, center = Offset(cx, cy))
    }
}

@Composable
private fun CrosshairOverlay(
    isAiming: Boolean,
    hitMarkerAlpha: Float,
    killConfirmAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(64.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val gap = if (isAiming) 5f else 11f
        val len = if (isAiming) 11f else 14f
        val chColor = if (isAiming) TacticalCyan else Color.White.copy(alpha = 0.9f)

        drawLine(chColor, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 2.5f)
        drawLine(chColor, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 2.5f)
        drawLine(chColor, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 2.5f)
        drawLine(chColor, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 2.5f)
        drawCircle(chColor, radius = 2.2f, center = Offset(cx, cy))

        if (hitMarkerAlpha > 0.02f) {
            val hmColor = if (killConfirmAlpha > 0.1f) AlertCrimson else AmberGlow
            val d1 = 7f
            val d2 = 16f
            drawLine(hmColor.copy(alpha = hitMarkerAlpha), Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(hmColor.copy(alpha = hitMarkerAlpha), Offset(cx + d1, cy - d1), Offset(cx + d2, cy - d2), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(hmColor.copy(alpha = hitMarkerAlpha), Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(hmColor.copy(alpha = hitMarkerAlpha), Offset(cx + d1, cy + d1), Offset(cx + d2, cy + d2), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun VitalsCard(hud: GameHudState) {
    Surface(
        color = TacticalObsidian.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, TacticalBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.width(156.dp).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SANTÉ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${hud.hp}/${hud.maxHp}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
            LinearProgressIndicator(
                progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = if (hud.hp < hud.maxHp * 0.3f) AlertCrimson else SignalEmerald,
                trackColor = TacticalSurface,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ARMURE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${hud.armor}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
            }
            LinearProgressIndicator(
                progress = { (hud.armor.toFloat() / hud.maxArmor.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = TacticalCyan,
                trackColor = TacticalSurface,
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { hud.stamina },
                color = AmberGlow,
                trackColor = TacticalSurface,
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun AmmoCard(
    hud: GameHudState,
    onSwitchWeapon: () -> Unit
) {
    Surface(
        onClick = onSwitchWeapon,
        color = TacticalObsidian.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, AmberCommand.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("btn_switch_weapon")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SwapHoriz, contentDescription = "Changer d'arme", tint = AmberGlow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(hud.activeWeapon.displayName, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
            if (hud.isReloading) {
                Spacer(Modifier.height(4.dp))
                Text("RECHARGEMENT…", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                LinearProgressIndicator(
                    progress = { hud.reloadProgress },
                    color = TacticalCyan,
                    trackColor = TacticalSurface,
                    modifier = Modifier.width(120.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                )
            } else {
                Text(
                    text = "${hud.ammoInMag} / ${if (hud.reserveAmmo >= 999) "∞" else hud.reserveAmmo}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (hud.ammoInMag <= 5) AlertCrimson else TextPrimary
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit
) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(134.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.38f
                val centerX = size.width * 0.5f
                val centerY = size.height * 0.5f
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed) {
                            change.consume()
                            val dx = change.position.x - centerX
                            val dy = change.position.y - centerY
                            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
                            val clamped = dist.coerceAtMost(maxRadius)
                            val nx = (dx / dist) * (clamped / maxRadius)
                            val ny = (dy / dist) * (clamped / maxRadius)
                            knobX = nx
                            knobY = ny
                            // Invert screen Y so UP is positive forward movement
                            onMove(nx, -ny)
                        }
                    } while (event.changes.any { it.id == down.id && it.pressed })
                    knobX = 0f
                    knobY = 0f
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val outerR = size.width * 0.45f
            val maxMove = size.width * 0.36f

            drawCircle(
                color = TacticalObsidian.copy(alpha = 0.55f),
                radius = outerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = AmberCommand.copy(alpha = 0.55f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = AmberGlow.copy(alpha = 0.85f),
                radius = size.width * 0.19f,
                center = Offset(cx + knobX * maxMove, cy + knobY * maxMove)
            )
        }
    }
}

@Composable
private fun FireHoldButton(
    onFiringChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        color = if (pressed) AlertCrimson else AmberCommand.copy(alpha = 0.92f),
        shape = CircleShape,
        border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.8f)),
        modifier = modifier
            .size(76.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pressed = true
                    onFiringChanged(true)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { if (it.id == down.id) it.consume() }
                    } while (event.changes.any { it.id == down.id && it.pressed })
                    pressed = false
                    onFiringChanged(false)
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.CenterFocusStrong, contentDescription = "Tirer", tint = TacticalObsidian, modifier = Modifier.size(26.dp))
            Text("TIRER", style = MaterialTheme.typography.labelSmall, color = TacticalObsidian, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TacticalToggleButton(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (active) accent else TacticalObsidian.copy(alpha = 0.80f),
        border = BorderStroke(1.5.dp, accent),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) TacticalObsidian else accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TacticalTapButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = TacticalObsidian.copy(alpha = 0.82f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PauseOverlay(
    mapName: String,
    qualityLabel: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = TacticalSurface),
            border = BorderStroke(1.5.dp, AmberCommand),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(320.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PAUSE TACTIQUE", style = MaterialTheme.typography.headlineMedium, color = AmberGlow)
                Text("$mapName • Qualité : $qualityLabel", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberCommand, contentColor = TacticalObsidian),
                    modifier = Modifier.fillMaxWidth().testTag("pause_resume_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("REPRENDRE", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, TacticalCyan),
                    modifier = Modifier.fillMaxWidth().testTag("pause_restart_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = TacticalCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("RECOMMENCER", color = TacticalCyan)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, AlertCrimson),
                    modifier = Modifier.fillMaxWidth().testTag("pause_exit_btn")
                ) {
                    Text("QUITTER AU MENU", color = AlertCrimson)
                }
            }
        }
    }
}

@Composable
private fun MatchOutcomeModal(
    hud: GameHudState,
    isVictory: Boolean,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = TacticalSurface),
            border = BorderStroke(2.dp, if (isVictory) SignalEmerald else AlertCrimson),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.width(340.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isVictory) "MISSION ACCOMPLIE" else "SOLDAT À TERRE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isVictory) SignalEmerald else AlertCrimson
                )
                Spacer(Modifier.height(8.dp))

                if (isVictory) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (hud.earnedStars > idx) AmberGlow else TacticalBorder,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                OutcomeStatRow("Éliminations", "${hud.kills} (${hud.headshots} tirs tête)")
                OutcomeStatRow("Précision", "${hud.accuracyPct}%")
                OutcomeStatRow("Score", "${hud.score} PTS")
                OutcomeStatRow("Récompenses", "+${hud.earnedXp} XP  •  +${hud.earnedCredits} CR")

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onReplay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVictory) SignalEmerald else AmberCommand,
                        contentColor = TacticalObsidian
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("outcome_replay_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("REJOUER", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, TextSecondary),
                    modifier = Modifier.fillMaxWidth().testTag("outcome_menu_btn")
                ) {
                    Text("MENU PRINCIPAL", color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun OutcomeStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}
