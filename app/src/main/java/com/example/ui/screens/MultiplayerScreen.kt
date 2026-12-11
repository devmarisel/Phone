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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubRanking
import com.example.data.MatchRoom
import com.example.data.UiState
import com.example.ui.components.TeamCrestCircle
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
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
fun MultiplayerScreen(
    clubState: ClubUiState.Ready,
    currentUserId: String,
    userDisplayName: String?,
    isGuest: Boolean = false,
    onLinkGoogleAccount: () -> Unit = {},
    openRoomsState: UiState<List<MatchRoom>>,
    myMatchesState: UiState<List<MatchRoom>>,
    rankingsState: UiState<List<ClubRanking>>,
    activeRoom: MatchRoom?,
    isBusy: Boolean,
    onHostMatch: () -> Unit,
    onJoinRoom: (MatchRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onCancelWaitingRoom: () -> Unit,
    onSignOut: () -> Unit,
) {
    var codeInput by remember { mutableStateOf("") }
    var onlineMode by remember { mutableStateOf("Ranked 1v1") }
    var clubSearch by remember { mutableStateOf("") }
    val mariselId = remember(currentUserId, isGuest) {
        if (isGuest) "GUEST" else "MR-${currentUserId.take(6).uppercase()}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + Sign Out / Exit Guest
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ONLINE ARENA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhite,
                    )
                    Text(
                        text = "${userDisplayName ?: clubState.club.clubName} • $mariselId",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isGuest) ChampionGold else TurfEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sign_out_button"),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MutedSteel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isGuest) "Exit Guest" else "Sign Out", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (isGuest) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchSlate),
                    border = BorderStroke(1.5.dp, ChampionGold),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("SIGN IN WITH GOOGLE TO PLAY ONLINE", style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                        Text(
                            text = "You are currently playing as a Guest. Link your Google account to preserve your local club, unlock 1v1 Online Arena, and appear on the Global Leaderboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite,
                        )
                        Button(
                            onClick = onLinkGoogleAccount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("link_google_online_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.SportsSoccer, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign in with Google & Link Club", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Waiting Room Banner if Host is waiting for opponent
        if (activeRoom != null && activeRoom.status == "WAITING") {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardElevated),
                    border = BorderStroke(1.5.dp, ChampionGold),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("LOBBY OPEN • WAITING FOR OPPONENT", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeRoom.roomCode,
                            style = MaterialTheme.typography.displayLarge,
                            color = TurfEmerald,
                        )
                        Text(
                            text = "Share this code with a friend or wait for a challenger to join.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TurfEmerald, strokeWidth = 2.dp)
                            OutlinedButton(
                                onClick = onCancelWaitingRoom,
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Cancel Lobby", color = DangerRed)
                            }
                        }
                    }
                }
            }
        } else {
            // Host + Join By Code Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchSlate),
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = BroadcastCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("1v1 LIVE MULTIPLAYER", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Ranked 1v1", "Casual", "Friend Code").forEach { mode ->
                                FilterChip(
                                    selected = onlineMode == mode,
                                    onClick = { onlineMode = mode },
                                    label = { Text(mode, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TurfEmerald.copy(alpha = 0.2f),
                                        selectedLabelColor = TurfEmerald,
                                    ),
                                )
                            }
                        }

                        Button(
                            onClick = onHostMatch,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("host_match_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("HOST ${onlineMode.uppercase()}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { if (it.length <= 8) codeInput = it.uppercase() },
                                placeholder = { Text("Room Code (e.g. MR4821)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("room_code_input"),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Button(
                                onClick = { onJoinByCode(codeInput) },
                                enabled = codeInput.trim().length >= 4 && !isBusy,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("join_by_code_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = StadiumVoid),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("JOIN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Open Lobbies List
        item {
            Text("OPEN MATCH LOBBIES", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
        }

        when (openRoomsState) {
            is UiState.Loading -> {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TurfEmerald, strokeWidth = 2.dp)
                        Text("Scanning open arenas...", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(openRoomsState.message, style = MaterialTheme.typography.bodyMedium, color = DangerRed)
                }
            }
            is UiState.Success -> {
                if (openRoomsState.data.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Text(
                                text = "No open lobbies right now. Tap HOST LIVE MATCH above and share your room code!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSteel,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(openRoomsState.data, key = { it.id }) { room ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PitchSlate),
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TeamCrestCircle(shortCode = room.hostClubCode, colorHex = 0xFF38BDF8, sizeDp = 42)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.hostClubName, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                    Text(
                                        text = "Code: ${room.roomCode} • OVR ${room.hostTeamOvr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChampionGold,
                                    )
                                }
                                Button(
                                    onClick = { onJoinRoom(room) },
                                    enabled = !isBusy,
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Filled.SportsSoccer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PLAY", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global Online Club Leaderboard + Friend Club Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GLOBAL CLUB LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                }
                OutlinedTextField(
                    value = clubSearch,
                    onValueChange = { clubSearch = it },
                    placeholder = { Text("Search friend club name or code...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            }
        }

        when (rankingsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ChampionGold, strokeWidth = 2.dp) }
            }
            is UiState.Error -> {
                item { Text(rankingsState.message, style = MaterialTheme.typography.bodyMedium, color = DangerRed) }
            }
            is UiState.Success -> {
                val filteredRankings = rankingsState.data.filter {
                    clubSearch.isBlank() ||
                        it.clubName.contains(clubSearch, ignoreCase = true) ||
                        it.clubCode.contains(clubSearch, ignoreCase = true)
                }
                if (filteredRankings.isEmpty()) {
                    item {
                        Text("No matching clubs found. Play matches to climb the global leaderboard!", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                } else {
                    items(filteredRankings.take(15), key = { it.userId }) { entry ->
                        val isMe = entry.userId == currentUserId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMe) TurfEmerald.copy(alpha = 0.14f) else DugoutSurface,
                            border = BorderStroke(1.dp, if (isMe) TurfEmerald else BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TeamCrestCircle(
                                    shortCode = entry.clubCode,
                                    colorHex = if (isMe) 0xFF00E676 else 0xFFF59E0B,
                                    sizeDp = 36,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.clubName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isMe) TurfEmerald else CrispWhite,
                                    )
                                    Text(
                                        text = "OVR ${entry.teamOvr} • Trophies ${entry.trophies} • Goals ${entry.careerGoals}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSteel,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${entry.mpWins}", style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                                    Text("MP WINS", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                                }
                            }
                        }
                    }
                }
            }
        }

        // My Recent Online Matches
        if (myMatchesState is UiState.Success && myMatchesState.data.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("MY ONLINE MATCHES", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                }
            }
            items(myMatchesState.data.filter { it.status == "FINISHED" }.take(8), key = { it.id }) { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchSlate),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${m.hostClubCode} ${m.hostScore} - ${m.guestScore} ${m.guestClubCode ?: "---"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite,
                        )
                        Text(
                            text = m.lastEvent,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
