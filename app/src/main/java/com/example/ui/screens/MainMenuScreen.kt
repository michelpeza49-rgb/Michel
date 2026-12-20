package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.game.model.GameMode
import com.example.game.model.OperatorSpec
import com.example.game.model.WeaponSpec
import com.example.game.model.rankTitleForLevel
import com.example.game.model.xpRequiredForLevel
import com.example.ui.theme.AmberCommand
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    onPlayMissionOne: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onOpenArsenal: () -> Unit,
    onOpenOperators: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeOperator = OperatorSpec.fromId(profile.selectedOperatorId)
    val activeWeapon = WeaponSpec.fromId(profile.selectedWeaponId)
    val xpNeeded = xpRequiredForLevel(profile.level).coerceAtLeast(1)
    val xpProgress = (profile.xp.toFloat() / xpNeeded).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalObsidian)
    ) {
        // Hero battlefield key art with cinematic gradient scrim
        Image(
            painter = painterResource(id = R.drawable.img_hero_battlefield),
            contentDescription = stringResource(id = R.string.hero_image_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TacticalObsidian.copy(alpha = 0.45f),
                            TacticalObsidian.copy(alpha = 0.72f),
                            TacticalObsidian
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                // Top identity & rank bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_op_michel),
                            contentDescription = stringResource(id = R.string.operator_portrait_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(2.dp, AmberCommand, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "MICHEL WAR 3D",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${activeOperator.callsign} • ${rankTitleForLevel(profile.level)} (NV.${profile.level})",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                        }
                    }

                    Surface(
                        color = TacticalSurfaceElevated.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberCommand.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = AmberGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${profile.credits} CR",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGlow
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // XP Progress Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PROGRESSION GRADE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${profile.xp} / $xpNeeded XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AmberCommand,
                        trackColor = TacticalSurfaceElevated
                    )
                }

                Spacer(Modifier.height(22.dp))

                // Hero Mission 1 Launch Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = TacticalSurface.copy(alpha = 0.92f)
                    ),
                    border = BorderStroke(1.5.dp, AmberCommand.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = AmberCommand.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "OPÉRATION 01 • MISSION COMPLÈTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGlow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = activeWeapon.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalCyan
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Aube Rouge — Ville abandonnée",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Prenez le contrôle de MICHEL en vue 3D à la 3e personne. Éliminez 3 vagues ennemies, détruisez le relais de communication et vainquez le Commandant.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = onPlayMissionOne,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberCommand,
                                contentColor = TacticalObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("play_mission_one_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "JOUER MISSION 1 EN 3D",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Quick Loadout Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickSummaryChip(
                        title = "Opérateur",
                        value = activeOperator.callsign,
                        accent = activeOperator.badgeColor,
                        onClick = onOpenOperators,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_operator_btn")
                    )
                    QuickSummaryChip(
                        title = "Arme Principale",
                        value = activeWeapon.displayName,
                        accent = TacticalCyan,
                        onClick = onOpenArsenal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_arsenal_btn")
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "MODES DE JEU",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                // 2x2 Game Modes Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        title = "Mode Histoire",
                        subtitle = "5 missions & boss",
                        icon = Icons.Default.Explore,
                        accent = AmberCommand,
                        onClick = { onSelectMode(GameMode.STORY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_story_card")
                    )
                    ModeCard(
                        title = "Mode Survie",
                        subtitle = "Vagues infinies",
                        icon = Icons.Default.Shield,
                        accent = AlertCrimson,
                        onClick = { onSelectMode(GameMode.SURVIVAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_survival_card")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        title = "Entraînement",
                        subtitle = "Stand & munitions ∞",
                        icon = Icons.Default.TrackChanges,
                        accent = SignalEmerald,
                        onClick = { onSelectMode(GameMode.TRAINING) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_training_card")
                    )
                    ModeCard(
                        title = "Multijoueur",
                        subtitle = "Escarmouche & LAN",
                        icon = Icons.Default.Groups,
                        accent = TacticalCyan,
                        onClick = { onSelectMode(GameMode.MULTIPLAYER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_multiplayer_card")
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Career Stats Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = TacticalSurface),
                    border = BorderStroke(1.dp, TacticalBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge("ÉLIMINATIONS", "${profile.totalKills}", AmberGlow)
                        StatBadge("MISSIONS", "${profile.totalMissionsWon}", SignalEmerald)
                        StatBadge("RECORD SURVIE", "Vague ${profile.survivalBestWave}", TacticalCyan)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickSummaryChip(
    title: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = TacticalSurface,
        border = BorderStroke(1.dp, TacticalBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = title,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
