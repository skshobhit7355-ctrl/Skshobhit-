package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDeep
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDeep
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDeep
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDeep
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.LudoYellowSoft

enum class PlayerColor(
    val startIndex: Int,
    val primaryColor: Color,
    val deepColor: Color,
    val lightColor: Color,
    val softColor: Color
) {
    RED(0, LudoRed, LudoRedDeep, LudoRedLight, LudoRedSoft),
    GREEN(13, LudoGreen, LudoGreenDeep, LudoGreenLight, LudoGreenSoft),
    YELLOW(26, LudoYellow, LudoYellowDeep, LudoYellowLight, LudoYellowSoft),
    BLUE(39, LudoBlue, LudoBlueDeep, LudoBlueLight, LudoBlueSoft)
}

enum class GameMode(val id: String) {
    VS_COMPUTER("vs_computer"),
    LOCAL_MULTIPLAYER("local_multiplayer"),
    PRACTICE("practice")
}

enum class AiDifficulty(val id: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard")
}

enum class TurnPhase {
    WAITING_ROLL,
    ROLLING,
    SELECTING_TOKEN,
    MOVING,
    AI_THINKING,
    GAME_OVER
}

data class GridPoint(val row: Int, val col: Int)
data class FloatPoint(val row: Float, val col: Float)

data class TokenState(
    val id: Int,
    val color: PlayerColor,
    val step: Int = -1 // -1 = yard, 0..50 = outer track, 51..55 = home stretch, 56 = HOME
) {
    val isInYard: Boolean get() = step == -1
    val isHome: Boolean get() = step == HOME_STEP
    val isOnOuterTrack: Boolean get() = step in 0..50
    val isOnHomeStretch: Boolean get() = step in 51..55
    val globalTrackIndex: Int?
        get() = if (isOnOuterTrack) (color.startIndex + step) % OUTER_TRACK_SIZE else null

    companion object {
        const val HOME_STEP = 56
        const val OUTER_TRACK_SIZE = 52
    }
}

data class PlayerState(
    val color: PlayerColor,
    val name: String,
    val isBot: Boolean,
    val isLocalHumanUser: Boolean,
    val tokens: List<TokenState>,
    val captures: Int = 0,
    val finishRank: Int? = null
) {
    val finishedCount: Int get() = tokens.count { it.isHome }
    val hasWon: Boolean get() = finishedCount == 4
}

data class ChatMessage(
    val id: Long,
    val senderName: String,
    val senderColor: PlayerColor,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ActiveBanner(
    val text: String,
    val color: PlayerColor,
    val id: Long
)

data class MatchSetup(
    val mode: GameMode = GameMode.VS_COMPUTER,
    val playerCount: Int = 4,
    val humanColor: PlayerColor = PlayerColor.RED,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val rewardCoins: Int = 200,
    val roomCode: String? = null
)

data class MoveOutcome(
    val updatedState: LudoGameState,
    val capturedTokens: List<Pair<PlayerColor, Int>> = emptyList(),
    val reachedHome: Boolean = false,
    val leftYard: Boolean = false,
    val bonusTurn: Boolean = false,
    val winnerColor: PlayerColor? = null
)

data class TokenHopAnim(
    val id: Long,
    val color: PlayerColor,
    val tokenId: Int,
    val fromStep: Int,
    val toStep: Int,
    val durationMs: Int,
    val isCaptureReturn: Boolean = false
)

data class LudoGameState(
    val setup: MatchSetup,
    val players: List<PlayerState>,
    val currentTurnIndex: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_ROLL,
    val diceValue: Int = 6,
    val consecutiveSixes: Int = 0,
    val movableTokenIds: Set<Int> = emptySet(),
    val turnCount: Int = 0,
    val rankings: List<PlayerColor> = emptyList(),
    val banner: ActiveBanner? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val forceNextSix: Boolean = false,
    val autoRoll: Boolean = false,
    val rewardAwarded: Boolean = false,
    val lastCapturedAt: Long = 0L,
    val lastHomeAt: Long = 0L,
    val activeHop: TokenHopAnim? = null,
    val capturedReturnAnims: List<TokenHopAnim> = emptyList()
) {
    val currentPlayer: PlayerState get() = players[currentTurnIndex]
    val winner: PlayerState?
        get() = rankings.firstOrNull()?.let { color -> players.firstOrNull { it.color == color } }
}
