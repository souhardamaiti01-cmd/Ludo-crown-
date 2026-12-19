package com.example.game

/**
 * Classic 10x10 Snakes & Ladders engine with boustrophedon (zig-zag) grid coordinates.
 */
object SnakesEngine {
    const val BOARD_SIZE = 10
    const val WIN_CELL = 100

    // Classic balanced Ladders (bottom -> top)
    val LADDERS: Map<Int, Int> = mapOf(
        4 to 25,
        13 to 46,
        33 to 49,
        42 to 63,
        50 to 69,
        62 to 81,
        74 to 92
    )

    // Classic thrilling Snakes (head -> tail)
    val SNAKES: Map<Int, Int> = mapOf(
        27 to 5,
        40 to 3,
        43 to 18,
        54 to 31,
        66 to 45,
        76 to 58,
        89 to 53,
        99 to 41
    )

    /**
     * Returns fractional center (col + 0.5f, row + 0.5f) in a 10x10 grid where
     * row 9 is bottom (cells 1..10 left-to-right) and row 0 is top (cells 91..100 right-to-left).
     */
    fun getCellCenter(cellNumber: Int): Pair<Float, Float> {
        val c = cellNumber.coerceIn(1, 100) - 1
        val rowFromBottom = c / BOARD_SIZE
        val colInRow = c % BOARD_SIZE
        val col = if (rowFromBottom % 2 == 0) colInRow else (BOARD_SIZE - 1 - colInRow)
        val row = (BOARD_SIZE - 1) - rowFromBottom
        return (col + 0.5f) to (row + 0.5f)
    }

    fun getCellNumber(col: Int, row: Int): Int {
        val rowFromBottom = (BOARD_SIZE - 1) - row
        val colInRow = if (rowFromBottom % 2 == 0) col else (BOARD_SIZE - 1 - col)
        return rowFromBottom * BOARD_SIZE + colInRow + 1
    }

    data class SnakesMoveResult(
        val landedCell: Int,
        val finalCell: Int,
        val climbedLadder: Boolean,
        val bittenBySnake: Boolean,
        val won: Boolean,
        val stayedPut: Boolean
    )

    fun evaluateMove(currentCell: Int, diceValue: Int): SnakesMoveResult {
        if (currentCell == 0) {
            val landed = diceValue
            val ladder = LADDERS[landed]
            val snake = SNAKES[landed]
            return SnakesMoveResult(
                landedCell = landed,
                finalCell = ladder ?: snake ?: landed,
                climbedLadder = ladder != null,
                bittenBySnake = snake != null,
                won = false,
                stayedPut = false
            )
        }
        val target = currentCell + diceValue
        if (target > WIN_CELL) {
            return SnakesMoveResult(
                landedCell = currentCell,
                finalCell = currentCell,
                climbedLadder = false,
                bittenBySnake = false,
                won = false,
                stayedPut = true
            )
        }
        val ladder = LADDERS[target]
        val snake = SNAKES[target]
        val finalCell = ladder ?: snake ?: target
        return SnakesMoveResult(
            landedCell = target,
            finalCell = finalCell,
            climbedLadder = ladder != null,
            bittenBySnake = snake != null,
            won = finalCell == WIN_CELL,
            stayedPut = false
        )
    }
}
