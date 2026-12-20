package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MissionRecordEntity
import com.example.data.local.PlayerProfileEntity
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MissionCatalog
import com.example.game.model.MissionSpec
import com.example.game.network.RemoteLanPlayerState
import com.example.ui.theme.AmberCommand
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MissionSelectScreen(
    selectedMode: GameMode,
    selectedMap: GameMap,
    profile: PlayerProfileEntity,
    missionRecords: Map<Int, MissionRecordEntity>,
    lanState: RemoteLanPlayerState,
    localIp: String,
    onSelectMode: (GameMode) -> Unit,
    onSelectMap: (GameMap) -> Unit,
    onStartMission: (MissionSpec) -> Unit,
    onStartModeOnMap: (GameMode, GameMap, Boolean) -> Unit,
    onHostLan: () -> Unit,
    onJoinLan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var hostIpInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 760.dp)) {
            Text(
                text = "DÉPLOIEMENT & CARTES",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = selectedMode.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(10.dp))

            // Mode filter chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = when (mode) {
                                    GameMode.STORY -> "Histoire"
                                    GameMode.SURVIVAL -> "Survie"
                                    GameMode.TRAINING -> "Entraînement"
                                    GameMode.MULTIPLAYER -> "Multi"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberCommand,
                            selectedLabelColor = TacticalObsidian,
                            containerColor = TacticalSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("tab_mode_${mode.id}")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (selectedMode == GameMode.STORY) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(MissionCatalog.missions, key = { it.id }) { mission ->
                        val record = missionRecords[mission.id]
                        val unlocked = profile.level >= mission.requiredLevel || mission.id == 1
                        MissionCard(
                            mission = mission,
                            record = record,
                            unlocked = unlocked,
                            onDeploy = { onStartMission(mission) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (selectedMode == GameMode.MULTIPLAYER) {
                        item {
                            LanMultiplayerPanel(
                                localIp = localIp,
                                lanState = lanState,
                                hostIpInput = hostIpInput,
                                onHostIpChanged = { hostIpInput = it },
                                onHostLan = onHostLan,
                                onJoinLan = { onJoinLan(hostIpInput) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "CHOISIR UNE CARTE 3D",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }

                    items(GameMap.entries) { map ->
                        val isSelected = map == selectedMap
                        MapCard(
                            map = map,
                            selected = isSelected,
                            onSelect = { onSelectMap(map) }
                        )
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onStartModeOnMap(selectedMode, selectedMap, lanState.connected)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberCommand,
                                contentColor = TacticalObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("launch_selected_mode_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (selectedMode) {
                                    GameMode.SURVIVAL -> "LANCER SURVIE • ${selectedMap.displayName.uppercase()}"
                                    GameMode.TRAINING -> "LANCER ENTRAÎNEMENT • ${selectedMap.displayName.uppercase()}"
                                    GameMode.MULTIPLAYER -> if (lanState.connected) {
                                        "LANCER PARTIE LAN • ${selectedMap.displayName.uppercase()}"
                                    } else {
                                        "LANCER ESCARMOUCHE 4v4 • ${selectedMap.displayName.uppercase()}"
                                    }
                                    GameMode.STORY -> "LANCER"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: MissionSpec,
    record: MissionRecordEntity?,
    unlocked: Boolean,
    onDeploy: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) mission.map.accentColor.copy(alpha = 0.6f) else TacticalBorder
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = mission.map.accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${mission.codeName} • ${mission.map.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mission.map.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Earned stars
                Row {
                    repeat(3) { idx ->
                        val earned = (record?.stars ?: 0) > idx
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (earned) AmberGlow else TacticalBorder,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = mission.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = mission.briefing,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Objectif : ${mission.objectiveSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = SignalEmerald
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+${mission.rewardXp} XP  •  +${mission.rewardCredits} CR",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGlow
                )

                Button(
                    onClick = onDeploy,
                    enabled = unlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberCommand,
                        contentColor = TacticalObsidian
                    ),
                    modifier = Modifier.testTag("deploy_mission_${mission.id}")
                ) {
                    if (unlocked) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("DÉPLOYER", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("NIV. ${mission.requiredLevel}")
                    }
                }
            }
        }
    }
}

@Composable
private fun MapCard(
    map: GameMap,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        onClick = onSelect,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TacticalSurfaceElevated else TacticalSurface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) map.accentColor else TacticalBorder
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_card_${map.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = map.accentColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Map, contentDescription = map.displayName, tint = map.accentColor)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = map.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(text = map.subtitle, style = MaterialTheme.typography.labelSmall, color = map.accentColor)
                Spacer(Modifier.height(2.dp))
                Text(text = map.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun LanMultiplayerPanel(
    localIp: String,
    lanState: RemoteLanPlayerState,
    hostIpInput: String,
    onHostIpChanged: (String) -> Unit,
    onHostLan: () -> Unit,
    onJoinLan: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = TacticalCyan)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "MULTIJOUEUR RÉSEAU WI-FI (LAN) & ESCARMOUCHE 4v4",
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalCyan
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Mon IP locale : $localIp • Statut : ${lanState.statusMessage}",
                style = MaterialTheme.typography.labelSmall,
                color = if (lanState.connected) SignalEmerald else TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Jouez immédiatement en Escarmouche 4v4 avec escouade IA, ou connectez deux téléphones sur le même Wi-Fi ci-dessous (serveur Cloud désactivé sans Firebase).",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onHostLan,
                    border = BorderStroke(1.dp, TacticalCyan),
                    modifier = Modifier.testTag("lan_host_btn")
                ) {
                    Text("HÉBERGER", color = TacticalCyan)
                }
                OutlinedTextField(
                    value = hostIpInput,
                    onValueChange = onHostIpChanged,
                    placeholder = { Text("IP Hôte (ex: 192.168.1.25)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onJoinLan,
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = TacticalObsidian),
                    modifier = Modifier.testTag("lan_join_btn")
                ) {
                    Text("REJOINDRE")
                }
            }
        }
    }
}
