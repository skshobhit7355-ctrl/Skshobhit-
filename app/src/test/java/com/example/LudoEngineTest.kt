package com.example

import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.MatchSetup
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    @Test
    fun outerTrackHas52UniqueInBoundsSquares() {
        val track = LudoBoardGeometry.outerTrack
        assertEquals(52, track.size)
        assertEquals(52, track.toSet().size)
        track.forEach { pt ->
            assertTrue("row out of bounds: $pt", pt.row in 0..14)
            assertTrue("col out of bounds: $pt", pt.col in 0..14)
        }
    }

    @Test
    fun yardTokenRequiresSixToExit() {
        val token = TokenState(id = 0, color = PlayerColor.RED, step = -1)
        assertFalse(LudoEngine.canTokenMove(token, 1))
        assertFalse(LudoEngine.canTokenMove(token, 5))
        assertTrue(LudoEngine.canTokenMove(token, 6))
    }

    @Test
    fun exactRollRequiredToReachHome() {
        val token = TokenState(id = 0, color = PlayerColor.RED, step = 54)
        assertTrue(LudoEngine.canTokenMove(token, 2))
        assertFalse(LudoEngine.canTokenMove(token, 3))
    }

    @Test
    fun captureOpponentOnUnsafeSquareGrantsBonusTurn() {
        val setup = MatchSetup(mode = GameMode.LOCAL_MULTIPLAYER, playerCount = 2, humanColor = PlayerColor.RED)
        var state = LudoEngine.createNewGame(setup, "Red", "Bot")
        // Place RED at step 1 (global 1), YELLOW at step 28 (global (26+28)%52 = 2)
        val red = state.players[0].copy(
            tokens = state.players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(step = 1) else t }
        )
        val yellow = state.players[1].copy(
            tokens = state.players[1].tokens.mapIndexed { i, t -> if (i == 0) t.copy(step = 28) else t }
        )
        state = state.copy(players = listOf(red, yellow), currentTurnIndex = 0)

        val outcome = LudoEngine.applyMove(state, tokenId = 0, diceValue = 1, bannerId = 1L)
        assertEquals(1, outcome.capturedTokens.size)
        assertEquals(PlayerColor.YELLOW, outcome.capturedTokens.first().first)
        assertTrue(outcome.bonusTurn)
        assertEquals(0, outcome.updatedState.currentTurnIndex)
        assertTrue(outcome.updatedState.players[1].tokens[0].isInYard)
    }

    @Test
    fun safeStarSquarePreventsCapture() {
        val setup = MatchSetup(mode = GameMode.LOCAL_MULTIPLAYER, playerCount = 2, humanColor = PlayerColor.RED)
        var state = LudoEngine.createNewGame(setup, "Red", "Bot")
        // Global index 8 is a safe star square
        val red = state.players[0].copy(
            tokens = state.players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(step = 7) else t }
        )
        val yellow = state.players[1].copy(
            tokens = state.players[1].tokens.mapIndexed { i, t -> if (i == 0) t.copy(step = 34) else t } // (26+34)%52 = 8
        )
        state = state.copy(players = listOf(red, yellow), currentTurnIndex = 0)

        val outcome = LudoEngine.applyMove(state, tokenId = 0, diceValue = 1, bannerId = 2L)
        assertTrue(outcome.capturedTokens.isEmpty())
        assertFalse(outcome.bonusTurn)
        assertEquals(1, outcome.updatedState.currentTurnIndex)
        assertEquals(34, outcome.updatedState.players[1].tokens[0].step)
    }

    @Test
    fun winningAllFourTokensTriggersGameOver() {
        val setup = MatchSetup(mode = GameMode.VS_COMPUTER, playerCount = 2, humanColor = PlayerColor.RED)
        var state = LudoEngine.createNewGame(setup, "Shobhit", "Bot")
        val almostWon = state.players[0].copy(
            tokens = listOf(
                TokenState(0, PlayerColor.RED, 56),
                TokenState(1, PlayerColor.RED, 56),
                TokenState(2, PlayerColor.RED, 56),
                TokenState(3, PlayerColor.RED, 55)
            )
        )
        state = state.copy(players = listOf(almostWon, state.players[1]), currentTurnIndex = 0)

        val outcome = LudoEngine.applyMove(state, tokenId = 3, diceValue = 1, bannerId = 3L)
        assertEquals(TurnPhase.GAME_OVER, outcome.updatedState.phase)
        assertEquals(PlayerColor.RED, outcome.winnerColor)
        assertEquals(1, outcome.updatedState.players[0].finishRank)
    }

    @Test
    fun hardAiPrefersCaptureMove() {
        val setup = MatchSetup(mode = GameMode.VS_COMPUTER, playerCount = 2, humanColor = PlayerColor.RED, difficulty = AiDifficulty.HARD)
        var state = LudoEngine.createNewGame(setup, "Shobhit", "Bot")
        val red = state.players[0].copy(
            tokens = state.players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(step = 2) else t } // global 2
        )
        // Yellow token 0 can capture global 2 with dice 1 (step 27 -> 28, global (26+28)%52 = 2)
        val yellow = state.players[1].copy(
            tokens = listOf(
                TokenState(0, PlayerColor.YELLOW, 27),
                TokenState(1, PlayerColor.YELLOW, 10),
                TokenState(2, PlayerColor.YELLOW, -1),
                TokenState(3, PlayerColor.YELLOW, -1)
            )
        )
        state = state.copy(players = listOf(red, yellow), currentTurnIndex = 1)
        assertEquals(0, LudoEngine.chooseAiToken(state, diceValue = 1, difficulty = AiDifficulty.HARD))
    }
}
