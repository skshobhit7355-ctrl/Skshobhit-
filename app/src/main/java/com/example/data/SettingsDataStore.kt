package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.core.AppLanguage
import com.example.ui.theme.BoardThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sk_shobhit_ludo_prefs")

data class UserSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val fastAnimations: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeStyle: BoardThemeStyle = BoardThemeStyle.ROYAL,
    val lastDailyClaimEpochDay: Long = -1L,
    val dailyStreakDay: Int = 0, // 0..6
    val lastHourlyGiftMillis: Long = 0L,
    val proModeEnabled: Boolean = false,
    val proSelectedColors: Set<String> = emptySet(),
    val proPrimaryRoll: Int = 6 // 6 or 1 for first 3 taps; 4th tap always rolls 1
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val FAST_ANIM = booleanPreferencesKey("fast_animations")
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_style")
        val LAST_DAILY_DAY = longPreferencesKey("last_daily_epoch_day")
        val DAILY_STREAK = intPreferencesKey("daily_streak_day")
        val LAST_HOURLY_GIFT = longPreferencesKey("last_hourly_gift_ms")
        val PRO_ENABLED = booleanPreferencesKey("pro_mode_enabled")
        val PRO_COLORS = stringSetPreferencesKey("pro_selected_colors")
        val PRO_PRIMARY_ROLL = intPreferencesKey("pro_primary_roll")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            fastAnimations = prefs[Keys.FAST_ANIM] ?: false,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "en"),
            themeStyle = BoardThemeStyle.fromId(prefs[Keys.THEME] ?: "royal"),
            lastDailyClaimEpochDay = prefs[Keys.LAST_DAILY_DAY] ?: -1L,
            dailyStreakDay = prefs[Keys.DAILY_STREAK] ?: 0,
            lastHourlyGiftMillis = prefs[Keys.LAST_HOURLY_GIFT] ?: 0L,
            proModeEnabled = prefs[Keys.PRO_ENABLED] ?: false,
            proSelectedColors = (prefs[Keys.PRO_COLORS] ?: emptySet()).sorted().take(1).toSet(),
            proPrimaryRoll = (prefs[Keys.PRO_PRIMARY_ROLL] ?: 6).let { if (it == 1) 1 else 6 }
        )
    }

    suspend fun setSound(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setMusic(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setVibration(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setFastAnimations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FAST_ANIM] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setTheme(style: BoardThemeStyle) {
        context.dataStore.edit { it[Keys.THEME] = style.id }
    }

    suspend fun setProModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRO_ENABLED] = enabled }
    }

    suspend fun setProSelectedColors(colors: Set<String>) {
        context.dataStore.edit { it[Keys.PRO_COLORS] = colors }
    }

    suspend fun setProPrimaryRoll(value: Int) {
        val safe = if (value == 1) 1 else 6
        context.dataStore.edit { it[Keys.PRO_PRIMARY_ROLL] = safe }
    }

    suspend fun recordDailyClaim(epochDay: Long, nextStreakDay: Int) {
        context.dataStore.edit {
            it[Keys.LAST_DAILY_DAY] = epochDay
            it[Keys.DAILY_STREAK] = nextStreakDay
        }
    }

    suspend fun recordHourlyGiftClaim(nowMillis: Long) {
        context.dataStore.edit {
            it[Keys.LAST_HOURLY_GIFT] = nowMillis
        }
    }
}
