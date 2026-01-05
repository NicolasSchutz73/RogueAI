package com.example.rogue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.rogue.repository.RoomRepository
import com.example.rogue.ui.navigation.RogueNavigation
import com.example.rogue.ui.theme.RogueTheme
import okhttp3.OkHttpClient

/**
 * Activité principale de l'application.
 */
class MainActivity : ComponentActivity() {

    private val okHttpClient by lazy { OkHttpClient() }
    private val repository by lazy { RoomRepository(okHttpClient) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RogueTheme {
                RogueNavigation(repository = repository)
            }
        }
    }
}
