package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.core.LocalizedStrings
import com.example.game.GameMode
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.components.GlossyActionButton
import com.example.ui.components.InteractiveDiceView
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.WarmSlate
import kotlin.random.Random

private val PodBlue = Color(0xFF0055B3)
private val PodBlueDark = Color(0xFF003B82)
private val PodGoldBorder = Color(0xFFFFD21C)
private val ActiveAvatarRing = Color(0xFF22F55E)
private val EmptyTrayTop = Color(0xFFFFFAFA)
private val EmptyTrayBottom = Color(0xFFE7CCCC)

@Composable
fun LudoGameScreen(
    state: LudoGameState,
    rollingFace: Int,
    soundEnabled: Boolean,
    isChatOpen: Boolean,
    floatingEmojis: Map<PlayerColor, Pair<String, Long>>,
    strings: LocalizedStrings,
    onRollDice: () -> Unit,
    onTokenTap: (tokenId: Int, color: PlayerColor) -> Unit,
    onToggleSound: () -> Unit,
    onToggleChat: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onSendEmoji: (String) -> Unit,
    onToggleForceSix: () -> Unit,
    onToggleAutoRoll: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    var showPauseDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (state.phase == TurnPhase.GAME_OVER) {
            onExit()
        } else {
            showPauseDialog = true
        }
    }

    val palette = LocalGamePalette.current

    // Match the exact 4 board corners:
    // Top-left: Red, Top-right: Green, Bottom-left: Blue, Bottom-right: Yellow
    val redPlayer = state.players.firstOrNull { it.color == PlayerColor.RED }
    val greenPlayer = state.players.firstOrNull { it.color == PlayerColor.GREEN }
    val bluePlayer = state.players.firstOrNull { it.color == PlayerColor.BLUE }
    val yellowPlayer = state.players.firstOrNull { it.color == PlayerColor.YELLOW }

    val isGameOver = state.phase == TurnPhase.GAME_OVER
    val isRollingPhase = state.phase == TurnPhase.ROLLING
    val shownDice = if (isRollingPhase) rollingFace else state.diceValue

    ClassicBlueGameBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ultra-minimal top utility controls (Pause, Sound, Rules)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { showPauseDialog = true },
                    modifier = Modifier.testTag("game_pause_button")
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = strings.pause, tint = CrispIvory)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSound) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = strings.soundEffects,
                            tint = if (soundEnabled) PodGoldBorder else CrispIvory.copy(alpha = 0.7f)
                        )
                    }
                    IconButton(onClick = { showRulesDialog = true }) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = strings.rulesTitle, tint = CrispIvory)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // TOP PODS: Red (left) & Green (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                CornerPlayerPod(
                    player = redPlayer,
                    cornerColor = PlayerColor.RED,
                    isActive = redPlayer?.color == state.currentPlayer.color && !isGameOver,
                    isRolling = isRollingPhase && redPlayer?.color == state.currentPlayer.color,
                    canRoll = state.phase == TurnPhase.WAITING_ROLL && redPlayer?.color == state.currentPlayer.color && !redPlayer.isBot,
                    diceValue = shownDice,
                    avatarOnLeft = true,
                    onRollDice = onRollDice
                )
                CornerPlayerPod(
                    player = greenPlayer,
                    cornerColor = PlayerColor.GREEN,
                    isActive = greenPlayer?.color == state.currentPlayer.color && !isGameOver,
                    isRolling = isRollingPhase && greenPlayer?.color == state.currentPlayer.color,
                    canRoll = state.phase == TurnPhase.WAITING_ROLL && greenPlayer?.color == state.currentPlayer.color && !greenPlayer.isBot,
                    diceValue = shownDice,
                    avatarOnLeft = false,
                    onRollDice = onRollDice
                )
            }

            Spacer(Modifier.height(6.dp))

            // Center Classic 15x15 Ludo Board (no floating popup banners!)
            LudoBoardView(
                state = state,
                onTokenTap = onTokenTap,
                modifier = Modifier.testTag("ludo_board")
            )

            Spacer(Modifier.height(6.dp))

            // BOTTOM PODS: Blue (left) & Yellow (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                CornerPlayerPod(
                    player = bluePlayer,
                    cornerColor = PlayerColor.BLUE,
                    isActive = bluePlayer?.color == state.currentPlayer.color && !isGameOver,
                    isRolling = isRollingPhase && bluePlayer?.color == state.currentPlayer.color,
                    canRoll = state.phase == TurnPhase.WAITING_ROLL && bluePlayer?.color == state.currentPlayer.color && !bluePlayer.isBot,
                    diceValue = shownDice,
                    avatarOnLeft = true,
                    onRollDice = onRollDice
                )
                CornerPlayerPod(
                    player = yellowPlayer,
                    cornerColor = PlayerColor.YELLOW,
                    isActive = yellowPlayer?.color == state.currentPlayer.color && !isGameOver,
                    isRolling = isRollingPhase && yellowPlayer?.color == state.currentPlayer.color,
                    canRoll = state.phase == TurnPhase.WAITING_ROLL && yellowPlayer?.color == state.currentPlayer.color && !yellowPlayer.isBot,
                    diceValue = shownDice,
                    avatarOnLeft = false,
                    onRollDice = onRollDice
                )
            }

            // Optional Practice tools (only shown in Practice Mode)
            if (state.setup.mode == GameMode.PRACTICE) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    FilterChip(
                        selected = state.forceNextSix,
                        onClick = onToggleForceSix,
                        label = { Text(strings.forceSix, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = RoyalNavyDeep
                        )
                    )
                    FilterChip(
                        selected = state.autoRoll,
                        onClick = onToggleAutoRoll,
                        label = { Text(strings.autoRoll, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.AutoMode, null, Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentEmerald,
                            selectedLabelColor = RoyalNavyDeep
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = onRestart,
                        label = { Text(strings.resetBoard, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp)) }
                    )
                }
            }

            Spacer(Modifier.weight(1f))
        }
    }

    // Pause / Quit Dialog
    if (showPauseDialog) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            containerColor = palette.card,
            title = { Text(strings.pause, color = ImperialGold) },
            text = { Text(strings.quitConfirm, color = WarmSlate) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPauseDialog = false
                        onExit()
                    }
                ) { Text(strings.quitMatch, color = LudoRed) }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showPauseDialog = false
                            onRestart()
                        }
                    ) { Text(strings.restart, color = CrispIvory) }
                    TextButton(onClick = { showPauseDialog = false }) {
                        Text(strings.resume, color = ImperialGold)
                    }
                }
            }
        )
    }

    // Rules Dialog
    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = palette.card,
            title = { Text(strings.rulesTitle, color = ImperialGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    strings.rulesBullets.forEach { rule ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("• ", color = ImperialGold, fontWeight = FontWeight.Bold)
                            Text(rule, style = MaterialTheme.typography.bodyMedium, color = CrispIvory)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text(strings.close, color = ImperialGold)
                }
            }
        )
    }

    // Victory Dialog
    if (state.phase == TurnPhase.GAME_OVER) {
        VictoryDialog(
            state = state,
            strings = strings,
            onPlayAgain = onRestart,
            onHome = onExit
        )
    }
}

/**
 * Rich royal blue gradient backdrop with subtle diagonal rotated dice & board grid patterns,
 * matching the iconic energetic feel of the reference screenshot.
 */
@Composable
private fun ClassicBlueGameBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A4999), Color(0xFF1468C4), Color(0xFF0A397A))
                )
            )
            .drawWithCache {
                val cols = 4
                val rows = 7
                val stepX = size.width / cols
                val stepY = size.height / rows
                val motifSize = stepX * 0.62f
                val corner = CornerRadius(motifSize * 0.2f, motifSize * 0.2f)
                val gridCorner = CornerRadius(6f, 6f)
                val dieColor = Color.White.copy(alpha = 0.06f)
                val dotColor = Color.Black.copy(alpha = 0.08f)
                val gridColor = Color.White.copy(alpha = 0.04f)
                val gridStroke = Stroke(width = 3f)
                val dotR = motifSize * 0.1f
                val d = motifSize * 0.24f

                onDrawBehind {
                    for (r in -1..rows) {
                        for (c in -1..cols) {
                            val cx = c * stepX + (if (r % 2 == 0) 0f else stepX * 0.45f)
                            val cy = r * stepY
                            rotate(degrees = 24f, pivot = Offset(cx, cy)) {
                                if ((r + c) % 2 == 0) {
                                    drawRoundRect(
                                        color = dieColor,
                                        topLeft = Offset(cx - motifSize / 2f, cy - motifSize / 2f),
                                        size = Size(motifSize, motifSize),
                                        cornerRadius = corner
                                    )
                                    drawCircle(dotColor, dotR, Offset(cx - d, cy - d))
                                    drawCircle(dotColor, dotR, Offset(cx + d, cy - d))
                                    drawCircle(dotColor, dotR, Offset(cx, cy))
                                    drawCircle(dotColor, dotR, Offset(cx - d, cy + d))
                                    drawCircle(dotColor, dotR, Offset(cx + d, cy + d))
                                } else {
                                    drawRoundRect(
                                        color = gridColor,
                                        topLeft = Offset(cx - motifSize / 2f, cy - motifSize / 2f),
                                        size = Size(motifSize, motifSize),
                                        cornerRadius = gridCorner,
                                        style = gridStroke
                                    )
                                }
                            }
                        }
                    }
                }
            }
    ) {
        content()
    }
}

/**
 * Gold-rimmed blue corner pod directly matching the reference screenshot:
 * - Outer square Avatar box with player name tucked below
 * - Inner recessed white/blush square Dice Box (shows colored 3D die with white pips when active!)
 * - 5 green status dots underneath the Dice Box
 */
@Composable
private fun CornerPlayerPod(
    player: PlayerState?,
    cornerColor: PlayerColor,
    isActive: Boolean,
    isRolling: Boolean,
    canRoll: Boolean,
    diceValue: Int,
    avatarOnLeft: Boolean,
    onRollDice: () -> Unit
) {
    val podAlpha = if (player != null) 1f else 0.45f
    val avatarBg = when (cornerColor) {
        PlayerColor.RED -> Color(0xFF9F1239)
        PlayerColor.GREEN -> Color(0xFF15803D)
        PlayerColor.BLUE -> Color(0xFF0369A1)
        PlayerColor.YELLOW -> Color(0xFFA16207)
    }
    val avatarIcon = when {
        player?.isBot == true -> Icons.Rounded.SmartToy
        cornerColor == PlayerColor.RED -> Icons.Rounded.Person
        cornerColor == PlayerColor.GREEN -> Icons.Rounded.WorkspacePremium
        cornerColor == PlayerColor.BLUE -> Icons.Rounded.Star
        else -> Icons.Rounded.Person
    }

    @Composable
    fun AvatarWithName() {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(avatarBg.copy(alpha = podAlpha))
                    .border(
                        width = if (isActive) 3.dp else 1.5.dp,
                        color = if (isActive) ActiveAvatarRing else Color(0xFF60A5FA).copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = avatarIcon,
                    contentDescription = player?.name ?: cornerColor.name,
                    tint = CrispIvory.copy(alpha = podAlpha),
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = player?.name ?: "—",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = CrispIvory.copy(alpha = podAlpha),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(64.dp)
            )
        }
    }

    @Composable
    fun DiceSlotWithDots() {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Square Dice Holder Box ("paasa khana")
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        brush = if (!(isActive && player != null)) {
                            Brush.verticalGradient(listOf(EmptyTrayTop, EmptyTrayBottom))
                        } else {
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                        },
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        width = 1.6.dp,
                        color = if (isActive) ActiveAvatarRing else Color(0xFF334155),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(2.dp)
                    .testTag("corner_dice_${cornerColor.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                if (isActive && player != null) {
                    InteractiveDiceView(
                        value = diceValue,
                        isRolling = isRolling,
                        isInteractive = canRoll,
                        accentColor = cornerColor.primaryColor,
                        onClick = onRollDice,
                        size = 48.dp,
                        coloredFace = false,
                        modifier = Modifier.testTag("roll_dice_button")
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // 5 sleek indicator dots right underneath the Dice Box (matching screenshot!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0A244D))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                repeat(5) { idx ->
                    val lit = if (player == null) false else {
                        if (player.finishedCount > 0) idx < player.finishedCount
                        else isActive
                    }
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(if (lit) ActiveAvatarRing else Color(0xFF34D399).copy(alpha = 0.45f))
                    )
                }
            }
        }
    }

    val podInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) PodBlue else PodBlueDark.copy(alpha = 0.94f),
        border = BorderStroke(2.2.dp, if (isActive) PodGoldBorder else PodGoldBorder.copy(alpha = 0.85f)),
        shadowElevation = if (isActive) 10.dp else 4.dp,
        modifier = if (canRoll) {
            Modifier.clickable(
                interactionSource = podInteraction,
                indication = null,
                onClick = onRollDice
            )
        } else {
            Modifier
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (avatarOnLeft) {
                AvatarWithName()
                DiceSlotWithDots()
            } else {
                DiceSlotWithDots()
                AvatarWithName()
            }
        }
    }
}

@Composable
private fun VictoryDialog(
    state: LudoGameState,
    strings: LocalizedStrings,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    val palette = LocalGamePalette.current
    val winner = state.winner ?: state.players.first()
    val confettiPoints = remember {
        val colors = listOf(ImperialGold, LudoRed, LudoGreen, LudoBlue, LudoYellow, Color.White)
        List(36) {
            Triple(
                Offset(Random.nextFloat(), Random.nextFloat()),
                colors[it % colors.size],
                Random.nextFloat() * 7f + 5f
            )
        }
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.card,
            border = BorderStroke(2.dp, ImperialGold),
            shadowElevation = 18.dp
        ) {
            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    confettiPoints.forEach { (rel, color, radius) ->
                        drawCircle(
                            color = color.copy(alpha = 0.35f),
                            radius = radius,
                            center = Offset(rel.x * size.width, rel.y * size.height)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_trophy_crown),
                        contentDescription = strings.winnerTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .border(3.dp, ImperialGold, CircleShape)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.winnerTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = ImperialGold
                    )
                    Text(
                        text = "${winner.name} • ${strings.victorySubtitle}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = CrispIvory,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.bgBottom.copy(alpha = 0.65f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.rankings.forEachIndexed { idx, color ->
                            val p = state.players.firstOrNull { it.color == color } ?: return@forEachIndexed
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (idx == 0) ImperialGold else WarmSlate,
                                    modifier = Modifier.width(34.dp)
                                )
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color.primaryColor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = CrispIvory,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "⚔ ${p.captures}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ImperialGold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    GlossyActionButton(
                        text = strings.playAgain,
                        onClick = onPlayAgain,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlossyActionButton(
                        text = strings.backToHome,
                        onClick = onHome,
                        gradientColors = listOf(palette.cardElevated, palette.bgTop),
                        textColor = CrispIvory,
                        icon = Icons.Rounded.Home,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
