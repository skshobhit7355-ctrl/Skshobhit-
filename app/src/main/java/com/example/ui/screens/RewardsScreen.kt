package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.LudoRepository
import com.example.data.PlayerProfileEntity
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlossyActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.WarmSlate
import kotlinx.coroutines.delay

@Composable
fun RewardsScreen(
    profile: PlayerProfileEntity?,
    dailyStreakDay: Int,
    canClaimDaily: Boolean,
    hourlyGiftRemainingMs: () -> Long,
    strings: LocalizedStrings,
    onClaimDaily: () -> Unit,
    onClaimHourly: () -> Unit
) {
    val palette = LocalGamePalette.current
    var remainingMs by remember { mutableLongStateOf(hourlyGiftRemainingMs()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingMs = hourlyGiftRemainingMs()
            delay(1000L)
        }
    }

    val minutes = (remainingMs / 1000L) / 60L
    val seconds = (remainingMs / 1000L) % 60L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(title = strings.dailyRewardsTitle)
        }

        // Chest Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.card,
                border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_reward_chest),
                        contentDescription = strings.hourlyGiftTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, ImperialGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.hourlyGiftTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ImperialGold
                    )
                    Spacer(Modifier.height(4.dp))
                    if (remainingMs <= 0L) {
                        Text(
                            text = strings.giftReady,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AccentEmerald
                        )
                        Spacer(Modifier.height(12.dp))
                        GlossyActionButton(
                            text = strings.openGift,
                            icon = Icons.Rounded.CardGiftcard,
                            onClick = {
                                onClaimHourly()
                                remainingMs = LudoRepository.HOURLY_COOLDOWN_MS
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("claim_hourly_gift_button")
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, null, tint = WarmSlate, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${strings.nextGiftIn} ${String.format("%02d:%02d", minutes, seconds)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmSlate
                            )
                        }
                    }
                }
            }
        }

        // 7-Day Streak List
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LudoRepository.DAILY_REWARD_COINS.forEachIndexed { idx, coins ->
                    val gems = LudoRepository.DAILY_REWARD_GEMS[idx]
                    val isToday = idx == (dailyStreakDay % 7)
                    val isClaimed = if (canClaimDaily) idx < (dailyStreakDay % 7)
                    else idx <= (dailyStreakDay % 7) - 1 || (dailyStreakDay == 0 && idx == 6)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isToday && canClaimDaily) palette.cardElevated else palette.card,
                        border = BorderStroke(
                            width = if (isToday && canClaimDaily) 2.dp else 1.dp,
                            color = when {
                                isToday && canClaimDaily -> ImperialGold
                                isClaimed -> AccentEmerald.copy(alpha = 0.55f)
                                else -> palette.border.copy(alpha = 0.5f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isToday && canClaimDaily) ImperialGold.copy(alpha = 0.25f)
                                        else palette.bgBottom.copy(alpha = 0.6f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isClaimed) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = AccentEmerald)
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isToday) ImperialGold else WarmSlate
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.dayLabel} ${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispIvory
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.MonetizationOn, null, tint = ImperialGold, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("$coins", color = ImperialGold, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Diamond, null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("$gems", color = AccentCyan, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            when {
                                isToday && canClaimDaily -> {
                                    GlossyActionButton(
                                        text = strings.claimNow,
                                        onClick = onClaimDaily,
                                        modifier = Modifier.testTag("claim_daily_reward_button")
                                    )
                                }
                                isClaimed -> {
                                    Text(
                                        text = strings.claimed,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
