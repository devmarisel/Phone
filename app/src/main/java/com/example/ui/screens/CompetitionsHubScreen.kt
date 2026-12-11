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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LeagueTeamEntity
import com.example.data.SeedData
import com.example.engine.MatchWeather
import com.example.engine.TrainingDrillType
import com.example.ui.components.TeamCrestCircle
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald
import com.example.viewmodel.ClubUiState

@Composable
fun CompetitionsHubScreen(
    state: ClubUiState.Ready,
    requestedTab: Int? = null,
    onRequestedTabHandled: () -> Unit = {},
    onStartTournament: (String) -> Unit,
    onPlayCupMatch: (LeagueTeamEntity, String, Int) -> Unit,
    onPlayQuickMatch: (LeagueTeamEntity, MatchWeather, Boolean) -> Unit,
    onLaunchTrainingDrill: (TrainingDrillType) -> Unit,
    onPlayEventChallenge: (LeagueTeamEntity, String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(requestedTab ?: 0) }
    androidx.compose.runtime.LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedTab = requestedTab
            onRequestedTabHandled()
        }
    }
    val tabs = listOf("League", "Cups & Quick", "Training", "Events")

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
                    modifier = Modifier.testTag("comp_tab_${title.lowercase().replace(" ", "_")}"),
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
            0 -> LeagueScreen(state = state)
            1 -> CupsAndQuickMatchSection(
                state = state,
                onStartTournament = onStartTournament,
                onPlayCupMatch = onPlayCupMatch,
                onPlayQuickMatch = onPlayQuickMatch,
            )
            2 -> TrainingDrillsSection(onLaunchTrainingDrill = onLaunchTrainingDrill)
            3 -> LiveEventsSection(onPlayEventChallenge = onPlayEventChallenge)
        }
    }
}

@Composable
private fun CupsAndQuickMatchSection(
    state: ClubUiState.Ready,
    onStartTournament: (String) -> Unit,
    onPlayCupMatch: (LeagueTeamEntity, String, Int) -> Unit,
    onPlayQuickMatch: (LeagueTeamEntity, MatchWeather, Boolean) -> Unit,
) {
    var selectedWeather by remember { mutableStateOf(MatchWeather.NIGHT_FLOODLIGHT) }
    val nations = remember { SeedData.quickMatchClubsAndNations() }
    val bracket = state.tournamentMatches

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ChampionGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("KNOCKOUT CUP TOURNAMENTS", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    if (bracket.isEmpty()) {
                        Text("Enter a 3-round Knockout Cup (Quarter-Final, Semi-Final, Final with Extra Time & Penalties) for +1,000 Coins & Trophy!", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartTournament("Marisel Continental Cup") },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                            ) { Text("Continental Cup") }
                            OutlinedButton(
                                onClick = { onStartTournament("World Nations Cup") },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, BroadcastCyan),
                            ) { Text("Nations Cup", color = BroadcastCyan) }
                        }
                    } else {
                        val nextMatch = bracket.firstOrNull { !it.isCompleted }
                        bracket.forEach { m ->
                            val roundName = when (m.roundIndex) {
                                1 -> "Quarter-Final"
                                2 -> "Semi-Final"
                                else -> "GRAND FINAL"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DugoutSurface,
                                border = BorderStroke(1.dp, if (nextMatch?.id == m.id) TurfEmerald else BorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("$roundName • vs ${m.opponentName}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                        Text(
                                            if (m.isCompleted) "Final Score: ${m.userScore} - ${m.oppScore}" else "Opponent OVR ${m.opponentOvr} • Knockout Rules",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (m.isCompleted) TurfEmerald else MutedSteel,
                                        )
                                    }
                                    if (nextMatch?.id == m.id) {
                                        Button(
                                            onClick = {
                                                val opp = LeagueTeamEntity(900 + m.id, 4, m.opponentName, m.opponentCode, m.opponentColorHex, m.opponentOvr, m.opponentOvr)
                                                onPlayCupMatch(opp, m.cupName, m.id)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                                        ) { Text("PLAY") }
                                    }
                                }
                            }
                        }
                        if (nextMatch == null) {
                            Button(
                                onClick = { onStartTournament("Marisel Champions Trophy") },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                            ) { Text("Start New Tournament") }
                        }
                    }
                }
            }
        }

        item {
            Text("QUICK MATCH (NATIONAL & ALL-STAR CLUBS)", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MatchWeather.entries.forEach { w ->
                    OutlinedButton(
                        onClick = { selectedWeather = w },
                        border = BorderStroke(1.dp, if (selectedWeather == w) TurfEmerald else BorderSubtle),
                    ) { Text(w.label, style = MaterialTheme.typography.labelSmall, color = if (selectedWeather == w) TurfEmerald else MutedSteel) }
                }
            }
        }

        items(nations, key = { it.id }) { team ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeamCrestCircle(shortCode = team.shortCode, colorHex = team.primaryColorHex, sizeDp = 42)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(team.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("ATK ${team.attackRating} • DEF ${team.defenseRating}", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                    Button(
                        onClick = { onPlayQuickMatch(team, selectedWeather, false) },
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("KICK OFF")
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingDrillsSection(onLaunchTrainingDrill: (TrainingDrillType) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("ON-PITCH TRAINING ACADEMY", style = MaterialTheme.typography.headlineLarge, color = CrispWhite)
            Text("Play real 5-attempt pitch drills with live controls & physics to boost player stats", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        }

        items(TrainingDrillType.entries) { drill ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(drill.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("${drill.description} • ${drill.boostLabel}", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onLaunchTrainingDrill(drill) },
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = StadiumVoid),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("PLAY")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveEventsSection(onPlayEventChallenge: (LeagueTeamEntity, String) -> Unit) {
    val events = remember {
        listOf(
            Triple("Daily Champions Blitz", "Beat Milano Nero under floodlights for bonus Credits!", LeagueTeamEntity(951, 3, "Milano Nero", "MIL", 0xFF3B82F6, 78, 78)),
            Triple("Weekly Legends Test", "Face the Marisel All-Stars (90 OVR) for huge rewards!", LeagueTeamEntity(952, 4, "Marisel All-Stars", "MAS", 0xFFA855F7, 89, 87)),
            Triple("International Derby", "Take on Brazil National XI in a knockout clash!", LeagueTeamEntity(953, 4, "Brazil National XI", "BRA", 0xFFFACC15, 88, 84)),
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("FEATURED LIVE EVENTS", style = MaterialTheme.typography.headlineLarge, color = CrispWhite)
            Text("Dynamic challenges with extra Coins & Football Credits", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        }
        items(events) { (title, desc, opp) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ChampionGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(title, style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(desc, style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onPlayEventChallenge(opp, title) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) {
                        Icon(Icons.Filled.SportsSoccer, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ENTER EVENT VS ${opp.shortCode}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
