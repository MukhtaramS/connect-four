# Connect Four — Kotlin/JS + Compose HTML

A fully-featured Connect Four game built with **Kotlin/JS** and **Compose HTML**, created as a JetBrains internship task.

---

## How to Run

### Prerequisites
- JDK 11+
- Gradle (or use the included `gradlew` wrapper)

### Development server

```bash
./gradlew jsBrowserDevelopmentRun
```

Opens automatically at `http://localhost:8080`.

### Production build

```bash
./gradlew jsBrowserProductionWebpack
```

Output goes to `build/dist/js/productionExecutable/`.

### Run tests

```bash
./gradlew jsTest
```

---

## Configuration

Use the **config panel** at the top of the page, or change defaults in `GameConfig.kt`:

| Setting | Default | Range |
|---|---|---|
| Columns | 7 | 4–15 |
| Rows | 6 | 4–15 |
| Win length | 4 | 2–10 |

After editing values in the UI, click **Apply & Restart** to start a new game with the new board size.

---

## What's Implemented

### Core
- [x] Configurable board size (default 7×6, up to 15×15)
- [x] Configurable win condition (default 4, up to 10)
- [x] Gravity — pieces stack from the bottom
- [x] Two-player local alternating turns
- [x] Win detection in all 4 directions (horizontal, vertical, both diagonals)
- [x] Draw detection when board is full
- [x] Restart button

### UI
- [x] Compose HTML single-page app
- [x] Current player indicator with colour coding (red = P1, yellow = P2)
- [x] Winner / draw announcement
- [x] Winning pieces highlighted with a glow ring
- [x] Responsive layout — works on desktop and mobile
- [x] Dark theme throughout

### Bonus
- [x] **CSS fall animation** — pieces animate into their slot on each drop
- [x] **LocalStorage persistence** — game state (board, current player, config) survives a browser refresh
- [x] **Unit tests** — `GameLogicTest.kt` covers gravity, horizontal/vertical/diagonal win detection, draw detection, turn alternation, post-win lock, and config-specific win lengths

---

## Project Structure

```
connect-four/
├── src/
│   ├── jsMain/kotlin/
│   │   ├── main.kt          # Entry point — mounts Compose root
│   │   ├── GameConfig.kt    # Validated board/win configuration data class
│   │   ├── GameState.kt     # Immutable game state, drop(), win/draw logic, localStorage
│   │   └── App.kt           # Compose HTML UI, StyleSheet, all composables
│   ├── jsMain/resources/
│   │   └── index.html       # HTML shell
│   └── jsTest/kotlin/
│       └── GameLogicTest.kt # Unit tests for core game logic
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## Architecture Notes

- **`GameState`** is a pure immutable data class. `drop()` returns a new state — no mutation anywhere in game logic.
- **Win detection** runs only from the last-placed cell outward in 4 directions, keeping it O(win_length) rather than scanning the whole board.
- **Compose state** is a single `var gameState` at the root; all child composables are stateless and receive only what they need.
- **LocalStorage** serialises the board as a compact string and is called after every valid drop.
