package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.PlayerProfileEntity
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.LudoEngine
import com.example.game.MatchSetup
import com.example.game.PlayerColor
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlossyActionButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldRich
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.WarmSlate

@Composable
fun HomeScreen(
    profile: PlayerProfileEntity?,
    dailyRewardAvailable: Boolean,
    strings: LocalizedStrings,
    onStartMatch: (MatchSetup) -> Unit,
    onOpenRewards: () -> Unit,
    onOpenProfile: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalGamePalette.current
    var showSetupForMode by remember { mutableStateOf<GameMode?>(null) }
    var showOnlineDialog by remember { mutableStateOf(false) }
    var showFriendsDialog by remember { mutableStateOf(false) }

    val level = ((profile?.xp ?: 0) / 250) + 1

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Player Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenProfile() }
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatar(
                        avatarIndex = profile?.avatarIndex ?: 0,
                        avatarUri = profile?.avatarUri,
                        size = 44.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = profile?.displayName ?: "Shobhit Player",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.gold.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "${strings.level} $level",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.gold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = profile?.playerId ?: "SKS-000000",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSlate,
                                maxLines = 1
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AccentEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = strings.offlineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Royal Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, palette.gold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_royal_banner),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    RoyalNavyDeep.copy(alpha = 0.18f),
                                    RoyalNavyDeep.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ImperialGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.appSubtitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ImperialGold
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                        color = CrispIvory,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    GlossyActionButton(
                        text = strings.quickBadge,
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { showSetupForMode = GameMode.LOCAL_MULTIPLAYER },
                        modifier = Modifier.testTag("quick_play_button")
                    )
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }

    // Match Setup Dialog for VS Computer or Local Multiplayer
    showSetupForMode?.let { mode ->
        MatchSetupDialog(
            mode = mode,
            strings = strings,
            onDismiss = { showSetupForMode = null },
            onStart = { setup ->
                showSetupForMode = null
                onStartMatch(setup)
            }
        )
    }

    // Play Online Honest Cloud Notice Dialog
    if (showOnlineDialog) {
        AlertDialog(
            onDismissRequest = { showOnlineDialog = false },
            containerColor = palette.card,
            icon = { Icon(Icons.Rounded.CloudOff, null, tint = ImperialGold, modifier = Modifier.size(34.dp)) },
            title = { Text(strings.onlineRequiresCloud, color = ImperialGold) },
            text = { Text(strings.onlineRequiresCloudDesc, color = CrispIvory) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOnlineDialog = false
                        showSetupForMode = GameMode.VS_COMPUTER
                    }
                ) { Text(strings.playWithComputer, color = ImperialGold) }
            },
            dismissButton = {
                TextButton(onClick = { showOnlineDialog = false }) {
                    Text(strings.close, color = WarmSlate)
                }
            }
        )
    }

    // Play With Friends Room Create / Join / Share Dialog
    if (showFriendsDialog) {
        FriendsRoomDialog(
            strings = strings,
            onDismiss = { showFriendsDialog = false },
            onShowToast = onShowToast,
            onStartLocalRoom = { code, playerCount ->
                showFriendsDialog = false
                onStartMatch(
                    MatchSetup(
                        mode = GameMode.LOCAL_MULTIPLAYER,
                        playerCount = playerCount,
                        humanColor = PlayerColor.RED,
                        roomCode = code,
                        rewardCoins = 250
                    )
                )
            }
        )
    }
}

@Composable
private fun ModeHeroCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = CrispIvory, modifier = Modifier.size(26.dp))
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.28f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = ImperialGold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    maxLines = 1
                )
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                color = CrispIvory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                    color = CrispIvory
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSlate
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accentColor)
            }
        }
    }
}

@Composable
private fun MatchSetupDialog(
    mode: GameMode,
    strings: LocalizedStrings,
    onDismiss: () -> Unit,
    onStart: (MatchSetup) -> Unit
) {
    val palette = LocalGamePalette.current
    var playerCount by remember { mutableIntStateOf(4) }
    var chosenColor by remember { mutableStateOf(PlayerColor.RED) }
    var difficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }

    val reward = when {
        mode == GameMode.LOCAL_MULTIPLAYER -> playerCount * 75
        difficulty == AiDifficulty.EASY -> playerCount * 60
        difficulty == AiDifficulty.MEDIUM -> playerCount * 100
        else -> playerCount * 160
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = if (mode == GameMode.VS_COMPUTER) strings.playWithComputer else strings.localMultiplayer,
                color = ImperialGold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Player count selector
                Text(strings.selectPlayers, style = MaterialTheme.typography.labelLarge, color = WarmSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2 to strings.players2, 3 to strings.players3, 4 to strings.players4).forEach { (count, label) ->
                        FilterChip(
                            selected = playerCount == count,
                            onClick = { playerCount = count },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialGold,
                                selectedLabelColor = RoyalNavyDeep
                            )
                        )
                    }
                }

                // Color selector
                Text(strings.selectColor, style = MaterialTheme.typography.labelLarge, color = WarmSlate)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PlayerColor.entries.forEach { c ->
                        val selected = chosenColor == c
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c.primaryColor)
                                .border(
                                    width = if (selected) 3.5.dp else 1.5.dp,
                                    color = if (selected) ImperialGold else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { chosenColor = c },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                    }
                }

                // Difficulty selector for VS Computer
                if (mode == GameMode.VS_COMPUTER) {
                    Text(strings.difficulty, style = MaterialTheme.typography.labelLarge, color = WarmSlate)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AiDifficulty.EASY to strings.easy,
                            AiDifficulty.MEDIUM to strings.medium,
                            AiDifficulty.HARD to strings.hard
                        ).forEach { (diff, label) ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentCyan,
                                    selectedLabelColor = RoyalNavyDeep
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            GlossyActionButton(
                text = strings.startMatch,
                onClick = {
                    onStart(
                        MatchSetup(
                            mode = mode,
                            playerCount = playerCount,
                            humanColor = chosenColor,
                            difficulty = difficulty,
                            rewardCoins = reward
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_start_match_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = WarmSlate)
            }
        }
    )
}

@Composable
private fun FriendsRoomDialog(
    strings: LocalizedStrings,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit,
    onStartLocalRoom: (code: String, playerCount: Int) -> Unit
) {
    val palette = LocalGamePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var generatedCode by remember { mutableStateOf(LudoEngine.generateRoomCode()) }
    var joinCodeInput by remember { mutableStateOf("") }
    var playerCount by remember { mutableIntStateOf(4) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = { Text(strings.playWithFriends, color = ImperialGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.bgBottom.copy(alpha = 0.5f),
                    contentColor = ImperialGold
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(strings.createRoom, maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.joinRoom, maxLines = 1) }
                    )
                }

                if (selectedTab == 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.bgBottom,
                        border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(strings.roomCode, style = MaterialTheme.typography.labelSmall, color = WarmSlate)
                                Text(
                                    text = generatedCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ImperialGold,
                                    letterSpacing = 2.sp
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(generatedCode))
                                        onShowToast(strings.codeCopied)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, strings.copyCode, tint = CrispIvory)
                                }
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Play SK Shobhit Ludo with me! Room Code: $generatedCode"
                                            )
                                            type = "text/plain"
                                        }
                                        context.startActivity(
                                            Intent.createChooser(sendIntent, strings.shareInvite)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, strings.shareInvite, tint = AccentCyan)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2 to strings.players2, 3 to strings.players3, 4 to strings.players4).forEach { (c, label) ->
                            FilterChip(
                                selected = playerCount == c,
                                onClick = { playerCount = c },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ImperialGold,
                                    selectedLabelColor = RoyalNavyDeep
                                )
                            )
                        }
                    }

                    Text(
                        text = strings.roomCreatedNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSlate
                    )
                } else {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                        label = { Text(strings.enterRoomCode) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ImperialGold,
                            focusedTextColor = CrispIvory,
                            unfocusedTextColor = CrispIvory
                        )
                    )
                    Text(
                        text = strings.onlineRequiresCloudDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSlate
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val code = if (selectedTab == 0) generatedCode else joinCodeInput
                    if (code.length != 6) {
                        onShowToast(strings.invalidRoomCode)
                    } else {
                        onStartLocalRoom(code, playerCount)
                    }
                }
            ) {
                Text(strings.startLocalRoom, color = ImperialGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = WarmSlate)
            }
        }
    )
}
