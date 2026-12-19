package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AVATAR_COLORS
import com.example.model.DiceSkinId
import com.example.ui.theme.GemCyan
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalGoldDeep
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyStroke

@Composable
fun RoyalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1B47), RoyalNavyDeep, Color(0xFF070D21))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RoyalGold.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.12f)
            )
            val stars = listOf(
                0.12f to 0.08f, 0.88f to 0.11f, 0.22f to 0.24f, 0.78f to 0.29f,
                0.08f to 0.45f, 0.92f to 0.52f, 0.18f to 0.72f, 0.84f to 0.80f,
                0.45f to 0.18f, 0.62f to 0.64f, 0.34f to 0.88f, 0.71f to 0.92f
            )
            stars.forEachIndexed { idx, (fx, fy) ->
                val r = if (idx % 3 == 0) 2.8f else 1.8f
                drawCircle(
                    color = RoyalGoldBright.copy(alpha = if (idx % 2 == 0) 0.26f else 0.15f),
                    radius = r,
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
        }
        content()
    }
}

@Composable
fun CurrencyPill(
    amount: Long,
    isGems: Boolean,
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .then(if (onAddClick != null) Modifier.minimumInteractiveComponentSize().clickable(onClick = onAddClick) else Modifier),
        shape = RoundedCornerShape(50),
        color = RoyalNavyCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, if (isGems) GemCyan.copy(alpha = 0.55f) else RoyalGold.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isGems) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                contentDescription = if (isGems) "Gems" else "Coins",
                tint = if (isGems) GemCyan else RoyalGoldBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = formatCompactNumber(amount),
                style = MaterialTheme.typography.labelMedium,
                color = RoyalCream,
                fontWeight = FontWeight.Bold
            )
            if (onAddClick != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Get free coins",
                        tint = RoyalNavyDeep,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

fun formatCompactNumber(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
        value >= 10_000L -> String.format("%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}

@Composable
fun AvatarBadge(
    avatarId: Int,
    size: Dp = 44.dp,
    borderColor: Color = RoyalGold,
    modifier: Modifier = Modifier
) {
    val pair = AVATAR_COLORS.getOrElse(avatarId % AVATAR_COLORS.size) { AVATAR_COLORS.first() }
    val bg = pair.second
    val icon = when (avatarId % 4) {
        0 -> Icons.Filled.WorkspacePremium
        1 -> Icons.Filled.Star
        2 -> Icons.Filled.Diamond
        else -> Icons.Filled.Person
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(bg.copy(alpha = 0.95f), bg.copy(alpha = 0.55f))
                )
            )
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = pair.first,
            tint = RoyalNavyDeep,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun RoyalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = RoyalGold,
    contentColor: Color = RoyalNavyDeep,
    enabled: Boolean = true,
    testTag: String = "royal_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = RoyalNavyStroke.copy(alpha = 0.5f),
            disabledContentColor = RoyalCream.copy(alpha = 0.5f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AnimatedDiceView(
    value: Int,
    skin: DiceSkinId,
    isRolling: Boolean,
    isInteractive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    testTag: String = "dice_button"
) {
    val infinite = rememberInfiniteTransition(label = "dice_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    val rollAngle by infinite.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(90), RepeatMode.Reverse),
        label = "roll_angle"
    )
    val scaleTarget by animateFloatAsState(
        targetValue = if (isRolling) 1.12f else 1f,
        label = "roll_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .scale(if (isRolling) scaleTarget else if (isInteractive) pulseScale else 1f)
            .rotate(if (isRolling) rollAngle else 0f)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isInteractive) Modifier
                    .border(2.5.dp, RoyalGoldBright, RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .testTag(testTag)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cr = CornerRadius(w * 0.22f, h * 0.22f)

            // Base die face with bevel rim
            drawRoundRect(
                color = skin.rimColor,
                topLeft = Offset(0f, 3f),
                size = Size(w, h - 3f),
                cornerRadius = cr
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        skin.bodyColor,
                        skin.bodyColor.copy(alpha = 0.88f)
                    )
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h - 4f),
                cornerRadius = cr
            )
            // Specular highlight
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.1f, h * 0.08f),
                size = Size(w * 0.8f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.14f, h * 0.14f)
            )
            // Border stroke
            drawRoundRect(
                color = skin.rimColor.copy(alpha = 0.9f),
                topLeft = Offset(0f, 0f),
                size = Size(w, h - 4f),
                cornerRadius = cr,
                style = Stroke(width = 2.5f)
            )

            // Draw pips
            val pipColor = if (value == 6) skin.sixPipColor else skin.pipColor
            val r = w * 0.095f
            val cy = (h - 4f) / 2f
            val lx = w * 0.27f
            val cx = w * 0.5f
            val rx = w * 0.73f
            val ty = (h - 4f) * 0.27f
            val by = (h - 4f) * 0.73f

            val pips = when (value.coerceIn(1, 6)) {
                1 -> listOf(cx to cy)
                2 -> listOf(lx to ty, rx to by)
                3 -> listOf(lx to ty, cx to cy, rx to by)
                4 -> listOf(lx to ty, rx to ty, lx to by, rx to by)
                5 -> listOf(lx to ty, rx to ty, cx to cy, lx to by, rx to by)
                else -> listOf(lx to ty, rx to ty, lx to cy, rx to cy, lx to by, rx to by)
            }
            pips.forEach { (px, py) ->
                drawCircle(
                    color = Color.Black.copy(alpha = 0.22f),
                    radius = r * 1.05f,
                    center = Offset(px, py + 1.5f)
                )
                drawCircle(
                    color = pipColor,
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }
    }
}

@Composable
fun RoyalCrownIcon(
    modifier: Modifier = Modifier,
    color: Color = RoyalGoldBright
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.80f)
            lineTo(w * 0.04f, h * 0.28f)
            lineTo(w * 0.30f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.70f, h * 0.54f)
            lineTo(w * 0.96f, h * 0.28f)
            lineTo(w * 0.92f, h * 0.80f)
            close()
        }
        drawPath(path, color = color)
        drawPath(path, color = RoyalGoldDeep, style = Stroke(width = 2f))
        drawRoundRect(
            color = RoyalGoldDeep,
            topLeft = Offset(w * 0.08f, h * 0.78f),
            size = Size(w * 0.84f, h * 0.14f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
