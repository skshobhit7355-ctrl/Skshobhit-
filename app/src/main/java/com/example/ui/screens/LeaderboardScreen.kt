package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.MatchRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.WarmSlate

@Composable
fun LeaderboardScreen(
    profile: PlayerProfileEntity?,
    matchHistory: List<MatchRecordEntity>,
    strings: LocalizedStrings
) {
    val palette = LocalGamePalette.current
    val bestMatches = matchHistory
        .sortedWith(compareByDescending<MatchRecordEntity> { it.playerWon }.thenByDescending { it.capturesMade }.thenByDescending { it.coinsDelta })
        .take(15)

    val totalGames = (profile?.wins ?: 0) + (profile?.losses ?: 0)
    val winRate = if (totalGames > 0) ((profile?.wins ?: 0) * 100) / totalGames else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionHeader(title = strings.leaderboardTitle) }

        // Trophy Hero
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.card,
                border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_trophy_crown),
                        contentDescription = strings.leaderboardTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .border(2.dp, ImperialGold, CircleShape)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(
                            avatarIndex = profile?.avatarIndex ?: 0,
                            avatarUri = profile?.avatarUri,
                            size = 42.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = profile?.displayName ?: "Shobhit Player",
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispIvory
                            )
                            Text(
                                text = "${strings.wins}: ${profile?.wins ?: 0}  •  ${strings.winRate}: $winRate%  •  ${strings.streak}: ${profile?.bestStreak ?: 0}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ImperialGold
                            )
                        }
                    }
                }
            }
        }

        // Honest Local Scope Notice
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgBottom.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = ImperialGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.localLeaderboardNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSlate
                    )
                }
            }
        }

        if (bestMatches.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = WarmSlate,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(strings.noHistoryYet, style = MaterialTheme.typography.titleMedium, color = CrispIvory)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            strings.noHistoryHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSlate,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(bestMatches, key = { _, rec -> rec.id }) { idx, rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, if (idx == 0) ImperialGold.copy(alpha = 0.7f) else palette.border.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (idx == 0) ImperialGold else WarmSlate,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(36.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.winnerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispIvory
                            )
                            Text(
                                text = "${rec.playerCount}P • ${strings.captures}: ${rec.capturesMade} • ${strings.turnsLabel}: ${rec.turnsCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSlate
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (rec.playerWon) AccentEmerald else WarmSlate).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (rec.playerWon) strings.won else "#${rec.playerRank}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (rec.playerWon) AccentEmerald else WarmSlate,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
