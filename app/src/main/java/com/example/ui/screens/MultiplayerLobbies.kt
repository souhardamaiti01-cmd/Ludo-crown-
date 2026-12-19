package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LudoRepository
import com.example.model.ActiveMatchConfig
import com.example.model.ENTRY_FEES
import com.example.model.GameRoom
import com.example.model.GameVariant
import com.example.model.MatchType
import com.example.model.PlayerColor
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CurrencyPill
import com.example.ui.components.RoyalBackground
import com.example.ui.components.RoyalButton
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineLobbyScreen(
    profile: UserProfile,
    publicRoomsState: UiState<List<GameRoom>>,
    onCreateRoom: (variant: GameVariant, entryFee: Long, maxPlayers: Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedVariant by remember { mutableStateOf(GameVariant.CLASSIC) }
    var selectedFee by remember { mutableLongStateOf(100L) }
    var maxPlayers by remember { mutableIntStateOf(2) }

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("online_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RoyalCream)
                }
                Text("Play Online", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright, modifier = Modifier.weight(1f))
                CurrencyPill(profile.coins, isGems = false)
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.dp, GemCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Host Public Match", style = MaterialTheme.typography.titleLarge, color = RoyalCream)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(GameVariant.CLASSIC, GameVariant.QUICK, GameVariant.RUSH).forEach { v ->
                            FilterChip(
                                selected = selectedVariant == v,
                                onClick = { selectedVariant = v },
                                label = { Text(v.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = RoyalNavyDeep)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 4).forEach { c ->
                            FilterChip(
                                selected = maxPlayers == c,
                                onClick = { maxPlayers = c },
                                label = { Text("$c Players") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = RoyalNavyDeep)
                            )
                        }
                    }
                    Text("Entry Stake (Pot: ${selectedFee * maxPlayers})", style = MaterialTheme.typography.labelMedium, color = RoyalGoldBright)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ENTRY_FEES.forEach { fee ->
                            FilterChip(
                                selected = selectedFee == fee.toLong(),
                                onClick = { selectedFee = fee.toLong() },
                                label = { Text("$fee") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GemCyan, selectedLabelColor = RoyalNavyDeep)
                            )
                        }
                    }
                    RoyalButton(
                        text = "CREATE PUBLIC ROOM",
                        onClick = { onCreateRoom(selectedVariant, selectedFee, maxPlayers) },
                        icon = Icons.Filled.Public,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "create_public_room_button"
                    )
                }
            }

            Text("LIVE WAITING ROOMS", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
            when (publicRoomsState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalGold)
                }
                is UiState.Error -> Text(publicRoomsState.message, color = RubyAccent)
                is UiState.Success -> {
                    val rooms = publicRoomsState.data
                    if (rooms.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RoyalNavyCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No open rooms right now. Create one above and invite players!",
                                color = RoyalMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(rooms, key = { it.roomCode }) { room ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = RoyalNavyCard,
                                    border = BorderStroke(1.dp, RoyalNavyStroke),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(CircleShape).background(RoyalNavyElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Groups, null, tint = GemCyan)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${room.gameVariant} • ${room.playerUids.size}/${room.maxPlayers}", style = MaterialTheme.typography.titleMedium, color = RoyalCream)
                                            Text("Code ${room.roomCode} • Entry ${room.entryFee}", style = MaterialTheme.typography.labelSmall, color = RoyalGoldBright)
                                        }
                                        RoyalButton(text = "JOIN", onClick = { onJoinRoom(room.roomCode) }, containerColor = EmeraldAccent)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendsLobbyScreen(
    profile: UserProfile,
    onCreatePrivateRoom: (variant: GameVariant, entryFee: Long, maxPlayers: Int) -> Unit,
    onJoinByCode: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var codeInput by remember { mutableStateOf("") }
    var selectedVariant by remember { mutableStateOf(GameVariant.CLASSIC) }
    var maxPlayers by remember { mutableIntStateOf(4) }

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("friends_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RoyalCream)
                }
                Text("Play with Friends", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright, modifier = Modifier.weight(1f))
                CurrencyPill(profile.coins, isGems = false)
            }

            // Join Private Room Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Join Private Room", style = MaterialTheme.typography.titleLarge, color = RoyalCream)
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                        label = { Text("Enter 6-letter room code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("room_code_input")
                    )
                    RoyalButton(
                        text = "JOIN ROOM",
                        onClick = { onJoinByCode(codeInput) },
                        enabled = codeInput.length >= 4,
                        containerColor = EmeraldAccent,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "join_private_room_button"
                    )
                }
            }

            // Create Private Room Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.dp, RoyalNavyStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Create Private Room", style = MaterialTheme.typography.titleLarge, color = RoyalCream)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GameVariant.entries.forEach { v ->
                            FilterChip(
                                selected = selectedVariant == v,
                                onClick = {
                                    selectedVariant = v
                                    if (v == GameVariant.TEAM_UP) maxPlayers = 4
                                },
                                label = { Text(v.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = RoyalNavyDeep)
                            )
                        }
                    }
                    if (selectedVariant != GameVariant.TEAM_UP) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { c ->
                                FilterChip(
                                    selected = maxPlayers == c,
                                    onClick = { maxPlayers = c },
                                    label = { Text("$c Players") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = RoyalNavyDeep)
                                )
                            }
                        }
                    }
                    RoyalButton(
                        text = "CREATE ROOM",
                        onClick = { onCreatePrivateRoom(selectedVariant, 0L, maxPlayers) },
                        icon = Icons.Filled.Groups,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "create_private_room_button"
                    )
                }
            }
        }
    }
}

@Composable
fun RoomWaitingScreen(
    roomCode: String,
    currentUserId: String,
    repository: LudoRepository,
    onMatchStarted: (ActiveMatchConfig) -> Unit,
    onLeave: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onLeave)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var room by remember { mutableStateOf<GameRoom?>(null) }
    var launched by remember { mutableStateOf(false) }

    LaunchedEffect(roomCode) {
        repository.observeRoom(roomCode)
            .catch { onToast(it.localizedMessage ?: "Room disconnected") }
            .collect { latest ->
                room = latest
                if (latest != null && latest.status == "playing" && !launched) {
                    launched = true
                    val myPlayer = latest.players.firstOrNull { it.uid == currentUserId }
                    val myColor = myPlayer?.colorIndex ?: 0
                    val names = latest.players.associate { it.colorIndex to it.name }
                    val avatars = latest.players.associate { it.colorIndex to it.avatarId }
                    onMatchStarted(
                        ActiveMatchConfig(
                            matchType = if (latest.privateRoom) MatchType.FRIENDS_ROOM else MatchType.ONLINE,
                            variant = GameVariant.fromNameSafe(latest.gameVariant),
                            playerCount = latest.players.size.coerceAtLeast(2),
                            entryFee = latest.entryFee,
                            humanColors = setOf(myColor),
                            playerNames = names,
                            playerAvatars = avatars,
                            roomCode = latest.roomCode
                        )
                    )
                }
            }
    }

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(18.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        room?.let { r -> scope.launch { repository.leaveWaitingRoom(r) } }
                        onLeave()
                    },
                    modifier = Modifier.testTag("waiting_leave_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave", tint = RoyalCream)
                }
                Text("Room Lobby", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.5.dp, RoyalGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ROOM CODE", style = MaterialTheme.typography.labelMedium, color = RoyalMuted)
                    Text(roomCode, style = MaterialTheme.typography.displayMedium, color = RoyalGoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RoyalButton(
                            text = "COPY",
                            onClick = {
                                clipboard.setText(AnnotatedString(roomCode))
                                onToast("Room code copied!")
                            },
                            icon = Icons.Filled.ContentCopy,
                            containerColor = RoyalNavyElevated,
                            contentColor = RoyalCream
                        )
                        RoyalButton(
                            text = "SHARE",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join my Ludo Crown room! Code: $roomCode")
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Room Code"))
                            },
                            icon = Icons.Filled.Share
                        )
                    }
                }
            }

            val current = room
            if (current == null) {
                CircularProgressIndicator(color = RoyalGold)
            } else {
                Text(
                    "Players (${current.players.size}/${current.maxPlayers})",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalCream
                )
                current.players.forEach { p ->
                    val pc = PlayerColor.fromIndex(p.colorIndex)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalNavyCard,
                        border = BorderStroke(1.5.dp, pc.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(p.avatarId, size = 44.dp, borderColor = pc.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, color = RoyalCream)
                                Text(pc.label, style = MaterialTheme.typography.labelSmall, color = pc.primary)
                            }
                            if (p.uid == current.hostId) {
                                Text("HOST", style = MaterialTheme.typography.labelMedium, color = RoyalGoldBright)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (current.hostId == currentUserId) {
                    RoyalButton(
                        text = if (current.players.size >= 2) "START MATCH" else "WAITING FOR PLAYERS…",
                        enabled = current.players.size >= 2,
                        onClick = { scope.launch { repository.startRoomMatch(roomCode) } },
                        icon = Icons.Filled.PlayArrow,
                        containerColor = EmeraldAccent,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "start_room_match_button"
                    )
                } else {
                    Text("Waiting for host to start…", style = MaterialTheme.typography.titleMedium, color = RoyalMuted)
                }
            }
        }
    }
}
