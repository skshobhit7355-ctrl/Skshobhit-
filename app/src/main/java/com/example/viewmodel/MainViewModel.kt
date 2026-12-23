package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.core.AppLanguage
import com.example.core.LocalizedStrings
import com.example.core.stringsFor
import com.example.data.LudoDatabase
import com.example.data.LudoRepository
import com.example.data.MatchRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.data.SettingsDataStore
import com.example.data.UserSettings
import com.example.game.ActiveBanner
import com.example.game.AiDifficulty
import com.example.game.ChatMessage
import com.example.game.GameMode
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.MatchSetup
import com.example.game.PlayerColor
import com.example.game.TokenHopAnim
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.theme.BoardThemeStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppTab {
    HOME,
    REWARDS,
    RANKS,
    PROFILE,
    SETTINGS
}

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = LudoDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val repository = LudoRepository(database, settingsStore)
    val soundManager = SoundManager(application)

    val profile: StateFlow<PlayerProfileEntity?> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val matchHistory: StateFlow<List<MatchRecordEntity>> = repository.matchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _gameState = MutableStateFlow<LudoGameState?>(null)
    val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

    private val _rollingFace = MutableStateFlow(1)
    val rollingFace: StateFlow<Int> = _rollingFace.asStateFlow()

    private val _isChatOpen = MutableStateFlow(false)
    val isChatOpen: StateFlow<Boolean> = _isChatOpen.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Active floating emoji popup per color: color -> (emoji, uniqueId)
    private val _floatingEmojis = MutableStateFlow<Map<PlayerColor, Pair<String, Long>>>(emptyMap())
    val floatingEmojis: StateFlow<Map<PlayerColor, Pair<String, Long>>> = _floatingEmojis.asStateFlow()

    private var turnJob: Job? = null
    private var bannerJob: Job? = null
    private var eventCounter = 1L
    private val proRollCounts = mutableMapOf<PlayerColor, Int>()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists()
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundManager.updateSettings(
                    sfx = s.soundEnabled,
                    music = s.musicEnabled,
                    vibration = s.vibrationEnabled
                )
            }
        }
    }

    fun currentStrings(): LocalizedStrings = stringsFor(settings.value.language)

    fun selectTab(tab: AppTab) {
        soundManager.playClick()
        _currentTab.value = tab
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun startNewMatch(setup: MatchSetup) {
        soundManager.playClick()
        turnJob?.cancel()
        val pName = profile.value?.displayName ?: "Player"
        val strings = currentStrings()
        val initial = LudoEngine.createNewGame(
            setup = setup,
            humanName = pName,
            botPrefix = strings.botNamePrefix
        )
        _gameState.value = initial
        _isChatOpen.value = false
        _floatingEmojis.value = emptyMap()
        _rollingFace.value = 6
        proRollCounts.clear()
        scheduleNextActionIfNeeded()
    }

    fun restartMatch() {
        val current = _gameState.value ?: return
        startNewMatch(current.setup)
    }

    fun exitMatch() {
        soundManager.playClick()
        turnJob?.cancel()
        _gameState.value = null
        _isChatOpen.value = false
    }

    fun toggleChat(open: Boolean) {
        soundManager.playClick()
        _isChatOpen.value = open
    }

    fun toggleForceSix() {
        soundManager.playClick()
        _gameState.update { state ->
            state?.copy(forceNextSix = !state.forceNextSix)
        }
    }

    fun toggleAutoRoll() {
        soundManager.playClick()
        _gameState.update { state ->
            state?.copy(autoRoll = !state.autoRoll)
        }
        scheduleNextActionIfNeeded()
    }

    fun sendChatMessage(text: String) {
        val clean = text.trim().take(60)
        if (clean.isEmpty()) return
        val state = _gameState.value ?: return
        val sender = state.players.firstOrNull { it.isLocalHumanUser } ?: state.currentPlayer
        val msg = ChatMessage(
            id = eventCounter++,
            senderName = sender.name,
            senderColor = sender.color,
            text = clean
        )
        soundManager.playClick()
        _gameState.update { cur ->
            cur?.copy(chatMessages = (cur.chatMessages + msg).takeLast(30))
        }
        // If it looks like an emoji reaction, pop it over player corner!
        if (clean.length <= 4 && !clean.any { it.isLetterOrDigit() }) {
            showFloatingEmoji(sender.color, clean)
        }
    }

    fun sendEmoji(emoji: String) {
        val state = _gameState.value ?: return
        val sender = state.players.firstOrNull { it.isLocalHumanUser } ?: state.currentPlayer
        showFloatingEmoji(sender.color, emoji)
        sendChatMessage(emoji)
    }

    private fun showFloatingEmoji(color: PlayerColor, emoji: String) {
        val id = eventCounter++
        _floatingEmojis.update { it + (color to (emoji to id)) }
        viewModelScope.launch {
            delay(2200)
            _floatingEmojis.update { current ->
                if (current[color]?.second == id) current - color else current
            }
        }
    }

    fun onDiceClicked() {
        val state = _gameState.value ?: return
        if (state.phase != TurnPhase.WAITING_ROLL) return
        if (state.currentPlayer.isBot) return
        executeRoll()
    }

    private fun executeRoll() {
        val initial = _gameState.value ?: return
        if (initial.phase != TurnPhase.WAITING_ROLL && initial.phase != TurnPhase.AI_THINKING) return

        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val fast = settings.value.fastAnimations
            val strings = currentStrings()

            _gameState.update { it?.copy(phase = TurnPhase.ROLLING, movableTokenIds = emptySet(), activeHop = null) }
            soundManager.playDiceRoll()

            val rollFrames = if (fast) 5 else 7
            val frameDelay = if (fast) 40L else 52L
            repeat(rollFrames) {
                _rollingFace.value = Random.nextInt(1, 7)
                delay(frameDelay)
            }

            val latest = _gameState.value ?: return@launch
            val curSettings = settings.value
            val activeColor = latest.currentPlayer.color
            val chosenProColor = curSettings.proSelectedColors.firstOrNull()
            val isProForColor = curSettings.proModeEnabled &&
                chosenProColor != null &&
                activeColor.name == chosenProColor

            val finalRoll = if (isProForColor) {
                val tapCount = proRollCounts[activeColor] ?: 0
                if (tapCount < 3) {
                    proRollCounts[activeColor] = tapCount + 1
                    curSettings.proPrimaryRoll
                } else {
                    // 4th tap rolls 1, then resets cycle cleanly
                    proRollCounts[activeColor] = 0
                    1
                }
            } else {
                LudoEngine.rollDiceValue(latest.forceNextSix)
            }
            _rollingFace.value = finalRoll

            // Consume practice forceSix flag after using
            val newConsecutive = if (finalRoll == 6) latest.consecutiveSixes + 1 else 0

            // Authentic triple-6 rule: skipped when Pro Mode is active for this color so 6-6-6 rolls smoothly!
            if (newConsecutive >= 3 && latest.setup.mode != GameMode.PRACTICE && !isProForColor) {
                val nextIdx = LudoEngine.nextActivePlayerIndex(latest.players, latest.currentTurnIndex)
                _gameState.update {
                    it?.copy(
                        diceValue = finalRoll,
                        consecutiveSixes = 0,
                        currentTurnIndex = nextIdx,
                        phase = TurnPhase.WAITING_ROLL,
                        forceNextSix = false
                    )
                }
                delay(if (fast) 420 else 720)
                scheduleNextActionIfNeeded()
                return@launch
            }

            if (finalRoll == 6) {
                soundManager.playSixBonus()
            }

            val movableIds = LudoEngine.getMovableTokenIds(latest.currentPlayer, finalRoll)

            if (movableIds.isEmpty()) {
                _gameState.update {
                    it?.copy(
                        diceValue = finalRoll,
                        consecutiveSixes = 0,
                        forceNextSix = false
                    )
                }
                delay(if (fast) 360 else 640)
                val nextIdx = LudoEngine.nextActivePlayerIndex(latest.players, latest.currentTurnIndex)
                _gameState.update {
                    it?.copy(
                        currentTurnIndex = nextIdx,
                        phase = TurnPhase.WAITING_ROLL,
                        movableTokenIds = emptySet()
                    )
                }
                scheduleNextActionIfNeeded()
                return@launch
            }

            // Update state with final roll and movable tokens
            _gameState.update {
                it?.copy(
                    diceValue = finalRoll,
                    consecutiveSixes = newConsecutive,
                    movableTokenIds = movableIds,
                    phase = TurnPhase.SELECTING_TOKEN,
                    forceNextSix = false
                )
            }

            val current = _gameState.value ?: return@launch
            if (current.currentPlayer.isBot) {
                delay(if (fast) 180 else 320)
                val chosen = LudoEngine.chooseAiToken(
                    current,
                    finalRoll,
                    current.setup.difficulty
                )
                if (chosen >= 0) executeTokenMove(chosen)
            } else {
                // Auto-move when only 1 distinct move exists (snappy Ludo King feel)
                val distinctSteps = current.currentPlayer.tokens
                    .filter { it.id in movableIds }
                    .map { it.step }
                    .distinct()
                if (movableIds.size == 1 || distinctSteps.size == 1) {
                    delay(if (fast) 110 else 190)
                    executeTokenMove(movableIds.first())
                }
            }
        }
    }

    fun onTokenClicked(tokenId: Int, color: PlayerColor) {
        val state = _gameState.value ?: return
        if (state.phase != TurnPhase.SELECTING_TOKEN) return
        if (state.currentPlayer.isBot) return
        if (color != state.currentPlayer.color) return
        if (tokenId !in state.movableTokenIds) return
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            executeTokenMove(tokenId)
        }
    }

    private suspend fun executeTokenMove(tokenId: Int) {
        val startState = _gameState.value ?: return
        val playerIdx = startState.currentTurnIndex
        val movingPlayer = startState.players[playerIdx]
        val token = movingPlayer.tokens.firstOrNull { it.id == tokenId } ?: return
        val dice = startState.diceValue
        val fast = settings.value.fastAnimations

        _gameState.update { it?.copy(phase = TurnPhase.MOVING, movableTokenIds = emptySet(), activeHop = null) }

        // Smooth parabolic step-by-step hopping animation (~245ms/step matches the video rhythm!)
        val hopStepMs = if (fast) 115 else 245
        if (token.isInYard) {
            val leaveMs = if (fast) 160 else 280
            soundManager.playTokenHop(1)
            _gameState.update {
                it?.copy(
                    activeHop = TokenHopAnim(
                        id = eventCounter++,
                        color = token.color,
                        tokenId = tokenId,
                        fromStep = -1,
                        toStep = 0,
                        durationMs = leaveMs
                    )
                )
            }
            delay(leaveMs.toLong())
        } else {
            val targetStep = (token.step + dice).coerceAtMost(TokenState.HOME_STEP)
            var currentStep = token.step
            for (s in (token.step + 1)..targetStep) {
                soundManager.playTokenHop(s - token.step)
                val nextHop = TokenHopAnim(
                    id = eventCounter++,
                    color = token.color,
                    tokenId = tokenId,
                    fromStep = currentStep,
                    toStep = s,
                    durationMs = hopStepMs
                )
                // Single atomic state update commits previous step and starts next hop with zero flicker
                val commitStep = currentStep
                _gameState.update { state ->
                    state ?: return@update null
                    val nextPlayers = if (commitStep == token.step) state.players else state.players.mapIndexed { idx, p ->
                        if (idx != playerIdx) p
                        else p.copy(tokens = p.tokens.map {
                            if (it.id == tokenId) it.copy(step = commitStep) else it
                        })
                    }
                    state.copy(players = nextPlayers, activeHop = nextHop)
                }
                delay(hopStepMs.toLong())
                currentStep = s
            }
        }

        // Apply authoritative outcome from original startState so captures/rankings/turns are exact
        val outcome = LudoEngine.applyMove(
            state = startState,
            tokenId = tokenId,
            diceValue = dice,
            bannerId = eventCounter++
        )

        val playerJustFinishedAll = !movingPlayer.hasWon &&
            outcome.updatedState.players[playerIdx].hasWon

        // Build smooth return flight animations for any captured opponent tokens
        val captureAnims = outcome.capturedTokens.map { (victimColor, victimId) ->
            val victimOldStep = startState.players
                .firstOrNull { it.color == victimColor }
                ?.tokens?.firstOrNull { it.id == victimId }?.step ?: 0
            TokenHopAnim(
                id = eventCounter++,
                color = victimColor,
                tokenId = victimId,
                fromStep = victimOldStep,
                toStep = -1,
                durationMs = if (fast) 240 else 430,
                isCaptureReturn = true
            )
        }

        if (outcome.updatedState.phase == TurnPhase.GAME_OVER) {
            // Show finished board & Golden Crown "1" + fanfare before presenting Victory Dialog
            _gameState.value = outcome.updatedState.copy(
                phase = TurnPhase.MOVING,
                activeHop = null,
                capturedReturnAnims = captureAnims
            )
            soundManager.playVictory()
            delay(if (fast) 850 else 1550)
            _gameState.value = outcome.updatedState.copy(activeHop = null, capturedReturnAnims = emptyList())
            recordCompletedMatch(outcome.updatedState)
            return
        }

        _gameState.value = outcome.updatedState.copy(
            activeHop = null,
            capturedReturnAnims = captureAnims
        )

        if (captureAnims.isNotEmpty()) {
            soundManager.playCapture()
            delay((captureAnims.first().durationMs + 40).toLong())
            _gameState.update { it?.copy(capturedReturnAnims = emptyList()) }
        } else if (playerJustFinishedAll) {
            soundManager.playVictory()
            delay(if (fast) 700 else 1350)
        } else if (outcome.reachedHome) {
            soundManager.playTokenHome()
            delay(if (fast) 220 else 480)
        } else {
            val landedStep = if (token.isInYard) 0 else token.step + dice
            val landedGlobal = if (landedStep in 0..50) {
                (token.color.startIndex + landedStep) % TokenState.OUTER_TRACK_SIZE
            } else null
            if (landedGlobal != null && landedGlobal in LudoBoardGeometry.starOnlyIndices) {
                soundManager.playSafeStar()
            }
            delay(if (fast) 80 else 160)
        }

        scheduleNextActionIfNeeded()
    }

    private fun setVisualTokenStep(playerIdx: Int, tokenId: Int, newStep: Int) {
        _gameState.update { state ->
            state ?: return@update null
            val nextPlayers = state.players.mapIndexed { idx, p ->
                if (idx != playerIdx) p
                else p.copy(tokens = p.tokens.map {
                    if (it.id == tokenId) it.copy(step = newStep) else it
                })
            }
            state.copy(players = nextPlayers, activeHop = null)
        }
    }

    private fun scheduleNextActionIfNeeded() {
        val state = _gameState.value ?: return
        if (state.phase != TurnPhase.WAITING_ROLL) return

        val shouldAutoRoll = state.currentPlayer.isBot ||
            (state.setup.mode == GameMode.PRACTICE && state.autoRoll)

        if (shouldAutoRoll) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                _gameState.update {
                    it?.copy(
                        phase = if (state.currentPlayer.isBot) TurnPhase.AI_THINKING
                        else TurnPhase.WAITING_ROLL
                    )
                }
                val fast = settings.value.fastAnimations
                delay(if (fast) 320 else 650)
                executeRoll()
            }
        }
    }

    private fun postBanner(text: String, color: PlayerColor) {
        val id = eventCounter++
        _gameState.update { it?.copy(banner = ActiveBanner(text, color, id)) }
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(1500)
            _gameState.update { cur ->
                if (cur?.banner?.id == id) cur.copy(banner = null) else cur
            }
        }
    }

    private fun recordCompletedMatch(finalState: LudoGameState) {
        if (finalState.rewardAwarded) return
        _gameState.update { it?.copy(rewardAwarded = true) }

        val userPlayer = finalState.players.firstOrNull { it.isLocalHumanUser }
            ?: finalState.players.first()
        val winner = finalState.winner ?: userPlayer
        val won = winner.color == userPlayer.color
        val rank = userPlayer.finishRank ?: finalState.players.size
        val rewardCoins = when {
            finalState.setup.mode == GameMode.PRACTICE -> 50
            won -> finalState.setup.rewardCoins
            rank == 2 -> finalState.setup.rewardCoins / 4
            else -> 25
        }

        val record = MatchRecordEntity(
            modeId = finalState.setup.mode.id,
            playerCount = finalState.players.size,
            winnerName = winner.name,
            winnerColorName = winner.color.name,
            playerWon = won,
            playerRank = rank,
            capturesMade = userPlayer.captures,
            coinsDelta = rewardCoins,
            turnsCount = finalState.turnCount
        )

        viewModelScope.launch {
            repository.recordMatchResult(
                record = record,
                trackWinLoss = finalState.setup.mode != GameMode.PRACTICE
            )
        }
    }

    // Rewards
    fun canClaimDailyReward(): Boolean {
        val todayEpoch = System.currentTimeMillis() / (24L * 60L * 60L * 1000L)
        return settings.value.lastDailyClaimEpochDay < todayEpoch
    }

    fun claimDailyReward() {
        if (!canClaimDailyReward()) return
        val todayEpoch = System.currentTimeMillis() / (24L * 60L * 60L * 1000L)
        val dayIndex = settings.value.dailyStreakDay % 7
        val coins = LudoRepository.DAILY_REWARD_COINS[dayIndex]
        val gems = LudoRepository.DAILY_REWARD_GEMS[dayIndex]
        val nextDay = (dayIndex + 1) % 7
        soundManager.playCoinReward()
        viewModelScope.launch {
            repository.addRewards(coins = coins, gems = gems, xp = 50)
            repository.recordDailyClaim(todayEpoch, nextDay)
            showToast("+$coins Coins  +$gems Gems!")
        }
    }

    fun hourlyGiftRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val elapsed = nowMs - settings.value.lastHourlyGiftMillis
        return (LudoRepository.HOURLY_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    fun claimHourlyGift() {
        val now = System.currentTimeMillis()
        if (hourlyGiftRemainingMs(now) > 0L) return
        val coins = listOf(100, 150, 200, 250, 350, 500).random()
        val gems = if (coins >= 350) 3 else 1
        soundManager.playCoinReward()
        viewModelScope.launch {
            repository.addRewards(coins = coins, gems = gems, xp = 25)
            repository.recordHourlyGiftClaim(now)
            showToast("+$coins Coins  +$gems Gems!")
        }
    }

    // Profile & Settings
    fun updateProfile(name: String, avatarIndex: Int, avatarUri: String?) {
        soundManager.playClick()
        viewModelScope.launch {
            repository.updateProfile(name, avatarIndex, avatarUri)
        }
    }

    fun setSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSound(enabled)
            if (enabled) soundManager.playClick()
        }
    }

    fun setMusic(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMusic(enabled)
            soundManager.playClick()
        }
    }

    fun setVibration(enabled: Boolean) {
        viewModelScope.launch {
            repository.setVibration(enabled)
        }
    }

    fun setFastAnimations(enabled: Boolean) {
        soundManager.playClick()
        viewModelScope.launch {
            repository.setFastAnimations(enabled)
        }
    }

    fun setLanguage(language: AppLanguage) {
        soundManager.playClick()
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun setTheme(style: BoardThemeStyle) {
        soundManager.playClick()
        viewModelScope.launch {
            repository.setTheme(style)
        }
    }

    fun setProModeEnabled(enabled: Boolean) {
        soundManager.playClick()
        proRollCounts.clear()
        viewModelScope.launch {
            repository.setProModeEnabled(enabled)
        }
    }

    fun toggleProColor(color: PlayerColor) {
        soundManager.playClick()
        val currentSingle = settings.value.proSelectedColors.firstOrNull()
        // Strictly single-select: tapping a color applies Pro ONLY to that color;
        // tapping the already selected color unticks it so all colors roll random.
        val next = if (currentSingle == color.name) emptySet() else setOf(color.name)
        proRollCounts.clear()
        viewModelScope.launch {
            repository.setProSelectedColors(next)
        }
    }

    fun setProPrimaryRoll(value: Int) {
        soundManager.playClick()
        proRollCounts.clear()
        viewModelScope.launch {
            repository.setProPrimaryRoll(value)
        }
    }

    fun resetLocalStats() {
        soundManager.playClick()
        viewModelScope.launch {
            repository.resetLocalStats()
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
