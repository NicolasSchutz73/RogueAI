package com.example.rogue.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.rogue.ui.factory.GameViewModelFactory
import com.example.rogue.ui.factory.LobbyViewModelFactory
import com.example.rogue.ui.factory.RoomViewModelFactory
import com.example.rogue.ui.game.GameViewModel
import com.example.rogue.ui.lobby.LobbyViewModel
import com.example.rogue.ui.room.RoomViewModel
import com.example.rogue.ui.screens.CreateRoomScreen
import com.example.rogue.ui.screens.GameScreen
import com.example.rogue.ui.screens.HomeScreen
import com.example.rogue.ui.screens.JoinRoomScreen
import com.example.rogue.ui.screens.LobbyScreen
import com.example.rogue.repository.RoomRepository

/**
 * Définit les routes et les écrans de l'application.
 *
 */
sealed class Screen(val route: String) {
    object Home : Screen("home")

    object CreateRoom : Screen("create_room")

    object JoinRoom : Screen("join_room")

    object Lobby : Screen("lobby/{roomCode}") {
        fun createRoute(roomCode: String) = "lobby/$roomCode"
    }

    object Game : Screen("game/{roomCode}") {
        fun createRoute(roomCode: String) = "game/$roomCode"
    }
}

@Composable
fun RogueNavigation(
    repository: RoomRepository,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        // Écran d'accueil
        composable(Screen.Home.route) {
            HomeScreen(
                onCreateRoomClick = {
                    navController.navigate(Screen.CreateRoom.route)
                },
                onJoinRoomClick = {
                    navController.navigate(Screen.JoinRoom.route)
                }
            )
        }

        // Écran de création de salle
        composable(Screen.CreateRoom.route) {
            val roomViewModel: RoomViewModel = viewModel(
                factory = RoomViewModelFactory(repository)
            )

            CreateRoomScreen(
                viewModel = roomViewModel,
                onBackClick = {
                    roomViewModel.resetState()
                    navController.navigateUp()
                },
                onNavigateToLobby = { roomCode ->
                    navController.navigate(Screen.Lobby.createRoute(roomCode)) {
                        // Supprime CreateRoom de la pile pour éviter de revenir en arrière
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        // Écran pour rejoindre une salle
        composable(Screen.JoinRoom.route) {
            JoinRoomScreen(
                onJoinClick = { roomCode ->
                    navController.navigate(Screen.Lobby.createRoute(roomCode)) {
                        // Supprime JoinRoom de la pile pour éviter de revenir en arrière
                        popUpTo(Screen.Home.route)
                    }
                },
                onBackClick = {
                    navController.navigateUp()
                }
            )
        }

        // Écran Lobby : route paramétrée pour récupérer le roomCode et créer le LobbyViewModel.
        composable(
            route = Screen.Lobby.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomCode = backStackEntry.arguments?.getString("roomCode") ?: ""

            // Crée le LobbyViewModel avec le repository
            val lobbyViewModel: LobbyViewModel = viewModel(
                factory = LobbyViewModelFactory(repository)
            )

            LobbyScreen(
                viewModel = lobbyViewModel,
                roomCode = roomCode,
                onGameStart = {
                    navController.navigate(Screen.Game.createRoute(roomCode)) {
                        // Supprime Lobby de la pile pour éviter de revenir en arrière
                        popUpTo(Screen.Home.route)
                    }
                },
                onBackClick = {
                    navController.navigate(Screen.Home.route) {
                        // Vide toute la pile et retourne à l'accueil
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                }
            )
        }

        // Écran de jeu
        composable(
            route = Screen.Game.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomCode = backStackEntry.arguments?.getString("roomCode") ?: ""

            // Crée le GameViewModel avec le repository
            val gameViewModel: GameViewModel = viewModel(
                factory = GameViewModelFactory(repository)
            )

            GameScreen(
                viewModel = gameViewModel,
                roomCode = roomCode,
                onGameEnd = { _ ->
                    // Reste sur GameScreen pour afficher l'écran de fin
                },
                onBackClick = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                }
            )
        }
    }
}
