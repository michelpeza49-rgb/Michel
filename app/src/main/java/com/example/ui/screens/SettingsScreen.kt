package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.AmberCommand
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    onSetAimSensitivity: (Float) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 720.dp)) {
            Text("OPTIONS & OPTIMISATION", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text("Adaptez la qualité 3D à la puissance de votre téléphone Android", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(14.dp))

            // Graphics Quality Section
            Card(
                colors = CardDefaults.cardColors(containerColor = TacticalSurface),
                border = BorderStroke(1.dp, TacticalBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("MODE GRAPHIQUE 3D", style = MaterialTheme.typography.titleMedium, color = AmberCommand)
                    Spacer(Modifier.height(8.dp))

                    GraphicsQuality.entries.forEach { q ->
                        val selected = settings.graphicsQuality == q
                        Card(
                            onClick = { onSetGraphicsQuality(q) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) TacticalSurfaceElevated else TacticalObsidian
                            ),
                            border = BorderStroke(1.dp, if (selected) AmberCommand else TacticalBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("quality_${q.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSetGraphicsQuality(q) },
                                    colors = RadioButtonDefaults.colors(selectedColor = AmberCommand)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(q.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Controls Sensitivity
            Card(
                colors = CardDefaults.cardColors(containerColor = TacticalSurface),
                border = BorderStroke(1.dp, TacticalBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SENSIBILITÉ CAMÉRA", style = MaterialTheme.typography.titleMedium, color = TacticalCyan)
                        Text("${(settings.aimSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    Slider(
                        value = settings.aimSensitivity,
                        onValueChange = onSetAimSensitivity,
                        valueRange = 0.4f..2.2f,
                        colors = SliderDefaults.colors(thumbColor = TacticalCyan, activeTrackColor = TacticalCyan)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Audio Controls
            Card(
                colors = CardDefaults.cardColors(containerColor = TacticalSurface),
                border = BorderStroke(1.dp, TacticalBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("MUSIQUE & EFFETS SONORES", style = MaterialTheme.typography.titleMedium, color = SignalEmerald)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Musique de combat", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Switch(
                            checked = settings.musicEnabled,
                            onCheckedChange = onSetMusicEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = SignalEmerald),
                            modifier = Modifier.testTag("switch_music")
                        )
                    }
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = onSetMusicVolume,
                        enabled = settings.musicEnabled,
                        colors = SliderDefaults.colors(thumbColor = SignalEmerald, activeTrackColor = SignalEmerald)
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Effets sonores (tirs, explosions)", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Switch(
                            checked = settings.sfxEnabled,
                            onCheckedChange = onSetSfxEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = SignalEmerald),
                            modifier = Modifier.testTag("switch_sfx")
                        )
                    }
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = onSetSfxVolume,
                        enabled = settings.sfxEnabled,
                        colors = SliderDefaults.colors(thumbColor = SignalEmerald, activeTrackColor = SignalEmerald)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
