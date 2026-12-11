package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerEntity
import com.example.ui.components.CoinsPill
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionChip
import com.example.ui.components.StatBar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald
import com.example.viewmodel.ClubUiState

@Composable
fun TransferMarketScreen(
    state: ClubUiState.Ready,
    onSignPlayer: (Int) -> Unit,
    onSellPlayer: (Int) -> Unit,
) {
    var showMarket by remember { mutableStateOf(true) }
    var posFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val sourceList = if (showMarket) state.marketPlayers else state.bench
    val filtered = remember(sourceList, posFilter, searchQuery) {
        sourceList.filter { p ->
            (posFilter == "ALL" || p.position == posFilter) &&
                (searchQuery.isBlank() || p.name.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "TRANSFER MARKET",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhite,
                    )
                    Text(
                        text = "Scout & sign world-class talent (${state.ownedPlayers.size}/22 squad)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                    )
                }
                CoinsPill(coins = state.club.coins)
            }
        }

        // Mode Switch: Sign vs Release Bench
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = showMarket,
                    onClick = { showMarket = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("Scout Market (${state.marketPlayers.size})")
                }
                SegmentedButton(
                    selected = !showMarket,
                    onClick = { showMarket = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("Release Bench (${state.bench.size})")
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search player name...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_search_input"),
                shape = RoundedCornerShape(14.dp),
            )
        }

        // Position Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "FWD", "MID", "DEF", "GK")) { pos ->
                    FilterChip(
                        selected = posFilter == pos,
                        onClick = { posFilter = pos },
                        label = { Text(pos, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TurfEmerald.copy(alpha = 0.2f),
                            selectedLabelColor = TurfEmerald,
                        ),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (showMarket) "No matching players found" else "No bench players available to release",
                            style = MaterialTheme.typography.titleMedium,
                            color = MutedSteel,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { player ->
                TransferPlayerCard(
                    player = player,
                    clubCoins = state.club.coins,
                    isMarketMode = showMarket,
                    canSell = state.ownedPlayers.size > 12,
                    onSign = { onSignPlayer(player.id) },
                    onSell = { onSellPlayer(player.id) },
                )
            }
        }
    }
}

@Composable
private fun TransferPlayerCard(
    player: PlayerEntity,
    clubCoins: Int,
    isMarketMode: Boolean,
    canSell: Boolean,
    onSign: () -> Unit,
    onSell: () -> Unit,
) {
    val canAfford = clubCoins >= player.price
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PitchSlate),
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OvrBadge(ovr = player.ovr)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(player.name, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        PositionChip(position = player.position)
                    }
                    Text(
                        text = "${player.nationality} • Jersey #${player.jerseyNumber}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                    )
                }

                if (isMarketMode) {
                    Button(
                        onClick = onSign,
                        enabled = canAfford,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_player_${player.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TurfEmerald,
                            contentColor = StadiumVoid,
                            disabledContainerColor = CardElevated,
                            disabledContentColor = MutedSteel,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "%,d".format(player.price),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onSell,
                        enabled = canSell,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sell_player_${player.id}"),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${stringResource(R.string.action_sell_player)} +${player.sellValue}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DangerRed,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatBar("PAC", player.pace, Modifier.weight(1f))
                StatBar("SHO", player.shooting, Modifier.weight(1f))
                StatBar("PAS", player.passing, Modifier.weight(1f))
                StatBar("DEF", player.defending, Modifier.weight(1f))
            }
            if (isMarketMode && !canAfford) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Need ${player.price - clubCoins} more coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampionGold,
                    )
                }
            }
        }
    }
}
