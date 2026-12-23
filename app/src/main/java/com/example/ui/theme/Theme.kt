package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class BoardThemeStyle(val id: String) {
    ROYAL("royal"),
    EMERALD("emerald"),
    CRIMSON("crimson");

    companion object {
        fun fromId(id: String): BoardThemeStyle =
            entries.firstOrNull { it.id == id } ?: ROYAL
    }
}

@Immutable
data class GamePalette(
    val bgTop: Color,
    val bgBottom: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val gold: Color,
    val goldRich: Color,
    val boardBorderOuter: Color,
    val boardBorderInner: Color
)

val LocalGamePalette = staticCompositionLocalOf {
    GamePalette(
        bgTop = RoyalIndigo,
        bgBottom = RoyalNavyDeep,
        card = RoyalSurfaceCard,
        cardElevated = RoyalSurfaceElevated,
        border = RoyalBorderGlow,
        gold = ImperialGold,
        goldRich = ImperialGoldRich,
        boardBorderOuter = BoardFrameWood,
        boardBorderInner = BoardFrameGold
    )
}

val RoyalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SKShobhitLudoTheme(
    themeStyle: BoardThemeStyle = BoardThemeStyle.ROYAL,
    content: @Composable () -> Unit
) {
    val palette = when (themeStyle) {
        BoardThemeStyle.ROYAL -> GamePalette(
            bgTop = RoyalIndigo,
            bgBottom = RoyalNavyDeep,
            card = RoyalSurfaceCard,
            cardElevated = RoyalSurfaceElevated,
            border = RoyalBorderGlow,
            gold = ImperialGold,
            goldRich = ImperialGoldRich,
            boardBorderOuter = Color(0xFF4A2E1B),
            boardBorderInner = BoardFrameGold
        )
        BoardThemeStyle.EMERALD -> GamePalette(
            bgTop = EmeraldBg,
            bgBottom = EmeraldBgDeep,
            card = EmeraldCard,
            cardElevated = Color(0xFF195647),
            border = EmeraldBorder,
            gold = ImperialGold,
            goldRich = ImperialGoldRich,
            boardBorderOuter = Color(0xFF3E2918),
            boardBorderInner = Color(0xFFE9C46A)
        )
        BoardThemeStyle.CRIMSON -> GamePalette(
            bgTop = CrimsonBg,
            bgBottom = CrimsonBgDeep,
            card = CrimsonCard,
            cardElevated = Color(0xFF60223A),
            border = CrimsonBorder,
            gold = ImperialGold,
            goldRich = ImperialGoldRich,
            boardBorderOuter = Color(0xFF411E1B),
            boardBorderInner = Color(0xFFF4B942)
        )
    }

    val colorScheme = darkColorScheme(
        primary = palette.gold,
        onPrimary = RoyalNavyDeep,
        primaryContainer = palette.goldRich,
        onPrimaryContainer = RoyalNavyDeep,
        secondary = AccentCyan,
        onSecondary = RoyalNavyDeep,
        secondaryContainer = palette.cardElevated,
        onSecondaryContainer = CrispIvory,
        tertiary = AccentEmerald,
        onTertiary = RoyalNavyDeep,
        background = palette.bgBottom,
        onBackground = CrispIvory,
        surface = palette.card,
        onSurface = CrispIvory,
        surfaceVariant = palette.cardElevated,
        onSurfaceVariant = WarmSlate,
        outline = palette.border,
        error = LudoRed,
        onError = CrispIvory
    )

    CompositionLocalProvider(LocalGamePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = RoyalShapes,
            content = content
        )
    }
}
