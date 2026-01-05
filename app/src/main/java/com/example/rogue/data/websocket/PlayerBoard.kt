package com.example.rogue.data.websocket

import kotlinx.serialization.Serializable

/**
 * Payload du message "player_board" envoyé par le serveur.
 * Contient l'état complet du plateau de jeu pour un joueur.
 *
 * @property board Le plateau avec les commandes du joueur
 * @property instruction L'instruction en cours à exécuter (null si aucune)
 * @property threat Le niveau de menace actuel (0-100)
 */
@Serializable
data class PlayerBoardPayload(
    val board: Board,
    val instruction: Instruction? = null,
    val threat: Int
)

/**
 * Le plateau de jeu contenant les commandes du joueur.
 *
 * @property commands Liste des 4 commandes assignées au joueur
 */
@Serializable
data class Board(
    val commands: List<Command>
)

/**
 * Représente une commande sur le plateau de jeu.
 * Peut être de type Toggle ou Slider.
 *
 * @property id Identifiant unique de la commande (ex: "cross_validation")
 * @property name Nom affiché de la commande (ex: "Validation croisée")
 * @property type Type de commande ("toggle" ou "slider")
 * @property styleType Style visuel ("toggle", "lever_button", "slider")
 * @property label Label optionnel de la commande
 * @property actual_status État actuel ("active"/"inactive" pour toggle, valeur numérique pour slider)
 * @property action_possible Actions possibles (["toggle"] ou ["1","2","3","4","5"])
 */
@Serializable
data class Command(
    val id: String,
    val name: String,
    val type: String,
    val styleType: String,
    val label: String = "",
    val actual_status: String,
    val action_possible: List<String>
) {
    /**
     * Vérifie si la commande est un toggle.
     */
    fun isToggle(): Boolean = type == "toggle"

    /**
     * Vérifie si la commande est un slider.
     */
    fun isSlider(): Boolean = type == "slider"

    /**
     * Retourne l'état actif/inactif pour un toggle.
     */
    fun isActive(): Boolean = actual_status == "active"

    /**
     * Retourne la valeur numérique pour un slider.
     */
    fun getSliderValue(): Int = actual_status.toIntOrNull() ?: 0
}

/**
 * Représente une instruction à exécuter.
 *
 * @property command_id L'ID de la commande ciblée
 * @property timeout Temps restant pour exécuter l'instruction (ms)
 * @property timestampCreation Timestamp de création de l'instruction
 * @property command_type Type de commande attendu
 * @property instruction_text Texte de l'instruction à afficher
 * @property expected_status État attendu après exécution
 */
@Serializable
data class Instruction(
    val command_id: String,
    val timeout: Int,
    val timestampCreation: Long? = null,
    val command_type: String,
    val instruction_text: String,
    val expected_status: String
)
