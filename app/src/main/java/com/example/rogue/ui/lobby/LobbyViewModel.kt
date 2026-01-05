package com.example.rogue.ui.lobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rogue.data.websocket.GameStatePayload
import com.example.rogue.data.websocket.GameStateType
import com.example.rogue.data.websocket.Player
import com.example.rogue.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class LobbyViewModel(private val repository: RoomRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<LobbyUiState>(LobbyUiState.Loading)
    val uiState: StateFlow<LobbyUiState> = _uiState

    // Code de la salle actuelle
    private var currentRoomCode: String? = null

    // Flag pour éviter de déconnecter quand le jeu démarre
    private var gameStarted = false

    init {
        // Observe les changements d'état du repository
        observeRepositoryStates()
    }

    /**
     * Connecte au lobby WebSocket avec le code de salle.
     *
     * @param roomCode Le code de la salle à rejoindre
     */
    fun connectToLobby(roomCode: String) {
        currentRoomCode = roomCode
        _uiState.value = LobbyUiState.Loading
        repository.connectToLobby(roomCode)
    }

    /**
     * Envoie un message pour déclarer le statut ready du joueur.
     *
     * @param ready true = prêt à démarrer, false = annule préparation
     */
    fun setReadyStatus(ready: Boolean) {
        repository.sendReadyStatus(ready)
    }

    /**
     * Observe les StateFlow du repository et met à jour l'UI state.
     */
    private fun observeRepositoryStates() {
        viewModelScope.launch {
            combine(
                repository.connected,
                repository.gameState,
                repository.roomInfo,
                repository.lastError
            ) { connected, gameState, roomInfo, error ->
                when {
                    // Erreur de connexion ou autre
                    error != null -> LobbyUiState.Error(error)

                    // Pas encore connecté
                    !connected -> LobbyUiState.Loading

                    // Connecté mais pas encore de données
                    roomInfo == null -> LobbyUiState.Loading

                    // Compte à rebours avant le début de la partie
                    gameState?.getStateType() == GameStateType.TIMER_BEFORE_START -> {
                        LobbyUiState.Countdown(
                            durationMs = gameState.duration ?: 3000
                        )
                    }

                    // Partie démarrée
                    gameState?.getStateType() == GameStateType.GAME_START -> {
                        gameStarted = true
                        LobbyUiState.GameStarted
                    }

                    // Lobby actif (waiting ou ready)
                    else -> {
                        LobbyUiState.InLobby(
                            roomCode = currentRoomCode ?: "",
                            currentPlayer = roomInfo.you,
                            players = roomInfo.players,
                            isReady = roomInfo.you.ready,
                            canStart = gameState?.getStateType() == GameStateType.LOBBY_READY
                        )
                    }
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    /**
     * Ferme la connexion WebSocket uniquement si le jeu n'a pas démarré.
     * Si le jeu a démarré, la connexion doit rester ouverte pour le GameScreen.
     */
    override fun onCleared() {
        super.onCleared()
        // Ne pas déconnecter si le jeu a démarré
        if (!gameStarted) {
            repository.disconnect()
        }
    }
}

/**
 * États possibles de l'écran Lobby.
 */
sealed class LobbyUiState {
    /** Chargement initial ou connexion en cours */
    data object Loading : LobbyUiState()

    /** Lobby actif avec liste des joueurs */
    data class InLobby(
        val roomCode: String,
        val currentPlayer: Player,
        val players: List<Player>,
        val isReady: Boolean,
        val canStart: Boolean
    ) : LobbyUiState()

    /** Compte à rebours avant le début */
    data class Countdown(
        val durationMs: Int
    ) : LobbyUiState()

    /** Partie démarrée (transition vers GameScreen) */
    data object GameStarted : LobbyUiState()

    /** Erreur de connexion ou autre */
    data class Error(val message: String) : LobbyUiState()
}
