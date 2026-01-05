package com.example.rogue.ui.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rogue.data.CreateRoomRequest
import com.example.rogue.data.CreateRoomResponse
import com.example.rogue.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 *  ViewModel responsable de la gestion de la création d'une "room".
 *  @param repository : Instance de RoomRepository pour accéder aux données et effectuer des opérations.
 */
class RoomViewModel(private val repository: RoomRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<CreateRoomResponse>>(UiState.Idle)
    val uiState: StateFlow<UiState<CreateRoomResponse>> = _uiState

    /**
     * Crée une nouvelle "room" en utilisant les données fournies dans [request].
     * Met à jour l'état UI en fonction du résultat de l'opération (succès, erreur, chargement).
     *
     * @param request : Données nécessaires pour créer une "room".
     */
    fun createRoom(request: CreateRoomRequest) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            runCatching { // try-catch
                repository.createRoom(request)
            }.onSuccess { response ->
                _uiState.value = UiState.Success(response)
            }.onFailure { error ->
                _uiState.value = UiState.Error(error.message ?: "Erreur inconnue")
            }
        }
    }

    /**
     * Réinitialise l'état UI à son état initial.
     */
    fun resetState() {
        _uiState.value = UiState.Idle
    }
}

/**
 * Classe sealed représentant les différents états possibles de l'UI.
 * Utilisée pour gérer les états de chargement, succès, erreur et inactivité.
 *
 * @param T : Type générique pour les données associées à l'état de succès.
 */
sealed class UiState<out T> {
    data object Idle : UiState<Nothing>()
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
