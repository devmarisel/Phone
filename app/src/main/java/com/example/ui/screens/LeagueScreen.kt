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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.FormationLayout
import com.example.ui.components.TeamCrestCircle
import com.example.ui.components.TrophyPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.TurfEmerald
import com.example.viewmodel.ClubUiState

@Composable
fun LeagueScreen(state: ClubUiState.Ready) {
    val club = state.club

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
                    Text(
                        text = FormationLayout.divisionLabel(club.division).uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhite,
                    )
                    Text(
                        text = "Season ${club.seasonNumber} • Matchday ${club.matchday}/7 • Top 2 Promote",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                    )
                }
                TrophyPill(trophies = club.trophies)
            }
        }

        // Standings Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("#", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(24.dp))
                        Text("CLUB", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.weight(1f))
                        Text("P", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                        Text("W", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                        Text("D", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                        Text("L", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                        Text("GD", style = MaterialTheme.typography.labelSmall, color = MutedSteel, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                        Text("PTS", style = MaterialTheme.typography.labelSmall, color = ChampionGold, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
                    }
                    HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))

                    state.standings.forEachIndexed { idx, team ->
                        val rank = idx + 1
                        val rowBg = if (team.isUserTeam) TurfEmerald.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        when {
                                            rank == 1 -> ChampionGold
                                            rank == 2 -> TurfEmerald
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = rank.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (rank <= 2) ChampionGold else MutedSteel,
                                modifier = Modifier.width(18.dp),
                            )
                            TeamCrestCircle(shortCode = team.shortCode, colorHex = team.primaryColorHex, sizeDp = 28)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = team.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (team.isUserTeam) FontWeight.Bold else FontWeight.Normal,
                                color = if (team.isUserTeam) TurfEmerald else CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(team.played.toString(), style = MaterialTheme.typography.bodyMedium, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            Text(team.won.toString(), style = MaterialTheme.typography.bodyMedium, color = CrispWhite, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            Text(team.drawn.toString(), style = MaterialTheme.typography.bodyMedium, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            Text(team.lost.toString(), style = MaterialTheme.typography.bodyMedium, color = MutedSteel, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            val gdText = if (team.goalDifference > 0) "+${team.goalDifference}" else team.goalDifference.toString()
                            Text(gdText, style = MaterialTheme.typography.bodyMedium, color = MutedSteel, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                            Text(
                                text = team.points.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (team.isUserTeam) TurfEmerald else CrispWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(34.dp),
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }
        }

        // Recent Match Results
        item {
            Text(
                text = "RECENT RESULTS",
                style = MaterialTheme.typography.titleLarge,
                color = CrispWhite,
            )
        }

        if (state.recentMatches.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Text(
                        text = "Kick off your first match from the Club Hub to see match reports and goal scorers here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(state.recentMatches, key = { it.id }) { match ->
                val resultColor = when {
                    match.userGoals > match.opponentGoals -> TurfEmerald
                    match.userGoals == match.opponentGoals -> BroadcastCyan
                    else -> DangerRed
                }
                val resultTag = when {
                    match.userGoals > match.opponentGoals -> "WIN"
                    match.userGoals == match.opponentGoals -> "DRAW"
                    else -> "LOSS"
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(resultColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(resultTag, style = MaterialTheme.typography.labelLarge, color = resultColor)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${club.clubCode} ${match.userGoals} - ${match.opponentGoals} ${match.opponentCode} (${match.opponentName})",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite,
                            )
                            Text(
                                text = "${FormationLayout.divisionLabel(match.division)} MD${match.matchday} • ${match.scorersSummary}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSteel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "+${match.coinsEarned}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampionGold,
                        )
                    }
                }
            }
        }
    }
}
