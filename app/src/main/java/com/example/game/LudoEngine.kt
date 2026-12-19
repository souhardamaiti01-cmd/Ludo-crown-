package com.example.game

import com.example.model.GameVariant
import com.example.model.PlayerColor
import kotlin.random.Random

/**
 * Coordinates on the 15x15 Ludo board grid (0..14 column, 0..14 row).
 */
data class GridCoord(val col: Int, val row: Int)

/**
 * Complete, verified authentic Ludo King rule & geometry engine.
 *
 * Quadrant layout (clockwise):
 *  - RED (0): bottom-left yard (0..5, 9..14), starts at (6, 13)
 *  - GREEN (1): top-left yard (0..5, 0..5), starts at (1, 6)
 *  - YELLOW (2): top-right yard (9..14, 0..5), starts at (8, 1)
 *  - BLUE (3): bottom-right yard (9..14, 9..14), starts at (13, 8)
 *
 * Relative token position encoding:
 *  - -1: in Yard (home base)
 *  - 0..50: on shared 52-cell outer track (global = (startOffset + step) % 52)
 *  - 51..55: in player's private 5-cell colored home column
 *  - 56: HOME center triangle (finished!)
 */
object LudoEngine {
    const val YARD = -1
    const val TRACK_END = 50
    const val HOME_COLUMN_START = 51
    const val HOME = 56
    const val TOKENS_PER_PLAYER = 4

    // Exact 52-square clockwise path starting at Red's start square (6, 13)
    val MAIN_TRACK: List<GridCoord> = listOf(
        // Red arm going UP (0..4)
        GridCoord(6, 13), GridCoord(6, 12), GridCoord(6, 11), GridCoord(6, 10), GridCoord(6, 9),
        // Bottom of Green arm going LEFT (5..10)
        GridCoord(5, 8), GridCoord(4, 8), GridCoord(3, 8), GridCoord(2, 8), GridCoord(1, 8), GridCoord(0, 8),
        // Green arm left edge going UP (11..12)
        GridCoord(0, 7), GridCoord(0, 6),
        // Top of Green arm going RIGHT (13..17)
        GridCoord(1, 6), GridCoord(2, 6), GridCoord(3, 6), GridCoord(4, 6), GridCoord(5, 6),
        // Left of Yellow arm going UP (18..23)
        GridCoord(6, 5), GridCoord(6, 4), GridCoord(6, 3), GridCoord(6, 2), GridCoord(6, 1), GridCoord(6, 0),
        // Yellow arm top edge going RIGHT (24..25)
        GridCoord(7, 0), GridCoord(8, 0),
        // Right of Yellow arm going DOWN (26..30)
        GridCoord(8, 1), GridCoord(8, 2), GridCoord(8, 3), GridCoord(8, 4), GridCoord(8, 5),
        // Top of Blue arm going RIGHT (31..36)
        GridCoord(9, 6), GridCoord(10, 6), GridCoord(11, 6), GridCoord(12, 6), GridCoord(13, 6), GridCoord(14, 6),
        // Blue arm right edge going DOWN (37..38)
        GridCoord(14, 7), GridCoord(14, 8),
        // Bottom of Blue arm going LEFT (39..43)
        GridCoord(13, 8), GridCoord(12, 8), GridCoord(11, 8), GridCoord(10, 8), GridCoord(9, 8),
        // Right of Red arm going DOWN (44..49)
        GridCoord(8, 9), GridCoord(8, 10), GridCoord(8, 11), GridCoord(8, 12), GridCoord(8, 13), GridCoord(8, 14),
        // Red arm bottom edge going LEFT (50..51)
        GridCoord(7, 14), GridCoord(6, 14)
    )

    // 4 Start squares + 4 Star squares = 8 Safe Zones
    val SAFE_TRACK_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val STAR_TRACK_INDICES: Set<Int> = setOf(8, 21, 34, 47)
    val START_TRACK_INDICES: Map<Int, Int> = mapOf(
        0 to 0,   // Red
        1 to 13,  // Green
        2 to 26,  // Yellow
        3 to 39   // Blue
    )

    // Home stretch columns (steps 51..55) per color index
    val HOME_COLUMNS: Map<Int, List<GridCoord>> = mapOf(
        0 to listOf(GridCoord(7, 13), GridCoord(7, 12), GridCoord(7, 11), GridCoord(7, 10), GridCoord(7, 9)),
        1 to listOf(GridCoord(1, 7), GridCoord(2, 7), GridCoord(3, 7), GridCoord(4, 7), GridCoord(5, 7)),
        2 to listOf(GridCoord(7, 1), GridCoord(7, 2), GridCoord(7, 3), GridCoord(7, 4), GridCoord(7, 5)),
        3 to listOf(GridCoord(13, 7), GridCoord(12, 7), GridCoord(11, 7), GridCoord(10, 7), GridCoord(9, 7))
    )

    // Fractional coordinates inside 15x15 grid for each color's 4 yard token slots
    val YARD_SLOTS: Map<Int, List<Pair<Float, Float>>> = mapOf(
        0 to listOf(2.0f to 11.0f, 4.0f to 11.0f, 2.0f to 13.0f, 4.0f to 13.0f), // Red bottom-left
        1 to listOf(2.0f to 2.0f, 4.0f to 2.0f, 2.0f to 4.0f, 4.0f to 4.0f),     // Green top-left
        2 to listOf(11.0f to 2.0f, 13.0f to 2.0f, 11.0f to 4.0f, 13.0f to 4.0f), // Yellow top-right
        3 to listOf(11.0f to 11.0f, 13.0f to 11.0f, 11.0f to 13.0f, 13.0f to 13.0f) // Blue bottom-right
    )

    // Slight center offset for finished tokens inside the 3x3 center triangle
    val HOME_TRIANGLE_CENTER: Map<Int, Pair<Float, Float>> = mapOf(
        0 to (7.5f to 8.45f), // Red bottom triangle
        1 to (6.55f to 7.5f), // Green left triangle
        2 to (7.5f to 6.55f), // Yellow top triangle
        3 to (8.45f to 7.5f)  // Blue right triangle
    )

    fun toGlobalTrackIndex(colorIndex: Int, relativeStep: Int): Int? {
        if (relativeStep < 0 || relativeStep > TRACK_END) return null
        val start = START_TRACK_INDICES[colorIndex] ?: return null
        return (start + relativeStep) % 52
    }

    fun isSafeGlobalIndex(globalIndex: Int): Boolean = globalIndex in SAFE_TRACK_INDICES

    /**
     * Returns center coordinate in cell units (0f..15f) for drawing a token.
     */
    fun getTokenBoardCenter(colorIndex: Int, tokenIdx: Int, relativeStep: Int): Pair<Float, Float> {
        return when {
            relativeStep == YARD -> YARD_SLOTS[colorIndex]?.get(tokenIdx) ?: (2f to 11f)
            relativeStep in 0..TRACK_END -> {
                val g = toGlobalTrackIndex(colorIndex, relativeStep) ?: 0
                val cell = MAIN_TRACK[g]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            relativeStep in HOME_COLUMN_START until HOME -> {
                val colList = HOME_COLUMNS[colorIndex] ?: return 7.5f to 7.5f
                val cell = colList[relativeStep - HOME_COLUMN_START]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            else -> {
                val base = HOME_TRIANGLE_CENTER[colorIndex] ?: (7.5f to 7.5f)
                val jitterX = when (tokenIdx) { 0 -> -0.18f; 1 -> 0.18f; 2 -> -0.18f; else -> 0.18f }
                val jitterY = when (tokenIdx) { 0 -> -0.12f; 1 -> -0.12f; 2 -> 0.12f; else -> 0.12f }
                (base.first + jitterX) to (base.second + jitterY)
            }
        }
    }

    fun getActiveColors(playerCount: Int, variant: GameVariant): List<Int> {
        if (variant == GameVariant.TEAM_UP) return listOf(0, 1, 2, 3)
        return when (playerCount) {
            2 -> listOf(0, 2)       // Opposite corners: Red vs Yellow (classic Ludo King 2P)
            3 -> listOf(0, 1, 2)    // Red, Green, Yellow
            else -> listOf(0, 1, 2, 3)
        }
    }

    fun isTeammate(colorA: Int, colorB: Int, variant: GameVariant): Boolean {
        if (colorA == colorB) return true
        if (variant != GameVariant.TEAM_UP) return false
        return (colorA % 2) == (colorB % 2) // Red(0)+Yellow(2) vs Green(1)+Blue(3)
    }

    /**
     * Returns list of token indices (0..3) that the player can legally move for the given diceValue.
     */
    fun getLegalMoves(
        positions: List<Int>,
        colorIndex: Int,
        diceValue: Int,
        variant: GameVariant,
        hasCaptured: Boolean
    ): List<Int> {
        val baseIdx = colorIndex * TOKENS_PER_PLAYER
        val legal = mutableListOf<Int>()
        for (t in 0 until TOKENS_PER_PLAYER) {
            val pos = positions.getOrElse(baseIdx + t) { YARD }
            when {
                pos == HOME -> Unit
                pos == YARD -> {
                    if (diceValue == 6) legal.add(t)
                }
                else -> {
                    val target = pos + diceValue
                    if (target <= HOME) {
                        // In Master mode, player must capture at least once to enter home column
                        if (variant.requiresCapture && !hasCaptured && target >= HOME_COLUMN_START) {
                            continue
                        }
                        legal.add(t)
                    }
                }
            }
        }
        return legal
    }

    data class MoveOutcome(
        val newPositions: List<Int>,
        val capturedTokens: List<Pair<Int, Int>>, // (opponentColor, tokenIdx)
        val reachedHome: Boolean,
        val exitedYard: Boolean,
        val grantsExtraTurn: Boolean
    )

    fun applyMove(
        positions: List<Int>,
        colorIndex: Int,
        tokenIdx: Int,
        diceValue: Int,
        variant: GameVariant,
        activeColors: List<Int>
    ): MoveOutcome {
        val updated = positions.toMutableList()
        while (updated.size < 16) updated.add(YARD)
        val idx = colorIndex * TOKENS_PER_PLAYER + tokenIdx
        val oldPos = updated[idx]

        val newPos = if (oldPos == YARD) 0 else oldPos + diceValue
        updated[idx] = newPos

        val captured = mutableListOf<Pair<Int, Int>>()
        if (newPos in 0..TRACK_END) {
            val destGlobal = toGlobalTrackIndex(colorIndex, newPos)
            if (destGlobal != null && !isSafeGlobalIndex(destGlobal)) {
                for (oppColor in activeColors) {
                    if (isTeammate(colorIndex, oppColor, variant)) continue
                    for (ot in 0 until TOKENS_PER_PLAYER) {
                        val oIdx = oppColor * TOKENS_PER_PLAYER + ot
                        val oPos = updated[oIdx]
                        if (oPos in 0..TRACK_END && toGlobalTrackIndex(oppColor, oPos) == destGlobal) {
                            updated[oIdx] = YARD
                            captured.add(oppColor to ot)
                        }
                    }
                }
            }
        }

        val reachedHome = newPos == HOME
        val exitedYard = oldPos == YARD && newPos == 0
        val grantsExtraTurn = diceValue == 6 || captured.isNotEmpty() || reachedHome

        return MoveOutcome(
            newPositions = updated,
            capturedTokens = captured,
            reachedHome = reachedHome,
            exitedYard = exitedYard,
            grantsExtraTurn = grantsExtraTurn
        )
    }

    fun countFinished(positions: List<Int>, colorIndex: Int): Int {
        val base = colorIndex * TOKENS_PER_PLAYER
        return (0 until TOKENS_PER_PLAYER).count { positions.getOrElse(base + it) { YARD } == HOME }
    }

    fun hasPlayerWon(positions: List<Int>, colorIndex: Int, variant: GameVariant): Boolean {
        return countFinished(positions, colorIndex) >= variant.tokensToWin
    }

    fun hasTeamWon(positions: List<Int>, teamParity: Int): Boolean {
        val colors = if (teamParity == 0) listOf(0, 2) else listOf(1, 3)
        return colors.all { countFinished(positions, it) >= TOKENS_PER_PLAYER }
    }

    /**
     * Smart Computer AI move selector.
     * Prioritizes: Capture > Reach Home > Exit Yard > Move onto Safe Zone > Escape Danger > Advance Furthest.
     */
    fun chooseBestAiMove(
        positions: List<Int>,
        colorIndex: Int,
        diceValue: Int,
        legalTokens: List<Int>,
        variant: GameVariant,
        activeColors: List<Int>
    ): Int {
        if (legalTokens.isEmpty()) return -1
        if (legalTokens.size == 1) return legalTokens.first()

        var bestToken = legalTokens.first()
        var bestScore = Int.MIN_VALUE

        for (t in legalTokens) {
            val pos = positions[colorIndex * TOKENS_PER_PLAYER + t]
            val target = if (pos == YARD) 0 else pos + diceValue
            var score = 0

            val sim = applyMove(positions, colorIndex, t, diceValue, variant, activeColors)
            if (sim.capturedTokens.isNotEmpty()) score += 500 + sim.capturedTokens.size * 150
            if (sim.reachedHome) score += 420
            if (sim.exitedYard) score += 260
            if (target in HOME_COLUMN_START until HOME) score += 180

            // Reward landing on safe squares
            if (target in 0..TRACK_END) {
                val destGlobal = toGlobalTrackIndex(colorIndex, target) ?: 0
                if (isSafeGlobalIndex(destGlobal)) score += 130
                // Check if destination is under immediate attack (within 1..6 steps behind)
                if (!isSafeGlobalIndex(destGlobal) && isThreatened(positions, colorIndex, destGlobal, variant, activeColors)) {
                    score -= 110
                }
            }

            // Reward escaping immediate threat
            if (pos in 0..TRACK_END) {
                val curGlobal = toGlobalTrackIndex(colorIndex, pos) ?: 0
                if (!isSafeGlobalIndex(curGlobal) && isThreatened(positions, colorIndex, curGlobal, variant, activeColors)) {
                    score += 140
                }
            }

            // Slight preference for advancing the token closer to home
            score += target.coerceAtLeast(0) * 2
            score += Random.nextInt(0, 12)

            if (score > bestScore) {
                bestScore = score
                bestToken = t
            }
        }
        return bestToken
    }

    private fun isThreatened(
        positions: List<Int>,
        myColor: Int,
        globalIndex: Int,
        variant: GameVariant,
        activeColors: List<Int>
    ): Boolean {
        for (opp in activeColors) {
            if (isTeammate(myColor, opp, variant)) continue
            for (ot in 0 until TOKENS_PER_PLAYER) {
                val oPos = positions.getOrElse(opp * TOKENS_PER_PLAYER + ot) { YARD }
                if (oPos in 0..TRACK_END) {
                    val oGlobal = toGlobalTrackIndex(opp, oPos) ?: continue
                    val dist = (globalIndex - oGlobal + 52) % 52
                    if (dist in 1..6) return true
                }
            }
        }
        return false
    }

    /**
     * Generates a 6-character uppercase room code without confusing chars (O/0, I/1).
     */
    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    fun getColorDisplayName(colorIndex: Int): String = PlayerColor.fromIndex(colorIndex).label
}
