package com.example.rogue.data.websocket

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Structure de base pour tous les messages WebSocket.
 * Tous les messages suivent le format { "type": "...", "payload": {...} }
 *
 * @property type Le type de message (game_state, room_info, player_board, etc.)
 * @property payload Les données du message (structure variable selon le type)
 */
@Serializable
data class WebSocketMessage(
    val type: String = "",
    val payload: JsonElement? = null
)
