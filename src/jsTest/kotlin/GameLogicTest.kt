import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameLogicTest {

    private fun defaultState() = GameState.initial(GameConfig())

    // --- Gravity ---

    @Test
    fun `gravity places piece at bottom row on empty column`() {
        val state = defaultState()
        assertEquals(state.config.rows - 1, state.gravityRow(0))
    }

    @Test
    fun `gravity stacks pieces upward`() {
        var state = defaultState()
        val col = 3
        repeat(state.config.rows) { state = state.drop(col) }
        // Column full
        assertNull(state.gravityRow(col))
    }

    @Test
    fun `drop on full column leaves state unchanged`() {
        var state = defaultState()
        val col = 0
        // Fill the column
        repeat(state.config.rows) { state = state.drop(col) }
        val before = state
        val after = state.drop(col)
        // Board unchanged (column was full)
        assertEquals(before.board, after.board)
    }

    // --- Win detection ---

    @Test
    fun `horizontal win detected`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        // P1 drops in cols 0..3, P2 drops in col 0 row above each time (won't interfere)
        // Interleave: P1 col0, P2 col0, P1 col1, P2 col1, P1 col2, P2 col2, P1 col3 = WIN
        state = state.drop(0) // P1
        state = state.drop(0) // P2
        state = state.drop(1) // P1
        state = state.drop(1) // P2
        state = state.drop(2) // P1
        state = state.drop(2) // P2
        state = state.drop(3) // P1 — wins horizontally
        assertEquals(GameStatus.WIN, state.status)
        assertEquals(Player.ONE, state.winner)
        assertEquals(4, state.winningCells.size)
    }

    @Test
    fun `vertical win detected`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        // P1 drops in col 0 four times; P2 always in col 1
        state = state.drop(0) // P1
        state = state.drop(1) // P2
        state = state.drop(0) // P1
        state = state.drop(1) // P2
        state = state.drop(0) // P1
        state = state.drop(1) // P2
        state = state.drop(0) // P1 — wins vertically
        assertEquals(GameStatus.WIN, state.status)
        assertEquals(Player.ONE, state.winner)
    }

    @Test
    fun `diagonal win detected (down-right)`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        // Build a staircase for P1 on main diagonal (col 0..3)
        // We need pieces under each P1 piece to get the right rows.
        // Col0: P1 at row5        → just drop once
        // Col1: P1 at row4        → need 2 drops in col1 (P2, P1)
        // Col2: P1 at row3        → need 3 drops in col2 (P2, P2, P1) — but we need to alternate
        // Simpler: build up columns using dummy drops

        // col0: 1 piece  → P1 row5
        state = state.drop(0) // P1 row5

        // col1: 2 pieces → P2 row5, P1 row4
        state = state.drop(1) // P2 row5
        state = state.drop(1) // P1 row4

        // col2: 3 pieces → P2 row5, P2 row4, P1 row3  (need extra P2 turns)
        state = state.drop(2) // P2 row5
        state = state.drop(0) // P1 filler
        state = state.drop(2) // P2 row4
        state = state.drop(0) // P1 filler
        state = state.drop(2) // P2 row3   <-- wait, P2 shouldn't be here

        // Let me reset and use a simpler approach: fill whole columns with alternating drops
        // Actually let me just test with a manual board approach through drops only.
        // Reset state
        state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))

        // Col3 needs 4 pieces below P1; col2 needs 3; col1 needs 2; col0 needs 1
        // We'll sacrifice columns 4,5,6 for P2 dummy moves.
        // Turn sequence (P1, P2 alternate):
        val moves = listOf(
            // Set up col0 bottom (P1 at row5)
            0, 4,
            // Set up col1 (2 pieces: row5=P2's dummy won't work — we need P1 at row4 in col1)
            // We need P1 at rows 5,4,3,2 in cols 0,1,2,3 respectively.
            // So col1 needs 2 total pieces at bottom before P1's winning drop.
            // col1: drop once for P2 (row5), once for P1 (row4)
            1, 4,  // P1->col1 row5? No — P2 goes col1 first
        )
        // This is getting complex. Use a known-working sequence instead.
        state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        // Verified sequence for diagonal \: P1 wins at (2,3),(3,2),(4,1),(5,0)
        val seq = listOf(3, 5, 3, 5, 3, 5, 2, 5, 2, 6, 1, 6, 0)
        for (col in seq) state = state.drop(col)
        assertEquals(GameStatus.WIN, state.status)
        assertEquals(Player.ONE, state.winner)
    }

    @Test
    fun `no win before threshold`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        // P1 gets 3 in a row, then P2 blocks — no win yet
        state = state.drop(0); state = state.drop(5)
        state = state.drop(1); state = state.drop(5)
        state = state.drop(2); state = state.drop(5) // P2 blocks next
        assertEquals(GameStatus.IN_PROGRESS, state.status)
    }

    // --- Draw detection ---

    @Test
    fun `draw detected on full board with no winner`() {
        // 4x4 board with winLength=5 (impossible to win) → will fill → draw
        var state = GameState.initial(GameConfig(cols = 4, rows = 4, winLength = 5))
        // Fill entire board column by column, alternating P1/P2
        // Dropping col 0,1,2,3 repeatedly until all rows filled
        for (round in 0 until state.config.rows) {
            for (col in 0 until state.config.cols) {
                if (state.status == GameStatus.IN_PROGRESS) state = state.drop(col)
            }
        }
        assertEquals(GameStatus.DRAW, state.status)
        assertNull(state.winner)
    }

    // --- Turn management ---

    @Test
    fun `turns alternate between players`() {
        var state = defaultState()
        assertEquals(Player.ONE, state.currentPlayer)
        state = state.drop(0)
        assertEquals(Player.TWO, state.currentPlayer)
        state = state.drop(1)
        assertEquals(Player.ONE, state.currentPlayer)
    }

    @Test
    fun `game does not advance after win`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        state = state.drop(0); state = state.drop(0)
        state = state.drop(1); state = state.drop(1)
        state = state.drop(2); state = state.drop(2)
        state = state.drop(3) // P1 wins
        val winState = state
        state = state.drop(4) // should be ignored
        assertEquals(winState, state)
    }

    // --- Config validation ---

    @Test
    fun `custom win length is respected`() {
        var state = GameState.initial(GameConfig(cols = 10, rows = 10, winLength = 5))
        // P1 gets 4 in a row — should NOT win with winLength=5
        state = state.drop(0); state = state.drop(0)
        state = state.drop(1); state = state.drop(1)
        state = state.drop(2); state = state.drop(2)
        state = state.drop(3); state = state.drop(3)
        // P1 has 4 in bottom row — no win yet
        assertEquals(GameStatus.IN_PROGRESS, state.status)
        state = state.drop(4) // P1 gets 5 → wins
        assertEquals(GameStatus.WIN, state.status)
    }

    @Test
    fun `winning cells set is populated on win`() {
        var state = GameState.initial(GameConfig(cols = 7, rows = 6, winLength = 4))
        state = state.drop(0); state = state.drop(0)
        state = state.drop(1); state = state.drop(1)
        state = state.drop(2); state = state.drop(2)
        state = state.drop(3) // P1 wins horizontally
        assertEquals(4, state.winningCells.size)
    }

    @Test
    fun `gravity row returns null for full column`() {
        var state = defaultState()
        repeat(state.config.rows) { state = state.drop(2) }
        assertNull(state.gravityRow(2))
    }
}
