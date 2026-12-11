package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerEntity
import com.example.engine.FormationLayout
import com.example.ui.components.CoinsPill
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionChip
import com.example.ui.components.StatBar
import com.example.ui.components.positionColor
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
import com.example.ui.theme.TurfPitchDark
import com.example.ui.theme.TurfPitchLight
import com.example.viewmodel.ClubUiState
import kotlin.math.roundToInt

@Composable
fun SquadScreen(
    state: ClubUiState.Ready,
    onSelectFormation: (String) -> Unit,
    onSwapPlayers: (Int, Int) -> Unit,
    onTrainPlayer: (Int) -> Unit,
) {
    var selectedPlayerId by remember { mutableStateOf<Int?>(null) }
    var swapSourceId by remember { mutableStateOf<Int?>(null) }

    val starters = state.starters
    val bench = state.bench
    val slots = FormationLayout.slotsFor(state.club.formation)
    val selectedPlayer = state.ownedPlayers.firstOrNull { it.id == selectedPlayerId }
        ?: starters.firstOrNull()

    fun handlePlayerTap(player: PlayerEntity) {
        val pendingSwap = swapSourceId
        if (pendingSwap != null) {
            if (pendingSwap != player.id) {
                onSwapPlayers(pendingSwap, player.id)
            }
            swapSourceId = null
            selectedPlayerId = player.id
        } else {
            selectedPlayerId = player.id
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "TEAM MANAGEMENT",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhite,
                    )
                    Text(
                        text = if (swapSourceId != null) {
                            "Tap another player to complete swap"
                        } else {
                            "Starting XI OVR ${state.teamRating} • Tap player to inspect or swap"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (swapSourceId != null) ChampionGold else MutedSteel,
                    )
                }
                CoinsPill(coins = state.club.coins)
            }
        }

        // Formation Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FormationLayout.supportedFormations) { form ->
                    FilterChip(
                        selected = state.club.formation == form,
                        onClick = { onSelectFormation(form) },
                        label = {
                            Text(
                                text = form,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TurfEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = TurfEmerald,
                        ),
                    )
                }
            }
        }

        // Interactive Tactical Pitch
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(355.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, BorderSubtle, RoundedCornerShape(18.dp)),
            ) {
                val pitchW = constraints.maxWidth.toFloat()
                val pitchH = constraints.maxHeight.toFloat()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stripes = 10
                    val stripeH = size.height / stripes
                    for (i in 0 until stripes) {
                        drawRect(
                            color = if (i % 2 == 0) TurfPitchLight else TurfPitchDark,
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH + 1f),
                        )
                    }
                    val lineColor = Color.White.copy(alpha = 0.45f)
                    val padX = size.width * 0.05f
                    val padY = size.height * 0.04f
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(padX, padY),
                        size = Size(size.width - padX * 2f, size.height - padY * 2f),
                        style = Stroke(width = 3f),
                    )
                    // Halfway line & center circle
                    drawLine(
                        color = lineColor,
                        start = Offset(padX, size.height / 2f),
                        end = Offset(size.width - padX, size.height / 2f),
                        strokeWidth = 3f,
                    )
                    drawCircle(
                        color = lineColor,
                        radius = size.width * 0.13f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 3f),
                    )
                    // Top & Bottom Penalty Boxes
                    val boxW = size.width * 0.44f
                    val boxH = size.height * 0.14f
                    drawRect(
                        color = lineColor,
                        topLeft = Offset((size.width - boxW) / 2f, padY),
                        size = Size(boxW, boxH),
                        style = Stroke(width = 3f),
                    )
                    drawRect(
                        color = lineColor,
                        topLeft = Offset((size.width - boxW) / 2f, size.height - padY - boxH),
                        size = Size(boxW, boxH),
                        style = Stroke(width = 3f),
                    )
                }

                // Starter Player Nodes
                slots.forEachIndexed { idx, slot ->
                    val player = starters.getOrNull(idx)
                    if (player != null) {
                        val isSelected = selectedPlayer?.id == player.id
                        val isSwapSource = swapSourceId == player.id
                        val nodeSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 54.dp.toPx() }
                        val xPx = (slot.pitchX * pitchW - nodeSizePx / 2f).roundToInt()
                        val yPx = (slot.pitchY * pitchH - nodeSizePx / 2f).roundToInt()

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .width(58.dp)
                                .clickable { handlePlayerTap(player) }
                                .testTag("pitch_player_${player.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSwapSource -> ChampionGold
                                            isSelected -> TurfEmerald
                                            else -> PitchSlate
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isSwapSource) 2.5.dp else 1.5.dp,
                                        color = when {
                                            isSwapSource -> CrispWhite
                                            isSelected -> ChampionGold
                                            else -> positionColor(slot.positionGroup)
                                        },
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = player.ovr.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected || isSwapSource) StadiumVoid else CrispWhite,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Surface(
                                color = StadiumVoid.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "${slot.roleLabel} ${player.name.substringAfter(' ').take(7)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Player Inspector + Train & Swap Actions
        if (selectedPlayer != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OvrBadge(ovr = selectedPlayer.ovr)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "#${selectedPlayer.jerseyNumber} ${selectedPlayer.name}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CrispWhite,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    PositionChip(position = selectedPlayer.position)
                                }
                                Text(
                                    text = "${selectedPlayer.nationality} • Goals: ${selectedPlayer.goalsScored} • ${if (selectedPlayer.isStarter) "Starter" else "Bench"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSteel,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatBar("PAC", selectedPlayer.pace, Modifier.weight(1f))
                            StatBar("SHO", selectedPlayer.shooting, Modifier.weight(1f))
                            StatBar("PAS", selectedPlayer.passing, Modifier.weight(1f))
                            StatBar("DEF", selectedPlayer.defending, Modifier.weight(1f))
                            StatBar("STA", selectedPlayer.stamina, Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    swapSourceId = if (swapSourceId == selectedPlayer.id) null else selectedPlayer.id
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("swap_player_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (swapSourceId == selectedPlayer.id) ChampionGold else CardElevated,
                                    contentColor = if (swapSourceId == selectedPlayer.id) StadiumVoid else CrispWhite,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (swapSourceId == selectedPlayer.id) "Select Target" else "Swap",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            val canAfford = state.club.coins >= selectedPlayer.trainingCost && selectedPlayer.ovr < 95
                            Button(
                                onClick = { onTrainPlayer(selectedPlayer.id) },
                                enabled = canAfford,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("train_player_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TurfEmerald,
                                    contentColor = StadiumVoid,
                                    disabledContainerColor = CardElevated,
                                    disabledContentColor = MutedSteel,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedPlayer.ovr >= 95) {
                                        "MAX OVR"
                                    } else {
                                        "${stringResource(R.string.action_train_player)} (${selectedPlayer.trainingCost})"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Substitutes Bench
        item {
            Text(
                text = "SUBSTITUTES BENCH (${bench.size})",
                style = MaterialTheme.typography.titleLarge,
                color = CrispWhite,
            )
        }

        items(bench, key = { it.id }) { player ->
            val isSelected = selectedPlayer?.id == player.id
            val isSwapTarget = swapSourceId != null && swapSourceId != player.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { handlePlayerTap(player) }
                    .testTag("bench_player_${player.id}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) CardElevated else PitchSlate,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isSwapTarget -> ChampionGold.copy(alpha = 0.7f)
                        isSelected -> TurfEmerald
                        else -> BorderSubtle
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OvrBadge(ovr = player.ovr)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(player.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Spacer(modifier = Modifier.width(8.dp))
                            PositionChip(position = player.position)
                        }
                        Text(
                            text = "PAC ${player.pace}  SHO ${player.shooting}  PAS ${player.passing}  DEF ${player.defending}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                        )
                    }
                    if (isSwapTarget) {
                        Text(
                            text = "TAP TO SWAP",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampionGold,
                        )
                    } else {
                        Text(
                            text = "#${player.jerseyNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            color = BroadcastCyan,
                        )
                    }
                }
            }
        }
    }
}
