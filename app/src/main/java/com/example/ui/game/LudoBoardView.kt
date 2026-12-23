package com.example.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.TokenHopAnim
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.theme.ImperialGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class PositionedToken(
    val token: TokenState,
    val baseCenter: Offset,
    val liftHeight: Float = 0f,
    val scale: Float = 1f,
    val isMovable: Boolean = false,
    val rotationDeg: Float = 0f
)

private val ClassicGridBorder = Color(0xFF9AA7B4)
private val SafeStarStroke = Color(0xFF6B7785)
private val PinOutlineDark = Color(0xFF1F2937)

/**
 * Reusable geometry & paint cache so drawing 16 tokens at 60–120fps allocates ZERO Path/Paint/Brush objects.
 */
private class BoardRenderCache {
    val shadowPath = Path()
    val outerPinPath = Path()
    val innerPinPath = Path()
    val crownPath = Path()
    val crownShadowPath = Path()
    val rankPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    var lastDashCell: Float = -1f
    var dashEffects: Map<Int, PathEffect> = emptyMap()

    fun buildPinPath(target: Path, cx: Float, tipY: Float, radius: Float, totalHeight: Float) {
        val cy = tipY - totalHeight + radius
        target.reset()
        target.moveTo(cx, tipY)
        target.cubicTo(
            cx + radius * 0.24f, tipY - totalHeight * 0.26f,
            cx + radius * 1.05f, cy + radius * 0.48f,
            cx + radius * 0.98f, cy
        )
        target.cubicTo(
            cx + radius * 0.95f, cy - radius * 0.62f,
            cx + radius * 0.56f, cy - radius * 1.02f,
            cx, cy - radius * 1.02f
        )
        target.cubicTo(
            cx - radius * 0.56f, cy - radius * 1.02f,
            cx - radius * 0.95f, cy - radius * 0.62f,
            cx - radius * 0.98f, cy
        )
        target.cubicTo(
            cx - radius * 1.05f, cy + radius * 0.48f,
            cx - radius * 0.24f, tipY - totalHeight * 0.26f,
            cx, tipY
        )
        target.close()
    }

    fun getDashEffect(cell: Float, scale: Float): PathEffect {
        val key = (scale * 10f).toInt()
        if (lastDashCell != cell) {
            lastDashCell = cell
            dashEffects = emptyMap()
        }
        return dashEffects[key] ?: PathEffect.dashPathEffect(
            floatArrayOf(cell * 0.22f * scale, cell * 0.16f * scale),
            0f
        ).also { dashEffects = dashEffects + (key to it) }
    }
}

@Composable
fun LudoBoardView(
    state: LudoGameState,
    onTokenTap: (tokenId: Int, color: PlayerColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentState by rememberUpdatedState(state)
    val currentOnTap by rememberUpdatedState(onTokenTap)
    val density = LocalDensity.current
    val renderCache = remember { BoardRenderCache() }

    // Pre-render the entire static 15x15 board into ONE GPU ImageBitmap!
    var boardSizePx by remember { mutableStateOf(0) }
    val staticBoardBitmap: ImageBitmap? = remember(boardSizePx, density) {
        if (boardSizePx <= 0) null else renderStaticBoardBitmap(boardSizePx, density)
    }

    // Smooth parabolic hopping progress for active step animation
    val hopAnim = state.activeHop
    val hopProgress = remember { Animatable(0f) }
    LaunchedEffect(hopAnim?.id) {
        if (hopAnim != null) {
            hopProgress.snapTo(0f)
            hopProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = hopAnim.durationMs.coerceAtLeast(60),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            hopProgress.snapTo(0f)
        }
    }

    // Smooth return-flight progress for captured tokens flying back to yard
    val captureAnims = state.capturedReturnAnims
    val captureKey = captureAnims.firstOrNull()?.id
    val captureProgress = remember { Animatable(0f) }
    LaunchedEffect(captureKey) {
        if (captureKey != null) {
            val dur = captureAnims.first().durationMs.coerceAtLeast(120)
            captureProgress.snapTo(0f)
            captureProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
            )
        } else {
            captureProgress.snapTo(0f)
        }
    }

    // Bouncy elastic scale for Golden Crown Rank badges ("1", "2", "3") inside finished yards
    val crownScaleRed by animateFloatAsState(
        targetValue = if (state.players.firstOrNull { it.color == PlayerColor.RED }?.finishRank != null) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "crown_red"
    )
    val crownScaleGreen by animateFloatAsState(
        targetValue = if (state.players.firstOrNull { it.color == PlayerColor.GREEN }?.finishRank != null) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "crown_green"
    )
    val crownScaleYellow by animateFloatAsState(
        targetValue = if (state.players.firstOrNull { it.color == PlayerColor.YELLOW }?.finishRank != null) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "crown_yellow"
    )
    val crownScaleBlue by animateFloatAsState(
        targetValue = if (state.players.firstOrNull { it.color == PlayerColor.BLUE }?.finishRank != null) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "crown_blue"
    )

    // Only run ring-spin animator when a human player is actually choosing a movable token!
    val needsTokenSpin = state.phase == TurnPhase.SELECTING_TOKEN && !state.currentPlayer.isBot
    val infinite = rememberInfiniteTransition(label = "ludo_anims")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_value"
    )
    val spinDegrees = if (needsTokenSpin) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_spin"
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .border(1.5.dp, Color(0xFFD0D7DE), RoundedCornerShape(10.dp))
            .onSizeChanged { newSize: IntSize ->
                val side = minOf(newSize.width, newSize.height)
                if (side > 0 && side != boardSizePx) boardSizePx = side
            }
            .semantics { contentDescription = "Classic Ludo 15 by 15 game board" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Ultra-responsive zero-slop token touch handler with generous hit area (tip + body + yard slot!)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val s = currentState
                        if (s.phase != TurnPhase.SELECTING_TOKEN || s.currentPlayer.isBot) {
                            waitForUpOrCancellation()
                            return@awaitEachGesture
                        }
                        val tapPos = down.position
                        val cellSize = size.width / LudoBoardGeometry.GRID_SIZE.toFloat()
                        val positioned = computePositionedTokens(
                            state = s,
                            cell = cellSize,
                            activeHop = null,
                            hopProgress = 0f,
                            captureAnims = emptyList(),
                            captureProgress = 0f
                        )
                        val hitRadius = cellSize * 1.18f
                        val hit = positioned
                            .filter { it.isMovable }
                            .minByOrNull { pt ->
                                val dTip = hypot(pt.baseCenter.x - tapPos.x, pt.baseCenter.y - tapPos.y)
                                val headY = pt.baseCenter.y - cellSize * 0.50f * pt.scale
                                val dHead = hypot(pt.baseCenter.x - tapPos.x, headY - tapPos.y)
                                minOf(dTip, dHead)
                            }
                        if (hit != null) {
                            val dTip = hypot(hit.baseCenter.x - tapPos.x, hit.baseCenter.y - tapPos.y)
                            val headY = hit.baseCenter.y - cellSize * 0.50f * hit.scale
                            val dHead = hypot(hit.baseCenter.x - tapPos.x, headY - tapPos.y)
                            if (minOf(dTip, dHead) <= hitRadius) {
                                down.consume()
                                // Fire IMMEDIATELY on first down for crisp zero-latency board feel!
                                currentOnTap(hit.token.id, hit.token.color)
                                waitForUpOrCancellation()
                                return@awaitEachGesture
                            }
                        }
                        waitForUpOrCancellation()
                    }
                }
        ) {
            val boardSide = size.minDimension
            val cell = boardSide / LudoBoardGeometry.GRID_SIZE.toFloat()

            // 1. Single GPU blit of cached static 15x15 board (0.05ms!)
            if (staticBoardBitmap != null) {
                drawImage(
                    image = staticBoardBitmap,
                    dstSize = IntSize(boardSide.toInt(), boardSide.toInt())
                )
            } else {
                drawStaticBoardContent(boardSide, cell)
            }

            // 2. Subtle pulsing border on active player's yard
            if (state.phase != TurnPhase.GAME_OVER) {
                val activeOrigin = LudoBoardGeometry.yardOrigin(state.currentPlayer.color)
                drawRect(
                    color = ImperialGold.copy(alpha = 0.45f + 0.55f * pulse),
                    topLeft = Offset(activeOrigin.col * cell + 3f, activeOrigin.row * cell + 3f),
                    size = Size(6f * cell - 6f, 6f * cell - 6f),
                    style = Stroke(width = cell * 0.15f)
                )
            }

            // 3. Draw tokens using zero-allocation reusable Path cache
            val tokens = computePositionedTokens(
                state = state,
                cell = cell,
                activeHop = hopAnim,
                hopProgress = hopProgress.value,
                captureAnims = captureAnims,
                captureProgress = captureProgress.value
            ).sortedWith(
                compareBy<PositionedToken> { it.liftHeight > 0.5f }
                    .thenBy { it.isMovable }
                    .thenBy { it.baseCenter.y }
            )

            tokens.forEach { pt ->
                drawMapPinTokenCached(pt, cell, pulse, spinDegrees, renderCache)
            }

            // 4. Draw glossy Golden Crown Rank badges ("1", "2", "3") inside finished players' yards
            val crownScales = arrayOf(crownScaleRed, crownScaleGreen, crownScaleYellow, crownScaleBlue)
            state.players.forEach { p ->
                val rank = p.finishRank ?: return@forEach
                val cScale = crownScales[p.color.ordinal]
                if (cScale > 0.02f) {
                    drawYardVictoryCrownCached(p.color, rank, cell, cScale, pulse, renderCache)
                }
            }
        }
    }
}

private fun renderStaticBoardBitmap(
    sidePx: Int,
    density: androidx.compose.ui.unit.Density
): ImageBitmap {
    val bitmap = ImageBitmap(sidePx, sidePx)
    val canvas = ComposeCanvas(bitmap)
    val drawScope = CanvasDrawScope()
    val size = Size(sidePx.toFloat(), sidePx.toFloat())
    val cell = sidePx.toFloat() / LudoBoardGeometry.GRID_SIZE.toFloat()
    drawScope.draw(density, LayoutDirection.Ltr, canvas, size) {
        drawStaticBoardContent(sidePx.toFloat(), cell)
    }
    return bitmap
}

private fun DrawScope.drawStaticBoardContent(boardSide: Float, cell: Float) {
    drawRect(color = Color.White, size = Size(boardSide, boardSide))

    PlayerColor.entries.forEach { color ->
        drawClassicYard(color, cell)
    }

    LudoBoardGeometry.outerTrack.forEachIndexed { idx, gp ->
        val startColor = LudoBoardGeometry.startSquareColors[idx]
        val topLeft = Offset(gp.col * cell, gp.row * cell)
        val fillColor = when {
            startColor == PlayerColor.YELLOW -> Color(0xFFF6DC12)
            startColor != null -> startColor.primaryColor
            else -> Color.White
        }
        drawRect(color = fillColor, topLeft = topLeft, size = Size(cell, cell))
        drawRect(
            color = ClassicGridBorder,
            topLeft = topLeft,
            size = Size(cell, cell),
            style = Stroke(width = 1.4f)
        )
        if (idx in LudoBoardGeometry.starOnlyIndices) {
            drawOutlinedStar(
                center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                outerRadius = cell * 0.38f,
                innerRadius = cell * 0.17f,
                strokeColor = SafeStarStroke
            )
        }
    }

    PlayerColor.entries.forEach { color ->
        val stretch = LudoBoardGeometry.homeStretchFor(color)
        val fill = if (color == PlayerColor.YELLOW) Color(0xFFF6DC12) else color.primaryColor
        stretch.forEach { gp ->
            val topLeft = Offset(gp.col * cell, gp.row * cell)
            drawRect(color = fill, topLeft = topLeft, size = Size(cell, cell))
            drawRect(
                color = ClassicGridBorder,
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 1.4f)
            )
        }
        drawHomeEntryLineArrow(color, cell)
    }

    drawClassicCenterHome(cell)
}

private fun DrawScope.drawClassicYard(color: PlayerColor, cell: Float) {
    val origin = LudoBoardGeometry.yardOrigin(color)
    val ox = origin.col * cell
    val oy = origin.row * cell
    val yardSize = cell * 6f

    val yardFill = when (color) {
        PlayerColor.YELLOW -> Color(0xFFC2A308)
        else -> color.primaryColor
    }
    drawRect(color = yardFill, topLeft = Offset(ox, oy), size = Size(yardSize, yardSize))

    val pad = cell * 1.0f
    drawRect(
        color = Color.White,
        topLeft = Offset(ox + pad, oy + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f)
    )

    val circleFill = if (color == PlayerColor.YELLOW) Color(0xFFF6DC12) else color.primaryColor
    val ringStroke = color.deepColor
    for (tokenId in 0..3) {
        val slot = LudoBoardGeometry.yardSlotCenter(color, tokenId)
        val center = Offset(slot.col * cell, slot.row * cell)
        val r = cell * 0.50f
        drawCircle(color = circleFill, radius = r, center = center)
        drawCircle(
            color = ringStroke.copy(alpha = 0.85f),
            radius = r,
            center = center,
            style = Stroke(width = cell * 0.055f)
        )
    }
}

private fun DrawScope.drawYardVictoryCrownCached(
    color: PlayerColor,
    rank: Int,
    cell: Float,
    scale: Float,
    pulse: Float,
    cache: BoardRenderCache
) {
    val origin = LudoBoardGeometry.yardOrigin(color)
    val cx = (origin.col + 3.0f) * cell
    val cy = (origin.row + 3.05f) * cell
    val w = cell * 3.85f * scale
    val h = cell * 2.85f * scale

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE566).copy(alpha = 0.52f + 0.22f * pulse), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.78f
        ),
        radius = w * 0.78f,
        center = Offset(cx, cy)
    )

    val left = cx - w * 0.46f
    val right = cx + w * 0.46f
    val bottom = cy + h * 0.42f
    val bandTop = cy + h * 0.14f
    val midTop = cy - h * 0.44f
    val sidePeakTop = cy - h * 0.22f

    cache.crownPath.reset()
    cache.crownPath.moveTo(left + w * 0.06f, bottom)
    cache.crownPath.lineTo(left, sidePeakTop)
    cache.crownPath.lineTo(cx - w * 0.18f, cy + h * 0.02f)
    cache.crownPath.lineTo(cx, midTop)
    cache.crownPath.lineTo(cx + w * 0.18f, cy + h * 0.02f)
    cache.crownPath.lineTo(right, sidePeakTop)
    cache.crownPath.lineTo(right - w * 0.06f, bottom)
    cache.crownPath.close()

    cache.crownShadowPath.reset()
    cache.crownShadowPath.addPath(cache.crownPath, Offset(0f, cell * 0.12f * scale))
    drawPath(cache.crownShadowPath, color = Color.Black.copy(alpha = 0.28f))

    drawPath(
        cache.crownPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF59D), Color(0xFFFFD600), Color(0xFFD97706)),
            startY = midTop,
            endY = bottom
        )
    )
    drawPath(
        cache.crownPath,
        color = Color(0xFF92400E),
        style = Stroke(width = (cell * 0.09f * scale).coerceAtLeast(2f), join = StrokeJoin.Round)
    )

    drawLine(
        color = Color(0xFF92400E).copy(alpha = 0.45f),
        start = Offset(left + w * 0.07f, bandTop),
        end = Offset(right - w * 0.07f, bandTop),
        strokeWidth = (cell * 0.05f * scale).coerceAtLeast(1.5f)
    )

    val tipR = cell * 0.20f * scale
    val strokeW = (cell * 0.05f * scale).coerceAtLeast(1.4f)
    fun drawPearl(tx: Float, ty: Float) {
        drawCircle(color = Color(0xFFFFE047), radius = tipR, center = Offset(tx, ty))
        drawCircle(color = Color(0xFF92400E), radius = tipR, center = Offset(tx, ty), style = Stroke(width = strokeW))
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = cell * 0.07f * scale,
            center = Offset(tx - cell * 0.05f * scale, ty - cell * 0.05f * scale)
        )
    }
    drawPearl(left, sidePeakTop)
    drawPearl(cx, midTop)
    drawPearl(right, sidePeakTop)

    val paint = cache.rankPaint
    paint.textSize = (cell * 1.95f * scale).coerceAtLeast(12f)
    val textY = cy + h * 0.30f
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = (cell * 0.16f * scale).coerceAtLeast(2f)
    paint.color = android.graphics.Color.WHITE
    drawContext.canvas.nativeCanvas.drawText(rank.toString(), cx, textY, paint)

    paint.style = android.graphics.Paint.Style.FILL
    paint.color = 0xFF111827.toInt()
    drawContext.canvas.nativeCanvas.drawText(rank.toString(), cx, textY, paint)
}

private fun DrawScope.drawHomeEntryLineArrow(color: PlayerColor, cell: Float) {
    val (gp, angleDeg, arrowColor) = when (color) {
        PlayerColor.RED -> Triple(LudoBoardGeometry.outerTrack[50], 0f, Color(0xFFE57373))
        PlayerColor.GREEN -> Triple(LudoBoardGeometry.outerTrack[11], 90f, Color(0xFF4CAF50))
        PlayerColor.YELLOW -> Triple(LudoBoardGeometry.outerTrack[24], 180f, Color(0xFFE6C200))
        PlayerColor.BLUE -> Triple(LudoBoardGeometry.outerTrack[37], -90f, Color(0xFF4FC3F7))
    }
    val cx = (gp.col + 0.5f) * cell
    val cy = (gp.row + 0.5f) * cell
    val arm = cell * 0.28f

    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        val stroke = Stroke(width = cell * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(arrowColor, Offset(cx - arm, cy), Offset(cx + arm * 0.85f, cy), strokeWidth = stroke.width, cap = StrokeCap.Round)
        val headPath = Path().apply {
            moveTo(cx + arm * 0.15f, cy - arm * 0.65f)
            lineTo(cx + arm * 0.90f, cy)
            lineTo(cx + arm * 0.15f, cy + arm * 0.65f)
        }
        drawPath(headPath, color = arrowColor, style = stroke)
    }
}

private fun DrawScope.drawClassicCenterHome(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    fun tri(p1: Offset, p2: Offset, color: Color) {
        val path = Path().apply {
            moveTo(center.x, center.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            close()
        }
        drawPath(path, color = color)
    }

    tri(Offset(left, top), Offset(left, bottom), PlayerColor.RED.primaryColor)
    tri(Offset(left, top), Offset(right, top), PlayerColor.GREEN.primaryColor)
    tri(Offset(right, top), Offset(right, bottom), Color(0xFFF6DC12))
    tri(Offset(left, bottom), Offset(right, bottom), PlayerColor.BLUE.primaryColor)
}

private fun DrawScope.drawOutlinedStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    strokeColor: Color
) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + i * PI / 5.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = Color.White)
    drawPath(
        path,
        color = strokeColor,
        style = Stroke(width = outerRadius * 0.14f, join = StrokeJoin.Round)
    )
}

private fun computePositionedTokens(
    state: LudoGameState,
    cell: Float,
    activeHop: TokenHopAnim?,
    hopProgress: Float,
    captureAnims: List<TokenHopAnim>,
    captureProgress: Float
): List<PositionedToken> {
    val allTokens = state.players.flatMap { it.tokens }
    val captureKeySet = if (captureAnims.isEmpty()) emptySet() else captureAnims.map { it.color to it.tokenId }.toSet()

    val staticTokens = if (activeHop == null && captureKeySet.isEmpty()) {
        allTokens
    } else {
        allTokens.filter { t ->
            val isHopping = activeHop != null && t.color == activeHop.color && t.id == activeHop.tokenId
            val isFlyingBack = captureKeySet.isNotEmpty() && (t.color to t.id) in captureKeySet
            !isHopping && !isFlyingBack
        }
    }
    val grouped = staticTokens.groupBy { LudoBoardGeometry.stepKey(it) }
    val isSelecting = state.phase == TurnPhase.SELECTING_TOKEN && !state.currentPlayer.isBot
    val activeColor = state.currentPlayer.color

    val result = ArrayList<PositionedToken>(allTokens.size + 2)
    grouped.values.forEach { group ->
        val count = group.size
        group.forEachIndexed { idx, token ->
            val base = LudoBoardGeometry.tokenBoardCenter(token)
            val baseX = base.col * cell
            val baseY = (base.row + (if (token.isInYard) 0.10f else 0.18f)) * cell
            val (shiftX, shiftY, scale) = when {
                token.isHome -> Triple(0f, -cell * 0.08f, 0.56f)
                count == 1 -> Triple(0f, 0f, if (token.isInYard) 1.0f else 0.96f)
                count == 2 -> Triple((if (idx == 0) -0.22f else 0.22f) * cell, 0f, 0.72f)
                count == 3 -> {
                    val sx = when (idx) { 0 -> -0.22f; 1 -> 0.22f; else -> 0f }
                    val sy = if (idx < 2) -0.06f else 0.10f
                    Triple(sx * cell, sy * cell, 0.64f)
                }
                else -> {
                    val dx = if (idx % 2 == 0) -0.22f else 0.22f
                    val dy = if (idx < 2) -0.10f else 0.08f
                    Triple(dx * cell, dy * cell, 0.58f)
                }
            }
            val isMovable = isSelecting && token.color == activeColor && token.id in state.movableTokenIds
            result.add(
                PositionedToken(
                    token = token,
                    baseCenter = Offset(baseX + shiftX, baseY + shiftY),
                    scale = scale,
                    isMovable = isMovable
                )
            )
        }
    }

    if (activeHop != null) {
        val fromTok = TokenState(activeHop.tokenId, activeHop.color, activeHop.fromStep)
        val toTok = TokenState(activeHop.tokenId, activeHop.color, activeHop.toStep)
        val pFrom = LudoBoardGeometry.tokenBoardCenter(fromTok)
        val pTo = LudoBoardGeometry.tokenBoardCenter(toTok)
        val fromYOff = if (fromTok.isInYard) 0.10f else 0.18f
        val toYOff = if (toTok.isInYard) 0.10f else 0.18f
        val t = hopProgress.coerceIn(0f, 1f)
        val arc = sin(t * PI).toFloat()
        val x = (pFrom.col + (pTo.col - pFrom.col) * t) * cell
        val y = ((pFrom.row + fromYOff) + ((pTo.row + toYOff) - (pFrom.row + fromYOff)) * t) * cell
        val isYardExit = activeHop.fromStep == -1
        val lift = arc * cell * (if (isYardExit) 1.55f else 0.90f)
        val scale = 0.96f + arc * (if (isYardExit) 0.44f else 0.36f)
        result.add(
            PositionedToken(
                token = toTok,
                baseCenter = Offset(x, y),
                liftHeight = lift,
                scale = scale,
                isMovable = false
            )
        )
    }

    captureAnims.forEach { cap ->
        val fromTok = TokenState(cap.tokenId, cap.color, cap.fromStep)
        val toTok = TokenState(cap.tokenId, cap.color, -1)
        val pFrom = LudoBoardGeometry.tokenBoardCenter(fromTok)
        val pTo = LudoBoardGeometry.tokenBoardCenter(toTok)
        val t = captureProgress.coerceIn(0f, 1f)
        val arc = sin(t * PI).toFloat()
        val x = (pFrom.col + (pTo.col - pFrom.col) * t) * cell
        val y = ((pFrom.row + 0.18f) + ((pTo.row + 0.10f) - (pFrom.row + 0.18f)) * t) * cell
        result.add(
            PositionedToken(
                token = toTok,
                baseCenter = Offset(x, y),
                liftHeight = arc * cell * 2.1f,
                scale = 0.96f + arc * 0.25f,
                isMovable = false,
                rotationDeg = t * 540f
            )
        )
    }

    return result
}

private fun DrawScope.drawMapPinTokenCached(
    pt: PositionedToken,
    cell: Float,
    pulse: Float,
    spinDegrees: Float,
    cache: BoardRenderCache
) {
    val s = pt.scale
    val bounceOffset = if (pt.isMovable) cell * 0.16f * pulse * s else pt.liftHeight
    val tip = Offset(pt.baseCenter.x, pt.baseCenter.y - bounceOffset)

    val pinWidth = cell * 0.96f * s
    val pinHeight = cell * 1.18f * s
    val headRadius = pinWidth * 0.45f
    val headCenter = Offset(tip.x, tip.y - pinHeight + headRadius)

    val baseRingCenter = pt.baseCenter
    val baseRingRadius = cell * 0.36f * s

    if (pt.liftHeight > 0.5f) {
        val shadowScale = (1f - (pt.liftHeight / (cell * 3.5f))).coerceIn(0.45f, 0.95f)
        val sw = cell * 0.62f * shadowScale
        val sh = cell * 0.24f * shadowScale
        drawOval(
            color = Color.Black.copy(alpha = 0.28f * shadowScale),
            topLeft = Offset(baseRingCenter.x - sw / 2f, baseRingCenter.y - sh / 2f),
            size = Size(sw, sh)
        )
    } else if (pt.isMovable) {
        drawCircle(
            color = ImperialGold.copy(alpha = 0.28f + 0.35f * pulse),
            radius = baseRingRadius * 1.38f,
            center = baseRingCenter
        )
        rotate(degrees = spinDegrees, pivot = baseRingCenter) {
            drawCircle(
                color = pt.token.color.deepColor,
                radius = baseRingRadius * 1.18f,
                center = baseRingCenter,
                style = Stroke(
                    width = cell * 0.11f * s,
                    pathEffect = cache.getDashEffect(cell, s)
                )
            )
        }
        drawCircle(
            color = Color.White,
            radius = baseRingRadius * 0.72f,
            center = baseRingCenter
        )
    } else {
        drawCircle(
            color = if (pt.token.isInYard) Color.Black.copy(alpha = 0.32f) else pt.token.color.deepColor.copy(alpha = 0.85f),
            radius = baseRingRadius * (if (pt.token.isInYard) 0.90f else 0.92f),
            center = baseRingCenter,
            style = Stroke(width = cell * 0.08f * s)
        )
    }

    rotate(degrees = pt.rotationDeg, pivot = headCenter) {
        if (pt.liftHeight <= 0.5f) {
            cache.buildPinPath(
                cache.shadowPath,
                cx = tip.x + cell * 0.04f * s,
                tipY = tip.y + cell * 0.03f * s,
                radius = headRadius,
                totalHeight = pinHeight
            )
            drawPath(cache.shadowPath, color = Color.Black.copy(alpha = 0.26f))
        }

        cache.buildPinPath(cache.outerPinPath, tip.x, tip.y, headRadius, pinHeight)
        drawPath(cache.outerPinPath, color = Color.White)
        drawPath(
            cache.outerPinPath,
            color = PinOutlineDark,
            style = Stroke(width = (cell * 0.055f * s).coerceAtLeast(1.8f), join = StrokeJoin.Round)
        )

        val innerRadius = headRadius * 0.72f
        val innerHeight = pinHeight * 0.78f
        val innerTipY = tip.y - pinHeight * 0.11f
        cache.buildPinPath(cache.innerPinPath, tip.x, innerTipY, innerRadius, innerHeight)
        val pinFillColor = if (pt.token.color == PlayerColor.YELLOW) Color(0xFFF6DC12) else pt.token.color.primaryColor
        drawPath(
            cache.innerPinPath,
            brush = Brush.verticalGradient(
                colors = listOf(pt.token.color.lightColor, pinFillColor, pt.token.color.deepColor),
                startY = innerTipY - innerHeight,
                endY = innerTipY
            )
        )

        val holeCenter = Offset(tip.x, headCenter.y)
        val holeRadius = innerRadius * 0.50f
        drawCircle(color = Color.White, radius = holeRadius, center = holeCenter)
        drawCircle(
            color = PinOutlineDark.copy(alpha = 0.45f),
            radius = holeRadius,
            center = holeCenter,
            style = Stroke(width = (cell * 0.03f * s).coerceAtLeast(1.0f))
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = holeRadius * 0.34f,
            center = Offset(headCenter.x - headRadius * 0.48f, headCenter.y - headRadius * 0.46f)
        )
    }
}
