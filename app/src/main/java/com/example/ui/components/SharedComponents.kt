package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ImperialGoldDeep
import com.example.ui.theme.ImperialGoldRich
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.RoyalNavyDeep

data class AvatarPreset(
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val label: String
)

val RoyalAvatars = listOf(
    AvatarPreset(Icons.Rounded.WorkspacePremium, ImperialGold, ImperialGoldDeep, "Crown"),
    AvatarPreset(Icons.Rounded.EmojiEvents, LudoRed, Color(0xFF7F1D1D), "Champion"),
    AvatarPreset(Icons.Rounded.Shield, LudoBlue, Color(0xFF1E3A8A), "Knight"),
    AvatarPreset(Icons.Rounded.Star, LudoGreen, Color(0xFF14532D), "Star"),
    AvatarPreset(Icons.Rounded.MilitaryTech, AccentPurple, Color(0xFF4C1D95), "General"),
    AvatarPreset(Icons.Rounded.AutoAwesome, AccentPink, Color(0xFF831843), "Spark"),
    AvatarPreset(Icons.Rounded.Psychology, AccentCyan, Color(0xFF0C4A6E), "Master"),
    AvatarPreset(Icons.Rounded.Favorite, AccentEmerald, Color(0xFF065F46), "Royal")
)

@Composable
fun RoyalBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalGamePalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgBottom, palette.bgBottom)
                )
            )
    ) {
        // Subtle geometric royal pattern behind content
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.maxDimension * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.gold.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width * 0.5f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.9f, size.height * 0.78f),
                    radius = radius * 0.8f
                ),
                radius = radius * 0.8f,
                center = Offset(size.width * 0.9f, size.height * 0.78f)
            )
            // Delicate diamond lattice sparkles
            val spacing = 92f
            var x = spacing / 2
            while (x < size.width) {
                var y = spacing / 2
                while (y < size.height) {
                    drawCircle(
                        color = palette.gold.copy(alpha = 0.045f),
                        radius = 2.2f,
                        center = Offset(x, y)
                    )
                    y += spacing
                }
                x += spacing
            }
        }
        content()
    }
}

@Composable
fun PlayerAvatar(
    avatarIndex: Int,
    avatarUri: String?,
    size: Dp = 48.dp,
    borderColor: Color = ImperialGold,
    modifier: Modifier = Modifier
) {
    val preset = RoyalAvatars[avatarIndex.coerceIn(0, RoyalAvatars.lastIndex)]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(preset.startColor, preset.endColor)))
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(avatarUri),
                contentDescription = "Player photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = preset.icon,
                contentDescription = preset.label,
                tint = CrispIvory,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun CurrencyPill(
    value: Int,
    isGems: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(50),
        color = palette.card.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, if (isGems) AccentCyan.copy(alpha = 0.65f) else palette.gold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGems) Icons.Rounded.Diamond else Icons.Rounded.MonetizationOn,
                contentDescription = if (isGems) "Gems" else "Coins",
                tint = if (isGems) AccentCyan else palette.gold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatCompactNumber(value),
                style = MaterialTheme.typography.labelLarge,
                color = CrispIvory,
                maxLines = 1
            )
        }
    }
}

fun formatCompactNumber(num: Int): String = when {
    num >= 1_000_000 -> String.format("%.1fM", num / 1_000_000f)
    num >= 10_000 -> String.format("%.1fK", num / 1_000f)
    else -> num.toString()
}

@Composable
fun GlossyActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(ImperialGold, ImperialGoldRich),
    textColor: Color = RoyalNavyDeep,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val alpha = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .shadow(if (enabled) 8.dp else 0.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    gradientColors.map { it.copy(alpha = alpha) }
                )
            )
            .border(
                width = 1.5.dp,
                color = CrispIvory.copy(alpha = 0.42f * alpha),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor.copy(alpha = alpha),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                color = textColor.copy(alpha = alpha),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun InteractiveDiceView(
    value: Int,
    isRolling: Boolean,
    isInteractive: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    size: Dp = 66.dp,
    coloredFace: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rollScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isRolling) 1.24f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "dice_scale"
    )

    // Only allocate/run infinite animators when actively rolling or waiting for human tap!
    val rollAnim = if (isRolling) {
        val infinite = rememberInfiniteTransition(label = "dice_roll_active")
        val sx by infinite.animateFloat(
            initialValue = -34f,
            targetValue = 34f,
            animationSpec = infiniteRepeatable(tween(95, easing = LinearEasing), RepeatMode.Reverse),
            label = "dice_rx"
        )
        val sy by infinite.animateFloat(
            initialValue = -30f,
            targetValue = 30f,
            animationSpec = infiniteRepeatable(tween(110, easing = LinearEasing), RepeatMode.Reverse),
            label = "dice_ry"
        )
        val sz by infinite.animateFloat(
            initialValue = -28f,
            targetValue = 28f,
            animationSpec = infiniteRepeatable(tween(75, easing = LinearEasing), RepeatMode.Reverse),
            label = "dice_rz"
        )
        Triple(sx, sy, sz)
    } else {
        Triple(0f, 0f, 0f)
    }

    val pulseGlow = if (isInteractive) {
        val pulseInf = rememberInfiniteTransition(label = "dice_glow_active")
        pulseInf.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "dice_pulse"
        ).value
    } else {
        0f
    }

    val boxSize = if (coloredFace) size else size + 6.dp
    val whiteShadowColor = remember { Color.Black.copy(alpha = 0.18f) }
    val whiteRollShadowColor = remember { Color.Black.copy(alpha = 0.28f) }
    val whiteBevelBrush = remember {
        Brush.verticalGradient(colors = listOf(Color(0xFFE2E8F0), Color(0xFFBFC8D4)))
    }
    val whiteFaceBrush = remember {
        Brush.verticalGradient(colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7F9), Color(0xFFE8ECF0)))
    }
    val darkPipColor = remember { Color(0xFF111827) }

    Box(
        modifier = modifier
            .size(boxSize)
            .semantics { contentDescription = "Dice showing $value" }
            .then(
                if (isInteractive) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    cameraDistance = 14f * density
                    scaleX = rollScale
                    scaleY = rollScale
                    if (isRolling) {
                        rotationX = rollAnim.first
                        rotationY = rollAnim.second
                        rotationZ = rollAnim.third
                    }
                }
        ) {
            val w = this.size.width
            val h = this.size.height
            val cr = w * 0.22f

            if (coloredFace) {
                val deepFace = Color(
                    red = (accentColor.red * 0.68f).coerceIn(0f, 1f),
                    green = (accentColor.green * 0.68f).coerceIn(0f, 1f),
                    blue = (accentColor.blue * 0.68f).coerceIn(0f, 1f),
                    alpha = 1f
                )
                val brightFace = Color(
                    red = (accentColor.red * 1.12f).coerceIn(0f, 1f),
                    green = (accentColor.green * 1.12f).coerceIn(0f, 1f),
                    blue = (accentColor.blue * 1.12f).coerceIn(0f, 1f),
                    alpha = 1f
                )
                drawRoundRect(
                    color = deepFace,
                    topLeft = Offset(0f, h * 0.06f),
                    size = this.size.copy(height = h * 0.94f),
                    cornerRadius = CornerRadius(cr, cr)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(colors = listOf(brightFace, accentColor, deepFace)),
                    topLeft = Offset(w * 0.02f, 0f),
                    size = this.size.copy(width = w * 0.96f, height = h * 0.92f),
                    cornerRadius = CornerRadius(cr, cr)
                )
                drawRoundRect(
                    color = if (isInteractive) Color.White.copy(alpha = 0.55f + 0.45f * pulseGlow)
                    else Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.02f, 0f),
                    size = this.size.copy(width = w * 0.96f, height = h * 0.92f),
                    cornerRadius = CornerRadius(cr, cr),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6f)
                )
            } else {
                drawRoundRect(
                    color = if (isRolling) whiteRollShadowColor else whiteShadowColor,
                    topLeft = Offset(w * 0.04f, h * 0.10f),
                    size = this.size.copy(width = w * 0.92f, height = h * 0.90f),
                    cornerRadius = CornerRadius(cr, cr)
                )
                drawRoundRect(
                    brush = whiteBevelBrush,
                    topLeft = Offset(w * 0.02f, h * 0.05f),
                    size = this.size.copy(width = w * 0.96f, height = h * 0.92f),
                    cornerRadius = CornerRadius(cr, cr)
                )
                drawRoundRect(
                    brush = whiteFaceBrush,
                    topLeft = Offset(w * 0.03f, h * 0.01f),
                    size = this.size.copy(width = w * 0.94f, height = h * 0.89f),
                    cornerRadius = CornerRadius(cr * 0.95f, cr * 0.95f)
                )
                drawRoundRect(
                    color = if (isInteractive) accentColor.copy(alpha = 0.55f + 0.45f * pulseGlow)
                    else Color(0xFF94A3B8).copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.03f, h * 0.01f),
                    size = this.size.copy(width = w * 0.94f, height = h * 0.89f),
                    cornerRadius = CornerRadius(cr * 0.95f, cr * 0.95f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isInteractive) 3.2f else 1.8f)
                )
            }

            val pipColor = if (coloredFace) Color.White else darkPipColor
            val pipR = w * (if (value == 1) 0.145f else 0.098f)
            val cx = w * 0.5f
            val cy = h * 0.455f
            val left = w * 0.255f
            val right = w * 0.745f
            val top = h * 0.225f
            val bottom = h * 0.685f

            fun drawPip(px: Float, py: Float) {
                if (coloredFace) {
                    drawCircle(color = Color.Black.copy(alpha = 0.26f), radius = pipR, center = Offset(px, py + 1.5f))
                } else {
                    drawCircle(color = Color.White.copy(alpha = 0.65f), radius = pipR, center = Offset(px, py + 1.2f))
                }
                drawCircle(color = pipColor, radius = pipR, center = Offset(px, py))
                if (!coloredFace) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = pipR * 0.26f,
                        center = Offset(px - pipR * 0.24f, py - pipR * 0.24f)
                    )
                }
            }

            when (value.coerceIn(1, 6)) {
                1 -> drawPip(cx, cy)
                2 -> { drawPip(left, top); drawPip(right, bottom) }
                3 -> { drawPip(left, top); drawPip(cx, cy); drawPip(right, bottom) }
                4 -> { drawPip(left, top); drawPip(right, top); drawPip(left, bottom); drawPip(right, bottom) }
                5 -> { drawPip(left, top); drawPip(right, top); drawPip(cx, cy); drawPip(left, bottom); drawPip(right, bottom) }
                else -> {
                    drawPip(left, top); drawPip(right, top)
                    drawPip(left, cy); drawPip(right, cy)
                    drawPip(left, bottom); drawPip(right, bottom)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = CrispIvory
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
