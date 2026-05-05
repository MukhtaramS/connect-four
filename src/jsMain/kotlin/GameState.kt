import kotlinx.browser.localStorage

enum class Player { ONE, TWO }

enum class GameStatus { IN_PROGRESS, WIN, DRAW }

data class Cell(val player: Player?)

data class GameState(
    val config: GameConfig,
    val board: List<List<Cell>>,       // board[row][col], row 0 = top
    val currentPlayer: Player,
    val status: GameStatus,
    val winner: Player?,
    val winningCells: Set<Pair<Int, Int>>,
) {
    companion object {
        fun initial(config: GameConfig): GameState = GameState(
            config = config,
            board = List(config.rows) { List(config.cols) { Cell(null) } },
            currentPlayer = Player.ONE,
            status = GameStatus.IN_PROGRESS,
            winner = null,
            winningCells = emptySet(),
        )
    }
}

// Returns the row index where a piece lands in the given column, or null if full.
fun GameState.gravityRow(col: Int): Int? {
    for (row in config.rows - 1 downTo 0) {
        if (board[row][col].player == null) return row
    }
    return null
}

// Drops a piece for currentPlayer into col. Returns the new state (unchanged if invalid).
fun GameState.drop(col: Int): GameState {
    if (status != GameStatus.IN_PROGRESS) return this
    val row = gravityRow(col) ?: return this

    val newBoard = board.mapIndexed { r, rowCells ->
        rowCells.mapIndexed { c, cell ->
            if (r == row && c == col) Cell(currentPlayer) else cell
        }
    }

    val winCells = findWin(newBoard, row, col, config)
    return if (winCells != null) {
        copy(board = newBoard, status = GameStatus.WIN, winner = currentPlayer, winningCells = winCells)
    } else if (newBoard.all { r -> r.all { it.player != null } }) {
        copy(board = newBoard, status = GameStatus.DRAW, winner = null, winningCells = emptySet())
    } else {
        copy(
            board = newBoard,
            currentPlayer = if (currentPlayer == Player.ONE) Player.TWO else Player.ONE,
            winningCells = emptySet(),
        )
    }
}

private fun findWin(
    board: List<List<Cell>>,
    lastRow: Int,
    lastCol: Int,
    config: GameConfig,
): Set<Pair<Int, Int>>? {
    val player = board[lastRow][lastCol].player ?: return null
    val directions = listOf(
        0 to 1,   // horizontal
        1 to 0,   // vertical
        1 to 1,   // diagonal ↘
        1 to -1,  // diagonal ↙
    )
    for ((dr, dc) in directions) {
        val cells = mutableListOf(lastRow to lastCol)
        // Extend in positive direction
        var r = lastRow + dr; var c = lastCol + dc
        while (r in 0 until config.rows && c in 0 until config.cols && board[r][c].player == player) {
            cells += r to c; r += dr; c += dc
        }
        // Extend in negative direction
        r = lastRow - dr; c = lastCol - dc
        while (r in 0 until config.rows && c in 0 until config.cols && board[r][c].player == player) {
            cells += r to c; r -= dr; c -= dc
        }
        if (cells.size >= config.winLength) return cells.toSet()
    }
    return null
}

// --- LocalStorage persistence ---

private const val STORAGE_KEY = "connect_four_state"

fun GameState.save() {
    val rows = board.joinToString("|") { row ->
        row.joinToString(",") { cell ->
            when (cell.player) { Player.ONE -> "1"; Player.TWO -> "2"; null -> "0" }
        }
    }
    val statusStr = when (status) { GameStatus.WIN -> "WIN"; GameStatus.DRAW -> "DRAW"; else -> "IN_PROGRESS" }
    val winnerStr = when (winner) { Player.ONE -> "1"; Player.TWO -> "2"; null -> "0" }
    val winCellsStr = winningCells.joinToString(";") { "${it.first}:${it.second}" }
    val currentStr = if (currentPlayer == Player.ONE) "1" else "2"
    val value = "${config.cols},${config.rows},${config.winLength}|$rows|$currentStr|$statusStr|$winnerStr|$winCellsStr"
    localStorage.setItem(STORAGE_KEY, value)
}

fun loadSavedState(): GameState? {
    return try {
        val raw = localStorage.getItem(STORAGE_KEY) ?: return null
        val parts = raw.split("|")
        if (parts.size < 6) return null

        val configParts = parts[0].split(",")
        val config = GameConfig(
            cols = configParts[0].toInt(),
            rows = configParts[1].toInt(),
            winLength = configParts[2].toInt(),
        )
        val board = parts[1].split("|").map { rowStr ->
            rowStr.split(",").map { v ->
                Cell(when (v) { "1" -> Player.ONE; "2" -> Player.TWO; else -> null })
            }
        }
        val currentPlayer = if (parts[2] == "1") Player.ONE else Player.TWO
        val status = when (parts[3]) { "WIN" -> GameStatus.WIN; "DRAW" -> GameStatus.DRAW; else -> GameStatus.IN_PROGRESS }
        val winner = when (parts[4]) { "1" -> Player.ONE; "2" -> Player.TWO; else -> null }
        val winCells = if (parts[5].isBlank()) emptySet() else parts[5].split(";").map {
            val (r, c) = it.split(":"); r.toInt() to c.toInt()
        }.toSet()

        GameState(config, board, currentPlayer, status, winner, winCells)
    } catch (_: Exception) {
        null
    }
}

fun clearSavedState() {
    localStorage.removeItem(STORAGE_KEY)
}
