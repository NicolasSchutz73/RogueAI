package com.example.rogue.repository

import com.example.rogue.data.CreateRoomRequest
import com.example.rogue.data.CreateRoomResponse
import com.example.rogue.data.websocket.ExecuteActionMessage
import com.example.rogue.data.websocket.ExecuteActionPayload
import com.example.rogue.data.websocket.GameStatePayload
import com.example.rogue.data.websocket.PlayerBoardPayload
import com.example.rogue.data.websocket.RoomInfoPayload
import com.example.rogue.data.websocket.RoomReadyMessage
import com.example.rogue.data.websocket.RoomReadyPayload
import com.example.rogue.websocket.RogueWebSocketListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import java.util.concurrent.TimeUnit

/**
 * Gère la communication avec l'API backend (REST et WebSocket).
 */
class RoomRepository(baseClient: OkHttpClient) {

    private val json = Json {
        encodeDefaults = true // Encode les valeurs par défaut (nécessaire pour "type")
        ignoreUnknownKeys = true // Ignore les champs inconnus du serveur
    }

    // OkHttpClient configuré pour REST et WebSocket
    private val client = baseClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // Pas de timeout pour WebSocket
        .pingInterval(20, TimeUnit.SECONDS) // Health check WebSocket
        .build()

    // États observables (StateFlow)
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private val _gameState = MutableStateFlow<GameStatePayload?>(null)
    val gameState: StateFlow<GameStatePayload?> = _gameState

    private val _roomInfo = MutableStateFlow<RoomInfoPayload?>(null)
    val roomInfo: StateFlow<RoomInfoPayload?> = _roomInfo

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    private val _playerBoard = MutableStateFlow<PlayerBoardPayload?>(null)
    val playerBoard: StateFlow<PlayerBoardPayload?> = _playerBoard

    // stocke la connexion WebSocket active
    private var webSocket: WebSocket? = null
    private var webSocketScope: CoroutineScope? = null

    /**
     * Crée une nouvelle salle de jeu.
     *
     * @param request Les paramètres de création (gameType, soloGame)
     * @return La réponse contenant le roomCode et les roomInfo
     * @throws Exception en cas d'erreur HTTP
     */
    suspend fun createRoom(request: CreateRoomRequest): CreateRoomResponse =
        withContext(Dispatchers.IO) {
            val bodyJson = json.encodeToString(request)
            val requestBody = bodyJson.toRequestBody("application/json".toMediaType())

            val httpRequest = Request.Builder()
                .url("https://backend.rogueai.surpuissant.io/create-room")
                .post(requestBody)
                .build()

            client.newCall(httpRequest).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}: ${response.message}")

                val responseBody = response.body.string()
                json.decodeFromString<CreateRoomResponse>(responseBody)
            }
        }

    // websocket

    /**
     * Connecte au WebSocket du lobby avec le code de salle.
     * Utilise un scope interne qui survit aux changements de ViewModel.
     *
     * @param roomCode Le code de la salle à rejoindre
     */
    fun connectToLobby(roomCode: String) {
        // Ferme la connexion existante si présente
        disconnect()

        // Reset tous les états pour la nouvelle partie
        _gameState.value = null
        _roomInfo.value = null
        _playerBoard.value = null
        _lastError.value = null

        // Crée un scope interne qui ne sera pas annulé lors de la navigation
        val internalScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        webSocketScope = internalScope

        val request = Request.Builder()
            .url("wss://backend.rogueai.surpuissant.io/?room=$roomCode")
            .build()

        val listener = RogueWebSocketListener(
            scope = internalScope,
            onGameState = { payload ->
                _gameState.value = payload
            },
            onRoomInfo = { payload ->
                _roomInfo.value = payload
            },
            onPlayerBoard = { payload ->
                _playerBoard.value = payload
            },
            onConnectionStateChange = { isConnected ->
                _connected.value = isConnected
            },
            onError = { error ->
                _lastError.value = error
            }
        )

        webSocket = client.newWebSocket(request, listener)
    }

    /**
     * Ferme la connexion WebSocket et annule le scope interne.
     */
    fun disconnect() {
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        webSocketScope?.cancel()
        webSocketScope = null
        _connected.value = false
    }

    /**
     * Envoie un message pour déclarer le statut ready du joueur.
     *
     * @param ready true = prêt à démarrer, false = annule préparation
     */
    fun sendReadyStatus(ready: Boolean) {
        val message = RoomReadyMessage(
            payload = RoomReadyPayload(ready)
        )
        sendMessage(json.encodeToString(message))
    }

    /**
     * Envoie un message pour exécuter une action sur une commande.
     * Utilisé pendant le gameplay.
     *
     * @param commandId L'ID de la commande
     * @param action L'action à exécuter ("toggle" ou valeur numérique)
     */
    fun sendExecuteAction(commandId: String, action: String) {
        val message = ExecuteActionMessage(
            payload = ExecuteActionPayload(
                command_id = commandId,
                action = action
            )
        )
        sendMessage(json.encodeToString(message))
    }

    /**
     * Envoie un message JSON au serveur via WebSocket.
     *
     * @param messageJson Le message JSON sérialisé
     */
    private fun sendMessage(messageJson: String) {
        webSocket?.send(messageJson)
    }
}

