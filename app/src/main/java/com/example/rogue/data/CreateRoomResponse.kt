package com.example.rogue.data

import kotlinx.serialization.Serializable

/**
 * Représente la réponse reçue après une demande de création de salon.
 * @property roomCode Le code du salon créé.
 * @property roomInfo Les informations sur le salon créé.
 */
@Serializable
data class CreateRoomResponse(
    val roomCode: String,
    val roomInfo: RoomInfo
)