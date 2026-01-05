package com.example.rogue.data.websocket

import kotlinx.serialization.Serializable

/**
 * Représente les différents états possibles d'une salle de jeu.
 */
enum class GameStateType {
    /** En attente de joueurs (< minPlayer) */
    LOBBY_WAITING,

    /** Prêt à démarrer (≥ minPlayer, pas tous ready) */
    LOBBY_READY,

    /** Compte à rebours avant début (3 secondes) */
    TIMER_BEFORE_START,

    /** Partie en cours */
    GAME_START,

    /** Partie terminée */
    END_STATE;

    companion object {
        /**
         * Convertit une string du serveur en GameStateType.
         * Le serveur envoie les états en snake_case (ex: "lobby_waiting")
         */
        fun fromString(value: String): GameStateType {
            return when (value) {
                "lobby_waiting" -> LOBBY_WAITING
                "lobby_ready" -> LOBBY_READY
                "timer_before_start" -> TIMER_BEFORE_START
                "game_start" -> GAME_START
                "end_state" -> END_STATE
                else -> throw IllegalArgumentException("État inconnu: $value")
            }
        }
    }
}

/**
 * Représente une tentative dans l'historique du jeu.
 *
 * @property time Temps de la tentative (ms depuis le début)
 * @property player_id ID du joueur qui a fait la tentative
 * @property success true si réussite, false si échec
 */
@Serializable
data class TryHistoryEntry(
    val time: Long,
    val player_id: String,
    val success: Boolean
)

/**
 * Payload du message "game_state" envoyé par le serveur.
 * Contient les informations sur l'état actuel de la salle.
 *
 * @property state L'état actuel de la salle
 * @property duration Durée du timer (ms) si timer_before_start
 * @property start_threat Menace initiale (0-100) si game_start
 * @property game_duration Durée totale (ms) si game_start
 * @property win Victoire si end_state
 * @property tryHistory Historique tentatives si end_state
 */
@Serializable
data class GameStatePayload(
    val state: String,
    val duration: Int? = null,
    val start_threat: Int? = null,
    val game_duration: Int? = null,
    val win: Boolean? = null,
    val tryHistory: List<TryHistoryEntry>? = null
) {
    /** Convertit la string state en enum GameStateType */
    fun getStateType(): GameStateType = GameStateType.fromString(state)
}
