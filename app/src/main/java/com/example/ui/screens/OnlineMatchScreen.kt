package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MatchRoom
import com.example.engine.BallState
import com.example.engine.MatchCameraMode
import com.example.engine.MatchState
import com.example.engine.PitchPlayer
import com.example.ui.components.Pitch3DRenderer
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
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
fun OnlineMatchScreen(
    room: MatchRoom,
    hostSimState: MatchState?,
    isHost: Boolean,
    onJoystickMove: (Float, Float) -> Unit,
    onPassOrSwitch: () -> Unit,
    onThroughOrTackle: () -> Unit,
    onShootDown: () -> Unit,
    onShootUp: () -> Unit,
    onForfeitExit: () -> Unit,
    onLeaveFinished: () -> Unit,
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    var cameraMode by remember { mutableStateOf(MatchCameraMode.BROADCAST_3D) }

    BackHandler {
        if (room.status == "FINISHED") onLeaveFinished() else showLeaveDialog = true
    }

    val displayHostScore = if (isHost && hostSimState != null) hostSimState.userScore else room.hostScore.toInt()
    val displayGuestScore = if (isHost && hostSimState != null) hostSimState.aiScore else room.guestScore.toInt()
    val displayMinute = if (isHost && hostSimState != null) hostSimState.displayMinute else room.matchMinute.toInt()
    val displayEvent = if (isHost && hostSimState != null) hostSimState.commentary else room.lastEvent

    val renderedState = if (isHost && hostSimState != null) {
        hostSimState
    } else {
        val bx = room.ballX.toFloat().coerceIn(0.05f, 0.95f)
        val by = room.ballY.toFloat().coerceIn(0.07f, 0.93f)
        val hx = room.hostPlayerX.toFloat().coerceIn(0.05f, 0.95f)
        val hy = room.hostPlayerY.toFloat().coerceIn(0.07f, 0.93f)
        val gx = room.guestPlayerX.toFloat().coerceIn(0.05f, 0.95f)
        val gy = room.guestPlayerY.toFloat().coerceIn(0.07f, 0.93f)
        MatchState(
            userClubName = room.hostClubName,
            userClubCode = room.hostClubCode,
            opponentName = room.guestClubName ?: "Guest",
            opponentCode = room.guestClubCode ?: "OPP",
            opponentColorHex = 0xFF38BDF8,
            userScore = displayHostScore,
            aiScore = displayGuestScore,
            controlledPlayerId = 2002,
            cameraX = (0.50f + (bx - 0.50f) * 0.44f).coerceIn(0.32f, 0.68f),
            cameraY = by.coerceIn(0.22f, 0.78f),
            ball = BallState(x = bx, y = by),
            players = listOf(
                PitchPlayer(1001, room.hostClubCode, "GK", 1, 75, 70, 60, 70, 75, 80, 100f, true, 0, 0.5f, 0.91f, 0.5f, 0.91f, dirY = -1f),
                PitchPlayer(1002, room.hostClubCode, "FWD", 9, 78, 80, 78, 76, 60, 80, 100f, true, 1, hx, hy, hx, hy, dirY = -1f),
                PitchPlayer(2001, room.guestClubCode ?: "OPP", "GK", 1, 75, 70, 60, 70, 75, 80, 100f, false, 0, 0.5f, 0.09f, 0.5f, 0.09f, dirY = 1f),
                PitchPlayer(2002, room.guestClubCode ?: "OPP", "FWD", 10, 78, 80, 78, 76, 60, 80, 100f, false, 1, gx, gy, gx, gy, dirY = 1f),
            ),
            commentary = displayEvent,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumVoid),
    ) {
        // 1. Full-Bleed 3D Broadcast Stadium Pitch
        Pitch3DRenderer(
            state = renderedState,
            cameraMode = cameraMode,
            crowdQuality = "MEDIUM",
            shadowsEnabled = true,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(StadiumVoid.copy(alpha = 0.88f), Color.Transparent))),
        )

        // Online Broadcast Scorebug
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StadiumVoid.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(room.hostClubCode, style = MaterialTheme.typography.titleMedium, color = TurfEmerald, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$displayHostScore  -  $displayGuestScore",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChampionGold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(room.guestClubCode ?: "OPP", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DugoutSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "LIVE ${displayMinute}'",
                        style = MaterialTheme.typography.titleMedium,
                        color = TurfEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }

                Row {
                    IconButton(
                        onClick = {
                            cameraMode = if (cameraMode == MatchCameraMode.BROADCAST_3D) MatchCameraMode.TACTICAL_TOP else MatchCameraMode.BROADCAST_3D
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = BroadcastCyan)
                    }
                    IconButton(
                        onClick = { if (room.status == "FINISHED") onLeaveFinished() else showLeaveDialog = true },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit online match", tint = CrispWhite)
                    }
                }
            }
            Text(
                text = displayEvent,
                style = MaterialTheme.typography.labelMedium,
                color = CrispWhite.copy(alpha = 0.86f),
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp),
            )
        }

        // Bottom Online Floating Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            OnlineJoystick(onMove = onJoystickMove)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OnlinePad("B", "PASS", BroadcastCyan, 54, onPassOrSwitch) {}
                OnlinePad("C", "TACKLE", ChampionGold, 54, onThroughOrTackle) {}
                OnlinePad("A", "SHOOT", DangerRed, 64, onShootDown, onShootUp)
            }
        }

        if (room.status == "FINISHED") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StadiumVoid.copy(alpha = 0.9f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitchSlate),
                    border = BorderStroke(1.5.dp, ChampionGold),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("ONLINE MATCH COMPLETE", style = MaterialTheme.typography.headlineLarge, color = ChampionGold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${room.hostClubCode}  $displayHostScore - $displayGuestScore  ${room.guestClubCode ?: "OPP"}",
                            style = MaterialTheme.typography.displayLarge,
                            color = CrispWhite,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(room.lastEvent, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onLeaveFinished,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                        ) {
                            Text("BACK TO ARENA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showLeaveDialog) {
            AlertDialog(
                onDismissRequest = { showLeaveDialog = false },
                containerColor = PitchSlate,
                title = { Text("Leave Online Match?", color = CrispWhite) },
                text = { Text("Leaving early forfeits the match.", color = MutedSteel) },
                confirmButton = {
                    Button(
                        onClick = {
                            showLeaveDialog = false
                            onForfeitExit()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = CrispWhite),
                    ) {
                        Text("Forfeit & Exit")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLeaveDialog = false }) {
                        Text("Stay", color = TurfEmerald)
                    }
                },
            )
        }
    }
}

@Composable
private fun OnlineJoystick(onMove: (Float, Float) -> Unit) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(StadiumVoid.copy(alpha = 0.42f))
            .border(1.8.dp, CrispWhite.copy(alpha = 0.28f), CircleShape)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                val c = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    fun update(pos: Offset) {
                        val d = pos - c
                        val len = hypot(d.x, d.y)
                        val clamped = if (len > maxR) d * (maxR / len) else d
                        knob = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                    update(down.position)
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Main)
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            knob = Offset.Zero
                            onMove(0f, 0f)
                            break
                        }
                        ch.consume()
                        update(ch.position)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = BroadcastCyan.copy(alpha = 0.78f), radius = size.width * 0.2f, center = c + knob)
            drawCircle(color = CrispWhite, radius = size.width * 0.2f, center = c + knob, style = Stroke(2f))
        }
    }
}

@Composable
private fun OnlinePad(
    key: String,
    label: String,
    color: Color,
    sizeDp: Int,
    onDown: () -> Unit,
    onUp: () -> Unit,
) {
    var active by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(if (active) color.copy(alpha = 0.92f) else StadiumVoid.copy(alpha = 0.56f))
                .border(2.dp, color, CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        active = true
                        onDown()
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Main)
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch == null || !ch.pressed) {
                                active = false
                                onUp()
                                break
                            }
                            ch.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(key, style = MaterialTheme.typography.headlineMedium, color = if (active) StadiumVoid else CrispWhite, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = CrispWhite, fontWeight = FontWeight.Bold)
    }
}
