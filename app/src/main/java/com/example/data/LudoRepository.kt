package com.example.data

import com.example.core.AppLanguage
import com.example.ui.theme.BoardThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

class LudoRepository(
    private val database: LudoDatabase,
    private val settingsStore: SettingsDataStore
) {
    private val profileDao = database.profileDao()
    private val matchDao = database.matchDao()

    val profileFlow: Flow<PlayerProfileEntity?> = profileDao.observeProfile()
    val matchHistoryFlow: Flow<List<MatchRecordEntity>> = matchDao.observeRecentMatches()
    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow

    suspend fun ensureProfileExists() {
        if (profileDao.getProfileOnce() == null) {
            val code = Random.nextInt(100000, 999999)
            profileDao.upsert(
                PlayerProfileEntity(
                    id = 1,
                    playerId = "SKS-$code",
                    displayName = "Shobhit Player",
                    avatarIndex = 0,
                    coins = 2500,
                    gems = 30,
                    xp = 150
                )
            )
        }
    }

    suspend fun updateProfile(name: String, avatarIndex: Int, avatarUri: String?) {
        val current = profileDao.getProfileOnce() ?: return
        val cleanName = name.trim().take(20).ifBlank { current.displayName }
        profileDao.upsert(
            current.copy(
                displayName = cleanName,
                avatarIndex = avatarIndex,
                avatarUri = avatarUri
            )
        )
    }

    suspend fun addRewards(coins: Int, gems: Int = 0, xp: Int = 0) {
        val current = profileDao.getProfileOnce() ?: return
        profileDao.upsert(
            current.copy(
                coins = (current.coins + coins).coerceAtLeast(0),
                gems = (current.gems + gems).coerceAtLeast(0),
                xp = (current.xp + xp).coerceAtLeast(0)
            )
        )
    }

    suspend fun recordMatchResult(
        record: MatchRecordEntity,
        trackWinLoss: Boolean
    ) {
        matchDao.insertMatch(record)
        val current = profileDao.getProfileOnce() ?: return
        val nextWins = if (trackWinLoss && record.playerWon) current.wins + 1 else current.wins
        val nextLosses = if (trackWinLoss && !record.playerWon) current.losses + 1 else current.losses
        val nextStreak = if (trackWinLoss && record.playerWon) current.currentStreak + 1
        else if (trackWinLoss) 0 else current.currentStreak
        val nextBest = maxOf(current.bestStreak, nextStreak)
        val xpGain = if (record.playerWon) 120 else 45
        profileDao.upsert(
            current.copy(
                coins = (current.coins + record.coinsDelta).coerceAtLeast(0),
                xp = current.xp + xpGain,
                wins = nextWins,
                losses = nextLosses,
                totalCaptures = current.totalCaptures + record.capturesMade,
                currentStreak = nextStreak,
                bestStreak = nextBest
            )
        )
    }

    suspend fun resetLocalStats() {
        matchDao.clearAll()
        val current = profileDao.getProfileOnce() ?: return
        profileDao.upsert(
            current.copy(
                wins = 0,
                losses = 0,
                totalCaptures = 0,
                currentStreak = 0,
                bestStreak = 0
            )
        )
    }

    suspend fun setSound(enabled: Boolean) = settingsStore.setSound(enabled)
    suspend fun setMusic(enabled: Boolean) = settingsStore.setMusic(enabled)
    suspend fun setVibration(enabled: Boolean) = settingsStore.setVibration(enabled)
    suspend fun setFastAnimations(enabled: Boolean) = settingsStore.setFastAnimations(enabled)
    suspend fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)
    suspend fun setTheme(style: BoardThemeStyle) = settingsStore.setTheme(style)
    suspend fun setProModeEnabled(enabled: Boolean) = settingsStore.setProModeEnabled(enabled)
    suspend fun setProSelectedColors(colors: Set<String>) = settingsStore.setProSelectedColors(colors)
    suspend fun setProPrimaryRoll(value: Int) = settingsStore.setProPrimaryRoll(value)
    suspend fun recordDailyClaim(epochDay: Long, nextStreakDay: Int) =
        settingsStore.recordDailyClaim(epochDay, nextStreakDay)
    suspend fun recordHourlyGiftClaim(nowMillis: Long) =
        settingsStore.recordHourlyGiftClaim(nowMillis)

    companion object {
        val DAILY_REWARD_COINS = listOf(250, 400, 600, 850, 1100, 1500, 2500)
        val DAILY_REWARD_GEMS = listOf(2, 3, 5, 6, 8, 12, 25)
        const val HOURLY_COOLDOWN_MS = 60L * 60L * 1000L // 1 hour
    }
}
