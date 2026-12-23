package com.example.game

object LudoBoardGeometry {

    const val GRID_SIZE = 15

    // 52-square outer track moving clockwise starting at RED's start square (6, 1)
    // Quadrant layout matching classic Ludo reference:
    // Top-Left: RED, Top-Right: GREEN, Bottom-Right: YELLOW, Bottom-Left: BLUE
    val outerTrack: List<GridPoint> = listOf(
        // Red top edge going RIGHT (0..4)
        GridPoint(6, 1), GridPoint(6, 2), GridPoint(6, 3), GridPoint(6, 4), GridPoint(6, 5),
        // Green left edge going UP (5..10)
        GridPoint(5, 6), GridPoint(4, 6), GridPoint(3, 6), GridPoint(2, 6), GridPoint(1, 6), GridPoint(0, 6),
        // Green top edge going RIGHT (11..12)
        GridPoint(0, 7), GridPoint(0, 8),
        // Green right edge going DOWN (13..17)
        GridPoint(1, 8), GridPoint(2, 8), GridPoint(3, 8), GridPoint(4, 8), GridPoint(5, 8),
        // Yellow top edge going RIGHT (18..23)
        GridPoint(6, 9), GridPoint(6, 10), GridPoint(6, 11), GridPoint(6, 12), GridPoint(6, 13), GridPoint(6, 14),
        // Yellow right edge going DOWN (24..25)
        GridPoint(7, 14), GridPoint(8, 14),
        // Yellow bottom edge going LEFT (26..30)
        GridPoint(8, 13), GridPoint(8, 12), GridPoint(8, 11), GridPoint(8, 10), GridPoint(8, 9),
        // Blue right edge going DOWN (31..36)
        GridPoint(9, 8), GridPoint(10, 8), GridPoint(11, 8), GridPoint(12, 8), GridPoint(13, 8), GridPoint(14, 8),
        // Blue bottom edge going LEFT (37..38)
        GridPoint(14, 7), GridPoint(14, 6),
        // Blue left edge going UP (39..43)
        GridPoint(13, 6), GridPoint(12, 6), GridPoint(11, 6), GridPoint(10, 6), GridPoint(9, 6),
        // Red bottom edge going LEFT (44..49)
        GridPoint(8, 5), GridPoint(8, 4), GridPoint(8, 3), GridPoint(8, 2), GridPoint(8, 1), GridPoint(8, 0),
        // Red left edge going UP (50..51)
        GridPoint(7, 0), GridPoint(6, 0)
    )

    // Safe outer track indices (all 4 start squares + 4 starred safe squares)
    val safeTrackIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val starOnlyIndices: Set<Int> = setOf(8, 21, 34, 47)

    val startSquareColors: Map<Int, PlayerColor> = mapOf(
        0 to PlayerColor.RED,
        13 to PlayerColor.GREEN,
        26 to PlayerColor.YELLOW,
        39 to PlayerColor.BLUE
    )

    // 5 colored home-stretch cells per color (steps 51..55)
    private val homeStretchCells: Map<PlayerColor, List<GridPoint>> = mapOf(
        PlayerColor.RED to listOf(
            GridPoint(7, 1), GridPoint(7, 2), GridPoint(7, 3), GridPoint(7, 4), GridPoint(7, 5)
        ),
        PlayerColor.GREEN to listOf(
            GridPoint(1, 7), GridPoint(2, 7), GridPoint(3, 7), GridPoint(4, 7), GridPoint(5, 7)
        ),
        PlayerColor.YELLOW to listOf(
            GridPoint(7, 13), GridPoint(7, 12), GridPoint(7, 11), GridPoint(7, 10), GridPoint(7, 9)
        ),
        PlayerColor.BLUE to listOf(
            GridPoint(13, 7), GridPoint(12, 7), GridPoint(11, 7), GridPoint(10, 7), GridPoint(9, 7)
        )
    )

    // Exact center coordinates inside each 6x6 yard white square for the 4 token pads
    private val yardSlots: Map<PlayerColor, List<FloatPoint>> = mapOf(
        PlayerColor.RED to listOf(
            FloatPoint(2.05f, 2.05f), FloatPoint(2.05f, 3.95f),
            FloatPoint(3.95f, 2.05f), FloatPoint(3.95f, 3.95f)
        ),
        PlayerColor.GREEN to listOf(
            FloatPoint(2.05f, 11.05f), FloatPoint(2.05f, 12.95f),
            FloatPoint(3.95f, 11.05f), FloatPoint(3.95f, 12.95f)
        ),
        PlayerColor.YELLOW to listOf(
            FloatPoint(11.05f, 11.05f), FloatPoint(11.05f, 12.95f),
            FloatPoint(12.95f, 11.05f), FloatPoint(12.95f, 12.95f)
        ),
        PlayerColor.BLUE to listOf(
            FloatPoint(11.05f, 2.05f), FloatPoint(11.05f, 3.95f),
            FloatPoint(12.95f, 2.05f), FloatPoint(12.95f, 3.95f)
        )
    )

    // Finished positions neatly arranged inside each color's center triangle
    private val homeFinishSlots: Map<PlayerColor, List<FloatPoint>> = mapOf(
        PlayerColor.RED to listOf(
            FloatPoint(6.95f, 6.52f), FloatPoint(7.32f, 6.52f),
            FloatPoint(7.68f, 6.52f), FloatPoint(8.05f, 6.52f)
        ),
        PlayerColor.GREEN to listOf(
            FloatPoint(6.52f, 6.95f), FloatPoint(6.52f, 7.32f),
            FloatPoint(6.52f, 7.68f), FloatPoint(6.52f, 8.05f)
        ),
        PlayerColor.YELLOW to listOf(
            FloatPoint(6.95f, 8.48f), FloatPoint(7.32f, 8.48f),
            FloatPoint(7.68f, 8.48f), FloatPoint(8.05f, 8.48f)
        ),
        PlayerColor.BLUE to listOf(
            FloatPoint(8.48f, 6.95f), FloatPoint(8.48f, 7.32f),
            FloatPoint(8.48f, 7.68f), FloatPoint(8.48f, 8.05f)
        )
    )

    fun homeStretchFor(color: PlayerColor): List<GridPoint> =
        homeStretchCells[color].orEmpty()

    fun yardOrigin(color: PlayerColor): GridPoint = when (color) {
        PlayerColor.RED -> GridPoint(0, 0)
        PlayerColor.GREEN -> GridPoint(0, 9)
        PlayerColor.YELLOW -> GridPoint(9, 9)
        PlayerColor.BLUE -> GridPoint(9, 0)
    }

    fun yardSlotCenter(color: PlayerColor, tokenId: Int): FloatPoint =
        yardSlots[color]?.getOrNull(tokenId % 4) ?: FloatPoint(7.5f, 7.5f)

    fun isSafeGlobalIndex(globalIndex: Int): Boolean =
        globalIndex in safeTrackIndices

    fun tokenBoardCenter(token: TokenState): FloatPoint {
        return when {
            token.isInYard -> yardSlotCenter(token.color, token.id)
            token.isOnOuterTrack -> {
                val idx = token.globalTrackIndex ?: 0
                val pt = outerTrack[idx]
                FloatPoint(pt.row + 0.5f, pt.col + 0.5f)
            }
            token.isOnHomeStretch -> {
                val pt = homeStretchCells[token.color]?.getOrNull(token.step - 51)
                    ?: GridPoint(7, 7)
                FloatPoint(pt.row + 0.5f, pt.col + 0.5f)
            }
            else -> homeFinishSlots[token.color]?.getOrNull(token.id % 4)
                ?: FloatPoint(7.5f, 7.5f)
        }
    }

    fun stepKey(token: TokenState): String {
        return when {
            token.isInYard -> "Y_${token.color}_${token.id}"
            token.isOnOuterTrack -> "T_${token.globalTrackIndex}"
            token.isOnHomeStretch -> "H_${token.color}_${token.step}"
            else -> "F_${token.color}_${token.id}"
        }
    }
}
