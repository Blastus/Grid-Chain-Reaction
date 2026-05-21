package com.example.game

import androidx.compose.ui.graphics.Color

data class Player(
    val id: Int,
    val name: String,
    val color: Color,
    val colorName: String,
    val isEliminated: Boolean = false,
    val hasMadeFirstMove: Boolean = false
)

data class Cell(
    val row: Int,
    val col: Int,
    val value: Int = 0,
    val ownerIndex: Int = -1 // Index of player in selected player list, -1 for neutral (white/gray)
)

enum class PresetColor(val displayName: String, val color: Color) {
    RED("Red", Color(0xFFEF4444)),
    ORANGE("Orange", Color(0xFFF97316)),
    YELLOW("Yellow", Color(0xFFEAB308)),
    GREEN("Green", Color(0xFF22C55E)),
    BLUE("Blue", Color(0xFF3B82F6)),
    PURPLE("Purple", Color(0xFFA855F7))
}
