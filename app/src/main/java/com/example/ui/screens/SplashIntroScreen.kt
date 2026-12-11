package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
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
fun SplashIntroScreen(
    onFinished: () -> Unit,
) {
    val tips = remember {
        listOf(
            "TIP: Hold Shoot (A) and steer the joystick to bend finesse shots into the top corner.",
            "TIP: Tap Skill (D) when dribbling to burst past tight defenders.",
            "TIP: Upgrade your Stadium in the Club tab to boost matchday gate income.",
            "TIP: Promote 17-year-old prodigies from your Youth Academy for long-term OVR growth.",
            "TIP: Challenge players worldwide in 1v1 Online Arena using live room codes.",
        )
    }

    var progress by remember { mutableFloatStateOf(0f) }
    var tipIndex by remember { mutableIntStateOf(0) }

    val pulseTransition = rememberInfiniteTransition(label = "crestPulse")
    val crestScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scale",
    )

    LaunchedEffect(Unit) {
        val steps = 32
        for (i in 1..steps) {
            delay(50L)
            progress = i / steps.toFloat()
            if (i % 12 == 0) {
                tipIndex = (tipIndex + 1) % tips.size
            }
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumVoid),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_stadium_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.42f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            StadiumVoid.copy(alpha = 0.5f),
                            StadiumVoid.copy(alpha = 0.85f),
                            StadiumVoid,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .safeDrawingPadding()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "MARISEL DEV PRESENTS",
                style = MaterialTheme.typography.labelLarge,
                color = BroadcastCyan,
            )
            Spacer(modifier = Modifier.height(18.dp))

            Image(
                painter = painterResource(id = R.drawable.img_club_crest),
                contentDescription = "Marisel Football Crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .scale(crestScale)
                    .clip(RoundedCornerShape(28.dp))
                    .border(3.dp, ChampionGold, RoundedCornerShape(28.dp)),
            )

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "MARISEL FOOTBALL",
                style = MaterialTheme.typography.displayLarge,
                color = CrispWhite,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "NEXT-GEN MOBILE FOOTBALL SIMULATION",
                style = MaterialTheme.typography.labelLarge,
                color = TurfEmerald,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(34.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = TurfEmerald,
                trackColor = PitchSlate,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PitchSlate.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tips[tipIndex],
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSteel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(
                onClick = onFinished,
                modifier = Modifier.height(48.dp).testTag("splash_skip_button"),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("ENTER STADIUM", color = TurfEmerald, fontWeight = FontWeight.Bold)
            }
        }
    }
}
