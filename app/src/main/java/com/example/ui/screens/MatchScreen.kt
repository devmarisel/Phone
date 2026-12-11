package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClubEntity
import com.example.data.MatchCompletionSummary
import com.example.data.PlayerEntity
import com.example.engine.FormationLayout
import com.example.engine.MatchCameraMode
import com.example.engine.MatchPhase
import com.example.engine.MatchState
import com.example.engine.TacticalMentality
import com.example.ui.components.Pitch3DRenderer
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
import kotlin.math.hypot

@Composable
fun MatchScreen(
    state: MatchState,
    club: ClubEntity,
    completionSummary: MatchCompletionSummary?,
    onJoystickMove: (Float, Float, Float) -> Unit,
    onSprintChanged: (Boolean) -> Unit,
    onPassOrSwitch: () -> Unit,
    onThroughOrTackle: () -> Unit,
    onSkillMove: () -> Unit,
    onShootOrSprintDown: () -> Unit,
    onShootOrSprintUp: () -> Unit,
    onTogglePause: () -> Unit,
    onSkipIntro: () -> Unit,
    onSetTactics: (TacticalMentality) -> Unit,
    onTakePenalty: (Int) -> Unit,
    onMakeHalftimeSub: (Int, PlayerEntity) -> Unit,
    onStartSecondHalf: () -> Unit,
    onForfeitExit: () -> Unit,
    onFullTimeContinue: () -> Unit,
) {
    var showReplay by remember { mutableStateOf(false) }
    var activeCamera by remember(club.cameraMode) {
        mutableStateOf(
            if (club.cameraMode == "TACTICAL_TOP") MatchCameraMode.TACTICAL_TOP else MatchCameraMode.BROADCAST_3D
        )
    }

    BackHandler {
        when {
            showReplay -> showReplay = false
            state.phase != MatchPhase.FULL_TIME && state.phase != MatchPhase.HALFTIME -> onTogglePause()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumVoid),
    ) {
        // 1. Full-Bleed 3D Broadcast Stadium Canvas
        Pitch3DRenderer(
            state = state,
            cameraMode = activeCamera,
            crowdQuality = club.crowdQuality,
            shadowsEnabled = club.shadowsEnabled,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle Top & Bottom Gradient Vignettes for legible broadcast HUD
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(StadiumVoid.copy(alpha = 0.88f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, StadiumVoid.copy(alpha = 0.72f)))),
        )

        // 2. Top Floating Broadcast Scorebug & Commentary Ticker
        MatchBroadcastHud(
            state = state,
            showCommentary = club.commentaryEnabled,
            cameraMode = activeCamera,
            onToggleCamera = {
                activeCamera = if (activeCamera == MatchCameraMode.BROADCAST_3D) MatchCameraMode.TACTICAL_TOP else MatchCameraMode.BROADCAST_3D
            },
            onCycleTactics = {
                val entries = TacticalMentality.entries
                val next = entries[(entries.indexOf(state.tactics) + 1) % entries.size]
                onSetTactics(next)
            },
            onPauseClick = onTogglePause,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        )

        // Live Set-Piece / Penalty Instruction Banner (non-blocking so pitch remains 100% playable!)
        val liveBannerText = when {
            state.phase == MatchPhase.PENALTY_SHOOTOUT -> {
                if (state.penaltyKickingForUser) {
                    "PENALTY • Aim target with Joystick, hold SHOOT to strike!"
                } else {
                    "DEFEND PENALTY • Steer Joystick LEFT / RIGHT to dive!"
                }
            }
            state.activeSetPiece != null -> {
                val teamTag = if (state.setPieceForUser) state.userClubCode else state.opponentCode
                "$teamTag ${state.activeSetPiece.label} • Aim & press PASS / SHOOT"
            }
            else -> null
        }
        if (liveBannerText != null) {
            Surface(
                color = StadiumVoid.copy(alpha = 0.84f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp),
            ) {
                Text(
                    text = liveBannerText,
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampionGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // Stadium Lineup Intro Card
        AnimatedVisibility(
            visible = state.phase == MatchPhase.LINEUP_INTRO,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StadiumVoid.copy(alpha = 0.92f)),
                border = BorderStroke(1.5.dp, TurfEmerald),
                modifier = Modifier.padding(20.dp),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${state.modeType.label.uppercase()} • ${state.weather.label.uppercase()}", style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${state.userClubName}  VS  ${state.opponentName}", style = MaterialTheme.typography.headlineLarge, color = CrispWhite, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${club.stadiumName} • Cap %,d".format(club.stadiumCapacity), style = MaterialTheme.typography.bodyMedium, color = ChampionGold)
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onSkipIntro) {
                        Text("Tap to Skip Entrance >>", color = TurfEmerald)
                    }
                }
            }
        }

        // VAR Review Overlay
        AnimatedVisibility(
            visible = state.phase == MatchPhase.VAR_REVIEW && state.varBanner != null,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StadiumVoid.copy(alpha = 0.94f),
                border = BorderStroke(2.dp, BroadcastCyan),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("VAR VIDEO REVIEW", style = MaterialTheme.typography.headlineMedium, color = BroadcastCyan)
                    Text("Checking onside line...", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                }
            }
        }

        // Goal Celebration Banner
        AnimatedVisibility(
            visible = state.phase == MatchPhase.GOAL_CELEBRATION && state.lastGoalBanner != null,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StadiumVoid.copy(alpha = 0.92f),
                border = BorderStroke(2.5.dp, ChampionGold),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.lastGoalBanner ?: "GOAL!", style = MaterialTheme.typography.displayMedium, color = ChampionGold, textAlign = TextAlign.Center)
                    if (state.trainingDrill == null) {
                        Text("${state.userClubCode} ${state.userScore} - ${state.aiScore} ${state.opponentCode}", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                    } else {
                        Text("Drill Score: ${state.drillScore + 1} / ${state.drillTotalAttempts}", style = MaterialTheme.typography.headlineMedium, color = TurfEmerald)
                    }
                }
            }
        }

        // 3. Translucent Floating eFootball / FL2027 Touch Controls Deck
        MatchControlsDeck(
            userHasPossession = state.userHasPossession || state.setPieceForUser && state.activeSetPiece != null,
            isPenaltyKick = state.phase == MatchPhase.PENALTY_SHOOTOUT,
            isChargingShot = state.isChargingShot,
            leftHanded = club.controlLayout == "LEFTY",
            sensitivity = club.joystickSensitivity,
            onJoystickMove = onJoystickMove,
            onSprintChanged = onSprintChanged,
            onPassOrSwitch = onPassOrSwitch,
            onThroughOrTackle = onThroughOrTackle,
            onSkillMove = onSkillMove,
            onShootOrSprintDown = onShootOrSprintDown,
            onShootOrSprintUp = onShootOrSprintUp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )

        if (state.phase == MatchPhase.HALFTIME) {
            HalftimeOverlay(
                state = state,
                onSetTactics = onSetTactics,
                onMakeSub = onMakeHalftimeSub,
                onStartSecondHalf = onStartSecondHalf,
            )
        }

        if (state.phase == MatchPhase.PAUSED) {
            AlertDialog(
                onDismissRequest = onTogglePause,
                containerColor = PitchSlate,
                title = {
                    Text(
                        if (state.trainingDrill != null) "DRILL PAUSED" else "MATCH PAUSED",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhite,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (state.trainingDrill != null) {
                                "${state.trainingDrill.title} • Attempt ${state.drillAttempt}/${state.drillTotalAttempts}"
                            } else {
                                "${state.userClubName} ${state.userScore} - ${state.aiScore} ${state.opponentName} (${state.displayMinute}')"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MutedSteel,
                        )
                        if (state.trainingDrill == null) {
                            Text("Live Tactical Mentality", style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TacticalMentality.entries.forEach { m ->
                                    FilterChip(
                                        selected = state.tactics == m,
                                        onClick = { onSetTactics(m) },
                                        label = { Text(m.name.take(4), style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                        if (state.replayFrames.isNotEmpty() && state.trainingDrill == null) {
                            OutlinedButton(onClick = { showReplay = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Replay, contentDescription = null, tint = BroadcastCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Watch Instant Replay", color = BroadcastCyan)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onTogglePause,
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) { Text("Resume") }
                },
                dismissButton = {
                    TextButton(onClick = onForfeitExit) {
                        Text(if (state.trainingDrill != null) "End Drill" else "Forfeit & Exit", color = DangerRed)
                    }
                },
            )
        }

        if (state.phase == MatchPhase.FULL_TIME) {
            FullTimeOverlay(
                state = state,
                summary = completionSummary,
                onWatchHighlights = { showReplay = true },
                onContinue = onFullTimeContinue,
            )
        }

        if (showReplay) {
            ReplayViewerModal(state = state, onDismiss = { showReplay = false })
        }
    }
}

@Composable
private fun MatchBroadcastHud(
    state: MatchState,
    showCommentary: Boolean,
    cameraMode: MatchCameraMode,
    onToggleCamera: () -> Unit,
    onCycleTactics: () -> Unit,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (state.trainingDrill != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StadiumVoid.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(state.trainingDrill.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("${state.drillAttempt}/${state.drillTotalAttempts}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("PTS ${state.drillScore}", style = MaterialTheme.typography.titleMedium, color = ChampionGold, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // TV Broadcast Scorebug Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StadiumVoid.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(state.userKitPrimaryHex)))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(state.userClubCode, style = MaterialTheme.typography.titleMedium, color = CrispWhite, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        val scoreText = if (state.phase == MatchPhase.PENALTY_SHOOTOUT) {
                            "${state.userScore}(${state.userPenalties}) - (${state.aiPenalties})${state.aiScore}"
                        } else {
                            "${state.userScore} - ${state.aiScore}"
                        }
                        Text(scoreText, style = MaterialTheme.typography.headlineMedium, color = ChampionGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.opponentCode, style = MaterialTheme.typography.titleMedium, color = CrispWhite, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(state.opponentColorHex)))
                    }
                }

                // Match Clock Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DugoutSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.55f)),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        val halfTag = when (state.phase) {
                            MatchPhase.PENALTY_SHOOTOUT -> "PEN"
                            MatchPhase.EXTRA_TIME_FIRST -> "ET1"
                            MatchPhase.EXTRA_TIME_SECOND -> "ET2"
                            else -> if (state.isSecondHalf) "2ND" else "1ST"
                        }
                        Text(halfTag, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (state.phase == MatchPhase.PENALTY_SHOOTOUT) "R${state.penaltyRound + 1}" else "${state.displayMinute}'",
                            style = MaterialTheme.typography.titleMedium,
                            color = TurfEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.displayMinute >= 88 && state.phase != MatchPhase.PENALTY_SHOOTOUT) {
                            Text("+${state.addedTimeMinutes}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                        }
                    }
                }
            }

            // Tactics / Camera / Pause Cluster
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.trainingDrill == null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StadiumVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable(onClick = onCycleTactics),
                    ) {
                        Text(
                            text = state.tactics.name.take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = TurfEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        )
                    }
                }
                IconButton(onClick = onToggleCamera, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera: ${cameraMode.label}", tint = BroadcastCyan)
                }
                IconButton(onClick = onPauseClick, modifier = Modifier.size(44.dp).testTag("match_pause_button")) {
                    Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause_match), tint = CrispWhite)
                }
            }
        }
        if (showCommentary) {
            Text(
                text = state.commentary,
                style = MaterialTheme.typography.labelMedium,
                color = CrispWhite.copy(alpha = 0.88f),
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun MatchControlsDeck(
    userHasPossession: Boolean,
    isPenaltyKick: Boolean,
    isChargingShot: Boolean,
    leftHanded: Boolean,
    sensitivity: Float,
    onJoystickMove: (Float, Float, Float) -> Unit,
    onSprintChanged: (Boolean) -> Unit,
    onPassOrSwitch: () -> Unit,
    onThroughOrTackle: () -> Unit,
    onSkillMove: () -> Unit,
    onShootOrSprintDown: () -> Unit,
    onShootOrSprintUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stick: @Composable () -> Unit = { VirtualJoystick(sensitivity = sensitivity, onMove = onJoystickMove) }
    val pads: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!isPenaltyKick) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArcadeActionButton("D", "SKILL", Color(0xFFA855F7), 46, false, "btn_skill", onSkillMove, {})
                    ArcadeActionButton("S", "SPRINT", TurfEmerald, 48, false, "btn_sprint", { onSprintChanged(true) }, { onSprintChanged(false) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!isPenaltyKick) {
                    ArcadeActionButton("B", if (userHasPossession) "PASS" else "SWITCH", BroadcastCyan, 52, false, "btn_pass_switch", onPassOrSwitch, {})
                    ArcadeActionButton("C", if (userHasPossession) "THROUGH" else "TACKLE", ChampionGold, 52, false, "btn_lob_tackle", onThroughOrTackle, {})
                }
                ArcadeActionButton(
                    keyLabel = "A",
                    actionLabel = if (userHasPossession || isPenaltyKick) "SHOOT" else "PRESS",
                    accentColor = if (userHasPossession || isPenaltyKick) DangerRed else TurfEmerald,
                    sizeDp = 62,
                    isPressedHighlight = isChargingShot,
                    testTag = "btn_shoot_press",
                    onPressDown = onShootOrSprintDown,
                    onPressUp = onShootOrSprintUp,
                )
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (leftHanded) {
            pads()
            stick()
        } else {
            stick()
            pads()
        }
    }
}

@Composable
private fun VirtualJoystick(
    sensitivity: Float,
    onMove: (Float, Float, Float) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .size(118.dp)
            .clip(CircleShape)
            .background(StadiumVoid.copy(alpha = 0.42f))
            .border(1.8.dp, CrispWhite.copy(alpha = 0.28f), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(sensitivity) {
                val maxRadius = size.width * 0.36f
                val center = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    fun update(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onMove((clamped.x / maxRadius).coerceIn(-1f, 1f), (clamped.y / maxRadius).coerceIn(-1f, 1f), sensitivity)
                    }
                    update(down.position)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            knobOffset = Offset.Zero
                            onMove(0f, 0f, sensitivity)
                            break
                        }
                        change.consume()
                        update(change.position)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = TurfEmerald.copy(alpha = 0.14f), radius = size.width * 0.42f, center = c, style = Stroke(2f))
            val knobCenter = c + knobOffset
            drawCircle(color = TurfEmerald.copy(alpha = 0.78f), radius = size.width * 0.19f, center = knobCenter)
            drawCircle(color = CrispWhite.copy(alpha = 0.9f), radius = size.width * 0.19f, center = knobCenter, style = Stroke(2.2f))
        }
    }
}

@Composable
private fun ArcadeActionButton(
    keyLabel: String,
    actionLabel: String,
    accentColor: Color,
    sizeDp: Int,
    isPressedHighlight: Boolean,
    testTag: String,
    onPressDown: () -> Unit,
    onPressUp: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val active = pressed || isPressedHighlight
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(if (active) accentColor.copy(alpha = 0.92f) else StadiumVoid.copy(alpha = 0.56f))
                .border(2.dp, accentColor.copy(alpha = 0.9f), CircleShape)
                .testTag(testTag)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        pressed = true
                        onPressDown()
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                pressed = false
                                onPressUp()
                                break
                            }
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(keyLabel, style = MaterialTheme.typography.titleLarge, color = if (active) StadiumVoid else CrispWhite, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = CrispWhite, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HalftimeOverlay(
    state: MatchState,
    onSetTactics: (TacticalMentality) -> Unit,
    onMakeSub: (Int, PlayerEntity) -> Unit,
    onStartSecondHalf: () -> Unit,
) {
    var selectedStarterId by remember { mutableStateOf<Int?>(null) }
    val userStarters = state.players.filter { it.isUserTeam && it.position != "GK" && !it.isSentOff }

    Box(
        modifier = Modifier.fillMaxSize().background(StadiumVoid.copy(alpha = 0.92f)).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PitchSlate),
            border = BorderStroke(1.5.dp, ChampionGold.copy(alpha = 0.6f)),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("HALF-TIME", style = MaterialTheme.typography.displayMedium, color = ChampionGold)
                Text("${state.userClubCode} ${state.userScore} - ${state.aiScore} ${state.opponentCode} • Subs ${state.subsUsed}/3", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MatchStatCol("SHOTS", "${state.stats.userShots} - ${state.stats.aiShots}")
                    MatchStatCol("ON TARGET", "${state.stats.userShotsOnTarget} - ${state.stats.aiShotsOnTarget}")
                    MatchStatCol("POSS", "${state.stats.userPossessionPercent}%")
                    MatchStatCol("CORNERS", "${state.stats.userCorners} - ${state.stats.aiCorners}")
                }
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TacticalMentality.entries.forEach { m ->
                        FilterChip(selected = state.tactics == m, onClick = { onSetTactics(m) }, label = { Text(m.name.take(5), style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (state.subsUsed < 3 && state.benchPlayers.isNotEmpty()) {
                    Text(if (selectedStarterId == null) "Tap starter to sub:" else "Tap bench player:", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(160.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selectedStarterId == null) {
                            items(userStarters, key = { it.id }) { p ->
                                Surface(modifier = Modifier.fillMaxWidth().clickable { selectedStarterId = p.id }, color = DugoutSurface, shape = RoundedCornerShape(10.dp)) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.position} • ${p.name} (${p.ovr})", color = CrispWhite, style = MaterialTheme.typography.bodyMedium)
                                        Text("Stam ${p.currentStamina.toInt()}%", color = if (p.currentStamina > 50f) TurfEmerald else ChampionGold, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        } else {
                            items(state.benchPlayers, key = { it.id }) { sub ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedStarterId?.let { onMakeSub(it, sub) }
                                        selectedStarterId = null
                                    },
                                    color = CardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = TurfEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("${sub.position} • ${sub.name}", color = CrispWhite, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text("OVR ${sub.ovr}", color = ChampionGold, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onStartSecondHalf,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_second_half_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("START 2ND HALF", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FullTimeOverlay(
    state: MatchState,
    summary: MatchCompletionSummary?,
    onWatchHighlights: () -> Unit,
    onContinue: () -> Unit,
) {
    val isDrill = state.trainingDrill != null
    val resultHeadline = when {
        isDrill -> "SESSION COMPLETE"
        state.userScore > state.aiScore -> "VICTORY!"
        state.userScore == state.aiScore -> "DRAW"
        else -> "FULL TIME"
    }
    val headlineColor = when {
        isDrill && state.drillScore >= 3 -> TurfEmerald
        isDrill -> BroadcastCyan
        state.userScore > state.aiScore -> TurfEmerald
        state.userScore == state.aiScore -> BroadcastCyan
        else -> DangerRed
    }

    Box(
        modifier = Modifier.fillMaxSize().background(StadiumVoid.copy(alpha = 0.92f)).padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PitchSlate),
            border = BorderStroke(1.5.dp, headlineColor.copy(alpha = 0.7f)),
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(resultHeadline, style = MaterialTheme.typography.displayMedium, color = headlineColor)
                Spacer(modifier = Modifier.height(6.dp))
                if (isDrill) {
                    Text(
                        text = "${state.drillScore} / ${state.drillTotalAttempts} GOALS/STOPS",
                        style = MaterialTheme.typography.displayMedium,
                        color = CrispWhite,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(state.trainingDrill?.boostLabel ?: "", style = MaterialTheme.typography.titleMedium, color = TurfEmerald)
                } else {
                    Text("${state.userClubCode}  ${state.userScore}  -  ${state.aiScore}  ${state.opponentCode}", style = MaterialTheme.typography.displayLarge, color = CrispWhite)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        MatchStatCol("SHOTS", "${state.stats.userShots}-${state.stats.aiShots}")
                        MatchStatCol("ON TGT", "${state.stats.userShotsOnTarget}-${state.stats.aiShotsOnTarget}")
                        MatchStatCol("PASSES", "${state.stats.userPasses}")
                        MatchStatCol("POSS", "${state.stats.userPossessionPercent}%")
                    }
                }
                if (summary != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = DugoutSurface, border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ChampionGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("+${summary.coinsEarned} Coins  •  +${summary.creditsEarned} Credits", style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                            }
                            if (summary.headline.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (summary.wonTitle) {
                                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ChampionGold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(summary.headline, style = MaterialTheme.typography.titleMedium, color = ChampionGold, textAlign = TextAlign.Center)
                                }
                            } else if (summary.promoted) {
                                Text("PROMOTED TO ${FormationLayout.divisionLabel(summary.newDivision).uppercase()}!", style = MaterialTheme.typography.titleMedium, color = TurfEmerald)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (!isDrill && (state.replayFrames.isNotEmpty() || state.goalHighlights.isNotEmpty())) {
                    OutlinedButton(onClick = onWatchHighlights, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.Replay, contentDescription = null, tint = BroadcastCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WATCH HIGHLIGHTS & REPLAYS", color = BroadcastCyan)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("fulltime_continue_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("CONTINUE", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun MatchStatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = CrispWhite, fontWeight = FontWeight.Bold)
    }
}
