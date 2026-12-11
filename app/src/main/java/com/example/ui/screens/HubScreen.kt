package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.LeagueTeamEntity
import com.example.engine.FormationLayout
import com.example.ui.components.CoinsPill
import com.example.ui.components.CollectiblePlayerCard
import com.example.ui.components.TeamCrestCircle
import com.example.ui.components.TrophyPill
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
fun HubScreen(
    state: ClubUiState.Ready,
    currentUserId: String,
    isGuest: Boolean = false,
    onLinkGoogleAccount: () -> Unit = {},
    onKickOff: (LeagueTeamEntity) -> Unit,
    onEditClubIdentity: (String, String, String?, String?) -> Unit,
    onUpdateMatchSettings: (String, Int) -> Unit,
    onClaimDailyReward: () -> Unit,
    onClaimMission: (String) -> Unit,
    onOpenQuickMatch: () -> Unit,
    onOpenCupTournament: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenOnline: () -> Unit,
    onOpenSquad: () -> Unit,
    onOpenClubHq: () -> Unit,
) {
    var showEditClubDialog by remember { mutableStateOf(false) }

    val club = state.club
    val opponent = state.nextOpponent
    val userRank = state.standings.indexOfFirst { it.isUserTeam }.let { if (it >= 0) it + 1 else 1 }
    val mariselId = remember(currentUserId, isGuest) {
        if (isGuest) "GUEST (Local Save)" else "MR-${currentUserId.take(6).uppercase()}"
    }
    val todayDay = System.currentTimeMillis() / (1000L * 60L * 60L * 24L)
    val dailyAvailable = club.lastDailyClaimDay < todayDay
    val spotlightPlayer = remember(state.starters, club.captainPlayerId) {
        state.starters.firstOrNull { it.id == club.captainPlayerId }
            ?: state.starters.maxByOrNull { it.ovr }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Floodlit Stadium Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero),
                    contentDescription = stringResource(R.string.cd_stadium_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StadiumVoid.copy(alpha = 0.30f),
                                    StadiumVoid.copy(alpha = 0.72f),
                                    StadiumVoid,
                                )
                            )
                        )
                )

                // Top Currency & Division Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StadiumVoid.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "${FormationLayout.divisionLabel(club.division)} • S${club.seasonNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TurfEmerald,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CreditsPill(credits = club.credits)
                        TrophyPill(trophies = club.trophies)
                        CoinsPill(coins = club.coins)
                    }
                }

                // Club Crest + Identity + Manager Tag
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_club_crest),
                        contentDescription = stringResource(R.string.cd_club_crest),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, Color(club.homeKitPrimaryHex), RoundedCornerShape(16.dp))
                            .clickable { onOpenClubHq() },
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = club.clubName,
                                style = MaterialTheme.typography.displayMedium,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            IconButton(
                                onClick = { showEditClubDialog = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("edit_club_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_club),
                                    tint = MutedSteel,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = "${club.clubCode} • Pos #$userRank • OVR ${state.teamRating} • Chem ${state.teamChemistry}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TurfEmerald,
                        )
                        Text(
                            text = "${club.managerName} (Lv.${club.managerLevel}) • $mariselId",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGuest) ChampionGold else MutedSteel,
                        )
                    }
                }
            }
        }

        if (isGuest) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                    border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("GUEST PROFILE ACTIVE", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                            Text("Link Google anytime to sync cloud progress & play 1v1", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onLinkGoogleAccount,
                            modifier = Modifier.height(42.dp).testTag("hub_link_google_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("Link Google", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }

        // 2. Next Career Matchday Spotlight
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SportsSoccer, contentDescription = null, tint = TurfEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CAREER MATCHDAY ${club.matchday} / 7", style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                        }
                        Text("${club.formation} • ${club.tacticalMentality}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { club.matchday / 7f },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                        color = TurfEmerald,
                        trackColor = CardElevated,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (opponent != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                TeamCrestCircle(shortCode = club.clubCode, colorHex = club.homeKitPrimaryHex, sizeDp = 50)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(club.clubName, style = MaterialTheme.typography.titleMedium, color = CrispWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("OVR ${state.teamRating}", style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("VS", style = MaterialTheme.typography.headlineLarge, color = ChampionGold)
                                Text("${club.halfSeconds}s Halves", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                TeamCrestCircle(shortCode = opponent.shortCode, colorHex = opponent.primaryColorHex, sizeDp = 50)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(opponent.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val oppOvr = (opponent.attackRating + opponent.defenseRating) / 2
                                Text("OVR $oppOvr", style = MaterialTheme.typography.labelSmall, color = BroadcastCyan)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { onKickOff(opponent) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("kick_off_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_kick_off), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Mode Launcher Grid (Quick Match, Cup, Online, Training)
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeTile("Quick Match", "World & All-Stars", Icons.Filled.SportsSoccer, TurfEmerald, Modifier.weight(1f), "mode_quick_match", onOpenQuickMatch)
                    ModeTile("Knockout Cup", "Win +1,000 Coins", Icons.Filled.EmojiEvents, ChampionGold, Modifier.weight(1f), "mode_cup", onOpenCupTournament)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeTile("Online 1v1", "Ranked & Friends", Icons.Filled.Public, BroadcastCyan, Modifier.weight(1f), "mode_online", onOpenOnline)
                    ModeTile("Training Lab", "Boost Player Stats", Icons.Filled.FitnessCenter, Color(0xFFA855F7), Modifier.weight(1f), "mode_training", onOpenTraining)
                }
            }
        }

        // 4. Daily Login Bonus Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, if (dailyAvailable) ChampionGold else BorderSubtle),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DAILY LOGIN REWARD • STREAK ${club.dailyStreak}/7", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(
                            if (dailyAvailable) "Claim today's Coins & Football Credits bonus!" else "Today's bonus claimed. Come back tomorrow!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                        )
                    }
                    Button(
                        onClick = onClaimDailyReward,
                        enabled = dailyAvailable,
                        modifier = Modifier.height(48.dp).testTag("claim_daily_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampionGold,
                            contentColor = StadiumVoid,
                            disabledContainerColor = CardElevated,
                            disabledContentColor = MutedSteel,
                        ),
                    ) { Text(if (dailyAvailable) "CLAIM" else "CLAIMED") }
                }
            }
        }

        // 5. Daily & Career Missions
        if (state.missions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = PitchSlate),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.TaskAlt, contentDescription = null, tint = TurfEmerald, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("MISSIONS & REWARDS", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        }
                        state.missions.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DugoutSurface,
                                border = BorderStroke(1.dp, if (m.isComplete && !m.isClaimed) TurfEmerald else BorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${m.title} (${m.progress}/${m.target})", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                        Text("${m.description} • +${m.rewardCoins}C / +${m.rewardCredits}CR", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                                    }
                                    if (m.isClaimed) {
                                        Text("DONE", style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                                    } else if (m.isComplete) {
                                        Button(
                                            onClick = { onClaimMission(m.id) },
                                            modifier = Modifier.height(44.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                                        ) { Text("CLAIM") }
                                    } else {
                                        Text("${m.progress}/${m.target}", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Star Player Card Spotlight + Club News
        if (spotlightPlayer != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CollectiblePlayerCard(
                        player = spotlightPlayer,
                        isCaptain = spotlightPlayer.id == club.captainPlayerId,
                        onClick = onOpenSquad,
                        modifier = Modifier.weight(0.95f),
                    )
                    Card(
                        modifier = Modifier.weight(1.25f),
                        colors = CardDefaults.cardColors(containerColor = PitchSlate),
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Newspaper, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("MARISEL NEWS", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            }
                            state.news.take(2).forEach { news ->
                                Column {
                                    Text(news.headline, style = MaterialTheme.typography.labelLarge, color = ChampionGold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(news.summary, style = MaterialTheme.typography.labelSmall, color = MutedSteel, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Match Quick Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = MutedSteel, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("MATCHDAY SETTINGS", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AMATEUR" to "Amateur", "PRO" to "Pro", "WORLD_CLASS" to "World Class").forEach { (key, label) ->
                            FilterChip(
                                selected = club.difficulty == key,
                                onClick = { onUpdateMatchSettings(key, club.halfSeconds) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TurfEmerald.copy(alpha = 0.2f),
                                    selectedLabelColor = TurfEmerald,
                                ),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "30s Blitz", 45 to "45s Classic", 60 to "60s Full").forEach { (secs, label) ->
                            FilterChip(
                                selected = club.halfSeconds == secs,
                                onClick = { onUpdateMatchSettings(club.difficulty, secs) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampionGold.copy(alpha = 0.2f),
                                    selectedLabelColor = ChampionGold,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // 8. Career Footer Stats
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CareerStatItem("W-D-L", "${club.matchesWon}-${club.matchesDrawn}-${club.matchesLost}", TurfEmerald)
                    CareerStatItem("GOALS", club.careerGoals.toString(), BroadcastCyan)
                    CareerStatItem("STADIUM", "Lv.${club.stadiumLevel}", ChampionGold)
                }
            }
        }
    }

    if (showEditClubDialog) {
        EditClubIdentityDialog(
            initialName = club.clubName,
            initialCode = club.clubCode,
            initialManager = club.managerName,
            initialStadium = club.stadiumName,
            onDismiss = { showEditClubDialog = false },
            onSave = { name, code, mgr, std ->
                onEditClubIdentity(name, code, mgr, std)
                showEditClubDialog = false
            },
        )
    }
}

@Composable
private fun CreditsPill(credits: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = DugoutSurface,
        border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
    ) {
        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Stars, contentDescription = "Credits", tint = BroadcastCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(credits.toString(), style = MaterialTheme.typography.labelLarge, color = CrispWhite)
        }
    }
}

@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tag),
        colors = CardDefaults.cardColors(containerColor = PitchSlate),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSteel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CareerStatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineLarge, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
    }
}

@Composable
private fun EditClubIdentityDialog(
    initialName: String,
    initialCode: String,
    initialManager: String,
    initialStadium: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var code by remember { mutableStateOf(initialCode) }
    var mgr by remember { mutableStateOf(initialManager) }
    var std by remember { mutableStateOf(initialStadium) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitchSlate,
        title = { Text("Customize Your Club", style = MaterialTheme.typography.headlineMedium, color = CrispWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { if (it.length <= 22) name = it }, label = { Text("Club Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { if (it.length <= 3) code = it.uppercase() }, label = { Text("3-Letter Code (e.g. MFC)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mgr, onValueChange = { if (it.length <= 22) mgr = it }, label = { Text("Manager Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = std, onValueChange = { if (it.length <= 24) std = it }, label = { Text("Stadium Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, code, mgr, std) },
                enabled = name.trim().length >= 2 && code.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedSteel) }
        },
    )
}
