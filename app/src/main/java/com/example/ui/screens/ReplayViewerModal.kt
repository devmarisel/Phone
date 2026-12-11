package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.engine.MatchCameraMode
import com.example.engine.MatchState
import com.example.ui.components.ReplayPitchCanvas
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PitchSlate
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald
import kotlinx.coroutines.delay

@Composable
fun ReplayViewerModal(
    state: MatchState,
    onDismiss: () -> Unit,
) {
    val clips = if (state.goalHighlights.isNotEmpty()) {
        state.goalHighlights
    } else {
        listOf(state.replayFrames).filter { it.isNotEmpty() }
    }
    if (clips.isEmpty()) {
        onDismiss()
        return
    }

    var clipIndex by remember { mutableIntStateOf(0) }
    val activeClip = clips[clipIndex.coerceIn(0, clips.lastIndex)]
    var frameIndex by remember(clipIndex) { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var slowMo by remember { mutableStateOf(true) }
    var cameraMode by remember { mutableStateOf(MatchCameraMode.BROADCAST_3D) }

    LaunchedEffect(isPlaying, slowMo, clipIndex, activeClip.size) {
        while (isPlaying && activeClip.isNotEmpty()) {
            delay(if (slowMo) 55L else 24L)
            frameIndex = (frameIndex + 1) % activeClip.size
        }
    }

    val currentFrame = activeClip[frameIndex.coerceIn(0, activeClip.lastIndex)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumVoid.copy(alpha = 0.94f))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PitchSlate),
            border = BorderStroke(1.5.dp, ChampionGold),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("INSTANT REPLAY & HIGHLIGHTS", style = MaterialTheme.typography.titleLarge, color = ChampionGold)
                        Text(
                            text = state.highlightLabels.getOrNull(clipIndex) ?: "Recent Match Action (${currentFrame.minute}')",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close replay", tint = CrispWhite)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Clip Selector if multiple goals
                if (clips.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        clips.indices.forEach { idx ->
                            FilterChip(
                                selected = clipIndex == idx,
                                onClick = { clipIndex = idx },
                                label = { Text("Highlight ${idx + 1}") },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                    ReplayPitchCanvas(
                        frame = currentFrame,
                        userKitHex = state.userKitPrimaryHex,
                        opponentKitHex = state.opponentColorHex,
                        cameraMode = cameraMode,
                    )
                    Surface(
                        color = StadiumVoid.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    ) {
                        Text(
                            text = if (slowMo) "0.5x SLOW-MO" else "1.0x LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                var sliderPos by remember(frameIndex) { mutableFloatStateOf(frameIndex.toFloat()) }
                Slider(
                    value = sliderPos,
                    onValueChange = {
                        isPlaying = false
                        sliderPos = it
                        frameIndex = it.toInt().coerceIn(0, (activeClip.size - 1).coerceAtLeast(0))
                    },
                    valueRange = 0f..(activeClip.size - 1).coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = TurfEmerald, activeTrackColor = TurfEmerald),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { isPlaying = !isPlaying },
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumVoid),
                    ) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play")
                    }

                    FilterChip(
                        selected = slowMo,
                        onClick = { slowMo = !slowMo },
                        label = { Text("Slow-Mo 0.5x", color = CrispWhite) },
                    )

                    FilterChip(
                        selected = cameraMode == MatchCameraMode.TACTICAL_TOP,
                        onClick = {
                            cameraMode = if (cameraMode == MatchCameraMode.BROADCAST_3D) MatchCameraMode.TACTICAL_TOP else MatchCameraMode.BROADCAST_3D
                        },
                        leadingIcon = { Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (cameraMode == MatchCameraMode.BROADCAST_3D) "3D Cam" else "Top Cam", color = MutedSteel) },
                    )
                }
            }
        }
    }
}
