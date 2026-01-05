package com.example.rogue.data

import kotlinx.serialization.Serializable

/**
 * Représente les informations d'un salon
 * @param minPlayer Nombre minimum de joueurs
 * @param maxPlayer Nombre maximum de joueurs
 * @param gameDuration Durée d'une partie en ms
 * @param roomRestriction Restriction du salon
 */
@Serializable
data class RoomInfo(
    val minPlayer: Int,
    val maxPlayer: Int,
    val gameDuration: Int,
    val roomRestriction: String
)