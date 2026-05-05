import androidx.compose.runtime.*
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

@Composable
fun App() {
    var gameState by remember {
        mutableStateOf(loadSavedState() ?: GameState.initial(GameConfig()))
    }
    var configCols by remember { mutableStateOf(gameState.config.cols.toString()) }
    var configRows by remember { mutableStateOf(gameState.config.rows.toString()) }
    var configWin by remember { mutableStateOf(gameState.config.winLength.toString()) }
    var configError by remember { mutableStateOf("") }
    // Track last dropped column for fall animation
    var lastDropCol by remember { mutableStateOf<Int?>(null) }
    var lastDropRow by remember { mutableStateOf<Int?>(null) }

    fun applyNewConfig() {
        val cols = configCols.toIntOrNull()
        val rows = configRows.toIntOrNull()
        val win = configWin.toIntOrNull()
        if (cols == null || rows == null || win == null) {
            configError = "All values must be numbers."
            return
        }
        try {
            val cfg = GameConfig(cols = cols, rows = rows, winLength = win)
            clearSavedState()
            gameState = GameState.initial(cfg)
            configError = ""
            lastDropCol = null
            lastDropRow = null
        } catch (e: IllegalArgumentException) {
            configError = e.message ?: "Invalid configuration."
        }
    }

    fun onColumnClick(col: Int) {
        if (gameState.status != GameStatus.IN_PROGRESS) return
        val row = gameState.gravityRow(col) ?: return
        lastDropCol = col
        lastDropRow = row
        val next = gameState.drop(col)
        gameState = next
        next.save()
    }

    fun onRestart() {
        clearSavedState()
        gameState = GameState.initial(gameState.config)
        lastDropCol = null
        lastDropRow = null
    }

    Style(AppStyles)

    Div({ classes("app") }) {
        Header()
        ConfigPanel(
            cols = configCols,
            rows = configRows,
            win = configWin,
            error = configError,
            onColsChange = { configCols = it },
            onRowsChange = { configRows = it },
            onWinChange = { configWin = it },
            onApply = { applyNewConfig() },
        )
        StatusBar(gameState)
        Board(gameState, lastDropCol, lastDropRow, ::onColumnClick)
        Button(
            attrs = {
                classes("restart-btn")
                onClick { onRestart() }
            }
        ) { Text("Restart") }
    }
}

@Composable
private fun Header() {
    H1({ classes("title") }) { Text("Connect Four") }
}

@Composable
private fun ConfigPanel(
    cols: String,
    rows: String,
    win: String,
    error: String,
    onColsChange: (String) -> Unit,
    onRowsChange: (String) -> Unit,
    onWinChange: (String) -> Unit,
    onApply: () -> Unit,
) {
    Div({ classes("config-panel") }) {
        ConfigField("Columns (4–15)", cols, onColsChange)
        ConfigField("Rows (4–15)", rows, onRowsChange)
        ConfigField("Win length (2–10)", win, onWinChange)
        Button(attrs = {
            classes("apply-btn")
            onClick { onApply() }
        }) { Text("Apply & Restart") }
        if (error.isNotEmpty()) {
            Span({ classes("config-error") }) { Text(error) }
        }
    }
}

@Composable
private fun ConfigField(label: String, value: String, onChange: (String) -> Unit) {
    Label {
        Text(label)
        Input(type = org.jetbrains.compose.web.attributes.InputType.Number) {
            classes("config-input")
            value(value)
            onInput { onChange(it.value) }
        }
    }
}

@Composable
private fun StatusBar(state: GameState) {
    val message = when (state.status) {
        GameStatus.WIN -> {
            val name = if (state.winner == Player.ONE) "Player 1" else "Player 2"
            "$name wins! 🎉"
        }
        GameStatus.DRAW -> "It's a draw!"
        GameStatus.IN_PROGRESS -> {
            val name = if (state.currentPlayer == Player.ONE) "Player 1" else "Player 2"
            "$name's turn"
        }
    }
    val cssClass = when {
        state.status == GameStatus.WIN && state.winner == Player.ONE -> "status status-p1-win"
        state.status == GameStatus.WIN && state.winner == Player.TWO -> "status status-p2-win"
        state.status == GameStatus.DRAW -> "status status-draw"
        state.currentPlayer == Player.ONE -> "status status-p1"
        else -> "status status-p2"
    }
    Div({ classes(*cssClass.split(" ").toTypedArray()) }) { Text(message) }
}

@Composable
private fun Board(
    state: GameState,
    lastDropCol: Int?,
    lastDropRow: Int?,
    onColumnClick: (Int) -> Unit,
) {
    Div({ classes("board") }) {
        // Column click targets (hover indicators)
        Div({ classes("col-targets") }) {
            for (col in 0 until state.config.cols) {
                Div({
                    classes("col-target")
                    if (state.status == GameStatus.IN_PROGRESS && state.gravityRow(col) != null) {
                        classes("col-target--active")
                        onClick { onColumnClick(col) }
                    }
                    style {
                        property("--cols", state.config.cols.toString())
                    }
                }) {}
            }
        }
        // Grid of cells
        Div({
            classes("grid")
            style {
                property("--cols", state.config.cols.toString())
                property("--rows", state.config.rows.toString())
            }
        }) {
            for (row in 0 until state.config.rows) {
                for (col in 0 until state.config.cols) {
                    val cell = state.board[row][col]
                    val isWinCell = (row to col) in state.winningCells
                    val isAnimated = col == lastDropCol && row == lastDropRow

                    val cellClass = buildList {
                        add("cell")
                        when (cell.player) {
                            Player.ONE -> add("cell--p1")
                            Player.TWO -> add("cell--p2")
                            null -> Unit
                        }
                        if (isWinCell) add("cell--win")
                        if (isAnimated) add("cell--drop")
                    }.joinToString(" ")

                    Div({
                        classes(*cellClass.split(" ").toTypedArray())
                        style { property("--drop-rows", row.toString()) }
                    }) {}
                }
            }
        }
    }
}

object AppStyles : StyleSheet() {
    init {
        // Reset & base
        "*, *::before, *::after" style {
            property("box-sizing", "border-box")
            property("margin", "0")
            property("padding", "0")
        }
        "body" style {
            backgroundColor(Color("#0f172a"))
            color(Color("#f1f5f9"))
            fontFamily("system-ui", "sans-serif")
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            alignItems(AlignItems.Center)
            minHeight(100.vh)
            padding(16.px)
        }
        ".app" style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            alignItems(AlignItems.Center)
            gap(16.px)
            width(100.percent)
            maxWidth(900.px)
        }
        ".title" style {
            fontSize(2.cssRem)
            fontWeight("bold")
            color(Color("#60a5fa"))
            letterSpacing(2.px)
            marginTop(24.px)
        }

        // Config panel
        ".config-panel" style {
            display(DisplayStyle.Flex)
            flexWrap(FlexWrap.Wrap)
            gap(12.px)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            backgroundColor(Color("#1e293b"))
            padding(12.px, 20.px)
            borderRadius(12.px)
            width(100.percent)
            maxWidth(700.px)
        }
        ".config-panel label" style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            gap(4.px)
            fontSize(0.8.cssRem)
            color(Color("#94a3b8"))
        }
        ".config-input" style {
            width(70.px)
            padding(4.px, 8.px)
            borderRadius(6.px)
            border(1.px, LineStyle.Solid, Color("#334155"))
            backgroundColor(Color("#0f172a"))
            color(Color("#f1f5f9"))
            fontSize(0.9.cssRem)
            textAlign("center")
        }
        ".apply-btn" style {
            padding(8.px, 16.px)
            borderRadius(8.px)
            border(0.px, LineStyle.None, Color.transparent)
            backgroundColor(Color("#3b82f6"))
            color(Color("white"))
            fontWeight("600")
            cursor("pointer")
            fontSize(0.85.cssRem)
            property("transition", "background 0.2s")
        }
        ".config-error" style {
            color(Color("#f87171"))
            fontSize(0.8.cssRem)
        }

        // Status bar
        ".status" style {
            fontSize(1.2.cssRem)
            fontWeight("600")
            padding(10.px, 28.px)
            borderRadius(50.px)
            property("transition", "background 0.3s, color 0.3s")
        }
        ".status-p1" style { backgroundColor(Color("#1e3a5f")); color(Color("#93c5fd")) }
        ".status-p2" style { backgroundColor(Color("#4c1d1d")); color(Color("#fca5a5")) }
        ".status-p1-win" style { backgroundColor(Color("#1d4ed8")); color(Color("white")) }
        ".status-p2-win" style { backgroundColor(Color("#b91c1c")); color(Color("white")) }
        ".status-draw" style { backgroundColor(Color("#374151")); color(Color("#d1d5db")) }

        // Board
        ".board" style {
            position(Position.Relative)
            userSelect("none")
        }
        ".col-targets" style {
            position(Position.Absolute)
            top(0.px); left(0.px); right(0.px); bottom(0.px)
            display(DisplayStyle.Grid)
            property("grid-template-columns", "repeat(var(--cols), 1fr)")
            zIndex(10)
        }
        ".col-target" style {
            cursor("default")
            borderRadius(4.px)
            property("transition", "background 0.15s")
        }
        ".col-target--active" style {
            cursor("pointer")
        }
        ".col-target--active:hover" style {
            backgroundColor(Color("rgba(255,255,255,0.05)"))
        }

        ".grid" style {
            display(DisplayStyle.Grid)
            property("grid-template-columns", "repeat(var(--cols), 1fr)")
            property("grid-template-rows", "repeat(var(--rows), 1fr)")
            gap(6.px)
            backgroundColor(Color("#1e40af"))
            padding(10.px)
            borderRadius(16.px)
            property("box-shadow", "0 8px 32px rgba(0,0,0,0.5)")
        }

        // Cells
        ".cell" style {
            width(clamp(32.px, 7.vw, 64.px))
            height(clamp(32.px, 7.vw, 64.px))
            borderRadius(50.percent)
            backgroundColor(Color("#0f172a"))
            property("transition", "background 0.15s")
        }
        ".cell--p1" style { backgroundColor(Color("#ef4444")) }
        ".cell--p2" style { backgroundColor(Color("#facc15")) }
        ".cell--win" style {
            property("box-shadow", "0 0 0 3px white, 0 0 12px 4px rgba(255,255,255,0.5)")
        }

        // Drop animation
        "@keyframes drop" style {
            property("from", "transform: translateY(calc(-1 * var(--drop-rows) * (clamp(32px, 7vw, 64px) + 6px) - 80px)); opacity: 0.6;")
            property("to", "transform: translateY(0); opacity: 1;")
        }
        ".cell--drop" style {
            property("animation", "drop 0.35s cubic-bezier(0.23, 1, 0.32, 1) forwards")
        }

        // Restart button
        ".restart-btn" style {
            padding(10.px, 32.px)
            borderRadius(10.px)
            border(0.px, LineStyle.None, Color.transparent)
            backgroundColor(Color("#334155"))
            color(Color("#f1f5f9"))
            fontWeight("600")
            fontSize(1.cssRem)
            cursor("pointer")
            property("transition", "background 0.2s")
        }
        ".restart-btn:hover" style {
            backgroundColor(Color("#475569"))
        }

        // Mobile responsiveness
        "@media (max-width: 480px)" style {
            ".title" style { fontSize(1.4.cssRem) }
            ".grid" style { gap(4.px); padding(7.px) }
            ".status" style { fontSize(1.cssRem); padding(8.px, 18.px) }
        }
    }
}

// CSS helpers not in stdlib
private fun StyleScope.userSelect(value: String) = property("user-select", value)
private fun StyleScope.textAlign(value: String) = property("text-align", value)
private fun StyleScope.top(value: CSSLengthValue) = property("top", value.toString())
private fun StyleScope.left(value: CSSLengthValue) = property("left", value.toString())
private fun StyleScope.right(value: CSSLengthValue) = property("right", value.toString())
private fun StyleScope.bottom(value: CSSLengthValue) = property("bottom", value.toString())
private fun StyleScope.zIndex(value: Int) = property("z-index", value.toString())
private fun clamp(min: CSSLengthValue, preferred: CSSLengthValue, max: CSSLengthValue) =
    "clamp($min, $preferred, $max)"
