package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveMatchConfig
import com.example.model.GameVariant
import com.example.model.MatchType
import com.example.model.PlayerColor
import com.example.model.SnakesMatchConfig
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CurrencyPill
import com.example.ui.components.RoyalButton
import com.example.ui.components.RoyalCrownIcon
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GemPurple
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavyStroke

@Composable
fun HomeHubScreen(
    profile: UserProfile,
    canClaimDaily: Boolean,
    onOpenProfile: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenSettings: () -> Unit,
    onClaimFreeCoins: () -> Unit,
    onOpenOnlineLobby: () -> Unit,
    onOpenFriendsLobby: () -> Unit,
    onStartLudo: (ActiveMatchConfig) -> Unit,
    onStartSnakes: (SnakesMatchConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var showComputerDialog by remember { mutableStateOf(false) }
    var showPassPlayDialog by remember { mutableStateOf(false) }
    var showSnakesDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenProfile)
                    .padding(end = 6.dp)
                    .testTag("home_profile_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarBadge(avatarId = profile.avatarId, size = 42.dp)
                Column {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Lv.${profile.level} • ${profile.wins} Wins",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldBright
                    )
                }
            }
            CurrencyPill(
                amount = profile.coins,
                isGems = false,
                onAddClick = onClaimFreeCoins
            )
            CurrencyPill(
                amount = profile.gems,
                isGems = true
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = RoyalCream
                )
            }
        }

        // Royal Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.5.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_home_hero),
                contentDescription = "Ludo Crown royal banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                RoyalNavyDeep.copy(alpha = 0.25f),
                                RoyalNavyDeep.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoyalCrownIcon(modifier = Modifier.size(22.dp))
                        Text(
                            text = "LUDO CROWN",
                            style = MaterialTheme.typography.headlineLarge,
                            color = RoyalGoldBright
                        )
                    }
                    Text(
                        text = "Classic • Quick • Rush • Master • Team 2v2",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalCream.copy(alpha = 0.9f)
                    )
                }
                if (canClaimDaily) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalGold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenRewards)
                            .testTag("home_daily_gift_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.CardGiftcard, null, tint = RoyalNavyDeep, modifier = Modifier.size(16.dp))
                            Text("Bonus!", style = MaterialTheme.typography.labelMedium, color = RoyalNavyDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section Label
        Text(
            text = "CHOOSE GAME MODE",
            style = MaterialTheme.typography.labelMedium,
            color = RoyalMuted,
            modifier = Modifier.padding(start = 4.dp)
        )

        // 2x2 Primary Ludo King Mode Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModeCard(
                title = stringResource(R.string.mode_online),
                subtitle = "2P & 4P Live Stakes",
                icon = Icons.Filled.Public,
                gradientColors = listOf(Color(0xFF1D4ED8), Color(0xFF0F2C7E)),
                accentColor = GemCyan,
                onClick = onOpenOnlineLobby,
                modifier = Modifier.weight(1f).testTag("mode_online_card")
            )
            ModeCard(
                title = stringResource(R.string.mode_friends),
                subtitle = "Private Room Code",
                icon = Icons.Filled.Groups,
                gradientColors = listOf(Color(0xFF7E22CE), Color(0xFF42106F)),
                accentColor = Color(0xFFE9D5FF),
                onClick = onOpenFriendsLobby,
                modifier = Modifier.weight(1f).testTag("mode_friends_card")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModeCard(
                title = stringResource(R.string.mode_computer),
                subtitle = "Vs Smart AI Bots",
                icon = Icons.Filled.Computer,
                gradientColors = listOf(Color(0xFFB91C1C), Color(0xFF6B1010)),
                accentColor = RoyalGoldBright,
                onClick = { showComputerDialog = true },
                modifier = Modifier.weight(1f).testTag("mode_computer_card")
            )
            ModeCard(
                title = stringResource(R.string.mode_pass_play),
                subtitle = "Local 2-4 Players",
                icon = Icons.Filled.Group,
                gradientColors = listOf(Color(0xFF0F766E), Color(0xFF08433F)),
                accentColor = Color(0xFF99F6E4),
                onClick = { showPassPlayDialog = true },
                modifier = Modifier.weight(1f).testTag("mode_pass_play_card")
            )
        }

        // Featured Snakes & Ladders Banner Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable { showSnakesDialog = true }
                .testTag("mode_snakes_card"),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, EmeraldAccent.copy(alpha = 0.65f)),
            color = RoyalNavyCard
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_snakes_banner),
                    contentDescription = "Snakes and Ladders game card",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF052E1F).copy(alpha = 0.90f),
                                    Color(0xFF052E1F).copy(alpha = 0.35f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldAccent
                        ) {
                            Text(
                                text = "CLASSIC BONUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalNavyDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.mode_snakes),
                            style = MaterialTheme.typography.headlineMedium,
                            color = RoyalCream
                        )
                        Text(
                            text = "100-Square Board • Vs AI or Friends",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoyalCream.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = RoyalGold,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Stairs, contentDescription = null, tint = RoyalNavyDeep, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }

        // Quick Bonus Strip
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenRewards)
                .testTag("home_spin_strip"),
            shape = RoundedCornerShape(18.dp),
            color = RoyalNavyCard,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(GemPurple.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CardGiftcard, null, tint = RoyalGoldBright, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Rewards & Lucky Spin", style = MaterialTheme.typography.titleMedium, color = RoyalCream)
                    Text("Streak Day ${profile.dailyStreak.coerceAtLeast(1)} • Win up to 1,000 Coins!", style = MaterialTheme.typography.bodyMedium, color = RoyalMuted)
                }
                Text("OPEN", style = MaterialTheme.typography.labelLarge, color = RoyalGoldBright)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showComputerDialog) {
        ComputerSetupDialog(
            playerName = profile.displayName,
            playerAvatar = profile.avatarId,
            onDismiss = { showComputerDialog = false },
            onStart = { config ->
                showComputerDialog = false
                onStartLudo(config)
            }
        )
    }

    if (showPassPlayDialog) {
        PassPlaySetupDialog(
            onDismiss = { showPassPlayDialog = false },
            onStart = { config ->
                showPassPlayDialog = false
                onStartLudo(config)
            }
        )
    }

    if (showSnakesDialog) {
        SnakesSetupDialog(
            playerName = profile.displayName,
            onDismiss = { showSnakesDialog = false },
            onStart = { config ->
                showSnakesDialog = false
                onStartSnakes(config)
            }
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(gradientColors))
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = RoyalCream, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = RoyalCream.copy(alpha = 0.8f), maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComputerSetupDialog(
    playerName: String,
    playerAvatar: Int,
    onDismiss: () -> Unit,
    onStart: (ActiveMatchConfig) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(GameVariant.CLASSIC) }
    var playerCount by remember { mutableIntStateOf(4) }
    var chosenColor by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyCard,
        title = { Text("Play vs Computer", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Game Mode", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GameVariant.entries.forEach { v ->
                        FilterChip(
                            selected = selectedVariant == v,
                            onClick = {
                                selectedVariant = v
                                if (v == GameVariant.TEAM_UP) playerCount = 4
                            },
                            label = { Text(v.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = RoyalNavyDeep
                            )
                        )
                    }
                }
                if (selectedVariant != GameVariant.TEAM_UP) {
                    Text("Players", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 4).forEach { count ->
                            FilterChip(
                                selected = playerCount == count,
                                onClick = {
                                    playerCount = count
                                    if (count == 2 && chosenColor !in listOf(0, 2)) chosenColor = 0
                                },
                                label = { Text("$count Players") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = RoyalNavyDeep
                                )
                            )
                        }
                    }
                }
                Text("Choose Your Color", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                val choices = if (playerCount == 2 && selectedVariant != GameVariant.TEAM_UP) listOf(0, 2) else listOf(0, 1, 2, 3)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    choices.forEach { ci ->
                        val pc = PlayerColor.fromIndex(ci)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pc.primary)
                                .border(
                                    width = if (chosenColor == ci) 3.dp else 1.dp,
                                    color = if (chosenColor == ci) RoyalGoldBright else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { chosenColor = ci }
                        )
                    }
                }
            }
        },
        confirmButton = {
            RoyalButton(
                text = "PLAY",
                onClick = {
                    val botNames = listOf("Aria Bot", "Leo Bot", "Vikram Bot", "Maya Bot")
                    val names = mutableMapOf<Int, String>()
                    val avatars = mutableMapOf<Int, Int>()
                    (0..3).forEach { ci ->
                        if (ci == chosenColor) {
                            names[ci] = playerName
                            avatars[ci] = playerAvatar
                        } else {
                            names[ci] = botNames[ci]
                            avatars[ci] = (ci + 3) % 8
                        }
                    }
                    onStart(
                        ActiveMatchConfig(
                            matchType = MatchType.COMPUTER,
                            variant = selectedVariant,
                            playerCount = if (selectedVariant == GameVariant.TEAM_UP) 4 else playerCount,
                            humanColors = setOf(chosenColor),
                            playerNames = names,
                            playerAvatars = avatars
                        )
                    )
                },
                testTag = "start_computer_match_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RoyalMuted) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PassPlaySetupDialog(
    onDismiss: () -> Unit,
    onStart: (ActiveMatchConfig) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(GameVariant.CLASSIC) }
    var playerCount by remember { mutableIntStateOf(4) }
    var name0 by remember { mutableStateOf("Player 1") }
    var name1 by remember { mutableStateOf("Player 2") }
    var name2 by remember { mutableStateOf("Player 3") }
    var name3 by remember { mutableStateOf("Player 4") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyCard,
        title = { Text("Pass N Play Setup", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Game Mode", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GameVariant.entries.forEach { v ->
                        FilterChip(
                            selected = selectedVariant == v,
                            onClick = {
                                selectedVariant = v
                                if (v == GameVariant.TEAM_UP) playerCount = 4
                            },
                            label = { Text(v.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = RoyalNavyDeep
                            )
                        )
                    }
                }
                if (selectedVariant != GameVariant.TEAM_UP) {
                    Text("Players", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { count ->
                            FilterChip(
                                selected = playerCount == count,
                                onClick = { playerCount = count },
                                label = { Text("${count}P") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = RoyalNavyDeep
                                )
                            )
                        }
                    }
                }
                val active = when {
                    selectedVariant == GameVariant.TEAM_UP -> listOf(0, 1, 2, 3)
                    playerCount == 2 -> listOf(0, 2)
                    playerCount == 3 -> listOf(0, 1, 2)
                    else -> listOf(0, 1, 2, 3)
                }
                active.forEach { ci ->
                    val label = PlayerColor.fromIndex(ci).label
                    val valText = when (ci) { 0 -> name0; 1 -> name1; 2 -> name2; else -> name3 }
                    OutlinedTextField(
                        value = valText,
                        onValueChange = { txt ->
                            val capped = txt.take(18)
                            when (ci) { 0 -> name0 = capped; 1 -> name1 = capped; 2 -> name2 = capped; else -> name3 = capped }
                        },
                        label = { Text("$label Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            RoyalButton(
                text = "PLAY",
                onClick = {
                    val active = when {
                        selectedVariant == GameVariant.TEAM_UP -> listOf(0, 1, 2, 3)
                        playerCount == 2 -> listOf(0, 2)
                        playerCount == 3 -> listOf(0, 1, 2)
                        else -> listOf(0, 1, 2, 3)
                    }
                    val names = mapOf(
                        0 to name0.ifBlank { "Player 1" },
                        1 to name1.ifBlank { "Player 2" },
                        2 to name2.ifBlank { "Player 3" },
                        3 to name3.ifBlank { "Player 4" }
                    )
                    onStart(
                        ActiveMatchConfig(
                            matchType = MatchType.PASS_AND_PLAY,
                            variant = selectedVariant,
                            playerCount = if (selectedVariant == GameVariant.TEAM_UP) 4 else playerCount,
                            humanColors = active.toSet(),
                            playerNames = names,
                            playerAvatars = mapOf(0 to 0, 1 to 2, 2 to 1, 3 to 3)
                        )
                    )
                },
                testTag = "start_pass_play_button"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = RoyalMuted) } }
    )
}

@Composable
private fun SnakesSetupDialog(
    playerName: String,
    onDismiss: () -> Unit,
    onStart: (SnakesMatchConfig) -> Unit
) {
    var vsComputer by remember { mutableStateOf(true) }
    var playerCount by remember { mutableIntStateOf(2) }
    var theme by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyCard,
        title = { Text("Snakes & Ladders", style = MaterialTheme.typography.headlineMedium, color = EmeraldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mode", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = vsComputer,
                        onClick = { vsComputer = true; playerCount = 2 },
                        label = { Text("Vs Computer") }
                    )
                    FilterChip(
                        selected = !vsComputer,
                        onClick = { vsComputer = false },
                        label = { Text("Pass N Play") }
                    )
                }
                if (!vsComputer) {
                    Text("Players", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { c ->
                            FilterChip(
                                selected = playerCount == c,
                                onClick = { playerCount = c },
                                label = { Text("${c}P") }
                            )
                        }
                    }
                }
                Text("Board Theme", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = theme == 0, onClick = { theme = 0 }, label = { Text("Jungle Temple") })
                    FilterChip(selected = theme == 1, onClick = { theme = 1 }, label = { Text("Royal Gold") })
                }
            }
        },
        confirmButton = {
            RoyalButton(
                text = "START",
                containerColor = EmeraldAccent,
                onClick = {
                    val names = if (vsComputer) {
                        listOf(playerName, "Snake Bot")
                    } else {
                        (1..playerCount).map { if (it == 1) playerName else "Player $it" }
                    }
                    onStart(SnakesMatchConfig(vsComputer, playerCount, theme, names))
                },
                testTag = "start_snakes_button"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = RoyalMuted) } }
    )
}
