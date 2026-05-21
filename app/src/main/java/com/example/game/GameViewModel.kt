package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerConfig(
    val index: Int,
    val name: String,
    val presetColor: PresetColor
)

class GameViewModel : ViewModel() {
    sealed interface Screen {
        object Setup : Screen
        object Game : Screen
    }

    private val _screen = MutableStateFlow<Screen>(Screen.Setup)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _playerCount = MutableStateFlow(2)
    val playerCount: StateFlow<Int> = _playerCount.asStateFlow()

    // Up to 6 players, preconfigured to guarantee initial uniqueness
    private val _playerConfigs = MutableStateFlow(
        listOf(
            PlayerConfig(0, "Player 1", PresetColor.RED),
            PlayerConfig(1, "Player 2", PresetColor.BLUE),
            PlayerConfig(2, "Player 3", PresetColor.GREEN),
            PlayerConfig(3, "Player 4", PresetColor.ORANGE),
            PlayerConfig(4, "Player 5", PresetColor.YELLOW),
            PlayerConfig(5, "Player 6", PresetColor.PURPLE)
        )
    )
    val playerConfigs: StateFlow<List<PlayerConfig>> = _playerConfigs.asStateFlow()

    // Game Running State
    private val _grid = MutableStateFlow<List<List<Cell>>>(emptyList())
    val grid: StateFlow<List<List<Cell>>> = _grid.asStateFlow()

    private val _players = MutableStateFlow<List<Player>>(emptyList())
    val players: StateFlow<List<Player>> = _players.asStateFlow()

    private val _currentPlayerIndex = MutableStateFlow(0)
    val currentPlayerIndex: StateFlow<Int> = _currentPlayerIndex.asStateFlow()

    private val _isCascading = MutableStateFlow(false)
    val isCascading: StateFlow<Boolean> = _isCascading.asStateFlow()

    private val _winner = MutableStateFlow<Player?>(null)
    val winner: StateFlow<Player?> = _winner.asStateFlow()

    private val _gameLogs = MutableStateFlow<List<String>>(emptyList())
    val gameLogs: StateFlow<List<String>> = _gameLogs.asStateFlow()

    // Change player count (2 to 6)
    fun setPlayerCount(count: Int) {
        if (count in 2..6) {
            _playerCount.value = count
        }
    }

    // Update player name config
    fun updatePlayerName(index: Int, name: String) {
        val list = _playerConfigs.value.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(name = name)
            _playerConfigs.value = list
        }
    }

    // Change player color configuration. Swaps if there is a overlap to remain unique!
    fun updatePlayerColor(playerIdx: Int, newColor: PresetColor) {
        val currentConfigs = _playerConfigs.value.toMutableList()
        if (playerIdx in currentConfigs.indices) {
            val oldColor = currentConfigs[playerIdx].presetColor
            // Look for duplicates within the active setup count
            val duplicateIdx = currentConfigs.take(_playerCount.value).indexOfFirst { it.presetColor == newColor }
            if (duplicateIdx != -1 && duplicateIdx != playerIdx) {
                // Swap the colors
                currentConfigs[playerIdx] = currentConfigs[playerIdx].copy(presetColor = newColor)
                currentConfigs[duplicateIdx] = currentConfigs[duplicateIdx].copy(presetColor = oldColor)
            } else {
                // Just change color
                currentConfigs[playerIdx] = currentConfigs[playerIdx].copy(presetColor = newColor)
            }
            _playerConfigs.value = currentConfigs
        }
    }

    // Start a fresh game with current player configuration
    fun startGame() {
        val count = _playerCount.value
        val initializedPlayers = _playerConfigs.value.take(count).map { config ->
            Player(
                id = config.index,
                name = config.name.ifBlank { "Player ${config.index + 1}" },
                color = config.presetColor.color,
                colorName = config.presetColor.displayName,
                isEliminated = false,
                hasMadeFirstMove = false
            )
        }
        _players.value = initializedPlayers
        _currentPlayerIndex.value = 0
        _winner.value = null
        _isCascading.value = false
        _gameLogs.value = listOf("Game started! Click on white tiles or tiles of your color to start reaction cascades.")

        // 10x10 default neutral grid
        _grid.value = List(10) { r ->
            List(10) { c ->
                Cell(row = r, col = c, value = 0, ownerIndex = -1)
            }
        }

        _screen.value = Screen.Game
    }

    // Tap cell action
    fun selectCell(row: Int, col: Int) {
        if (_isCascading.value || _winner.value != null) return

        val activeIdx = _currentPlayerIndex.value
        val activePlayer = _players.value[activeIdx]
        val cell = _grid.value[row][col]

        // Validate choice
        if (cell.ownerIndex != -1 && cell.ownerIndex != activePlayer.id) {
            return // Tap ignored: must tap owned cell or neutral
        }

        viewModelScope.launch {
            _isCascading.value = true

            // Set hasMadeFirstMove to true for active player
            val updatedPlayers = _players.value.mapIndexed { idx, player ->
                if (idx == activeIdx) player.copy(hasMadeFirstMove = true) else player
            }
            _players.value = updatedPlayers

            addLog("${activePlayer.name} placed at ($row, $col)")

            // Perform direct click increment
            val nextGrid = _grid.value.map { rowList -> rowList.toMutableList() }.toMutableList()
            val oldCell = nextGrid[row][col]
            nextGrid[row][col] = oldCell.copy(
                value = oldCell.value + 1,
                ownerIndex = activePlayer.id
            )
            _grid.value = nextGrid.map { it.toList() }

            // Recurse explosions wave-by-wave
            runCascadingUpdates()
        }
    }

    // Recursive wave propagation
    private suspend fun runCascadingUpdates() {
        var hasOvercapacity = true
        var wave = 1

        while (hasOvercapacity) {
            val currentGrid = _grid.value
            val violators = mutableListOf<Cell>()
            
            for (r in 0 until 10) {
                for (c in 0 until 10) {
                    val cell = currentGrid[r][c]
                    if (cell.value >= getNeighborCount(r, c)) {
                        violators.add(cell)
                    }
                }
            }

            if (violators.isEmpty()) {
                hasOvercapacity = false
                break
            }

            // High-fidelity animation delay to visualize chain reactions beautifully
            delay(280)

            val updatedGrid = _grid.value.map { rowList -> rowList.toMutableList() }.toMutableList()

            for (cell in violators) {
                val r = cell.row
                val c = cell.col
                val count = getNeighborCount(r, c)
                val remainingValue = cell.value - count

                // Subtract capacity from current cell
                if (remainingValue == 0) {
                    updatedGrid[r][c] = cell.copy(value = 0, ownerIndex = -1) // Clear ownership back to neutral
                } else {
                    updatedGrid[r][c] = cell.copy(value = remainingValue, ownerIndex = cell.ownerIndex)
                }

                // Add 1 to immediate neighbors, inheriting the detonator's original color/owner
                val directions = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
                for ((dr, dc) in directions) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0..9 && nc in 0..9) {
                        val neighbor = updatedGrid[nr][nc]
                        updatedGrid[nr][nc] = neighbor.copy(
                            value = neighbor.value + 1,
                            ownerIndex = cell.ownerIndex
                        )
                    }
                }
            }

            _grid.value = updatedGrid.map { it.toList() }
            addLog("Wave $wave: ${violators.size} cells erupted!")
            wave++
        }

        evaluateEndTurn()
    }

    // Check for player eliminations and game over
    private fun evaluateEndTurn() {
        val currentPlayers = _players.value
        val gridCells = _grid.value.flatten()

        val activeCellOwners = gridCells
            .filter { it.ownerIndex != -1 }
            .groupBy { it.ownerIndex }
            .mapValues { it.value.size }

        // Update elimination status
        val updatedPlayers = currentPlayers.map { player ->
            if (!player.isEliminated && player.hasMadeFirstMove) {
                val cellsHeld = activeCellOwners[player.id] ?: 0
                if (cellsHeld == 0) {
                    addLog("💥 ${player.name} (${player.colorName}) is ELIMINATED!")
                    player.copy(isEliminated = true)
                } else {
                    player
                }
            } else {
                player
            }
        }
        _players.value = updatedPlayers

        // Find surviving players
        val alivePlayers = updatedPlayers.filter { !it.isEliminated }

        // Determine if there is a winner: 
        // Game matches if there is only 1 survivor AND at least one player has completed their first turn.
        val hasSomeonePlayed = updatedPlayers.any { it.hasMadeFirstMove }
        if (alivePlayers.size == 1 && hasSomeonePlayed) {
            val victor = alivePlayers.first()
            _winner.value = victor
            addLog("🏆 Victory! ${victor.name} (${victor.colorName}) won the match!")
            _isCascading.value = false
            return
        }

        // Move to next player in turn circular buffer spacing out eliminated ones
        val currentIdx = _currentPlayerIndex.value
        var nextIdx = (currentIdx + 1) % updatedPlayers.size
        var safetyCount = 0
        while (updatedPlayers[nextIdx].isEliminated && safetyCount < updatedPlayers.size) {
            nextIdx = (nextIdx + 1) % updatedPlayers.size
            safetyCount++
        }

        _currentPlayerIndex.value = nextIdx
        _isCascading.value = false
    }

    private fun addLog(message: String) {
        val logs = _gameLogs.value.toMutableList()
        logs.add(0, message) // Add latest log at the top of list
        _gameLogs.value = logs.take(60) // Keep standard history buffer size
    }

    fun restartGame() {
        val count = _playerCount.value
        val refreshedConfigs = _playerConfigs.value.take(count).map { config ->
            Player(
                id = config.index,
                name = config.name.ifBlank { "Player ${config.index + 1}" },
                color = config.presetColor.color,
                colorName = config.presetColor.displayName,
                isEliminated = false,
                hasMadeFirstMove = false
            )
        }
        _players.value = refreshedConfigs
        _currentPlayerIndex.value = 0
        _winner.value = null
        _isCascading.value = false
        _gameLogs.value = listOf("Game reinitialized! Good luck players.")

        _grid.value = List(10) { r ->
            List(10) { c ->
                Cell(row = r, col = c, value = 0, ownerIndex = -1)
            }
        }
    }

    fun goBackToSetup() {
        _winner.value = null
        _isCascading.value = false
        _screen.value = Screen.Setup
    }

    fun getNeighborCount(row: Int, col: Int): Int {
        var count = 0
        if (row > 0) count++
        if (row < 9) count++
        if (col > 0) count++
        if (col < 9) count++
        return count
    }
}
