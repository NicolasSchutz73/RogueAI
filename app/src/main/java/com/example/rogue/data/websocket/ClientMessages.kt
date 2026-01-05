package com.example.rogue.data.websocket

import kotlinx.serialization.Serializable

/**
 * Payload pour déclarer la préparation du joueur.
 *
 * @property ready true = prêt à démarrer, false = annule préparation
 */
@Serializable
data class RoomReadyPayload(
    val ready: Boolean
)

/**
 * Message client pour déclarer la préparation du joueur.
 * Utilisé uniquement dans le lobby.
 *
 * @property type Le type de message (toujours "room")
 * @property payload Les données avec le statut ready
 */
@Serializable
data class RoomReadyMessage(
    val type: String = "room",
    val payload: RoomReadyPayload
)

/**
 * Payload pour exécuter une action sur une commande.
 *
 * @property command_id L'ID de la commande du board
 * @property action La nouvelle valeur (boolean pour toggle, number pour slider)
 */
@Serializable
data class ExecuteActionPayload(
    val command_id: String,
    val action: String // Peut être "true"/"false" ou un nombre comme "75"
)

/**
 * Message client pour exécuter une action sur une commande.
 * Utilisé pendant le gameplay.
 *
 * @property type Le type de message (toujours "execute_action")
 * @property payload Les données avec command_id et action
 */
@Serializable
data class ExecuteActionMessage(
    val type: String = "execute_action",
    val payload: ExecuteActionPayload
)
