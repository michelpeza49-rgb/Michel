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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.game.model.OperatorSpec
import com.example.game.model.WeaponSpec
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
fun ArsenalScreen(
    profile: PlayerProfileEntity,
    unlockedWeaponIds: Set<String>,
    onWeaponAction: (WeaponSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 760.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ARSENAL TACTIQUE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Armes fictives débloquables par Crédits", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Surface(
                    color = TacticalSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AmberCommand.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${profile.credits} CR", style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(WeaponSpec.entries, key = { it.id }) { weapon ->
                    val unlocked = weapon.id in unlockedWeaponIds
                    val equipped = profile.selectedWeaponId == weapon.id
                    val accent = Color(weapon.accentRgb[0], weapon.accentRgb[1], weapon.accentRgb[2])

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (equipped) TacticalSurfaceElevated else TacticalSurface
                        ),
                        border = BorderStroke(
                            width = if (equipped) 2.dp else 1.dp,
                            color = if (equipped) accent else TacticalBorder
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
                                Column {
                                    Text(weapon.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                                    Text(weapon.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                }
                                Button(
                                    onClick = { onWeaponAction(weapon) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            equipped -> SignalEmerald
                                            unlocked -> TacticalCyan
                                            else -> AmberCommand
                                        },
                                        contentColor = TacticalObsidian
                                    ),
                                    modifier = Modifier.testTag("weapon_action_${weapon.id}")
                                ) {
                                    when {
                                        equipped -> {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ÉQUIPÉ", fontWeight = FontWeight.Bold)
                                        }
                                        unlocked -> Text("ÉQUIPER", fontWeight = FontWeight.Bold)
                                        else -> Text("${weapon.unlockCost} CR", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(weapon.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(10.dp))

                            WeaponStatRow("DÉGÂTS", (weapon.damage * weapon.pelletCount) / 110f, accent)
                            WeaponStatRow("CADENCE", (1f - (weapon.fireRateMs / 750f)).coerceIn(0.15f, 1f), TacticalCyan)
                            WeaponStatRow("PORTÉE", (weapon.range / 140f).coerceIn(0.15f, 1f), SignalEmerald)
                            Text(
                                text = "Chargeur : ${weapon.magSize}  •  Réserve : ${weapon.reserveAmmo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponStatRow(label: String, progress: Float, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(72.dp)
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.05f, 1f) },
            color = color,
            trackColor = TacticalObsidian,
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun OperatorsScreen(
    profile: PlayerProfileEntity,
    onSelectOperator: (OperatorSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 760.dp)) {
            Text("OPÉRATEURS & PERSONNAGES", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text("Chaque soldat dispose de son propre équipement 3D et bonus tactique", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(OperatorSpec.entries, key = { it.id }) { op ->
                    val unlocked = profile.level >= op.unlockLevel
                    val selected = profile.selectedOperatorId == op.id

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) TacticalSurfaceElevated else TacticalSurface
                        ),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) op.badgeColor else TacticalBorder
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (op == OperatorSpec.MICHEL) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_op_michel),
                                    contentDescription = op.callsign,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, op.badgeColor, CircleShape)
                                )
                            } else {
                                Surface(
                                    color = op.badgeColor.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                    border = BorderStroke(2.dp, op.badgeColor),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Person, contentDescription = op.callsign, tint = op.badgeColor, modifier = Modifier.size(32.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(op.roleTitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = op.badgeColor)
                                Text(op.callsign, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(op.bonusLabel, style = MaterialTheme.typography.bodyMedium, color = SignalEmerald)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Santé ${op.maxHp} • Armure ${op.maxArmor} • Vitesse ${(op.moveSpeedMult * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Button(
                                onClick = { onSelectOperator(op) },
                                enabled = unlocked,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) SignalEmerald else AmberCommand,
                                    contentColor = TacticalObsidian
                                ),
                                modifier = Modifier.testTag("select_op_${op.id}")
                            ) {
                                when {
                                    selected -> Text("ACTIF", fontWeight = FontWeight.Bold)
                                    unlocked -> Text("CHOISIR", fontWeight = FontWeight.Bold)
                                    else -> {
                                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("NV.${op.unlockLevel}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
