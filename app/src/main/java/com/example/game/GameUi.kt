package com.example.game

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameMainScreen(viewModel: GameViewModel) {
    val screenState by viewModel.screen.collectAsState()

    // Deep modern dark background gradient for the entire app
    val appBackgroundBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0F172A), // Slate 900
            Color(0xFF020617)  // Slate 955
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackgroundBrush)
    ) {
        Crossfade(
            targetState = screenState,
            animationSpec = tween(durationMillis = 350),
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                is GameViewModel.Screen.Setup -> {
                    SetupView(viewModel = viewModel)
                }
                is GameViewModel.Screen.Game -> {
                    GameView(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun SetupView(viewModel: GameViewModel) {
    val playerCount by viewModel.playerCount.collectAsState()
    val playerConfigs by viewModel.playerConfigs.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Title Branding
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "GRID CHAIN\nREACTION",
            color = Color.White,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                shadow = Shadow(
                    color = Color(0xFFA855F7),
                    offset = Offset(2f, 2f),
                    blurRadius = 8f
                )
            ),
            modifier = Modifier.testTag("app_title")
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "An atomic cell-splitting battle card",
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Card Container block
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = Color(0x1F1E293B)
            ),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0x1F94A3B8))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Selector Row for player count
                Text(
                    text = "SELECT NUMBER OF PLAYERS",
                    color = Color(0xFFA855F7),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (2..6).forEach { num ->
                        val isSelected = countSelected(playerCount, num)
                        val badgeBg = animateColorAsState(
                            targetValue = if (isSelected) Color(0xFFA855F7) else Color(0x1A64748B),
                            animationSpec = tween(150), label = "BadgeBg"
                        )
                        val badgeBorder = if (isSelected) Color(0xFFF3E8FF) else Color(0x3364748B)

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(badgeBg.value)
                                .border(1.2.dp, badgeBorder, CircleShape)
                                .clickable {
                                    focusManager.clearFocus()
                                    viewModel.setPlayerCount(num)
                                }
                                .testTag("player_count_badge_$num"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = Color(0x1494A3B8), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Setup Lines
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playerConfigs.take(playerCount)) { config ->
                        val activeColor = config.presetColor
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x0F000000), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini circle of player's selected color
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(activeColor.color)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            // Player name TextField
                            OutlinedTextField(
                                value = config.name,
                                onValueChange = { viewModel.updatePlayerName(config.index, it) },
                                label = { Text("Player Name") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = activeColor.color,
                                    unfocusedBorderColor = Color(0x3394A3B8),
                                    focusedLabelColor = activeColor.color,
                                    unfocusedLabelColor = Color(0xFF64748B),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.LightGray
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("player_name_input_${config.index}"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            // 6 horizontal mini spheres representing options
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PresetColor.values().forEach { col ->
                                    val isCurrent = config.presetColor == col
                                    val ringBorder = if (isCurrent) Color.White else Color.Transparent

                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(col.color)
                                            .border(1.5.dp, ringBorder, CircleShape)
                                            .clickable {
                                                viewModel.updatePlayerColor(config.index, col)
                                            }
                                            .testTag("color_btn_${config.index}_${col.displayName}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // CTA Start button
        Button(
            onClick = { viewModel.startGame() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("start_game_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "START TRANSMISSION",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 1.2.sp,
                color = Color.White
            )
        }
    }
}

// Inline equality checker logic for crossfades
fun countSelected(current: Int, target: Int): Boolean {
    return current == target
}

@Composable
fun GameView(viewModel: GameViewModel) {
    val grid by viewModel.grid.collectAsState()
    val players by viewModel.players.collectAsState()
    val currentPlayerIndex by viewModel.currentPlayerIndex.collectAsState()
    val isCascading by viewModel.isCascading.collectAsState()
    val winner by viewModel.winner.collectAsState()
    val logs by viewModel.gameLogs.collectAsState()

    val contextPlayer = players.getOrNull(currentPlayerIndex)
    val turnColor = contextPlayer?.color ?: Color.White
    val turnName = contextPlayer?.name ?: "Opponent"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.goBackToSetup() },
                    modifier = Modifier.testTag("nav_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = "ATOMIC MATRIX",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                )

                IconButton(
                    onClick = { viewModel.restartGame() },
                    enabled = !isCascading,
                    modifier = Modifier.testTag("reset_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart",
                        tint = if (isCascading) Color.Gray else Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Turn Indicator Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring()),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0x2A121214)
                ),
                border = BorderStroke(1.5.dp, turnColor.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ACTIVE ATOM TURN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Pulsing turn indicator sphere
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.8f,
                            targetValue = 1.2f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(750, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ), label = "pulsingScale"
                        )

                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .scale(scale)
                                .clip(CircleShape)
                                .background(turnColor)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = turnName.uppercase(),
                            color = turnColor,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = turnColor.copy(alpha = 0.4f),
                                    offset = Offset(1f, 1f),
                                    blurRadius = 4f
                                )
                            ),
                            modifier = Modifier.testTag("turn_indicator_text")
                        )
                    }

                    if (isCascading) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "⚠ MOLECULAR CASCADES EXPANDING...",
                            color = Color(0xFFF1F5F9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("cascade_indicator_label")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dynamic width 10x10 Matrix Board
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f) // Maintain square physical matrix
                    .background(Color(0xFF020617), RoundedCornerShape(12.dp))
                    .border(1.2.dp, Color(0x3364748B), RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                val boardWidth = maxWidth
                val cellSize = boardWidth / 10

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceAround
                ) {
                    for (r in 0 until 10) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (c in 0 until 10) {
                                val cell = grid.getOrNull(r)?.getOrNull(c) ?: Cell(r, c)
                                val cellOwnerIndex = cell.ownerIndex
                                val ownerPlayer = players.firstOrNull { it.id == cellOwnerIndex }
                                val cellColor = ownerPlayer?.color ?: Color.White

                                Box(
                                    modifier = Modifier
                                        .size(cellSize - 2.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (cellOwnerIndex == -1) Color(0x0DFFFFFF)
                                            else cellColor.copy(alpha = 0.15f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (cellOwnerIndex == -1) Color(0x1F64748B) else cellColor.copy(alpha = 0.8f),
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable(
                                            enabled = !isCascading && (cellOwnerIndex == -1 || cellOwnerIndex == currentPlayerIndex)
                                        ) {
                                            viewModel.selectCell(r, c)
                                        }
                                        .testTag("cell_${r}_${c}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AtomicOrbDisplay(
                                        atoms = cell.value,
                                        color = cellColor,
                                        isNeutral = cellOwnerIndex == -1,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Match scrolling visual analytics log dashboard
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0x1A121214)
                ),
                border = BorderStroke(1.dp, Color(0x1494A3B8))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    Text(
                        text = "MATRIX telemetry LOG",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    HorizontalDivider(color = Color(0x1494A3B8), thickness = 1.dp)

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(logs) { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "⚡",
                                    color = Color(0xFFA855F7),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Text(
                                    text = log,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Victory banner modal pop up overlay using custom card
        if (winner != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD9020617)) // Dark blur-like cover backdrop
                    .clickable(enabled = false) {}, // Intercept clicks
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(0.9f)
                        .testTag("victory_dialog"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E293B)
                    ),
                    border = BorderStroke(2.dp, winner?.color ?: Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Victory Medal icon",
                            tint = winner?.color ?: Color.Yellow,
                            modifier = Modifier.size(72.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "GRID CAPTURED!",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = (winner?.name ?: "Victor").uppercase() + " WINS!",
                            color = winner?.color ?: Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "All opposition molecules neutralized. Perfect chain matrix capture complete.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.goBackToSetup() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("victory_setup_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x1F94A3B8)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(text = "SETUP", color = Color.White, fontSize = 13.sp)
                            }

                            Button(
                                onClick = { viewModel.restartGame() },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("victory_replay_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = winner?.color ?: Color(0xFFA855F7)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "REPLAY", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Visual layout drawing orb coordinates beautifully
@Composable
fun AtomicOrbDisplay(
    atoms: Int,
    color: Color,
    isNeutral: Boolean,
    modifier: Modifier = Modifier
) {
    if (atoms == 0) return

    val infiniteTransition = rememberInfiniteTransition(label = "atom_rotation")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing)
        ), label = "rot"
    )

    Canvas(modifier = modifier.padding(4.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.width / 5f

        when (atoms) {
            1 -> {
                // One solid glowing centered star
                drawCircle(
                    color = color,
                    radius = radius * 1.3f,
                    center = center
                )
            }
            2 -> {
                // Two horizontal rotating diatomic nuclei orbit
                val rad = Math.toRadians(angle.toDouble())
                val dx = (cos(rad) * radius).toFloat()
                val dy = (sin(rad) * radius).toFloat()

                drawCircle(
                    color = color,
                    radius = radius * 1.0f,
                    center = Offset(center.x + dx, center.y + dy)
                )
                drawCircle(
                    color = color,
                    radius = radius * 1.0f,
                    center = Offset(center.x - dx, center.y - dy)
                )
            }
            3 -> {
                // Triangular nuclear orbital lattice rotation
                val rad = Math.toRadians(angle.toDouble())
                val offsetAngles = listOf(0.0, 120.0, 240.0)

                for (offset in offsetAngles) {
                    val currentRad = rad + Math.toRadians(offset)
                    val dx = (cos(currentRad) * radius * 1.2).toFloat()
                    val dy = (sin(currentRad) * radius * 1.2).toFloat()

                    drawCircle(
                        color = color,
                        radius = radius * 0.9f,
                        center = Offset(center.x + dx, center.y + dy)
                    )
                }
            }
            else -> {
                // Overpacked atomic state indicating near detonation! (4+)
                // Draw rotating packed nucleus
                val rad = Math.toRadians(angle.toDouble())
                val offsets = listOf(0.0, 90.0, 180.0, 270.0)

                for (offset in offsets) {
                    val currentRad = rad + Math.toRadians(offset)
                    val dx = (cos(currentRad) * radius * 1.2).toFloat()
                    val dy = (sin(currentRad) * radius * 1.2).toFloat()

                    drawCircle(
                        color = color,
                        radius = radius * 0.85f,
                        center = Offset(center.x + dx, center.y + dy)
                    )
                }

                // Add center high-energy spark
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.6f,
                    center = center
                )
            }
        }
    }
}
