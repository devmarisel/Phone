package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
fun ClubManagementScreen(
    state: ClubUiState.Ready,
    currentUserId: String,
    userDisplayName: String?,
    isGuest: Boolean = false,
    onLinkGoogleAccount: () -> Unit = {},
    onEditClubIdentity: (String, String, String?, String?) -> Unit,
    onUpdateClubKits: (Long, Long, Long, String, Int) -> Unit,
    onUpgradeFacility: (String) -> Unit,
    onRecruitYouthProspect: () -> Unit,
    onRecoverFitness: () -> Unit,
    onUpdateAudioGraphicsSettings: (String, Int, String, Boolean, String, Float, Float, Boolean, String, Float) -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Manager & Kits", "Stadium & HQ", "Profile & Help", "Settings")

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
                    modifier = Modifier.testTag("club_tab_$idx"),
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
            0 -> ManagerAndKitsSection(state, onEditClubIdentity, onUpdateClubKits)
            1 -> StadiumAndFacilitiesSection(state, onUpgradeFacility, onRecruitYouthProspect, onRecoverFitness)
            2 -> ProfileAndHelpSection(state, currentUserId, userDisplayName, isGuest, onLinkGoogleAccount)
            3 -> SettingsSection(state, isGuest, onLinkGoogleAccount, onUpdateAudioGraphicsSettings, onSignOut)
        }
    }
}

@Composable
private fun ManagerAndKitsSection(
    state: ClubUiState.Ready,
    onEditClubIdentity: (String, String, String?, String?) -> Unit,
    onUpdateClubKits: (Long, Long, Long, String, Int) -> Unit,
) {
    val club = state.club
    var clubName by remember(club.clubName) { mutableStateOf(club.clubName) }
    var clubCode by remember(club.clubCode) { mutableStateOf(club.clubCode) }
    var managerName by remember(club.managerName) { mutableStateOf(club.managerName) }
    var stadiumName by remember(club.stadiumName) { mutableStateOf(club.stadiumName) }

    val swatches = listOf(0xFF00E676L, 0xFF38BDF8L, 0xFFEF4444L, 0xFFF59E0BL, 0xFFA855F7L, 0xFFE2E8F0L)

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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MANAGER CAREER", style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                    Text("${club.managerName} • Level ${club.managerLevel} (${club.managerXp} XP)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    LinearProgressIndicator(
                        progress = { ((club.managerXp % 250) / 250f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = ChampionGold,
                        trackColor = CardElevated,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Reputation: ${club.reputation}/99", style = MaterialTheme.typography.bodyMedium, color = BroadcastCyan)
                        Text("Board Confidence: ${club.boardConfidence}%", style = MaterialTheme.typography.bodyMedium, color = TurfEmerald)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Checkroom, contentDescription = null, tint = TurfEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("KIT & CREST CREATOR", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TeamCrestCircle(shortCode = club.clubCode, colorHex = club.homeKitPrimaryHex, sizeDp = 52)
                        Text("Active Kit: ${club.selectedKit} • Crest Style #${club.crestStyle + 1}", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HOME", "AWAY", "THIRD").forEach { k ->
                            FilterChip(
                                selected = club.selectedKit == k,
                                onClick = { onUpdateClubKits(club.homeKitPrimaryHex, club.awayKitPrimaryHex, club.thirdKitPrimaryHex, k, club.crestStyle) },
                                label = { Text(k) },
                            )
                        }
                    }
                    Text("Home Kit Primary Color", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        swatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(2.dp, if (club.homeKitPrimaryHex == hex) CrispWhite else Color.Transparent, CircleShape)
                                    .clickable {
                                        onUpdateClubKits(hex, club.awayKitPrimaryHex, club.thirdKitPrimaryHex, club.selectedKit, club.crestStyle)
                                    },
                            )
                        }
                    }
                    Text("Crest Emblem Style", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..3).forEach { s ->
                            FilterChip(
                                selected = club.crestStyle == s,
                                onClick = { onUpdateClubKits(club.homeKitPrimaryHex, club.awayKitPrimaryHex, club.thirdKitPrimaryHex, club.selectedKit, s) },
                                label = { Text("Shield ${s + 1}") },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CLUB & STADIUM IDENTITY", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    OutlinedTextField(value = clubName, onValueChange = { if (it.length <= 22) clubName = it }, label = { Text("Club Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = clubCode, onValueChange = { if (it.length <= 3) clubCode = it.uppercase() }, label = { Text("Club Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = managerName, onValueChange = { if (it.length <= 22) managerName = it }, label = { Text("Manager Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = stadiumName, onValueChange = { if (it.length <= 24) stadiumName = it }, label = { Text("Stadium Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onEditClubIdentity(clubName, clubCode, managerName, stadiumName) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) { Text("Update Identity", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun StadiumAndFacilitiesSection(
    state: ClubUiState.Ready,
    onUpgradeFacility: (String) -> Unit,
    onRecruitYouthProspect: () -> Unit,
    onRecoverFitness: () -> Unit,
) {
    val club = state.club
    val facilities = listOf(
        Triple("STADIUM", "${club.stadiumName} (%,d Seats)".format(club.stadiumCapacity), club.stadiumLevel to club.stadiumUpgradeCost),
        Triple("TRAINING", "Training Complex (-6% upgrade cost/lv)", club.trainingLevel to club.trainingUpgradeCost),
        Triple("ACADEMY", "Youth Academy (+3 prospect OVR/lv)", club.academyLevel to club.academyUpgradeCost),
        Triple("MEDICAL", "Medical Lab (cheaper squad recovery)", club.medicalLevel to club.medicalUpgradeCost),
        Triple("SCOUTING", "Scouting Network (-5% transfer fees/lv)", club.scoutingLevel to club.scoutingUpgradeCost),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Stadium, contentDescription = null, tint = TurfEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("YOUTH ACADEMY & MEDICAL", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRecruitYouthProspect,
                            enabled = club.coins >= 250,
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scout Youth (250)", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRecoverFitness,
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, BroadcastCyan),
                        ) { Text("Heal Squad", color = BroadcastCyan, style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }

        items(facilities) { (type, desc, levelAndCost) ->
            val (lvl, cost) = levelAndCost
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Apartment, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$type • Level $lvl / 5", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    }
                    Button(
                        onClick = { onUpgradeFacility(type) },
                        enabled = lvl < 5 && club.coins >= cost,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                    ) { Text(if (lvl >= 5) "MAX" else "$cost C", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
private fun ProfileAndHelpSection(
    state: ClubUiState.Ready,
    currentUserId: String,
    userDisplayName: String?,
    isGuest: Boolean,
    onLinkGoogleAccount: () -> Unit,
) {
    val club = state.club
    val mariselId = remember(currentUserId, isGuest) {
        if (isGuest) "GUEST (Local Save)" else "MR-${currentUserId.take(6).uppercase()}"
    }
    val winPct = if (club.matchesPlayed == 0) 0 else (club.matchesWon * 100 / club.matchesPlayed)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, if (isGuest) ChampionGold else TurfEmerald.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MARISEL FOOTBALL PROFILE", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    Text("Player: ${if (isGuest) "Guest Manager" else (userDisplayName ?: club.managerName)}", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                    Text("MARISEL ID: $mariselId", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    Text("Matches: ${club.matchesPlayed} • Wins: ${club.matchesWon} ($winPct%) • Goals: ${club.careerGoals} • Trophies: ${club.trophies}", style = MaterialTheme.typography.bodyMedium, color = TurfEmerald)
                    if (isGuest) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onLinkGoogleAccount,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("link_google_profile_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                        ) { Text("Link Google Account for Cloud Sync", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DugoutSurface),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null, tint = BroadcastCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GAMEPLAY & CONTROLS GUIDE", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    Text("• Virtual Joystick: Steer active player & bend shot/pass direction.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    Text("• B (Pass / Switch): Ground pass in possession, or switch defender without the ball.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    Text("• C (Through / Tackle): Threaded through-ball in attack, or clean tackle in defense.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    Text("• D (Skill): Burst dribble & beat defenders 1v1.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    Text("• A (Shoot / Sprint): Hold to charge shot power on offense, or hold to sprint off-ball.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                    Text("• Camera Button (Top Bar): Switch live between 3D Broadcast and 2D Tactical camera.", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                }
            }
        }

        item {
            Text("CLUB NEWS FEED", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
        }
        items(state.news.take(10)) { n ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("[${n.category}] ${n.headline}", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    Text(n.summary, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    state: ClubUiState.Ready,
    isGuest: Boolean,
    onLinkGoogleAccount: () -> Unit,
    onUpdateAudioGraphicsSettings: (String, Int, String, Boolean, String, Float, Float, Boolean, String, Float) -> Unit,
    onSignOut: () -> Unit,
) {
    val c = state.club
    var graphics by remember(c.graphicsPreset) { mutableStateOf(c.graphicsPreset) }
    var fps by remember(c.targetFps) { mutableIntStateOf(c.targetFps) }
    var camera by remember(c.cameraMode) { mutableStateOf(c.cameraMode) }
    var crowd by remember(c.crowdQuality) { mutableStateOf(c.crowdQuality) }
    var shadows by remember(c.shadowsEnabled) { mutableStateOf(c.shadowsEnabled) }
    var commentary by remember(c.commentaryEnabled) { mutableStateOf(c.commentaryEnabled) }
    var musicVol by remember(c.musicVolume) { mutableFloatStateOf(c.musicVolume) }
    var sfxVol by remember(c.sfxVolume) { mutableFloatStateOf(c.sfxVolume) }
    var layout by remember(c.controlLayout) { mutableStateOf(c.controlLayout) }
    var sens by remember(c.joystickSensitivity) { mutableFloatStateOf(c.joystickSensitivity) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PitchSlate),
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = BroadcastCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GRAPHICS, AUDIO & CONTROLS", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                    }
                    Text("Graphics Preset", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LOW", "BALANCED", "HIGH").forEach { g ->
                            FilterChip(selected = graphics == g, onClick = { graphics = g }, label = { Text(g) })
                        }
                    }
                    Text("Target FPS & Camera", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("${f} FPS") })
                        }
                        FilterChip(selected = camera == "BROADCAST_3D", onClick = { camera = "BROADCAST_3D" }, label = { Text("3D Broadcast") })
                        FilterChip(selected = camera == "TACTICAL_TOP", onClick = { camera = "TACTICAL_TOP" }, label = { Text("2D Top") })
                    }
                    Text("Crowd Quality", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { q ->
                            FilterChip(selected = crowd == q, onClick = { crowd = q }, label = { Text(q) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dynamic Shadows", color = CrispWhite)
                        Switch(checked = shadows, onCheckedChange = { shadows = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Match Commentary Banner", color = CrispWhite)
                        Switch(checked = commentary, onCheckedChange = { commentary = it })
                    }
                    Text("Stadium Ambience Volume: ${(musicVol * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Slider(value = musicVol, onValueChange = { musicVol = it })
                    Text("Match SFX Volume: ${(sfxVol * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Slider(value = sfxVol, onValueChange = { sfxVol = it })

                    Text("Control Layout", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = layout == "STANDARD", onClick = { layout = "STANDARD" }, label = { Text("Standard") })
                        FilterChip(selected = layout == "LEFTY", onClick = { layout = "LEFTY" }, label = { Text("Left-Handed") })
                    }
                    Text("Joystick Sensitivity: ${"%.1f".format(sens)}x", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                    Slider(value = sens, onValueChange = { sens = it }, valueRange = 0.7f..1.4f)

                    Button(
                        onClick = {
                            onUpdateAudioGraphicsSettings(graphics, fps, camera, shadows, crowd, musicVol, sfxVol, commentary, layout, sens)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) { Text("Save Settings", fontWeight = FontWeight.Bold) }
                }
            }
        }

        if (isGuest) {
            item {
                Button(
                    onClick = onLinkGoogleAccount,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = StadiumVoid),
                ) { Text("Link & Sign in with Google", fontWeight = FontWeight.Bold) }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGuest) "Return to Login Screen" else "Sign Out of Marisel Account", color = DangerRed)
            }
        }
    }
}
