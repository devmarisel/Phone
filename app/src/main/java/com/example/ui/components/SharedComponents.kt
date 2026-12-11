package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.StadiumVoid
import com.example.ui.theme.TurfEmerald

@Composable
fun CoinsPill(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = DugoutSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ChampionGold.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Club coins",
                tint = ChampionGold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.titleLarge,
                color = CrispWhite,
            )
        }
    }
}

@Composable
fun TrophyPill(trophies: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = DugoutSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Trophies",
                tint = ChampionGold,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = trophies.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = CrispWhite,
            )
        }
    }
}

@Composable
fun OvrBadge(ovr: Int, modifier: Modifier = Modifier) {
    val bgColor = when {
        ovr >= 85 -> ChampionGold
        ovr >= 75 -> TurfEmerald
        ovr >= 68 -> BroadcastCyan
        else -> MutedSteel
    }
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor.copy(alpha = 0.18f))
            .border(1.5.dp, bgColor, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = ovr.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = bgColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun PositionChip(position: String, modifier: Modifier = Modifier) {
    val color = positionColor(position)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = position,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

fun positionColor(position: String): Color = when (position) {
    "GK" -> ChampionGold
    "DEF" -> BroadcastCyan
    "MID" -> TurfEmerald
    else -> Color(0xFFFB7185)
}

@Composable
fun StatBar(label: String, value: Int, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(targetValue = (value / 100f).coerceIn(0f, 1f), label = "stat_$label")
    val barColor = when {
        value >= 82 -> TurfEmerald
        value >= 70 -> BroadcastCyan
        value >= 60 -> ChampionGold
        else -> DangerRed
    }
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
            Text(text = value.toString(), style = MaterialTheme.typography.labelSmall, color = CrispWhite, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StadiumVoid),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun TeamCrestCircle(shortCode: String, colorHex: Long, sizeDp: Int = 44) {
    val crestColor = Color(colorHex)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(CardElevated)
            .border(2.dp, crestColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = shortCode.take(3),
            style = MaterialTheme.typography.labelLarge,
            color = CrispWhite,
            fontWeight = FontWeight.Bold,
        )
    }
}
