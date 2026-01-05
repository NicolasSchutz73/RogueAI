package com.example.rogue.data.websocket

import kotlinx.serialization.Serializable

/**
 * Représente les informations d'un joueur dans le lobby.
 *
 * @property name Le nom du joueur (ex: "Agent_Alpha")
 * @property ready Le statut de préparation du joueur
 */
@Serializable
data class Player(
    val name: String,
    val ready: Boolean
)

/**
 * Payload du message "room_info" envoyé par le serveur.
 * Contient la liste des joueurs et leur statut de préparation.
 *
 * @property you Les informations du joueur actuel (celui qui reçoit le message)
 * @property players La liste complète des joueurs dans la salle
 * @property room_state L'état actuel de la salle
 * @property level Le niveau de difficulté (si applicable)
 */
@Serializable
data class RoomInfoPayload(
    val you: Player,
    val players: List<Player>,
    val room_state: String,
    val level: String? = null
)
