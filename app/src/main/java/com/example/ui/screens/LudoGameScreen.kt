package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LudoRepository
import com.example.game.LudoEngine
import com.example.game.SoundHaptics
import com.example.model.ActiveMatchConfig
import com.example.model.BoardThemeId
import com.example.model.DiceSkinId
import com.example.model.FloatingChatBubble
import com.example.model.GameVariant
import com.example.model.MatchResult
import com.example.model.MatchType
import com.example.model.PlayerColor
import com.example.model.PlayerRanking
import com.example.model.QUICK_CHAT_MESSAGES
import com.example.model.QUICK_EMOJIS
import com.example.model.TokenStyleId
import com.example.model.UserProfile
import com.example.ui.components.AnimatedDiceView
import com.example.ui.components.AvatarBadge
import com.example.ui.components.RoyalBackground
import com.example.ui.components.RoyalButton
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavyStroke
import com.example.ui.theme.RubyAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LudoGameScreen(
    config: ActiveMatchConfig,
    profile: UserProfile,
    currentUserId: String,
    repository: LudoRepository,
    soundHaptics: SoundHaptics,
    onToggleSound: () -> Unit,
    onMatchFinished: (didWin: Boolean, coinsDelta: Long, xp: Long, captures: Int, sixes: Int) -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val boardTheme = remember(profile.selectedTheme) { BoardThemeId.fromId(profile.selectedTheme) }
    val diceSkin = remember(profile.selectedDice) { DiceSkinId.fromId(profile.selectedDice) }
    val tokenStyle = remember(profile.selectedToken) { TokenStyleId.fromId(profile.selectedToken) }

    val activeColors = remember(config.playerCount, config.variant) {
        LudoEngine.getActiveColors(config.playerCount, config.variant)
    }

    val isOnlineRoom = config.roomCode != null
    val positions = remember { mutableStateListOf<Int>().apply { repeat(16) { add(LudoEngine.YARD) } } }
    val hasCapturedMap = remember { mutableStateListOf(false, false, false, false) }
    val capturesCount = remember { mutableStateListOf(0, 0, 0, 0) }
    val sixesCount = remember { mutableStateListOf(0, 0, 0, 0) }
    val finishOrder = remember { mutableStateListOf<Int>() }

    var currentTurnSlot by remember { mutableIntStateOf(0) }
    val currentColor = activeColors[currentTurnSlot % activeColors.size]
    var diceValue by remember { mutableIntStateOf(6) }
    var isRolling by remember { mutableStateOf(false) }
    var hasRolled by remember { mutableStateOf(false) }
    var isAnimatingMove by remember { mutableStateOf(false) }
    var consecutiveSixes by remember { mutableIntStateOf(0) }
    var legalMoves by remember { mutableStateOf<List<Int>>(emptyList()) }
    var eventBanner by remember { mutableStateOf<String?>(null) }
    var turnTimerSec by remember { mutableIntStateOf(20) }

    var showLeaveDialog by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var activeChatBubble by remember { mutableStateOf<FloatingChatBubble?>(null) }
    var chatSeq by remember { mutableLongStateOf(0L) }
    var matchResult by remember { mutableStateOf<MatchResult?>(null) }

    BackHandler { showLeaveDialog = true }

    fun showBanner(text: String) {
        eventBanner = text
        scope.launch {
            delay(1600)
            if (eventBanner == text) eventBanner = null
        }
    }

    fun showChat(sender: String, colorIdx: Int, text: String, emoji: String) {
        val id = System.currentTimeMillis()
        activeChatBubble = FloatingChatBubble(id, sender, colorIdx, text, emoji)
        scope.launch {
            delay(2800)
            if (activeChatBubble?.id == id) activeChatBubble = null
        }
    }

    fun playerName(ci: Int): String = config.playerNames[ci] ?: LudoEngine.getColorDisplayName(ci)
    fun isHumanTurn(ci: Int): Boolean = ci in config.humanColors

    fun finishGame(winnerColor: Int) {
        if (matchResult != null) return
        soundHaptics.winFanfare()
        if (winnerColor !in finishOrder) finishOrder.add(winnerColor)
        val remaining = activeColors.filter { it !in finishOrder }
            .sortedByDescending { c ->
                val base = c * 4
                (0..3).sumOf { t -> positions[base + t].coerceAtLeast(-1) }
            }
        val ordered = finishOrder.toList() + remaining
        val rankings = ordered.mapIndexed { idx, c ->
            PlayerRanking(
                colorIndex = c,
                name = playerName(c),
                isHuman = c in config.humanColors,
                rank = idx + 1,
                captures = capturesCount[c],
                sixes = sixesCount[c],
                finishedCount = LudoEngine.countFinished(positions, c)
            )
        }
        val myHumanColor = config.humanColors.firstOrNull() ?: 0
        val myRank = rankings.firstOrNull { it.colorIndex == myHumanColor }?.rank ?: ordered.size
        val didWin = if (config.variant == GameVariant.TEAM_UP) {
            (winnerColor % 2) == (myHumanColor % 2)
        } else {
            myRank == 1
        }
        val coinsWon = when {
            didWin && config.entryFee > 0 -> config.entryFee * config.playerCount
            didWin -> 300L
            else -> 50L
        }
        val coinsDelta = if (didWin) coinsWon else -config.entryFee.coerceAtMost(profile.coins)
        val xp = if (didWin) 150L else 45L
        matchResult = MatchResult(rankings, coinsWon, xp, isSnakes = false)
        onMatchFinished(didWin, coinsDelta, xp, capturesCount[myHumanColor], sixesCount[myHumanColor])
    }

    fun advanceTurn(keepCurrent: Boolean, nextSixStreak: Int) {
        hasRolled = false
        legalMoves = emptyList()
        turnTimerSec = 20
        val nextSlot = if (keepCurrent) {
            currentTurnSlot
        } else {
            var s = (currentTurnSlot + 1) % activeColors.size
            var guard = 0
            while (activeColors[s] in finishOrder && guard < activeColors.size) {
                s = (s + 1) % activeColors.size
                guard++
            }
            s
        }
        currentTurnSlot = nextSlot
        consecutiveSixes = if (keepCurrent) nextSixStreak else 0

        if (isOnlineRoom) {
            val code = config.roomCode ?: return
            scope.launch {
                repository.pushRoomState(
                    roomCode = code,
                    currentTurnIndex = nextSlot,
                    diceValue = diceValue,
                    diceRolled = false,
                    consecutiveSixes = consecutiveSixes,
                    positions = positions.toList()
                )
            }
        }
    }

    fun executeMove(colorIdx: Int, tokenIdx: Int) {
        if (isAnimatingMove || !hasRolled || tokenIdx !in legalMoves) return
        isAnimatingMove = true
        legalMoves = emptyList()
        val roll = diceValue

        scope.launch {
            val slotIndex = colorIdx * 4 + tokenIdx
            val startPos = positions[slotIndex]
            val endPos = if (startPos == LudoEngine.YARD) 0 else startPos + roll

            // Step-by-step animated hopping
            if (startPos == LudoEngine.YARD) {
                positions[slotIndex] = 0
                soundHaptics.tokenHop()
                delay(180)
            } else {
                for (step in (startPos + 1)..endPos) {
                    positions[slotIndex] = step
                    soundHaptics.tokenHop()
                    delay(145)
                }
            }

            // Apply official rule outcome (captures, home goal, extra turn)
            val preApply = positions.toMutableList()
            preApply[slotIndex] = startPos
            val outcome = LudoEngine.applyMove(
                positions = preApply,
                colorIndex = colorIdx,
                tokenIdx = tokenIdx,
                diceValue = roll,
                variant = config.variant,
                activeColors = activeColors
            )
            outcome.newPositions.forEachIndexed { idx, value -> positions[idx] = value }

            if (outcome.capturedTokens.isNotEmpty()) {
                hasCapturedMap[colorIdx] = true
                capturesCount[colorIdx] += outcome.capturedTokens.size
                soundHaptics.capture()
                showBanner("CAPTURED! +1 ROLL")
                if (!isHumanTurn(colorIdx)) showChat(playerName(colorIdx), colorIdx, "Gotcha!", "😎")
                delay(280)
            } else if (outcome.reachedHome) {
                soundHaptics.homeGoal()
                showBanner("HOME! +1 ROLL")
                delay(240)
            }

            // Check win condition
            val isTeamWin = config.variant == GameVariant.TEAM_UP && LudoEngine.hasTeamWon(positions, colorIdx % 2)
            val isSoloWin = config.variant != GameVariant.TEAM_UP && LudoEngine.hasPlayerWon(positions, colorIdx, config.variant)

            if (isTeamWin || isSoloWin) {
                if (isOnlineRoom && config.roomCode != null) {
                    repository.pushRoomState(
                        roomCode = config.roomCode,
                        currentTurnIndex = currentTurnSlot,
                        diceValue = roll,
                        diceRolled = false,
                        consecutiveSixes = 0,
                        positions = positions.toList(),
                        status = "finished",
                        winnerUid = if (isHumanTurn(colorIdx)) currentUserId else "opponent"
                    )
                }
                isAnimatingMove = false
                finishGame(colorIdx)
                return@launch
            }

            isAnimatingMove = false
            advanceTurn(
                keepCurrent = outcome.grantsExtraTurn,
                nextSixStreak = if (roll == 6) consecutiveSixes else 0
            )
        }
    }

    fun performDiceRoll() {
        if (isRolling || hasRolled || isAnimatingMove || matchResult != null) return
        isRolling = true
        soundHaptics.diceRoll()
        scope.launch {
            repeat(6) {
                diceValue = Random.nextInt(1, 7)
                delay(75)
            }
            val finalRoll = Random.nextInt(1, 7)
            diceValue = finalRoll
            isRolling = false

            if (finalRoll == 6) {
                sixesCount[currentColor] += 1
                consecutiveSixes += 1
                if (consecutiveSixes >= 3) {
                    showBanner("THREE 6s! TURN LOST")
                    delay(900)
                    advanceTurn(keepCurrent = false, nextSixStreak = 0)
                    return@launch
                }
                showBanner("ROLLED 6!")
            }

            val legal = LudoEngine.getLegalMoves(
                positions = positions,
                colorIndex = currentColor,
                diceValue = finalRoll,
                variant = config.variant,
                hasCaptured = hasCapturedMap[currentColor]
            )
            hasRolled = true
            legalMoves = legal

            if (isOnlineRoom && config.roomCode != null) {
                repository.pushRoomState(
                    roomCode = config.roomCode,
                    currentTurnIndex = currentTurnSlot,
                    diceValue = finalRoll,
                    diceRolled = true,
                    consecutiveSixes = consecutiveSixes,
                    positions = positions.toList()
                )
            }

            if (legal.isEmpty()) {
                delay(650)
                advanceTurn(keepCurrent = false, nextSixStreak = 0)
            } else if (legal.size == 1 && isHumanTurn(currentColor)) {
                // Smooth auto-move when only 1 token can move
                delay(320)
                executeMove(currentColor, legal.first())
            }
        }
    }

    // Real-time Firestore listener for Online / Private Room matches
    LaunchedEffect(config.roomCode) {
        val code = config.roomCode ?: return@LaunchedEffect
        repository.observeRoom(code)
            .catch { }
            .collect { remote ->
                if (remote != null) {
                    if (remote.lastChatSeq > chatSeq && remote.lastChatSender.isNotBlank()) {
                        chatSeq = remote.lastChatSeq
                        val senderColor = remote.players.firstOrNull { it.name == remote.lastChatSender }?.colorIndex ?: 0
                        showChat(remote.lastChatSender, senderColor, remote.lastChatText, remote.lastChatEmoji)
                    }
                    val remoteTurnSlot = remote.currentTurnIndex.coerceIn(0, activeColors.size - 1)
                    val isRemoteTurnNow = !isHumanTurn(activeColors[remoteTurnSlot])
                    if (!isAnimatingMove && !isRolling) {
                        remote.positions.forEachIndexed { idx, v ->
                            if (idx < positions.size) positions[idx] = v
                        }
                        if (isRemoteTurnNow || remote.currentTurnIndex != currentTurnSlot) {
                            currentTurnSlot = remoteTurnSlot
                            diceValue = remote.diceValue.coerceIn(1, 6)
                            hasRolled = remote.diceRolled
                            consecutiveSixes = remote.consecutiveSixes
                        }
                    }
                    if (remote.status == "finished" && matchResult == null) {
                        val winColor = remote.players.firstOrNull { it.uid == remote.winnerUid }?.colorIndex
                            ?: activeColors[remoteTurnSlot]
                        finishGame(winColor)
                    }
                }
            }
    }

    // Automatic AI Computer turn logic
    LaunchedEffect(currentTurnSlot, hasRolled, isRolling, isAnimatingMove, matchResult) {
        if (isOnlineRoom || matchResult != null || isHumanTurn(currentColor)) return@LaunchedEffect
        if (!hasRolled && !isRolling && !isAnimatingMove) {
            delay(620)
            performDiceRoll()
        } else if (hasRolled && legalMoves.isNotEmpty() && !isAnimatingMove) {
            delay(500)
            val pick = LudoEngine.chooseBestAiMove(
                positions = positions,
                colorIndex = currentColor,
                diceValue = diceValue,
                legalTokens = legalMoves,
                variant = config.variant,
                activeColors = activeColors
            )
            if (pick >= 0) executeMove(currentColor, pick)
        }
    }

    // Online turn timer countdown
    LaunchedEffect(currentTurnSlot, hasRolled, matchResult) {
        if (!isOnlineRoom || matchResult != null || !isHumanTurn(currentColor)) return@LaunchedEffect
        turnTimerSec = 20
        while (turnTimerSec > 0) {
            delay(1000)
            turnTimerSec--
        }
        if (!hasRolled && !isRolling) performDiceRoll()
        else if (legalMoves.isNotEmpty() && !isAnimatingMove) executeMove(currentColor, legalMoves.first())
    }

    // Pulsing ring animation for movable tokens
    val infinite = rememberInfiniteTransition(label = "legal_pulse")
    val legalPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_ring"
    )

    fun handleBoardTap(tapOffset: Offset, boardPx: Float) {
        if (!isHumanTurn(currentColor) || !hasRolled || isAnimatingMove || legalMoves.isEmpty()) return
        val cellPx = boardPx / 15f
        val base = currentColor * 4
        var closestToken = -1
        var bestDist = cellPx * 1.15f
        for (t in legalMoves) {
            val pos = positions[base + t]
            val (cx, cy) = LudoEngine.getTokenBoardCenter(currentColor, t, pos)
            val d = hypot(tapOffset.x - cx * cellPx, tapOffset.y - cy * cellPx)
            if (d < bestDist) {
                bestDist = d
                closestToken = t
            }
        }
        if (closestToken >= 0) {
            executeMove(currentColor, closestToken)
        }
    }

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showLeaveDialog = true }, modifier = Modifier.testTag("game_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave match", tint = RoyalCream)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (config.roomCode != null) "ROOM ${config.roomCode}" else config.variant.label.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGoldBright
                    )
                    Text(
                        text = "${PlayerColor.fromIndex(currentColor).label}'s Turn",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalMuted
                    )
                }
                Row {
                    IconButton(onClick = { showChatSheet = true }, modifier = Modifier.testTag("game_chat_button")) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Quick chat", tint = RoyalGoldBright)
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_button")) {
                        Icon(
                            imageVector = if (soundHaptics.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = "Toggle sound",
                            tint = RoyalCream
                        )
                    }
                }
            }

            // Top Player Docks: Green (1) & Yellow (2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (1 in activeColors) {
                    PlayerDockCard(
                        name = playerName(1),
                        avatarId = config.playerAvatars[1] ?: 2,
                        colorIndex = 1,
                        finished = LudoEngine.countFinished(positions, 1),
                        isActive = currentColor == 1,
                        diceValue = diceValue,
                        diceSkin = diceSkin,
                        isRolling = isRolling && currentColor == 1,
                        canRoll = currentColor == 1 && !hasRolled && isHumanTurn(1) && !isAnimatingMove,
                        timerProgress = if (isOnlineRoom && currentColor == 1) turnTimerSec / 20f else null,
                        onRoll = ::performDiceRoll,
                        diceOnRight = true,
                        modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                if (2 in activeColors) {
                    PlayerDockCard(
                        name = playerName(2),
                        avatarId = config.playerAvatars[2] ?: 1,
                        colorIndex = 2,
                        finished = LudoEngine.countFinished(positions, 2),
                        isActive = currentColor == 2,
                        diceValue = diceValue,
                        diceSkin = diceSkin,
                        isRolling = isRolling && currentColor == 2,
                        canRoll = currentColor == 2 && !hasRolled && isHumanTurn(2) && !isAnimatingMove,
                        timerProgress = if (isOnlineRoom && currentColor == 2) turnTimerSec / 20f else null,
                        onRoll = ::performDiceRoll,
                        diceOnRight = false,
                        modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
            }

            // Central 15x15 Ludo Board + Floating Banners
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = boardTheme.frameOuter,
                    border = BorderStroke(3.dp, boardTheme.frameInner),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .pointerInput(currentColor, hasRolled, legalMoves, isAnimatingMove) {
                                detectTapGestures { offset ->
                                    handleBoardTap(offset, size.width.toFloat())
                                }
                            }
                            .testTag("ludo_board_canvas")
                    ) {
                        val boardPx = size.width
                        val cellPx = boardPx / 15f
                        drawLudoBoard(boardTheme, cellPx)

                        // Group tokens occupying the exact same visual cell so they fan cleanly
                        val tokenRenderList = mutableListOf<Triple<Int, Int, Pair<Float, Float>>>()
                        for (c in activeColors) {
                            for (t in 0 until 4) {
                                val pos = positions[c * 4 + t]
                                tokenRenderList.add(Triple(c, t, LudoEngine.getTokenBoardCenter(c, t, pos)))
                            }
                        }

                        // Group by rounded cell coordinates to avoid overlapping tokens hiding each other
                        val groups = tokenRenderList.groupBy { (_, _, pt) ->
                            "${(pt.first * 2).toInt()}_${(pt.second * 2).toInt()}"
                        }

                        groups.values.forEach { items ->
                            val count = items.size
                            items.forEachIndexed { idx, (c, t, pt) ->
                                val fanOffset = if (count <= 1) Offset.Zero else {
                                    val angle = (idx * (2 * Math.PI / count)).toFloat()
                                    val r = cellPx * 0.22f
                                    Offset(cos(angle) * r, sin(angle) * r)
                                }
                                val cx = pt.first * cellPx + fanOffset.x
                                val cy = pt.second * cellPx + fanOffset.y
                                val isMovable = (c == currentColor) && hasRolled && (t in legalMoves) && isHumanTurn(c)
                                val baseRadius = if (count > 1) cellPx * 0.30f else cellPx * 0.39f
                                val tokenColor = when (c) {
                                    0 -> boardTheme.red
                                    1 -> boardTheme.green
                                    2 -> boardTheme.yellow
                                    else -> boardTheme.blue
                                }
                                drawLudoToken(
                                    center = Offset(cx, cy),
                                    radius = baseRadius,
                                    color = tokenColor,
                                    style = tokenStyle,
                                    isMovable = isMovable,
                                    pulseScale = legalPulse
                                )
                            }
                        }
                    }
                }

                // Event Banner Overlay (CAPTURED! / ROLLED 6! / HOME!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = eventBanner != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalNavyDeep.copy(alpha = 0.92f),
                        border = BorderStroke(2.dp, RoyalGoldBright),
                        shadowElevation = 8.dp
                    ) {
                        Text(
                            text = eventBanner ?: "",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RoyalGoldBright,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                        )
                    }
                }

                // Floating Chat Bubble
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeChatBubble != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                ) {
                    activeChatBubble?.let { bubble ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = RoyalCream,
                            border = BorderStroke(2.dp, PlayerColor.fromIndex(bubble.colorIndex).primary),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (bubble.emoji.isNotEmpty()) Text(bubble.emoji, fontSize = 20.sp)
                                Column {
                                    Text(bubble.senderName, style = MaterialTheme.typography.labelSmall, color = RoyalNavyDeep.copy(alpha = 0.65f))
                                    if (bubble.text.isNotEmpty()) Text(bubble.text, style = MaterialTheme.typography.titleMedium, color = RoyalNavyDeep)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Player Docks: Red (0) & Blue (3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (0 in activeColors) {
                    PlayerDockCard(
                        name = playerName(0),
                        avatarId = config.playerAvatars[0] ?: 0,
                        colorIndex = 0,
                        finished = LudoEngine.countFinished(positions, 0),
                        isActive = currentColor == 0,
                        diceValue = diceValue,
                        diceSkin = diceSkin,
                        isRolling = isRolling && currentColor == 0,
                        canRoll = currentColor == 0 && !hasRolled && isHumanTurn(0) && !isAnimatingMove,
                        timerProgress = if (isOnlineRoom && currentColor == 0) turnTimerSec / 20f else null,
                        onRoll = ::performDiceRoll,
                        diceOnRight = true,
                        modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                if (3 in activeColors) {
                    PlayerDockCard(
                        name = playerName(3),
                        avatarId = config.playerAvatars[3] ?: 3,
                        colorIndex = 3,
                        finished = LudoEngine.countFinished(positions, 3),
                        isActive = currentColor == 3,
                        diceValue = diceValue,
                        diceSkin = diceSkin,
                        isRolling = isRolling && currentColor == 3,
                        canRoll = currentColor == 3 && !hasRolled && isHumanTurn(3) && !isAnimatingMove,
                        timerProgress = if (isOnlineRoom && currentColor == 3) turnTimerSec / 20f else null,
                        onRoll = ::performDiceRoll,
                        diceOnRight = false,
                        modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
            }

            // Helper tip line
            val tipText = when {
                !isHumanTurn(currentColor) -> "${playerName(currentColor)} is thinking…"
                !hasRolled -> "Tap your glowing dice to roll!"
                legalMoves.isNotEmpty() -> "Tap a pulsing token to move $diceValue"
                else -> "Moving…"
            }
            Text(
                text = tipText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isHumanTurn(currentColor)) RoyalGoldBright else RoyalMuted,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }

    // Leave Confirmation Dialog
    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text(stringResource(R.string.leave_game_title), color = RoyalGoldBright) },
            text = { Text(stringResource(R.string.leave_game_message), color = RoyalCream) },
            confirmButton = {
                RoyalButton(
                    text = stringResource(R.string.leave),
                    containerColor = RubyAccent,
                    contentColor = RoyalCream,
                    onClick = { showLeaveDialog = false; onExit() }
                )
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text(stringResource(R.string.cancel), color = RoyalMuted) }
            }
        )
    }

    // Quick Chat & Emoji Dialog
    if (showChatSheet) {
        AlertDialog(
            onDismissRequest = { showChatSheet = false },
            containerColor = RoyalNavyCard,
            title = { Text("Quick Chat & Emojis", color = RoyalGoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        QUICK_EMOJIS.forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = RoyalNavyElevated,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(42.dp)
                                    .clickable {
                                        showChatSheet = false
                                        showChat(profile.displayName, config.humanColors.firstOrNull() ?: 0, "", emoji)
                                        config.roomCode?.let { code ->
                                            val next = chatSeq + 1
                                            chatSeq = next
                                            scope.launch { repository.sendRoomChat(code, profile.displayName, "", emoji, next) }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 20.sp) }
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        QUICK_CHAT_MESSAGES.forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalNavyElevated,
                                border = BorderStroke(1.dp, RoyalNavyStroke),
                                modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                    showChatSheet = false
                                    showChat(profile.displayName, config.humanColors.firstOrNull() ?: 0, msg, "")
                                    config.roomCode?.let { code ->
                                        val next = chatSeq + 1
                                        chatSeq = next
                                        scope.launch { repository.sendRoomChat(code, profile.displayName, msg, "", next) }
                                    }
                                }
                            ) {
                                Text(msg, color = RoyalCream, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatSheet = false }) { Text("Close", color = RoyalMuted) }
            }
        )
    }

    // Victory Podium Dialog
    matchResult?.let { result ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = RoyalNavyCard,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.img_trophy_banner),
                        contentDescription = "Victory trophy",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(80.dp).clip(CircleShape).border(2.dp, RoyalGold, CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("MATCH COMPLETE!", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright)
                    Text("+${result.coinsWon} Coins • +${result.xpGained} XP", style = MaterialTheme.typography.labelLarge, color = EmeraldAccent)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.rankings.forEach { r ->
                        val pc = PlayerColor.fromIndex(r.colorIndex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (r.rank == 1) RoyalGold.copy(alpha = 0.2f) else RoyalNavyElevated,
                            border = BorderStroke(1.dp, pc.primary)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${r.rank}  ${r.name}", style = MaterialTheme.typography.titleMedium, color = RoyalCream)
                                Text("Cuts: ${r.captures}  6s: ${r.sixes}", style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                RoyalButton(text = stringResource(R.string.back_home), onClick = onExit, testTag = "match_finish_lobby_button")
            }
        )
    }
}

@Composable
private fun PlayerDockCard(
    name: String,
    avatarId: Int,
    colorIndex: Int,
    finished: Int,
    isActive: Boolean,
    diceValue: Int,
    diceSkin: DiceSkinId,
    isRolling: Boolean,
    canRoll: Boolean,
    timerProgress: Float?,
    onRoll: () -> Unit,
    diceOnRight: Boolean,
    modifier: Modifier = Modifier
) {
    val pc = PlayerColor.fromIndex(colorIndex)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) RoyalNavyElevated else RoyalNavyCard.copy(alpha = 0.85f),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) RoyalGoldBright else pc.primary.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!diceOnRight) {
                    AnimatedDiceView(
                        value = diceValue,
                        skin = diceSkin,
                        isRolling = isRolling,
                        isInteractive = canRoll,
                        onClick = onRoll,
                        size = 48.dp,
                        testTag = "dice_player_$colorIndex"
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = if (diceOnRight) Alignment.Start else Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (diceOnRight) AvatarBadge(avatarId, size = 28.dp, borderColor = pc.primary)
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!diceOnRight) AvatarBadge(avatarId, size = 28.dp, borderColor = pc.primary)
                    }
                    Text(
                        text = "${pc.label} • $finished/4 Home",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) RoyalGoldBright else RoyalMuted
                    )
                }
                if (diceOnRight) {
                    AnimatedDiceView(
                        value = diceValue,
                        skin = diceSkin,
                        isRolling = isRolling,
                        isInteractive = canRoll,
                        onClick = onRoll,
                        size = 48.dp,
                        testTag = "dice_player_$colorIndex"
                    )
                }
            }
            if (timerProgress != null) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { timerProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    color = if (timerProgress < 0.3f) RubyAccent else RoyalGoldBright,
                    trackColor = RoyalNavyDeep
                )
            }
        }
    }
}

private fun DrawScope.drawLudoBoard(theme: BoardThemeId, cell: Float) {
    val w = size.width
    val h = size.height
    // Base tile background
    drawRect(theme.tileBg, Offset.Zero, Size(w, h))

    // 4 Corner Yards (6x6 cells each)
    drawYard(0f, 0f, cell, theme.green, theme)       // Green top-left
    drawYard(9f * cell, 0f, cell, theme.yellow, theme) // Yellow top-right
    drawYard(0f, 9f * cell, cell, theme.red, theme)    // Red bottom-left
    drawYard(9f * cell, 9f * cell, cell, theme.blue, theme) // Blue bottom-right

    // 52 Main Track cells
    LudoEngine.MAIN_TRACK.forEachIndexed { idx, coord ->
        val left = coord.col * cell
        val top = coord.row * cell
        val startColor = when (idx) {
            0 -> theme.red
            13 -> theme.green
            26 -> theme.yellow
            39 -> theme.blue
            else -> null
        }
        drawRect(
            color = startColor ?: theme.tileBg,
            topLeft = Offset(left, top),
            size = Size(cell, cell)
        )
        drawRect(
            color = theme.gridLine,
            topLeft = Offset(left, top),
            size = Size(cell, cell),
            style = Stroke(width = 1.4f)
        )
        if (idx in LudoEngine.STAR_TRACK_INDICES) {
            drawStarSymbol(Offset(left + cell / 2f, top + cell / 2f), cell * 0.32f, theme.starColor)
        } else if (startColor != null) {
            drawStarSymbol(Offset(left + cell / 2f, top + cell / 2f), cell * 0.28f, Color.White.copy(alpha = 0.85f))
        }
    }

    // 4 Home Columns (colored 5-cell stretches)
    val columnColors = mapOf(0 to theme.red, 1 to theme.green, 2 to theme.yellow, 3 to theme.blue)
    LudoEngine.HOME_COLUMNS.forEach { (ci, cells) ->
        val colColor = columnColors[ci] ?: theme.red
        cells.forEach { coord ->
            drawRect(colColor, Offset(coord.col * cell, coord.row * cell), Size(cell, cell))
            drawRect(theme.gridLine, Offset(coord.col * cell, coord.row * cell), Size(cell, cell), style = Stroke(width = 1.4f))
        }
    }

    // Center 3x3 Home Triangles
    val cx = 7.5f * cell
    val cy = 7.5f * cell
    val left = 6f * cell
    val right = 9f * cell
    val top = 6f * cell
    val bottom = 9f * cell

    drawPath(Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(cx, cy); close() }, theme.red)
    drawPath(Path().apply { moveTo(left, top); lineTo(left, bottom); lineTo(cx, cy); close() }, theme.green)
    drawPath(Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx, cy); close() }, theme.yellow)
    drawPath(Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(cx, cy); close() }, theme.blue)
    drawRect(theme.frameInner, Offset(left, top), Size(3f * cell, 3f * cell), style = Stroke(width = 3f))
    drawCircle(theme.frameInner, radius = cell * 0.28f, center = Offset(cx, cy))
    drawCircle(theme.boardBg, radius = cell * 0.16f, center = Offset(cx, cy))
}

private fun DrawScope.drawYard(left: Float, top: Float, cell: Float, color: Color, theme: BoardThemeId) {
    val yardSize = 6f * cell
    drawRect(color, Offset(left, top), Size(yardSize, yardSize))
    drawRect(color.copy(alpha = 0.85f), Offset(left, top), Size(yardSize, yardSize), style = Stroke(width = 3f))
    val pad = cell * 0.85f
    drawRoundRect(
        color = theme.boardBg,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f)
    )
    drawRoundRect(
        color = theme.gridLine,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f),
        style = Stroke(width = 2f)
    )
    // 4 token sockets
    listOf(2f to 2f, 4f to 2f, 2f to 4f, 4f to 4f).forEach { (sx, sy) ->
        drawCircle(
            color = color.copy(alpha = 0.22f),
            radius = cell * 0.62f,
            center = Offset(left + sx * cell, top + sy * cell)
        )
        drawCircle(
            color = color,
            radius = cell * 0.56f,
            center = Offset(left + sx * cell, top + sy * cell),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawStarSymbol(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val inner = radius * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else inner
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawLudoToken(
    center: Offset,
    radius: Float,
    color: Color,
    style: TokenStyleId,
    isMovable: Boolean,
    pulseScale: Float
) {
    if (isMovable) {
        drawCircle(
            color = RoyalGoldBright.copy(alpha = 0.42f),
            radius = radius * 1.38f * pulseScale,
            center = center
        )
        drawCircle(
            color = RoyalGoldBright,
            radius = radius * 1.24f * pulseScale,
            center = center,
            style = Stroke(width = 4f)
        )
    }
    // Ground shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.32f),
        radius = radius * 0.96f,
        center = Offset(center.x, center.y + radius * 0.2f)
    )
    when (style) {
        TokenStyleId.CLASSIC_PAWN -> {
            drawCircle(color = Color.White, radius = radius, center = center)
            drawCircle(color = color, radius = radius * 0.80f, center = center)
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = radius * 0.34f, center = center)
            drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = radius, center = center, style = Stroke(width = 2f))
        }
        TokenStyleId.ROYAL_GEM -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius * 1.05f)
                lineTo(center.x + radius * 0.95f, center.y)
                lineTo(center.x, center.y + radius * 1.05f)
                lineTo(center.x - radius * 0.95f, center.y)
                close()
            }
            drawPath(path, Color.White)
            val inner = Path().apply {
                moveTo(center.x, center.y - radius * 0.8f)
                lineTo(center.x + radius * 0.72f, center.y)
                lineTo(center.x, center.y + radius * 0.8f)
                lineTo(center.x - radius * 0.72f, center.y)
                close()
            }
            drawPath(inner, color)
            drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.25f, Offset(center.x, center.y - radius * 0.2f))
        }
        TokenStyleId.CROWN_DISC -> {
            drawCircle(RoyalGoldBright, radius * 1.04f, center)
            drawCircle(color, radius * 0.82f, center)
            drawStarSymbol(center, radius * 0.44f, RoyalGoldBright)
        }
        TokenStyleId.STAR_EMBLEM -> {
            drawCircle(Color.White, radius, center)
            drawCircle(color, radius * 0.85f, center)
            drawStarSymbol(center, radius * 0.52f, Color.White)
        }
    }
}
