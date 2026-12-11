package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlayerEntity
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald

fun rarityColors(rarity: String): Pair<Color, Color> = when (rarity) {
    "LEGEND" -> Color(0xFFF59E0B) to Color(0xFF78350F)
    "ELITE" -> Color(0xFFA855F7) to Color(0xFF3B0764)
    "SPECIAL" -> Color(0xFF38BDF8) to Color(0xFF0C4A6E)
    "RARE" -> Color(0xFF00E676) to Color(0xFF064E3B)
    else -> Color(0xFF64748B) to Color(0xFF1E293B)
}

@Composable
fun CollectiblePlayerCard(
    player: PlayerEntity,
    isCaptain: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (accent, darkBg) = rarityColors(player.rarity)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(darkBg, StadiumVoid)))
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        text = player.ovr.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = player.position,
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhite,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = player.rarity,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = player.nationality,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSteel,
                    )
                    if (isCaptain) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Icon(Icons.Filled.MilitaryTech, contentDescription = "Captain", tint = ChampionGold, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.5.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("#${player.jerseyNumber}", style = MaterialTheme.typography.titleMedium, color = CrispWhite, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = player.name,
                style = MaterialTheme.typography.titleMedium,
                color = CrispWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = player.playStyle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = accent.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PAC ${player.pace}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                Text("SHO ${player.shooting}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                Text("PAS ${player.passing}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
            }
        }
    }
}

@Composable
fun PlayerDetailModal(
    player: PlayerEntity,
    clubCoins: Int,
    isCaptain: Boolean,
    onDismiss: () -> Unit,
    onTrain: (Int) -> Unit,
    onRenewContract: (Int) -> Unit,
    onSetRole: (String, Int) -> Unit,
) {
    val (accent, _) = rarityColors(player.rarity)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitchSlate,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OvrBadge(ovr = player.ovr)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(player.name, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        Text("${player.rarity} • ${player.nationality} • Age ${player.age} • Pot ${player.potential}", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSteel)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DugoutSurface,
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Style: ${player.playStyle}  |  Trait: ${player.trait}", style = MaterialTheme.typography.bodyMedium, color = ChampionGold)
                        Text("Foot: ${player.preferredFoot} (${player.weakFoot}★ WF, ${player.skillMoves}★ Skill) • ${player.heightCm}cm", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                        Text("Fitness: ${player.fitness}% • Morale: ${player.morale}% • Contract: ${player.contractMatches} matches • Goals: ${player.goalsScored}", style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBar("PAC", player.pace, Modifier.weight(1f))
                    StatBar("FIN", player.finishing, Modifier.weight(1f))
                    StatBar("PWR", player.shotPower, Modifier.weight(1f))
                    StatBar("DRI", player.dribbling, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBar("PAS", player.passing, Modifier.weight(1f))
                    StatBar("VIS", player.vision, Modifier.weight(1f))
                    StatBar("DEF", player.defending, Modifier.weight(1f))
                    StatBar("STR", player.strength, Modifier.weight(1f))
                }
                if (player.position == "GK") {
                    StatBar("GK REFLEXES", player.gkReflexes, Modifier.fillMaxWidth())
                }

                if (player.isOwned) {
                    Text("Set-Piece & Leadership Roles", style = MaterialTheme.typography.labelMedium, color = BroadcastCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onSetRole("CAPTAIN", player.id) }, modifier = Modifier.weight(1f)) {
                            Text(if (isCaptain) "Captain ✓" else "Captain", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                        }
                        OutlinedButton(onClick = { onSetRole("PK", player.id) }, modifier = Modifier.weight(1f)) {
                            Text("PK Taker", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                        }
                        OutlinedButton(onClick = { onSetRole("FK", player.id) }, modifier = Modifier.weight(1f)) {
                            Text("FK Taker", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onTrain(player.id) },
                            enabled = clubCoins >= player.trainingCost && player.ovr < 97,
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                        ) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Train (${player.trainingCost})", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onRenewContract(player.id) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, BroadcastCyan),
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+15 Contract", color = BroadcastCyan, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = CrispWhite),
            ) { Text("Done") }
        },
    )
}
