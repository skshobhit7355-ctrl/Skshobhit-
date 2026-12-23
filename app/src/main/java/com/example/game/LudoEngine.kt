package com.example.game

import kotlin.random.Random

object LudoEngine {

    fun createNewGame(
        setup: MatchSetup,
        humanName: String,
        botPrefix: String
    ): LudoGameState {
        val activeColors = orderedColorsFor(setup.playerCount, setup.humanColor)
        val players = activeColors.mapIndexed { idx, color ->
            val isHumanUser = when (setup.mode) {
                GameMode.VS_COMPUTER -> color == setup.humanColor
                GameMode.LOCAL_MULTIPLAYER -> true
                GameMode.PRACTICE -> true
            }
            val isBot = setup.mode == GameMode.VS_COMPUTER && color != setup.humanColor
            val name = when (setup.mode) {
                GameMode.VS_COMPUTER -> if (color == setup.humanColor) humanName else "$botPrefix ${idx}"
                GameMode.LOCAL_MULTIPLAYER -> if (idx == 0) humanName else "P${idx + 1}"
                GameMode.PRACTICE -> if (idx == 0) humanName else color.name.lowercase()
                    .replaceFirstChar { it.uppercase() }
            }
            PlayerState(
                color = color,
                name = name,
                isBot = isBot,
                isLocalHumanUser = isHumanUser && idx == 0,
                tokens = List(4) { tokenId -> TokenState(id = tokenId, color = color, step = -1) }
            )
        }
        return LudoGameState(
            setup = setup,
            players = players,
            currentTurnIndex = 0,
            phase = TurnPhase.WAITING_ROLL
        )
    }

    private fun orderedColorsFor(count: Int, humanColor: PlayerColor): List<PlayerColor> {
        val clockwise = listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        val startIdx = clockwise.indexOf(humanColor).coerceAtLeast(0)
        val rotated = clockwise.drop(startIdx) + clockwise.take(startIdx)
        return when (count) {
            2 -> listOf(rotated[0], rotated[2]) // Opposite corners for balanced classic 2P play
            3 -> rotated.take(3)
            else -> rotated
        }
    }

    fun rollDiceValue(forceSix: Boolean): Int =
        if (forceSix) 6 else Random.nextInt(1, 7)

    fun getMovableTokenIds(player: PlayerState, diceValue: Int): Set<Int> {
        if (player.hasWon) return emptySet()
        return player.tokens.filter { canTokenMove(it, diceValue) }.map { it.id }.toSet()
    }

    fun canTokenMove(token: TokenState, diceValue: Int): Boolean {
        if (token.isHome) return false
        if (token.isInYard) return diceValue == 6
        return token.step + diceValue <= TokenState.HOME_STEP
    }

    fun applyMove(
        state: LudoGameState,
        tokenId: Int,
        diceValue: Int,
        bannerId: Long
    ): MoveOutcome {
        val currentIdx = state.currentTurnIndex
        val player = state.players[currentIdx]
        val token = player.tokens.firstOrNull { it.id == tokenId }
            ?: return MoveOutcome(state)

        if (!canTokenMove(token, diceValue)) {
            return MoveOutcome(state)
        }

        val leftYard = token.isInYard
        val newStep = if (leftYard) 0 else token.step + diceValue
        val movedToken = token.copy(step = newStep)
        val reachedHome = newStep == TokenState.HOME_STEP

        val capturedList = mutableListOf<Pair<PlayerColor, Int>>()

        // Update players list & check opponent capture on non-safe outer track squares
        val updatedPlayers = state.players.mapIndexed { pIdx, p ->
            if (pIdx == currentIdx) {
                val nextTokens = p.tokens.map { if (it.id == tokenId) movedToken else it }
                p.copy(tokens = nextTokens)
            } else {
                val targetGlobal = movedToken.globalTrackIndex
                if (targetGlobal != null && !LudoBoardGeometry.isSafeGlobalIndex(targetGlobal)) {
                    val opponentsOnSquare = p.tokens.filter { it.globalTrackIndex == targetGlobal }
                    // Classic Ludo blockade: 2+ opponent tokens stacked on same square cannot be single-captured
                    if (opponentsOnSquare.size == 1) {
                        val victim = opponentsOnSquare.first()
                        capturedList.add(p.color to victim.id)
                        p.copy(tokens = p.tokens.map {
                            if (it.id == victim.id) it.copy(step = -1) else it
                        })
                    } else {
                        p
                    }
                } else {
                    p
                }
            }
        }.toMutableList()

        // Increment capture count for current player
        if (capturedList.isNotEmpty()) {
            val attacker = updatedPlayers[currentIdx]
            updatedPlayers[currentIdx] = attacker.copy(captures = attacker.captures + capturedList.size)
        }

        // Update rankings if current player finished all 4 tokens
        val updatedRankings = state.rankings.toMutableList()
        var newWinner: PlayerColor? = null
        val updatedCurrent = updatedPlayers[currentIdx]
        if (updatedCurrent.hasWon && updatedCurrent.color !in updatedRankings) {
            updatedRankings.add(updatedCurrent.color)
            val rank = updatedRankings.size
            updatedPlayers[currentIdx] = updatedCurrent.copy(finishRank = rank)
            if (rank == 1) newWinner = updatedCurrent.color
        }

        // Determine if game is over
        val remainingActive = updatedPlayers.count { !it.hasWon }
        val isGameOver = if (state.setup.mode == GameMode.PRACTICE) {
            updatedRankings.size == updatedPlayers.size
        } else {
            // End cleanly once 1st place is decided in 2P, or when only 1 player remains
            remainingActive <= 1
        }

        if (isGameOver) {
            // Assign final rank to the remaining player
            updatedPlayers.forEachIndexed { idx, p ->
                if (!p.hasWon && p.color !in updatedRankings) {
                    updatedRankings.add(p.color)
                    updatedPlayers[idx] = p.copy(finishRank = updatedRankings.size)
                }
            }
            return MoveOutcome(
                updatedState = state.copy(
                    players = updatedPlayers,
                    rankings = updatedRankings,
                    phase = TurnPhase.GAME_OVER,
                    movableTokenIds = emptySet(),
                    turnCount = state.turnCount + 1,
                    lastCapturedAt = if (capturedList.isNotEmpty()) bannerId else state.lastCapturedAt,
                    lastHomeAt = if (reachedHome) bannerId else state.lastHomeAt
                ),
                capturedTokens = capturedList,
                reachedHome = reachedHome,
                leftYard = leftYard,
                bonusTurn = false,
                winnerColor = newWinner ?: updatedRankings.firstOrNull()
            )
        }

        // Bonus turn rules: roll 6, capture opponent, or enter HOME
        val earnedBonus = !updatedCurrent.hasWon && (diceValue == 6 || capturedList.isNotEmpty() || reachedHome)

        val nextTurnIndex = if (earnedBonus) {
            currentIdx
        } else {
            nextActivePlayerIndex(updatedPlayers, currentIdx)
        }

        val nextConsecutiveSixes = if (earnedBonus && diceValue == 6) {
            state.consecutiveSixes
        } else {
            0
        }

        val nextPhase = TurnPhase.WAITING_ROLL

        return MoveOutcome(
            updatedState = state.copy(
                players = updatedPlayers,
                rankings = updatedRankings,
                currentTurnIndex = nextTurnIndex,
                phase = nextPhase,
                movableTokenIds = emptySet(),
                consecutiveSixes = nextConsecutiveSixes,
                turnCount = state.turnCount + 1,
                lastCapturedAt = if (capturedList.isNotEmpty()) bannerId else state.lastCapturedAt,
                lastHomeAt = if (reachedHome) bannerId else state.lastHomeAt
            ),
            capturedTokens = capturedList,
            reachedHome = reachedHome,
            leftYard = leftYard,
            bonusTurn = earnedBonus,
            winnerColor = newWinner
        )
    }

    fun nextActivePlayerIndex(players: List<PlayerState>, currentIndex: Int): Int {
        for (offset in 1..players.size) {
            val candidate = (currentIndex + offset) % players.size
            if (!players[candidate].hasWon) return candidate
        }
        return currentIndex
    }

    /**
     * Heuristic AI move selector scaled by difficulty:
     * EASY: mostly random with mild preference for leaving yard or reaching home
     * MEDIUM: prioritizes home > capture > leaving yard > safe square > advancing farthest
     * HARD: adds danger evasion (avoid stopping near opponents behind) and blockade building
     */
    fun chooseAiToken(
        state: LudoGameState,
        diceValue: Int,
        difficulty: AiDifficulty
    ): Int {
        val player = state.currentPlayer
        val movableIds = getMovableTokenIds(player, diceValue)
        if (movableIds.isEmpty()) return -1
        if (movableIds.size == 1) return movableIds.first()

        if (difficulty == AiDifficulty.EASY && Random.nextFloat() < 0.45f) {
            return movableIds.random()
        }

        val opponents = state.players.filter { it.color != player.color && !it.hasWon }

        fun scoreMove(tokenId: Int): Double {
            val token = player.tokens.first { it.id == tokenId }
            val nextStep = if (token.isInYard) 0 else token.step + diceValue
            val simulated = token.copy(step = nextStep)
            var score = 0.0

            // Finishing home is huge
            if (nextStep == TokenState.HOME_STEP) score += 200.0

            // Entering home stretch protects token permanently
            if (token.isOnOuterTrack && nextStep >= 51) score += 80.0

            // Leaving yard on 6 is usually great
            if (token.isInYard) score += 95.0

            val targetGlobal = simulated.globalTrackIndex
            if (targetGlobal != null) {
                val isSafe = LudoBoardGeometry.isSafeGlobalIndex(targetGlobal)

                // Check capture opportunity
                if (!isSafe) {
                    val canCapture = opponents.any { opp ->
                        val oppOnTile = opp.tokens.filter { it.globalTrackIndex == targetGlobal }
                        oppOnTile.size == 1
                    }
                    if (canCapture) score += 160.0
                }

                // Safe zone bonus
                if (isSafe) score += 45.0

                // Hard mode: stacking friendly blockade + avoiding chase danger
                if (difficulty == AiDifficulty.HARD) {
                    val friendlyStack = player.tokens.any {
                        it.id != token.id && it.globalTrackIndex == targetGlobal
                    }
                    if (friendlyStack) score += 35.0

                    // Check if currently threatened by an opponent 1..6 steps behind
                    val curGlobal = token.globalTrackIndex
                    if (curGlobal != null && !LudoBoardGeometry.isSafeGlobalIndex(curGlobal)) {
                        val inDangerNow = isSquareThreatened(curGlobal, opponents)
                        if (inDangerNow) score += 60.0
                    }

                    // Penalize landing in danger zone
                    if (!isSafe && isSquareThreatened(targetGlobal, opponents)) {
                        score -= 55.0
                    }
                }
            }

            // Advance furthest tokens slightly faster so they reach home
            score += nextStep * 0.9

            // Small tie-breaker jitter so AI feels lively
            score += Random.nextDouble(0.0, 4.0)
            return score
        }

        return movableIds.maxByOrNull { scoreMove(it) } ?: movableIds.first()
    }

    private fun isSquareThreatened(globalIndex: Int, opponents: List<PlayerState>): Boolean {
        return opponents.any { opp ->
            opp.tokens.any { oppToken ->
                val og = oppToken.globalTrackIndex ?: return@any false
                val dist = (globalIndex - og + TokenState.OUTER_TRACK_SIZE) % TokenState.OUTER_TRACK_SIZE
                dist in 1..6
            }
        }
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
    }
}
