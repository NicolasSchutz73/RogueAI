package com.example.rogue.data

import kotlinx.serialization.Serializable

@Serializable
data class CreateRoomRequest(
    val gameType: String? = null,   // "toggle", "slider", ou null (mixte)
    val soloGame: Boolean? = null  // true = solo, false = multi
)