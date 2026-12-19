package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AVATAR_COLORS
import com.example.model.BoardThemeId
import com.example.model.DAILY_REWARDS
import com.example.model.DiceSkinId
import com.example.model.LeaderboardEntry
import com.example.model.SPIN_SLICES
import com.example.model.TokenStyleId
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AnimatedDiceView
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CurrencyPill
import com.example.ui.components.RoyalButton
import com.example.ui.components.formatCompactNumber
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GemCyan
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavyStroke
import com.example.ui.theme.RubyAccent
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ShopScreen(
    profile: UserProfile,
    onBuyOrEquip: (category: String, itemId: String, priceCoins: Long) -> Unit,
    onClaimFreeCoins: () -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableIntStateOf(0) } // 0=Themes, 1=Dice, 2=Tokens

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Themes & Shop", style = MaterialTheme.typography.headlineLarge, color = RoyalGoldBright)
            CurrencyPill(amount = profile.coins, isGems = false, onAddClick = onClaimFreeCoins)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Board Themes", "Dice Skins", "Token Styles").forEachIndexed { idx, label ->
                FilterChip(
                    selected = category == idx,
                    onClick = { category = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = RoyalNavyDeep
                    )
                )
            }
        }

        when (category) {
            0 -> BoardThemeId.entries.forEach { theme ->
                val unlocked = theme.id in profile.unlockedThemes
                val equipped = profile.selectedTheme == theme.id
                ShopItemRow(
                    title = theme.displayName,
                    subtitle = if (equipped) "Currently Equipped" else if (unlocked) "Owned" else "${theme.priceCoins} Coins",
                    unlocked = unlocked,
                    equipped = equipped,
                    price = theme.priceCoins.toLong(),
                    onAction = { onBuyOrEquip("theme", theme.id, theme.priceCoins.toLong()) }
                ) {
                    MiniBoardPreview(theme = theme, modifier = Modifier.size(58.dp))
                }
            }
            1 -> DiceSkinId.entries.forEach { dice ->
                val unlocked = dice.id in profile.unlockedDice
                val equipped = profile.selectedDice == dice.id
                ShopItemRow(
                    title = dice.displayName,
                    subtitle = if (equipped) "Currently Equipped" else if (unlocked) "Owned" else "${dice.priceCoins} Coins",
                    unlocked = unlocked,
                    equipped = equipped,
                    price = dice.priceCoins.toLong(),
                    onAction = { onBuyOrEquip("dice", dice.id, dice.priceCoins.toLong()) }
                ) {
                    AnimatedDiceView(
                        value = 6,
                        skin = dice,
                        isRolling = false,
                        isInteractive = false,
                        onClick = {},
                        size = 54.dp
                    )
                }
            }
            else -> TokenStyleId.entries.forEach { token ->
                val unlocked = token.id in profile.unlockedTokens
                val equipped = profile.selectedToken == token.id
                ShopItemRow(
                    title = token.displayName,
                    subtitle = if (equipped) "Currently Equipped" else if (unlocked) "Owned" else "${token.priceCoins} Coins",
                    unlocked = unlocked,
                    equipped = equipped,
                    price = token.priceCoins.toLong(),
                    onAction = { onBuyOrEquip("token", token.id, token.priceCoins.toLong()) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(RoyalNavyElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (token) {
                                TokenStyleId.CLASSIC_PAWN -> Icons.Filled.Casino
                                TokenStyleId.ROYAL_GEM -> Icons.Filled.Diamond
                                TokenStyleId.CROWN_DISC -> Icons.Filled.EmojiEvents
                                TokenStyleId.STAR_EMBLEM -> Icons.Filled.Star
                            },
                            contentDescription = null,
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemRow(
    title: String,
    subtitle: String,
    unlocked: Boolean,
    equipped: Boolean,
    price: Long,
    onAction: () -> Unit,
    preview: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RoyalNavyCard,
        border = BorderStroke(if (equipped) 2.dp else 1.dp, if (equipped) RoyalGold else RoyalNavyStroke)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            preview()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = RoyalCream)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = if (equipped) RoyalGoldBright else RoyalMuted)
            }
            if (equipped) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = EmeraldAccent, modifier = Modifier.size(28.dp))
            } else {
                RoyalButton(
                    text = if (unlocked) "EQUIP" else "$price",
                    onClick = onAction,
                    containerColor = if (unlocked) EmeraldAccent else RoyalGold,
                    icon = if (unlocked) null else Icons.Filled.MonetizationOn
                )
            }
        }
    }
}

@Composable
private fun MiniBoardPreview(theme: BoardThemeId, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(10.dp)).border(1.5.dp, theme.frameInner, RoundedCornerShape(10.dp))) {
        val w = size.width
        val h = size.height
        val hw = w / 2f
        val hh = h / 2f
        drawRect(theme.boardBg)
        drawRect(theme.green, Offset(0f, 0f), Size(hw * 0.8f, hh * 0.8f))
        drawRect(theme.yellow, Offset(w - hw * 0.8f, 0f), Size(hw * 0.8f, hh * 0.8f))
        drawRect(theme.red, Offset(0f, h - hh * 0.8f), Size(hw * 0.8f, hh * 0.8f))
        drawRect(theme.blue, Offset(w - hw * 0.8f, h - hh * 0.8f), Size(hw * 0.8f, hh * 0.8f))
        drawCircle(theme.starColor, radius = w * 0.14f, center = Offset(hw, hh))
    }
}

@Composable
fun RewardsScreen(
    profile: UserProfile,
    todayKey: String,
    onClaimDaily: (coins: Long, gems: Long, newStreak: Int) -> Unit,
    onSpinWon: (coins: Long, gems: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastSpinResult by remember { mutableStateOf<String?>(null) }

    val dailyClaimed = profile.lastDailyClaimDate == todayKey
    val currentDayIndex = (profile.dailyStreak % 7) // 0..6 next day to claim
    val canFreeSpin = profile.lastSpinDate != todayKey

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Daily Rewards", style = MaterialTheme.typography.headlineLarge, color = RoyalGoldBright)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CurrencyPill(profile.coins, false)
                CurrencyPill(profile.gems, true)
            }
        }

        // 7-Day Login Streak Calendar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("7-Day Login Streak", style = MaterialTheme.typography.titleLarge, color = RoyalCream)
                    Text("Day ${profile.dailyStreak.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge, color = RoyalGoldBright)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DAILY_REWARDS.take(4).forEachIndexed { idx, reward ->
                        val isClaimed = idx < (profile.dailyStreak % 7) || (dailyClaimed && idx == (profile.dailyStreak - 1).coerceAtLeast(0) % 7)
                        val isToday = !dailyClaimed && idx == currentDayIndex
                        DayRewardTile(reward.day, "${reward.coins}", if (reward.gems > 0) "+${reward.gems}G" else "", isClaimed, isToday, Modifier.weight(1f))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DAILY_REWARDS.drop(4).forEachIndexed { i, reward ->
                        val idx = i + 4
                        val isClaimed = idx < (profile.dailyStreak % 7) || (dailyClaimed && idx == (profile.dailyStreak - 1).coerceAtLeast(0) % 7)
                        val isToday = !dailyClaimed && idx == currentDayIndex
                        DayRewardTile(reward.day, "${reward.coins}", if (reward.gems > 0) "+${reward.gems}G" else "", isClaimed, isToday, Modifier.weight(1f))
                    }
                }

                RoyalButton(
                    text = if (dailyClaimed) "CLAIMED TODAY" else "CLAIM DAY ${DAILY_REWARDS[currentDayIndex].day} BONUS",
                    enabled = !dailyClaimed,
                    onClick = {
                        val r = DAILY_REWARDS[currentDayIndex]
                        onClaimDaily(r.coins.toLong(), r.gems.toLong(), profile.dailyStreak + 1)
                    },
                    icon = Icons.Filled.CardGiftcard,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "claim_daily_button"
                )
            }
        }

        // Lucky Spin Wheel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Lucky Spin Wheel", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright)
                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.size(250.dp)) {
                    Canvas(
                        modifier = Modifier
                            .size(236.dp)
                            .align(Alignment.Center)
                            .rotate(wheelRotation.value)
                    ) {
                        val sweep = 360f / SPIN_SLICES.size
                        SPIN_SLICES.forEachIndexed { idx, slice ->
                            val start = idx * sweep - 90f
                            drawArc(
                                color = slice.color,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true
                            )
                            drawArc(
                                color = RoyalGoldBright,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true,
                                style = Stroke(width = 3f)
                            )
                            val rad = Math.toRadians((start + sweep / 2f).toDouble())
                            val tx = center.x + (size.width * 0.31f * cos(rad)).toFloat()
                            val ty = center.y + (size.height * 0.31f * sin(rad)).toFloat()
                            drawContext.canvas.nativeCanvas.apply {
                                val paint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = 30f
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                    isAntiAlias = true
                                }
                                drawText(slice.label, tx, ty + 10f, paint)
                            }
                        }
                        drawCircle(color = RoyalGoldBright, radius = 26f)
                        drawCircle(color = RoyalNavyDeep, radius = 16f)
                    }
                    // Pointer Triangle at top
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val p = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(p, color = RoyalGoldBright)
                        drawPath(p, color = RoyalNavyDeep, style = Stroke(width = 3f))
                    }
                }

                if (lastSpinResult != null) {
                    Text(
                        text = lastSpinResult ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldAccent
                    )
                }

                RoyalButton(
                    text = if (isSpinning) "SPINNING…" else if (canFreeSpin) "FREE DAILY SPIN" else "SPIN AGAIN",
                    enabled = !isSpinning,
                    onClick = {
                        isSpinning = true
                        val winningIndex = Random.nextInt(SPIN_SLICES.size)
                        val sweep = 360f / SPIN_SLICES.size
                        val currentMod = wheelRotation.value % 360f
                        val targetAngle = wheelRotation.value - currentMod + (360f * 5) + (360f - (winningIndex * sweep + sweep / 2f))
                        scope.launch {
                            wheelRotation.animateTo(
                                targetValue = targetAngle,
                                animationSpec = tween(durationMillis = 3200, easing = FastOutSlowInEasing)
                            )
                            val won = SPIN_SLICES[winningIndex]
                            lastSpinResult = if (won.gems > 0) "Won +${won.gems} Gems!" else "Won +${won.coins} Coins!"
                            onSpinWon(won.coins.toLong(), won.gems.toLong())
                            isSpinning = false
                        }
                    },
                    icon = Icons.Filled.Casino,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "spin_wheel_button"
                )
            }
        }
    }
}

@Composable
private fun DayRewardTile(
    day: Int,
    coinsText: String,
    gemsText: String,
    claimed: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(74.dp),
        shape = RoundedCornerShape(14.dp),
        color = when {
            isToday -> RoyalGold.copy(alpha = 0.24f)
            claimed -> EmeraldAccent.copy(alpha = 0.16f)
            else -> RoyalNavyElevated
        },
        border = BorderStroke(
            width = if (isToday) 2.dp else 1.dp,
            color = when {
                isToday -> RoyalGoldBright
                claimed -> EmeraldAccent
                else -> RoyalNavyStroke
            }
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Day $day", style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
            Text(coinsText, style = MaterialTheme.typography.labelLarge, color = RoyalGoldBright)
            if (claimed) {
                Icon(Icons.Filled.CheckCircle, null, tint = EmeraldAccent, modifier = Modifier.size(14.dp))
            } else if (gemsText.isNotEmpty()) {
                Text(gemsText, style = MaterialTheme.typography.labelSmall, color = GemCyan)
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.img_trophy_banner),
                contentDescription = "Championship trophy",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp))
            )
            Column {
                Text("Global Leaderboard", style = MaterialTheme.typography.headlineLarge, color = RoyalGoldBright)
                Text("Top royal champions ranked by wins", style = MaterialTheme.typography.bodyMedium, color = RoyalMuted)
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoyalGold)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(leaderboardState.message, color = RubyAccent, textAlign = TextAlign.Center)
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Play a match to claim the #1 crown!", style = MaterialTheme.typography.titleMedium, color = RoyalMuted)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(entries) { idx, entry ->
                            val isMe = entry.userId == currentUserId
                            val rankColor = when (idx) {
                                0 -> RoyalGoldBright
                                1 -> Color(0xFFD1D5DB)
                                2 -> Color(0xFFFB923C)
                                else -> RoyalMuted
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMe) RoyalGold.copy(alpha = 0.16f) else RoyalNavyCard,
                                border = BorderStroke(if (isMe) 1.5.dp else 1.dp, if (isMe) RoyalGold else RoyalNavyStroke),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = rankColor,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    AvatarBadge(avatarId = entry.avatarId, size = 40.dp, borderColor = rankColor)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalCream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Lv.${entry.level} • ${formatCompactNumber(entry.coins)} Coins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${entry.wins}", style = MaterialTheme.typography.titleLarge, color = RoyalGoldBright)
                                        Text("Wins", style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onUpdateIdentity: (name: String, avatarId: Int) -> Unit,
    onToggleSettings: (sound: Boolean, vibration: Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    val winRate = if (profile.gamesPlayed > 0) (profile.wins * 100 / profile.gamesPlayed) else 0
    val xpProgress = (profile.xp % 500L).toFloat() / 500f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AvatarBadge(avatarId = profile.avatarId, size = 68.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = RoyalCream)
                        Text("Level ${profile.level} Champion", style = MaterialTheme.typography.labelLarge, color = RoyalGoldBright)
                    }
                    Surface(
                        shape = CircleShape,
                        color = RoyalNavyElevated,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clickable { showEditDialog = true }
                            .testTag("edit_profile_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = RoyalGoldBright, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("XP Progress", style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
                        Text("${profile.xp % 500L} / 500 XP", style = MaterialTheme.typography.labelSmall, color = RoyalGoldBright)
                    }
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = RoyalGold,
                        trackColor = RoyalNavyElevated
                    )
                }
            }
        }

        // Stats Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Games", "${profile.gamesPlayed}", Modifier.weight(1f))
            StatTile("Wins", "${profile.wins}", Modifier.weight(1f))
            StatTile("Win Rate", "$winRate%", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Captures", "${profile.captures}", Modifier.weight(1f))
            StatTile("Sixes", "${profile.sixesRolled}", Modifier.weight(1f))
            StatTile("S&L Wins", "${profile.snakesWins}", Modifier.weight(1f))
        }

        // Settings Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalNavyStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Settings & Help", style = MaterialTheme.typography.titleLarge, color = RoyalCream, modifier = Modifier.padding(bottom = 4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeUp, null, tint = RoyalGoldBright)
                    Spacer(Modifier.width(12.dp))
                    Text("Sound Effects", style = MaterialTheme.typography.bodyLarge, color = RoyalCream, modifier = Modifier.weight(1f))
                    Switch(
                        checked = profile.soundEnabled,
                        onCheckedChange = { onToggleSettings(it, profile.vibrationEnabled) }
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Vibration, null, tint = RoyalGoldBright)
                    Spacer(Modifier.width(12.dp))
                    Text("Haptic Vibration", style = MaterialTheme.typography.bodyLarge, color = RoyalCream, modifier = Modifier.weight(1f))
                    Switch(
                        checked = profile.vibrationEnabled,
                        onCheckedChange = { onToggleSettings(profile.soundEnabled, it) }
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRulesDialog = true }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.HelpOutline, null, tint = GemCyan)
                    Spacer(Modifier.width(12.dp))
                    Text("Official Ludo & S&L Rules", style = MaterialTheme.typography.bodyLarge, color = RoyalCream)
                }
            }
        }

        RoyalButton(
            text = "SIGN OUT",
            onClick = onSignOut,
            icon = Icons.AutoMirrored.Filled.Logout,
            containerColor = RubyAccent,
            contentColor = RoyalCream,
            modifier = Modifier.fillMaxWidth(),
            testTag = "sign_out_button"
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var avatar by remember { mutableIntStateOf(profile.avatarId) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text("Edit Profile", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Choose Avatar", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..3).forEach { id ->
                            AvatarBadge(
                                avatarId = id,
                                size = 44.dp,
                                borderColor = if (avatar == id) RoyalGoldBright else Color.Transparent,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { avatar = id }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (4..7).forEach { id ->
                            AvatarBadge(
                                avatarId = id,
                                size = 44.dp,
                                borderColor = if (avatar == id) RoyalGoldBright else Color.Transparent,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { avatar = id }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                RoyalButton(
                    text = "SAVE",
                    onClick = {
                        onUpdateIdentity(name, avatar)
                        showEditDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = RoyalMuted) } }
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text("Ludo Crown Rules", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Roll a 6 to unlock a token from your yard.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Rolling 6, capturing an opponent, or reaching Home grants an extra roll.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Three consecutive 6s forfeit your turn.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Start squares and Star squares are Safe Zones — tokens cannot be captured there.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Exact roll required to enter the Center Home Triangle.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Team Up 2v2: Red + Yellow vs Green + Blue. Teammates cannot capture each other.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                    Text("• Snakes & Ladders: First to reach 100 exactly wins! Ladders climb up, snakes slide down.", color = RoyalCream, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showRulesDialog = false }) { Text("Got It", color = RoyalGoldBright) } }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = RoyalNavyCard,
        border = BorderStroke(1.dp, RoyalNavyStroke)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright)
            Text(label, style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
        }
    }
}
