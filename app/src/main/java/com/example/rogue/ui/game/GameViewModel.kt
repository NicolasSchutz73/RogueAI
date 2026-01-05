package com.example.rogue.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rogue.data.websocket.Board
import com.example.rogue.data.websocket.Command
import com.example.rogue.data.websocket.GameStateType
import com.example.rogue.data.websocket.Instruction
import com.example.rogue.data.websocket.PlayerBoardPayload
import com.example.rogue.data.websocket.TryHistoryEntry
import com.example.rogue.repository.RoomRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class GameViewModel(private val repository: RoomRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = _uiState

    // Timer principal du jeu
    private var gameTimerJob: Job? = null
    private val _remainingTimeMs = MutableStateFlow(180_000L)

    // Durée totale du jeu (reçue du serveur)
    private var gameDurationMs: Long = 180_000L

    // Indique si le timer a déjà été démarré
    private var timerStarted = false

    init {
        observeRepositoryStates()
        observeGameStart()
    }

    /**
     * Observe le game_state pour démarrer le timer automatiquement.
     */
    private fun observeGameStart() {
        viewModelScope.launch {
            repository.gameState.collect { gameState ->
                if (gameState?.getStateType() == GameStateType.GAME_START && !timerStarted) {
                    timerStarted = true
                    val duration = gameState.game_duration ?: 180_000
                    startGame(gameState.start_threat ?: 25, duration)
                }
            }
        }
    }

    /**
     * Démarre le jeu avec les paramètres du serveur.
     *
     * @param startThreat Menace initiale (0-100)
     * @param gameDuration Durée du jeu en millisecondes
     */
    fun startGame(startThreat: Int, gameDuration: Int) {
        gameDurationMs = gameDuration.toLong()
        _remainingTimeMs.value = gameDurationMs
        startGameTimer()
    }

    /**
     * Démarre le timer principal du jeu.
     */
    private fun startGameTimer() {
        gameTimerJob?.cancel()
        gameTimerJob = viewModelScope.launch {
            while (_remainingTimeMs.value > 0) {
                delay(100L)
                _remainingTimeMs.value = (_remainingTimeMs.value - 100).coerceAtLeast(0)
            }
        }
    }

    /**
     * Observe les StateFlow du repository et met à jour l'UI state.
     */
    private fun observeRepositoryStates() {
        viewModelScope.launch {
            combine(
                repository.connected,
                repository.gameState,
                repository.playerBoard,
                repository.lastError
            ) { connected, gameState, playerBoard, error ->
                when {
                    // Erreur
                    error != null -> GameUiState.Error(error)

                    // Partie terminée
                    gameState?.getStateType() == GameStateType.END_STATE -> {
                        gameTimerJob?.cancel()
                        GameUiState.GameEnded(
                            win = gameState.win ?: false,
                            tryHistory = gameState.tryHistory ?: emptyList()
                        )
                    }

                    // Partie en cours avec données
                    playerBoard != null -> {
                        GameUiState.Playing(
                            board = playerBoard.board,
                            instruction = playerBoard.instruction,
                            threat = playerBoard.threat,
                            remainingTimeMs = _remainingTimeMs.value
                        )
                    }

                    // En attente des données
                    connected -> GameUiState.Loading

                    // Pas connecté
                    else -> GameUiState.Error("Déconnecté du serveur")
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }

        // Observer également le timer pour mise à jour continue
        viewModelScope.launch {
            _remainingTimeMs.collect { time ->
                val currentState = _uiState.value
                if (currentState is GameUiState.Playing) {
                    _uiState.value = currentState.copy(remainingTimeMs = time)
                }
            }
        }
    }

    /**
     * Exécute une action sur une commande.
     *
     * @param commandId L'ID de la commande
     * @param action L'action à exécuter ("toggle" ou valeur numérique)
     */
    fun executeAction(commandId: String, action: String) {
        repository.sendExecuteAction(commandId, action)
    }

    /**
     * Exécute un toggle sur une commande.
     */
    fun toggleCommand(commandId: String) {
        executeAction(commandId, "toggle")
    }

    fun setSliderValue(commandId: String, value: Int) {
        executeAction(commandId, value.toString())
    }

    override fun onCleared() {
        super.onCleared()
        gameTimerJob?.cancel()
        repository.disconnect()
    }
}

/**
 * États possibles de l'écran de jeu.
 */
sealed class GameUiState {
    data object Loading : GameUiState()

    data class Playing(
        val board: Board,
        val instruction: Instruction?,
        val threat: Int,
        val remainingTimeMs: Long
    ) : GameUiState()

    data class GameEnded(
        val win: Boolean,
        val tryHistory: List<TryHistoryEntry>
    ) : GameUiState()

    data class Error(val message: String) : GameUiState()
}
