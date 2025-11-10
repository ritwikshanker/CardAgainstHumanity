package com.deutschdreamers.cardagainsthumanity.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val localPlayer by viewModel.localPlayer.collectAsState()
    val backgroundColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(WindowInsets.safeDrawing.asPaddingValues()),
    ) {
        // Debug: Show current phase
        Text("Current phase: ${gameState.gamePhase}", color = MaterialTheme.colorScheme.onBackground)
        if (localPlayer == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Setting up game...", color = MaterialTheme.colorScheme.onBackground)
            }
            return
        }
        when (gameState.gamePhase) {
            GamePhase.WAITING -> WaitingRoomScreen(viewModel)
            GamePhase.SUBMITTING -> SubmittingScreen(viewModel)
            GamePhase.JUDGING -> JudgingScreen(viewModel)
            GamePhase.END_ROUND -> EndRoundScreen(viewModel)
        }
    }
}

@Composable
fun WaitingRoomScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val localPlayer by viewModel.localPlayer.collectAsState()
    val backgroundColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Waiting Room", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Players:", color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))
        gameState.players.forEach {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(it.name, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        if (localPlayer?.isHost == true) {
            Button(onClick = { viewModel.beginGame() }) {
                Text("Start Game")
            }
        } else {
            Text("Waiting for the host to start the game...", color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
fun SubmittingScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val selectedCards by viewModel.selectedCards.collectAsState()
    val localPlayer by viewModel.localPlayer.collectAsState()
    val isCardCzar = localPlayer?.isCardCzar ?: false
    val backgroundColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        gameState.currentBlackCard?.let {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(text = it.text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        if (isCardCzar) {
            Text("You are the Card Czar. Waiting for submissions...", color = MaterialTheme.colorScheme.onBackground)
        } else {
            val hand = gameState.playerHands[localPlayer?.id] ?: emptyList()
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(hand) { card ->
                    val isSelected = selectedCards.contains(card)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectCard(card) }
                            .then(
                                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)) else Modifier
                            ),
                        shape = RoundedCornerShape(8.dp),
                        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(text = card.text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            val pickCount = gameState.currentBlackCard?.pick ?: 1
            if (selectedCards.size == pickCount) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { viewModel.submitSelectedCards() }) {
                    Text("Submit")
                }
            }
        }
    }
}

@Composable
fun JudgingScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val localPlayer by viewModel.localPlayer.collectAsState()
    val isCardCzar = localPlayer?.isCardCzar ?: false
    val backgroundColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Show the current black card/question at the top
        gameState.currentBlackCard?.let {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(text = it.text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Text("Judging Phase", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
            items(gameState.submittedCards.entries.toList()) { (playerId, submission) ->
                val playerName = gameState.players.find { it.id == playerId }?.name ?: "Unknown Player"
                Column {
                    submission.forEach { card ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(text = card.text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (isCardCzar) {
                        Button(onClick = { viewModel.selectWinner(playerId, submission) }) {
                            Text(text = "Choose $playerName")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EndRoundScreen(viewModel: GameViewModel) {
    val gameState by viewModel.gameState.collectAsState()
    val localPlayer by viewModel.localPlayer.collectAsState()
    val isHost = localPlayer?.isHost ?: false
    val backgroundColor = MaterialTheme.colorScheme.background
    val winnerPlayer = gameState.players.find { it.id == gameState.roundWinner }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Round Over!", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        if (winnerPlayer != null && gameState.winningSubmission != null) {
            Text("${winnerPlayer.name} won with:", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            gameState.winningSubmission!!.forEach { card ->
                Card(
                    modifier = Modifier.padding(vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(text = card.text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Scoreboard(scores = gameState.scores, players = gameState.players)
        Spacer(modifier = Modifier.height(32.dp))
        if (isHost) {
            Button(onClick = { viewModel.startNextRound() }) {
                Text("Next Round")
            }
        } else {
            Text("Waiting for host to start the next round...", color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
fun Scoreboard(scores: Map<String, Int>, players: List<Player>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Scoreboard", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(8.dp))
        players.forEach { player ->
            val score = scores[player.id] ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = player.name, color = MaterialTheme.colorScheme.onBackground)
                Text(text = score.toString(), color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}