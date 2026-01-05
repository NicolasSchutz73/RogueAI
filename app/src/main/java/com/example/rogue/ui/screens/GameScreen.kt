package com.example.rogue.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rogue.data.websocket.Board
import com.example.rogue.data.websocket.Command
import com.example.rogue.data.websocket.Instruction
import com.example.rogue.data.websocket.TryHistoryEntry
import com.example.rogue.ui.game.GameUiState
import com.example.rogue.ui.game.GameViewModel

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    roomCode: String,
    onGameEnd: (Boolean) -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Navigation vers l'écran de fin
    LaunchedEffect(state) {
        if (state is GameUiState.GameEnded) {
            val endState = state as GameUiState.GameEnded
            onGameEnd(endState.win)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val currentState = state) {
            is GameUiState.Loading -> LoadingGameScreen()

            is GameUiState.Playing -> PlayingScreen(
                state = currentState,
                onToggleCommand = { commandId -> viewModel.toggleCommand(commandId) },
                onSliderChange = { commandId, value -> viewModel.setSliderValue(commandId, value) }
            )

            is GameUiState.GameEnded -> GameEndedScreen(
                win = currentState.win,
                tryHistory = currentState.tryHistory,
                onBackClick = onBackClick
            )

            is GameUiState.Error -> ErrorGameScreen(
                message = currentState.message,
                onBackClick = onBackClick
            )
        }
    }
}

/**
 * Écran de chargement du jeu.
 */
@Composable
private fun LoadingGameScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Chargement du jeu...",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

/**
 * Écran principal de jeu en cours.
 */
@Composable
private fun PlayingScreen(
    state: GameUiState.Playing,
    onToggleCommand: (String) -> Unit,
    onSliderChange: (String, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Jauge de menace (THREAT)
        ThreatGauge(threat = state.threat)

        Spacer(modifier = Modifier.height(16.dp))

        // Timer principal
        MainTimer(remainingTimeMs = state.remainingTimeMs)

        Spacer(modifier = Modifier.height(16.dp))

        // Zone d'instruction
        InstructionZone(instruction = state.instruction)

        Spacer(modifier = Modifier.height(24.dp))

        // Grille des panneaux de contrôle
        ControlPanelGrid(
            board = state.board,
            currentInstruction = state.instruction,
            onToggleCommand = onToggleCommand,
            onSliderChange = onSliderChange
        )
    }
}

/**
 * Jauge de menace (THREAT) - 0 à 100.
 * La couleur passe de vert à rouge selon le niveau.
 */
@Composable
private fun ThreatGauge(threat: Int) {
    val threatProgress = threat / 100f
    val threatColor by animateColorAsState(
        targetValue = when {
            threat < 30 -> Color(0xFF4CAF50) // Vert
            threat < 60 -> Color(0xFFFF9800) // Orange
            threat < 80 -> Color(0xFFFF5722) // Orange foncé
            else -> Color(0xFFF44336) // Rouge
        },
        animationSpec = tween(300),
        label = "threatColor"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MENACE",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = threatColor
            )
            Text(
                text = "$threat%",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = threatColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Barre de progression
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animateFloatAsState(threatProgress, label = "progress").value)
                    .height(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(threatColor)
            )
        }
    }
}

/**
 * Timer principal du jeu (180 secondes).
 */
@Composable
private fun MainTimer(remainingTimeMs: Long) {
    val seconds = (remainingTimeMs / 1000).toInt()
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60

    val timerColor = when {
        seconds > 60 -> MaterialTheme.colorScheme.primary
        seconds > 30 -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }

    Box(
        modifier = Modifier
            .background(
                color = timerColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 2.dp,
                color = timerColor,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 32.dp, vertical = 12.dp)
    ) {
        Text(
            text = String.format("%d:%02d", minutes, remainingSeconds),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp
            ),
            color = timerColor
        )
    }
}

/**
 * Zone d'affichage de l'instruction courante.
 */
@Composable
private fun InstructionZone(instruction: Instruction?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (instruction != null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (instruction != null) {
                // Timer de l'instruction
                val timeoutSeconds = instruction.timeout / 1000
                Text(
                    text = "Temps: ${timeoutSeconds}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (timeoutSeconds <= 5) {
                        Color(0xFFF44336)
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Texte de l'instruction
                Text(
                    text = instruction.instruction_text,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(8.dp))

                // État attendu
                Text(
                    text = "Valeur attendue: ${instruction.expected_status}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            } else {
                Text(
                    text = "En attente d'instruction...",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Grille des 4 panneaux de contrôle.
 */
@Composable
private fun ControlPanelGrid(
    board: Board,
    currentInstruction: Instruction?,
    onToggleCommand: (String) -> Unit,
    onSliderChange: (String, Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(board.commands) { command ->
            val isTargeted = currentInstruction?.command_id == command.id

            ControlPanel(
                command = command,
                isTargeted = isTargeted,
                onToggle = { onToggleCommand(command.id) },
                onSliderChange = { value -> onSliderChange(command.id, value) }
            )
        }
    }
}

/**
 * Panneau de contrôle individuel (Toggle ou Slider).
 */
@Composable
private fun ControlPanel(
    command: Command,
    isTargeted: Boolean,
    onToggle: () -> Unit,
    onSliderChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Nom de la commande
            Text(
                text = command.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            // Contrôle selon le type
            if (command.isToggle()) {
                ToggleControl(
                    isActive = command.isActive(),
                    styleType = command.styleType,
                    onToggle = onToggle
                )
            } else if (command.isSlider()) {
                SliderControl(
                    currentValue = command.getSliderValue(),
                    possibleValues = command.action_possible,
                    onValueChange = onSliderChange
                )
            }

            // État actuel
            Text(
                text = command.actual_status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Contrôle de type Toggle (Switch ou Lever Button).
 */
@Composable
private fun ToggleControl(
    isActive: Boolean,
    styleType: String,
    onToggle: () -> Unit
) {
    when (styleType) {
        "lever_button" -> {
            Button(
                onClick = onToggle,
                modifier = Modifier
                    .width(100.dp)
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isActive) "ON" else "OFF",
                    fontWeight = FontWeight.Bold
                )
            }
        }
        else -> {
            Switch(
                checked = isActive,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

/**
 * Contrôle de type Slider.
 */
@Composable
private fun SliderControl(
    currentValue: Int,
    possibleValues: List<String>,
    onValueChange: (Int) -> Unit
) {
    var sliderPosition by remember(currentValue) { mutableFloatStateOf(currentValue.toFloat()) }
    val maxValue = possibleValues.maxOfOrNull { it.toIntOrNull() ?: 0 } ?: 5

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = sliderPosition.toInt().toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold
            )
        )

        Slider(
            value = sliderPosition,
            onValueChange = { sliderPosition = it },
            onValueChangeFinished = { onValueChange(sliderPosition.toInt()) },
            valueRange = 0f..maxValue.toFloat(),
            steps = maxValue - 1,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Écran de fin de partie.
 */
@Composable
private fun GameEndedScreen(
    win: Boolean,
    tryHistory: List<TryHistoryEntry>,
    onBackClick: (() -> Unit)?
) {
    val successCount = tryHistory.count { it.success }
    val failCount = tryHistory.size - successCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Titre victoire/défaite
        Text(
            text = if (win) "VICTOIRE !" else "DÉFAITE",
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Bold
            ),
            color = if (win) {
                Color(0xFF4CAF50)
            } else {
                Color(0xFFF44336)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (win) {
                "L'humanité est sauve !"
            } else {
                "L'IA a pris le contrôle..."
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Statistiques
        if (tryHistory.isNotEmpty()) {
            Text(
                text = "${tryHistory.size} actions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    text = "✓ $successCount réussies",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF4CAF50)
                )
                Text(
                    text = "✗ $failCount échouées",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFF44336)
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        if (onBackClick != null) {
            Button(
                onClick = onBackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Retour à l'accueil",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

/**
 * Écran d'erreur.
 */
@Composable
private fun ErrorGameScreen(
    message: String,
    onBackClick: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Erreur",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.error
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (onBackClick != null) {
            Button(
                onClick = onBackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Retour à l'accueil",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
