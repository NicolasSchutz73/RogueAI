package com.example.rogue.websocket

import com.example.rogue.data.websocket.GameStatePayload
import com.example.rogue.data.websocket.PlayerBoardPayload
import com.example.rogue.data.websocket.RoomInfoPayload
import com.example.rogue.data.websocket.WebSocketMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * Listener pour gérer les événements WebSocket.
 *
 * @param scope CoroutineScope utilisé pour lancer les callbacks de manière asynchrone.
 * @param onGameState callback appelé quand un message de type "game_state" est reçu.
 * @param onRoomInfo callback appelé quand un message de type "room_info" est reçu.
 * @param onPlayerBoard callback appelé quand un message de type "player_board" est reçu.
 * @param onConnectionStateChange callback pour notifier l'état de la connexion (connecté / déconnecté).
 * @param onError callback pour signaler les erreurs (parsing, réseau, etc.).
 */
class RogueWebSocketListener(
    private val scope: CoroutineScope,
    private val onGameState: (GameStatePayload) -> Unit,
    private val onRoomInfo: (RoomInfoPayload) -> Unit,
    private val onPlayerBoard: (PlayerBoardPayload) -> Unit,
    private val onConnectionStateChange: (Boolean) -> Unit,
    private val onError: (String) -> Unit
) : WebSocketListener() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override fun onOpen(webSocket: WebSocket, response: Response) {
        scope.launch {
            onConnectionStateChange(true)
        }
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        scope.launch {
            runCatching {
                val message = json.decodeFromString<WebSocketMessage>(text)

                when (message.type) {
                    "game_state" -> {
                        message.payload?.let {
                            val payload = json.decodeFromString<GameStatePayload>(it.toString())
                            onGameState(payload)
                        }
                    }

                    "room_info" -> {
                        message.payload?.let {
                            val payload = json.decodeFromString<RoomInfoPayload>(it.toString())
                            onRoomInfo(payload)
                        }
                    }

                    "player_board" -> {
                        message.payload?.let {
                            val payload = json.decodeFromString<PlayerBoardPayload>(it.toString())
                            onPlayerBoard(payload)
                        }
                    }
                }
            }.onFailure { e ->
                onError("Erreur de parsing: ${e.message}")
            }
        }
    }


    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        scope.launch {
            onConnectionStateChange(false)
        }
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        scope.launch {
            onConnectionStateChange(false)
            onError("Erreur WebSocket: ${t.message}")
        }
    }
}
