package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.stringsFor
import com.example.ui.components.RoyalBackdrop
import com.example.ui.game.LudoGameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.SKShobhitLudoTheme
import com.example.ui.theme.WarmSlate
import com.example.viewmodel.AppTab
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            SKShobhitLudoApp(vm)
        }
    }
}

@Composable
private fun SKShobhitLudoApp(viewModel: MainViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val rollingFace by viewModel.rollingFace.collectAsStateWithLifecycle()
    val isChatOpen by viewModel.isChatOpen.collectAsStateWithLifecycle()
    val floatingEmojis by viewModel.floatingEmojis.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { stringsFor(settings.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Pause/resume background music cleanly with app lifecycle
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.soundManager.setForeground(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.soundManager.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    SKShobhitLudoTheme(themeStyle = settings.themeStyle) {
        val palette = LocalGamePalette.current
        val activeGame = gameState

        if (activeGame != null) {
            LudoGameScreen(
                state = activeGame,
                rollingFace = rollingFace,
                soundEnabled = settings.soundEnabled,
                isChatOpen = isChatOpen,
                floatingEmojis = floatingEmojis,
                strings = strings,
                onRollDice = viewModel::onDiceClicked,
                onTokenTap = viewModel::onTokenClicked,
                onToggleSound = { viewModel.setSound(!settings.soundEnabled) },
                onToggleChat = viewModel::toggleChat,
                onSendChat = viewModel::sendChatMessage,
                onSendEmoji = viewModel::sendEmoji,
                onToggleForceSix = viewModel::toggleForceSix,
                onToggleAutoRoll = viewModel::toggleAutoRoll,
                onRestart = viewModel::restartMatch,
                onExit = viewModel::exitMatch
            )
        } else {
            if (currentTab != AppTab.HOME) {
                BackHandler { viewModel.selectTab(AppTab.HOME) }
            }

            RoyalBackdrop {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = palette.card.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            val items = listOf(
                                Triple(AppTab.HOME, strings.navHome, Icons.Rounded.Home to Icons.Outlined.Home),
                                Triple(AppTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings to Icons.Outlined.Settings)
                            )
                            items.forEach { (tab, label, icons) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalNavyDeep,
                                        selectedTextColor = ImperialGold,
                                        indicatorColor = ImperialGold,
                                        unselectedIconColor = WarmSlate,
                                        unselectedTextColor = WarmSlate
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                profile = profile,
                                dailyRewardAvailable = viewModel.canClaimDailyReward(),
                                strings = strings,
                                onStartMatch = viewModel::startNewMatch,
                                onOpenRewards = { viewModel.selectTab(AppTab.REWARDS) },
                                onOpenProfile = { viewModel.selectTab(AppTab.PROFILE) },
                                onShowToast = viewModel::showToast
                            )
                            AppTab.REWARDS -> RewardsScreen(
                                profile = profile,
                                dailyStreakDay = settings.dailyStreakDay,
                                canClaimDaily = viewModel.canClaimDailyReward(),
                                hourlyGiftRemainingMs = viewModel::hourlyGiftRemainingMs,
                                strings = strings,
                                onClaimDaily = viewModel::claimDailyReward,
                                onClaimHourly = viewModel::claimHourlyGift
                            )
                            AppTab.RANKS -> LeaderboardScreen(
                                profile = profile,
                                matchHistory = matchHistory,
                                strings = strings
                            )
                            AppTab.PROFILE -> ProfileScreen(
                                profile = profile,
                                matchHistory = matchHistory,
                                strings = strings,
                                onSaveProfile = viewModel::updateProfile,
                                onShowToast = viewModel::showToast
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                strings = strings,
                                onToggleSound = viewModel::setSound,
                                onToggleMusic = viewModel::setMusic,
                                onToggleVibration = viewModel::setVibration,
                                onToggleFastAnim = viewModel::setFastAnimations,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectTheme = viewModel::setTheme,
                                onToggleProMode = viewModel::setProModeEnabled,
                                onToggleProColor = viewModel::toggleProColor,
                                onSelectProPrimaryRoll = viewModel::setProPrimaryRoll,
                                onResetStats = viewModel::resetLocalStats,
                                onShowToast = viewModel::showToast
                            )
                        }
                    }
                }
            }
        }
    }
}
