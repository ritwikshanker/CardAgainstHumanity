package com.deutschdreamers.cardagainsthumanity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.deutschdreamers.cardagainsthumanity.game.GameScreen
import com.deutschdreamers.cardagainsthumanity.game.GameViewModel
import com.deutschdreamers.cardagainsthumanity.lobby.LobbyScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Use a direct ViewModelProvider to work around the compiler crash.
        val gameViewModel = ViewModelProvider(this)[GameViewModel::class.java]

        setContent {
            Surface(
                color = MaterialTheme.colorScheme.background
            ) {
                AppNavigation(gameViewModel)
            }
        }
    }
}

@Composable
fun AppNavigation(gameViewModel: GameViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "lobby") {
        composable("lobby") {
            LobbyScreen(
                viewModel = gameViewModel,
                onNavigateToGame = { navController.navigate("game") }
            )
        }
        composable("game") {
            GameScreen(viewModel = gameViewModel)
        }
    }
}
