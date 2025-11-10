package com.deutschdreamers.cardagainsthumanity.lobby

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import com.deutschdreamers.cardagainsthumanity.game.GameViewModel
import com.deutschdreamers.cardagainsthumanity.game.LobbyState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.asPaddingValues

@Composable
fun LobbyScreen(
    viewModel: GameViewModel,
    onNavigateToGame: () -> Unit
) {
    val lobbyState by viewModel.lobbyState.collectAsState()
    val discoveredServices by viewModel.discoveredServices.collectAsState()
    val playerName by viewModel.playerName.collectAsState()
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(WindowInsets.safeDrawing.asPaddingValues())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (lobbyState) {
            LobbyState.IDLE -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Lobby", style = MaterialTheme.typography.headlineMedium, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = playerName,
                            onValueChange = { viewModel.onPlayerNameChange(it) },
                            label = { Text("Enter your name", color = onSurfaceColor) },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = onSurfaceColor)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            viewModel.startHosting()
                            onNavigateToGame()
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Host Game", color = onSurfaceColor)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.startJoining() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Join Game", color = onSurfaceColor)
                        }
                    }
                }
            }
            LobbyState.HOSTING -> {
                // This state is now handled in the GameScreen
            }
            LobbyState.JOINING -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Searching for games...", color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(16.dp))
                        if (discoveredServices.isEmpty()) {
                            Text("No games found.", color = onSurfaceColor)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(discoveredServices) { service ->
                                Button(onClick = {
                                    viewModel.connectToService(service)
                                    onNavigateToGame()
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(text = "Join ${service.serviceName}", color = onSurfaceColor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
