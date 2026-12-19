package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.SnakesEngine
import com.example.game.SoundHaptics
import com.example.model.DiceSkinId
import com.example.model.PlayerColor
import com.example.model.SnakesMatchConfig
import com.example.model.UserProfile
import com.example.ui.components.AnimatedDiceView
import com.example.ui.components.RoyalBackground
import com.example.ui.components.RoyalButton
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoyalCream
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldBright
import com.example.ui.theme.RoyalMuted
import com.example.ui.theme.RoyalNavyCard
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RubyAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun SnakesGameScreen(
    config: SnakesMatchConfig,
    profile: UserProfile,
    soundHaptics: SoundHaptics,
    onToggleSound: () -> Unit,
    onMatchFinished: (didWin: Boolean, coinsDelta: Long, xp: Long, sixes: Int) -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val diceSkin = remember(profile.selectedDice) { DiceSkinId.fromId(profile.selectedDice) }
    val positions = remember { mutableStateListOf<Int>().apply { repeat(config.playerCount) { add(0) } } }
    var currentPlayer by remember { mutableIntStateOf(0) }
    var diceValue by remember { mutableIntStateOf(1) }
    var isRolling by remember { mutableStateOf(false) }
    var isMoving by remember { mutableStateOf(false) }
    var winnerIdx by remember { mutableStateOf<Int?>(null) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var mySixes by remember { mutableIntStateOf(0) }

    BackHandler { showLeaveDialog = true }

    fun playerName(idx: Int): String = config.playerNames.getOrElse(idx) { "Player ${idx + 1}" }
    fun isBot(idx: Int): Boolean = config.vsComputer && idx > 0

    fun showBanner(txt: String) {
        bannerText = txt
        scope.launch {
            delay(1500)
            if (bannerText == txt) bannerText = null
        }
    }

    fun rollDice() {
        if (isRolling || isMoving || winnerIdx != null) return
        isRolling = true
        soundHaptics.diceRoll()
        scope.launch {
            repeat(6) {
                diceValue = Random.nextInt(1, 7)
                delay(70)
            }
            val roll = Random.nextInt(1, 7)
            diceValue = roll
            isRolling = false
            isMoving = true
            if (currentPlayer == 0 && roll == 6) mySixes++

            val eval = SnakesEngine.evaluateMove(positions[currentPlayer], roll)
            if (eval.stayedPut) {
                showBanner("Need exact ${SnakesEngine.WIN_CELL - positions[currentPlayer]}!")
                delay(850)
            } else {
                val startStep = (positions[currentPlayer] + 1).coerceAtLeast(1)
                for (step in startStep..eval.landedCell) {
                    positions[currentPlayer] = step
                    soundHaptics.tokenHop()
                    delay(125)
                }
                if (eval.climbedLadder) {
                    soundHaptics.ladderClimb()
                    showBanner("LADDER! ${eval.landedCell} → ${eval.finalCell}")
                    delay(260)
                    positions[currentPlayer] = eval.finalCell
                } else if (eval.bittenBySnake) {
                    soundHaptics.snakeBite()
                    showBanner("SNAKE! ${eval.landedCell} → ${eval.finalCell}")
                    delay(260)
                    positions[currentPlayer] = eval.finalCell
                }
            }

            if (eval.won || positions[currentPlayer] >= SnakesEngine.WIN_CELL) {
                soundHaptics.winFanfare()
                winnerIdx = currentPlayer
                val didWin = currentPlayer == 0
                onMatchFinished(didWin, if (didWin) 250L else 50L, if (didWin) 120L else 40L, mySixes)
                isMoving = false
                return@launch
            }

            isMoving = false
            if (roll == 6) {
                showBanner("ROLLED 6! ROLL AGAIN")
            } else {
                currentPlayer = (currentPlayer + 1) % config.playerCount
            }
        }
    }

    LaunchedEffect(currentPlayer, isRolling, isMoving, winnerIdx) {
        if (winnerIdx == null && isBot(currentPlayer) && !isRolling && !isMoving) {
            delay(750)
            rollDice()
        }
    }

    val isJungle = config.boardTheme == 0

    RoyalBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showLeaveDialog = true }, modifier = Modifier.testTag("snakes_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave", tint = RoyalCream)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Snakes & Ladders", style = MaterialTheme.typography.titleLarge, color = EmeraldAccent)
                    Text("${playerName(currentPlayer)}'s Turn", style = MaterialTheme.typography.labelSmall, color = RoyalMuted)
                }
                IconButton(onClick = onToggleSound) {
                    Icon(
                        if (soundHaptics.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = "Sound",
                        tint = RoyalCream
                    )
                }
            }

            // Player Status Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until config.playerCount).forEach { idx ->
                    val pc = PlayerColor.fromIndex(idx)
                    val active = idx == currentPlayer
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) pc.primary.copy(alpha = 0.25f) else RoyalNavyCard,
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) RoyalGoldBright else pc.primary.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(playerName(idx), style = MaterialTheme.typography.labelMedium, color = RoyalCream, maxLines = 1)
                            Text("Tile ${positions[idx]}/100", style = MaterialTheme.typography.labelSmall, color = RoyalGoldBright)
                        }
                    }
                }
            }

            // 10x10 Snakes & Ladders Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isJungle) Color(0xFF0C3B2E) else Color(0xFF3E2723),
                    border = BorderStroke(3.dp, RoyalGold),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        val cell = size.width / 10f
                        drawSnakesBoard(cell, isJungle)

                        // Ladders
                        SnakesEngine.LADDERS.forEach { (from, to) ->
                            val (x1, y1) = SnakesEngine.getCellCenter(from)
                            val (x2, y2) = SnakesEngine.getCellCenter(to)
                            drawLadder(Offset(x1 * cell, y1 * cell), Offset(x2 * cell, y2 * cell), cell * 0.24f)
                        }

                        // Snakes
                        val snakeColors = listOf(Color(0xFFEF4444), Color(0xFF9333EA), Color(0xFF16A34A), Color(0xFFEA580C))
                        SnakesEngine.SNAKES.entries.forEachIndexed { idx, (head, tail) ->
                            val (x1, y1) = SnakesEngine.getCellCenter(head)
                            val (x2, y2) = SnakesEngine.getCellCenter(tail)
                            drawSnake(
                                head = Offset(x1 * cell, y1 * cell),
                                tail = Offset(x2 * cell, y2 * cell),
                                color = snakeColors[idx % snakeColors.size],
                                strokeWidth = cell * 0.24f
                            )
                        }

                        // Tokens
                        (0 until config.playerCount).forEach { idx ->
                            val p = positions[idx]
                            if (p > 0) {
                                val (cx, cy) = SnakesEngine.getCellCenter(p)
                                val offsetAngle = idx * 1.57f
                                val offX = if (positions.count { it == p } > 1) kotlin.math.cos(offsetAngle) * cell * 0.16f else 0f
                                val offY = if (positions.count { it == p } > 1) kotlin.math.sin(offsetAngle) * cell * 0.16f else 0f
                                val center = Offset(cx * cell + offX, cy * cell + offY)
                                val c = PlayerColor.fromIndex(idx).primary
                                drawCircle(Color.Black.copy(alpha = 0.35f), cell * 0.32f, center + Offset(0f, 3f))
                                drawCircle(Color.White, cell * 0.30f, center)
                                drawCircle(c, cell * 0.23f, center)
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = bannerText != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalNavyDeep.copy(alpha = 0.92f),
                        border = BorderStroke(2.dp, RoyalGoldBright)
                    ) {
                        Text(
                            text = bannerText ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGoldBright,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Bottom Dice Control Dock
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.5.dp, PlayerColor.fromIndex(currentPlayer).primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(playerName(currentPlayer), style = MaterialTheme.typography.titleLarge, color = RoyalCream)
                        Text(
                            if (isBot(currentPlayer)) "Bot rolling…" else "Tap dice to roll!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoyalGoldBright
                        )
                    }
                    AnimatedDiceView(
                        value = diceValue,
                        skin = diceSkin,
                        isRolling = isRolling,
                        isInteractive = !isBot(currentPlayer) && !isMoving && winnerIdx == null,
                        onClick = ::rollDice,
                        size = 64.dp,
                        testTag = "snakes_dice_button"
                    )
                }
            }
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = RoyalNavyCard,
            title = { Text("Leave Match?", color = RoyalGoldBright) },
            text = { Text("Exit Snakes & Ladders and return to the lobby?", color = RoyalCream) },
            confirmButton = { RoyalButton("Leave", onExit, containerColor = RubyAccent, contentColor = RoyalCream) },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel", color = RoyalMuted) } }
        )
    }

    winnerIdx?.let { win ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = RoyalNavyCard,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.img_trophy_banner),
                        contentDescription = "Winner trophy",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(76.dp).clip(CircleShape).border(2.dp, RoyalGold, CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("${playerName(win)} Wins!", style = MaterialTheme.typography.headlineMedium, color = RoyalGoldBright)
                    Text(if (win == 0) "+250 Coins • +120 XP" else "+50 Coins • +40 XP", color = EmeraldAccent, style = MaterialTheme.typography.labelLarge)
                }
            },
            confirmButton = { RoyalButton("Lobby", onExit, testTag = "snakes_finish_lobby_button") }
        )
    }
}

private fun DrawScope.drawSnakesBoard(cell: Float, isJungle: Boolean) {
    val paletteA = if (isJungle) listOf(Color(0xFFECFDF5), Color(0xFFD1FAE5)) else listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3))
    val paletteB = if (isJungle) listOf(Color(0xFFA7F3D0), Color(0xFFFDE68A)) else listOf(Color(0xFFFDE68A), Color(0xFFE9C46A))
    val textColor = if (isJungle) android.graphics.Color.parseColor("#064E3B") else android.graphics.Color.parseColor("#4E342E")

    for (row in 0 until 10) {
        for (col in 0 until 10) {
            val num = SnakesEngine.getCellNumber(col, row)
            val color = if ((row + col) % 2 == 0) {
                paletteA[num % paletteA.size]
            } else {
                paletteB[num % paletteB.size]
            }
            val tileColor = if (num == 100) RoyalGoldBright else color
            drawRect(tileColor, Offset(col * cell, row * cell), Size(cell, cell))
            drawRect(Color.Black.copy(alpha = 0.14f), Offset(col * cell, row * cell), Size(cell, cell), style = Stroke(1.2f))

            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    this.color = textColor
                    textSize = cell * 0.30f
                    isFakeBoldText = num == 1 || num == 100 || num % 10 == 0
                    isAntiAlias = true
                }
                drawText("$num", col * cell + cell * 0.1f, row * cell + cell * 0.34f, paint)
            }
        }
    }
}

private fun DrawScope.drawLadder(bottom: Offset, top: Offset, halfWidth: Float) {
    val dx = top.x - bottom.x
    val dy = top.y - bottom.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = (-dy / len) * halfWidth
    val ny = (dx / len) * halfWidth

    val railColor = Color(0xFFD97706)
    val rungColor = Color(0xFFF59E0B)
    val shadow = Color.Black.copy(alpha = 0.25f)

    // Shadow
    drawLine(shadow, bottom + Offset(nx + 3f, ny + 3f), top + Offset(nx + 3f, ny + 3f), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(shadow, bottom + Offset(-nx + 3f, -ny + 3f), top + Offset(-nx + 3f, -ny + 3f), strokeWidth = 8f, cap = StrokeCap.Round)

    // Side Rails
    drawLine(railColor, bottom + Offset(nx, ny), top + Offset(nx, ny), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(railColor, bottom - Offset(nx, ny), top - Offset(nx, ny), strokeWidth = 7f, cap = StrokeCap.Round)

    // Rungs
    val steps = (len / 28f).toInt().coerceIn(3, 12)
    for (i in 1 until steps) {
        val t = i.toFloat() / steps
        val p = Offset(bottom.x + dx * t, bottom.y + dy * t)
        drawLine(rungColor, p + Offset(nx, ny), p - Offset(nx, ny), strokeWidth = 5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSnake(head: Offset, tail: Offset, color: Color, strokeWidth: Float) {
    val midX = (head.x + tail.x) / 2f
    val midY = (head.y + tail.y) / 2f
    val c1 = Offset(midX + 55f, head.y + (tail.y - head.y) * 0.25f)
    val c2 = Offset(midX - 55f, head.y + (tail.y - head.y) * 0.72f)

    val path = Path().apply {
        moveTo(head.x, head.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }
    drawPath(path, Color.Black.copy(alpha = 0.22f), style = Stroke(width = strokeWidth + 4f, cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = 0.25f), style = Stroke(width = strokeWidth * 0.35f, cap = StrokeCap.Round))

    // Head circle & bright eyes
    drawCircle(color, radius = strokeWidth * 0.78f, center = head)
    drawCircle(Color.White, radius = strokeWidth * 0.22f, center = head + Offset(-strokeWidth * 0.28f, -strokeWidth * 0.14f))
    drawCircle(Color.White, radius = strokeWidth * 0.22f, center = head + Offset(strokeWidth * 0.28f, -strokeWidth * 0.14f))
    drawCircle(Color.Black, radius = strokeWidth * 0.11f, center = head + Offset(-strokeWidth * 0.28f, -strokeWidth * 0.14f))
    drawCircle(Color.Black, radius = strokeWidth * 0.11f, center = head + Offset(strokeWidth * 0.28f, -strokeWidth * 0.14f))
}
