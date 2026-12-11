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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerEntity
import com.example.engine.TacticalMentality
import com.example.ui.components.CoinsPill
import com.example.ui.components.CollectiblePlayerCard
import com.example.ui.components.PlayerDetailModal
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
import com.example.viewmodel.ClubUiState

@Composable
fun SquadHubScreen(
    state: ClubUiState.Ready,
    lastPackPull: PlayerEntity?,
    onClearPackPull: () -> Unit,
    onSelectFormation: (String) -> Unit,
    onSetTacticalMentality: (String) -> Unit,
    onSwapPlayers: (Int, Int) -> Unit,
    onTrainPlayer: (Int) -> Unit,
    onRenewContract: (Int) -> Unit,
    onSetRole: (String, Int) -> Unit,
    onSignPlayer: (Int) -> Unit,
    onSellPlayer: (Int) -> Unit,
    onOpenPack: (String) -> Unit,
    onRecoverFitness: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectedPlayer by remember { mutableStateOf<PlayerEntity?>(null) }
    val tabs = listOf("Lineup & Tactics", "Player Cards", "Transfers", "Shop & Packs")

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = PitchSlate,
            contentColor = TurfEmerald,
            edgePadding = 12.dp,
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("squad_tab_${idx}"),
                    text = {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selectedTab == idx) TurfEmerald else MutedSteel,
                        )
                    },
                )
            }
        }

        when (selectedTab) {
            0 -> Column(modifier = Modifier.fillMaxSize()) {
                // Tactical Mentality & Team Chemistry Bar
                Surface(
                    color = DugoutSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Team Chemistry: ${state.teamChemistry}%", style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                            val cap = state.ownedPlayers.firstOrNull { it.id == state.club.captainPlayerId }?.name ?: "None"
                            Text("Captain: $cap", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TacticalMentality.entries) { m ->
                                FilterChip(
                                    selected = state.club.tacticalMentality == m.name,
                                    onClick = { onSetTacticalMentality(m.name) },
                                    label = { Text(m.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BroadcastCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = BroadcastCyan,
                                    ),
                                )
                            }
                        }
                    }
                }
                SquadScreen(
                    state = state,
                    onSelectFormation = onSelectFormation,
                    onSwapPlayers = onSwapPlayers,
                    onTrainPlayer = onTrainPlayer,
                )
            }

            1 -> PlayerCardsCollectionSection(
                state = state,
                onInspectPlayer = { inspectedPlayer = it },
            )

            2 -> TransferMarketScreen(
                state = state,
                onSignPlayer = onSignPlayer,
                onSellPlayer = onSellPlayer,
            )

            3 -> ShopAndPacksSection(
                state = state,
                onOpenPack = onOpenPack,
                onRecoverFitness = onRecoverFitness,
            )
        }
    }

    val liveInspected = inspectedPlayer?.let { p ->
        state.ownedPlayers.firstOrNull { it.id == p.id }
            ?: state.marketPlayers.firstOrNull { it.id == p.id }
            ?: p
    }
    if (liveInspected != null) {
        PlayerDetailModal(
            player = liveInspected,
            clubCoins = state.club.coins,
            isCaptain = liveInspected.id == state.club.captainPlayerId,
            onDismiss = { inspectedPlayer = null },
            onTrain = onTrainPlayer,
            onRenewContract = onRenewContract,
            onSetRole = onSetRole,
        )
    }

    if (lastPackPull != null) {
        AlertDialog(
            onDismissRequest = onClearPackPull,
            containerColor = PitchSlate,
            title = { Text("NEW SIGNING UNLOCKED!", style = MaterialTheme.typography.headlineMedium, color = ChampionGold) },
            text = {
                CollectiblePlayerCard(
                    player = lastPackPull,
                    isCaptain = false,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = onClearPackPull,
                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                ) { Text("Add to Club") }
            },
        )
    }
}

@Composable
private fun PlayerCardsCollectionSection(
    state: ClubUiState.Ready,
    onInspectPlayer: (PlayerEntity) -> Unit,
) {
    var showMarketPreview by remember { mutableStateOf(false) }
    val list = if (showMarketPreview) state.marketPlayers else state.ownedPlayers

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
                    Text("PLAYER CARDS", style = MaterialTheme.typography.headlineLarge, color = CrispWhite)
                    Text("Tap any card for 30+ attributes, contracts & roles", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                }
                FilterChip(
                    selected = showMarketPreview,
                    onClick = { showMarketPreview = !showMarketPreview },
                    label = { Text(if (showMarketPreview) "Icons & Market" else "My Squad") },
                )
            }
        }

        items(list.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { player ->
                    CollectiblePlayerCard(
                        player = player,
                        isCaptain = player.id == state.club.captainPlayerId,
                        onClick = { onInspectPlayer(player) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShopAndPacksSection(
    state: ClubUiState.Ready,
    onOpenPack: (String) -> Unit,
    onRecoverFitness: () -> Unit,
) {
    val medicalCost = (180 - (state.club.medicalLevel - 1) * 25).coerceAtLeast(60)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("CLUB SHOP & AGENTS", style = MaterialTheme.typography.headlineLarge, color = CrispWhite)
                    Text("Credits: ${state.club.credits} • Coins: %,d".format(state.club.coins), style = MaterialTheme.typography.bodyMedium, color = BroadcastCyan)
                }
                CoinsPill(coins = state.club.coins)
            }
        }

        item {
            PackOfferCard(
                title = "Starter Scout Agent",
                subtitle = "Guarantees a 74+ OVR player from the global pool",
                priceText = "750 COINS",
                accent = TurfEmerald,
                enabled = state.club.coins >= 750 && state.marketPlayers.isNotEmpty(),
                onBuy = { onOpenPack("STARTER") },
            )
        }
        item {
            PackOfferCard(
                title = "Elite Agent Pack",
                subtitle = "Guarantees an 80+ OVR Elite or Special Star",
                priceText = "1,400 COINS",
                accent = Color(0xFFA855F7),
                enabled = state.club.coins >= 1400 && state.marketPlayers.isNotEmpty(),
                onBuy = { onOpenPack("ELITE") },
            )
        }
        item {
            PackOfferCard(
                title = "Marisel Legend Pack",
                subtitle = "Guarantees an 86+ OVR World Superstar or Icon Legend",
                priceText = "120 CREDITS",
                accent = ChampionGold,
                enabled = state.club.credits >= 120 && state.marketPlayers.isNotEmpty(),
                onBuy = { onOpenPack("LEGEND") },
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Full Squad Recovery Pack", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("Restores 100% fitness & +1 form arrow for all players", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                    Button(
                        onClick = onRecoverFitness,
                        enabled = state.club.coins >= medicalCost,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = StadiumVoid),
                    ) { Text("$medicalCost C") }
                }
            }
        }
    }
}

@Composable
private fun PackOfferCard(
    title: String,
    subtitle: String,
    priceText: String,
    accent: Color,
    enabled: Boolean,
    onBuy: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PitchSlate),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.2f), modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = accent)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
            }
            Button(
                onClick = onBuy,
                enabled = enabled,
                modifier = Modifier.height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = StadiumVoid,
                    disabledContainerColor = CardElevated,
                    disabledContentColor = MutedSteel,
                ),
            ) { Text(priceText, fontWeight = FontWeight.Bold) }
        }
    }
}
