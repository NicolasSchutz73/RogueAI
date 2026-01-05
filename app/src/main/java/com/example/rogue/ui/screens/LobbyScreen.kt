package com.example.rogue.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rogue.data.websocket.Player
import com.example.rogue.ui.lobby.LobbyUiState
import com.example.rogue.ui.lobby.LobbyViewModel

@Composable
fun LobbyScreen(
    viewModel: LobbyViewModel,
    roomCode: String,
    onGameStart: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Connexion au lobby au premier affichage
    LaunchedEffect(roomCode) {
        viewModel.connectToLobby(roomCode)
    }

    // Navigation automatique vers le jeu quand la partie démarre
    LaunchedEffect(state) {
        if (state is LobbyUiState.GameStarted) {
            onGameStart()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val currentState = state) {
            is LobbyUiState.Loading -> LoadingLobbyScreen()

            is LobbyUiState.InLobby -> InLobbyScreen(
                state = currentState,
                onToggleReady = { isReady ->
                    viewModel.setReadyStatus(!isReady)
                },
                onBackClick = onBackClick
            )

            is LobbyUiState.Countdown -> CountdownScreen(
                durationMs = currentState.durationMs
            )

            is LobbyUiState.GameStarted -> {
                // Navigation gérée par LaunchedEffect
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Démarrage de la partie...",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            is LobbyUiState.Error -> ErrorLobbyScreen(
                message = currentState.message,
                onBackClick = onBackClick
            )
        }
    }
}

/**
 * Écran de chargement lors de la connexion WebSocket.
 */
@Composable
private fun LoadingLobbyScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Connexion au lobby...",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

/**
 * Écran principal du lobby avec liste des joueurs.
 */
@Composable
private fun InLobbyScreen(
    state: LobbyUiState.InLobby,
    onToggleReady: (Boolean) -> Unit,
    onBackClick: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // En-tête avec titre et code salle
        Text(
            text = "LOBBY",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Code de salle
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Code de la salle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = state.roomCode,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Liste des joueurs
        Text(
            text = "Joueurs (${state.players.size})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.players) { player ->
                PlayerCard(player = player)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Bouton Ready
        Button(
            onClick = { onToggleReady(state.isReady) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = if (state.isReady) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            } else {
                ButtonDefaults.buttonColors()
            }
        ) {
            Text(
                text = if (state.isReady) "Annuler" else "Prêt",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }

        // Indicateur de statut
        if (state.canStart && state.players.all { it.ready }) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "En attente du démarrage...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (!state.canStart) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "En attente de joueurs...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (onBackClick != null) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onBackClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Quitter le lobby")
            }
        }
    }
}

/**
 * Carte affichant les informations d'un joueur.
 */
@Composable
private fun PlayerCard(player: Player) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.titleMedium
            )

            // Indicateur ready
            Text(
                text = if (player.ready) "✓" else "✗",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = if (player.ready) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

/**
 * Écran de compte à rebours avant le début de la partie.
 */
@Composable
private fun CountdownScreen(durationMs: Int) {
    var countdown by remember { mutableIntStateOf(durationMs / 1000) }

    LaunchedEffect(durationMs) {
        while (countdown > 0) {
            kotlinx.coroutines.delay(1000L)
            countdown--
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "La partie commence dans...",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "$countdown",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 120.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Écran d'erreur de connexion.
 */
@Composable
private fun ErrorLobbyScreen(
    message: String,
    onBackClick: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Erreur de connexion",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.error
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (onBackClick != null) {
            Button(
                onClick = onBackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Retour à l'accueil",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
