data class GameConfig(
    val cols: Int = 7,
    val rows: Int = 6,
    val winLength: Int = 4,
) {
    init {
        require(cols in 4..15) { "Columns must be between 4 and 15" }
        require(rows in 4..15) { "Rows must be between 4 and 15" }
        require(winLength in 2..10) { "Win length must be between 2 and 10" }
        require(winLength <= maxOf(cols, rows)) { "Win length cannot exceed board dimensions" }
    }
}
