package com.example.rogue.ui.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.rogue.repository.RoomRepository
import com.example.rogue.ui.lobby.LobbyViewModel

class LobbyViewModelFactory(private val repository: RoomRepository): ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return LobbyViewModel(repository) as T
    }

}
