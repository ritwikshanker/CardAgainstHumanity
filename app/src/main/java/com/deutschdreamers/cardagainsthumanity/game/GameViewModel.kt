package com.deutschdreamers.cardagainsthumanity.game

import android.app.Application
import android.net.nsd.NsdServiceInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deutschdreamers.cardagainsthumanity.cards.BlackCard
import com.deutschdreamers.cardagainsthumanity.cards.CardLoader
import com.deutschdreamers.cardagainsthumanity.cards.WhiteCard
import com.deutschdreamers.cardagainsthumanity.network.EventType
import com.deutschdreamers.cardagainsthumanity.network.GameEvent
import com.deutschdreamers.cardagainsthumanity.network.NetworkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

enum class LobbyState {
    IDLE,
    HOSTING,
    JOINING
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val networkManager = NetworkManager(application)

    // Game State
    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _selectedCards = MutableStateFlow<List<WhiteCard>>(emptyList())
    val selectedCards: StateFlow<List<WhiteCard>> = _selectedCards.asStateFlow()

    private val _localPlayer = MutableStateFlow<Player?>(null)
    val localPlayer: StateFlow<Player?> = _localPlayer.asStateFlow()

    // Lobby State
    private val _lobbyState = MutableStateFlow(LobbyState.IDLE)
    val lobbyState: StateFlow<LobbyState> = _lobbyState.asStateFlow()

    val discoveredServices: StateFlow<List<NsdServiceInfo>> = networkManager.discoveredServices

    private val _playerName = MutableStateFlow("Player")
    val playerName: StateFlow<String> = _playerName.asStateFlow()

    private var allWhiteCards: List<WhiteCard> = emptyList()
    private var allBlackCards: List<BlackCard> = emptyList()
    private val localPlayerId = UUID.randomUUID().toString()

    init {
        viewModelScope.launch {
            loadAllCards()
            networkManager.gameEvents.collect { event ->
                handleGameEvent(event)
            }
        }
    }

    fun onPlayerNameChange(name: String) {
        _playerName.value = name
    }

    // LOBBY LOGIC
    fun startHosting() {
        _lobbyState.value = LobbyState.HOSTING
        networkManager.startBroadcasting()
        val hostPlayer = Player(id = localPlayerId, name = playerName.value, isHost = true, isCardCzar = false) // Host is not Czar locally
        _localPlayer.value = hostPlayer
        startGame(hostPlayer)
    }

    fun startJoining() {
        _lobbyState.value = LobbyState.JOINING
        networkManager.startDiscovery()
    }

    fun connectToService(serviceInfo: NsdServiceInfo) {
        networkManager.connectToService(serviceInfo)
        val clientPlayer = Player(id = localPlayerId, name = playerName.value, isHost = false, isCardCzar = false) // Don't set Czar locally
        _localPlayer.value = clientPlayer
        val event = GameEvent(EventType.PLAYER_JOINED, Json.encodeToString(clientPlayer))
        networkManager.sendEvent(event)
    }

    // GAME LOGIC
    private fun handleGameEvent(event: GameEvent) {
        when (event.eventType) {
            EventType.PLAYER_JOINED -> if (localPlayer.value?.isHost == true) {
                val player = Json.decodeFromString<Player>(event.payload!!)
                addPlayer(player)
            }
            EventType.GAME_STATE_UPDATE -> {
                event.payload?.let {
                    val newState = Json.decodeFromString<GameState>(it)
                    _gameState.value = newState
                    // Always update local player from the latest game state
                    _localPlayer.value = newState.players.find { p -> p.id == localPlayerId }
                }
            }
            EventType.CARD_SUBMITTED -> if (localPlayer.value?.isHost == true) {
                val submission = Json.decodeFromString<Pair<String, List<WhiteCard>>>(event.payload!!)
                submitCards(submission.first, submission.second)
            }
            EventType.WINNER_SELECTED -> if (localPlayer.value?.isHost == true) {
                 val winnerInfo = Json.decodeFromString<Pair<String, List<WhiteCard>>>(event.payload!!)
                 updateScoresAndEndRound(winnerInfo.first, winnerInfo.second)
            }
        }
    }

    private fun startGame(hostPlayer: Player) {
        // Host is always Czar in the game state
        val czarPlayer = hostPlayer.copy(isCardCzar = true)
        val newGameState = GameState(
            players = listOf(czarPlayer),
            scores = mapOf(czarPlayer.id to 0),
            gamePhase = GamePhase.WAITING // Start in waiting room
        )
        _gameState.value = newGameState
        // Immediately update local player from game state
        _localPlayer.value = newGameState.players.find { it.id == localPlayerId }
        broadcastGameState()
    }

    fun beginGame() { // Called by host to move from WAITING to SUBMITTING
        if (localPlayer.value?.isHost != true) return

        var currentDeck = allWhiteCards
        val hands = mutableMapOf<String, List<WhiteCard>>()
        _gameState.value.players.forEach { player ->
            val hand = currentDeck.take(10)
            currentDeck = currentDeck.drop(10)
            hands[player.id] = hand
        }
        allWhiteCards = currentDeck

        if (allBlackCards.isEmpty()) return
        val blackCard = allBlackCards.first()
        allBlackCards = allBlackCards.drop(1)

        _gameState.value = _gameState.value.copy(
            gamePhase = GamePhase.SUBMITTING,
            currentBlackCard = blackCard,
            playerHands = hands
        )
        broadcastGameState()
    }

    private fun addPlayer(player: Player) {
        // Always set new player as not Czar
        val newPlayer = player.copy(isCardCzar = false)
        val updatedPlayers = _gameState.value.players + newPlayer
        val updatedScores = _gameState.value.scores.toMutableMap().also { it[newPlayer.id] = 0 }
        val updatedHands = _gameState.value.playerHands.toMutableMap()
        // If game is in progress, deal a hand to the new player
        if (_gameState.value.gamePhase == GamePhase.SUBMITTING || _gameState.value.gamePhase == GamePhase.JUDGING || _gameState.value.gamePhase == GamePhase.END_ROUND) {
            val hand = allWhiteCards.take(10)
            allWhiteCards = allWhiteCards.drop(10)
            updatedHands[newPlayer.id] = hand
        }
        _gameState.value = _gameState.value.copy(players = updatedPlayers, scores = updatedScores, playerHands = updatedHands)
        broadcastGameState()
    }

    fun selectCard(card: WhiteCard) {
        val currentSelection = _selectedCards.value.toMutableList()
        if (currentSelection.contains(card)) {
            currentSelection.remove(card)
        } else {
            val pickCount = _gameState.value.currentBlackCard?.pick ?: 1
            if (currentSelection.size < pickCount) {
                currentSelection.add(card)
            }
        }
        _selectedCards.value = currentSelection
    }

    fun submitSelectedCards() {
        val playerId = _localPlayer.value?.id ?: return
        val submission = playerId to _selectedCards.value
        val event = GameEvent(EventType.CARD_SUBMITTED, Json.encodeToString(submission))
        networkManager.sendEvent(event)
        _selectedCards.value = emptyList()
    }

    private fun submitCards(playerId: String, cards: List<WhiteCard>) {
        val nonCzarPlayers = _gameState.value.players.filter { !it.isCardCzar }
        val czarPlayers = _gameState.value.players.filter { it.isCardCzar }
        // Debug log: print Czar and non-Czar players
        println("[DEBUG] Czar players: " + czarPlayers.map { it.id })
        println("[DEBUG] Non-Czar players: " + nonCzarPlayers.map { it.id })
        // Only allow non-Czar players to submit
        if (_gameState.value.players.find { it.id == playerId }?.isCardCzar == true) return
        val currentSubmissions = _gameState.value.submittedCards.toMutableMap()
        currentSubmissions[playerId] = cards
        _gameState.value = _gameState.value.copy(submittedCards = currentSubmissions)
        println("[DEBUG] Submitted: " + _gameState.value.submittedCards.keys)
        if (_gameState.value.submittedCards.keys.size >= nonCzarPlayers.size) {
            _gameState.value = _gameState.value.copy(gamePhase = GamePhase.JUDGING)
            println("[DEBUG] Game phase set to JUDGING")
            broadcastGameState()
        } else {
            broadcastGameState()
        }
    }

    fun selectWinner(winnerId: String, submission: List<WhiteCard>) {
        val event = GameEvent(EventType.WINNER_SELECTED, Json.encodeToString(winnerId to submission))
        networkManager.sendEvent(event)
        // Instantly update host UI for responsiveness
        if (localPlayer.value?.isHost == true) {
            updateScoresAndEndRound(winnerId, submission)
        }
    }

    private fun updateScoresAndEndRound(winnerId: String, submission: List<WhiteCard>) {
        val currentScores = _gameState.value.scores.toMutableMap()
        currentScores[winnerId] = (currentScores[winnerId] ?: 0) + 1
        _gameState.value = _gameState.value.copy(
            scores = currentScores,
            roundWinner = winnerId,
            winningSubmission = submission,
            gamePhase = GamePhase.END_ROUND
        )
        broadcastGameState()
    }

    fun startNextRound() {
        if (localPlayer.value?.isHost != true) return
        val oldPlayers = _gameState.value.players
        val currentCzarIndex = oldPlayers.indexOfFirst { it.isCardCzar }
        val nextCzarIndex = if (currentCzarIndex == -1) 0 else (currentCzarIndex + 1) % oldPlayers.size
        val newPlayers = oldPlayers.mapIndexed { index, player ->
            player.copy(isCardCzar = index == nextCzarIndex)
        }

        // Deal new cards
        var currentDeck = allWhiteCards
        val hands = _gameState.value.playerHands.toMutableMap()
        newPlayers.forEach { player ->
            val handList = hands[player.id]?.toMutableList() ?: mutableListOf()
            val cardsToDeal = 10 - handList.size
            if (cardsToDeal > 0) {
                if(currentDeck.size < cardsToDeal) return // Or reshuffle, for now just stop
                val newCards = currentDeck.take(cardsToDeal)
                handList.addAll(newCards)
                currentDeck = currentDeck.drop(cardsToDeal)
            }
            hands[player.id] = handList
        }
        allWhiteCards = currentDeck

        // Draw new black card
        if (allBlackCards.isEmpty()) return // Or reshuffle
        val newBlackCard = allBlackCards.first()
        allBlackCards = allBlackCards.drop(1)

        // Atomic update
        _gameState.value = _gameState.value.copy(
            players = newPlayers,
            submittedCards = emptyMap(), // Clear submissions for new round
            roundWinner = null,
            winningSubmission = null,
            gamePhase = GamePhase.SUBMITTING,
            currentBlackCard = newBlackCard,
            playerHands = hands
        )
        _localPlayer.value = _gameState.value.players.find { it.id == localPlayerId }
        broadcastGameState()
    }

    private fun broadcastGameState() {
        if (localPlayer.value?.isHost == true) {
            val gameStateJson = Json.encodeToString(_gameState.value)
            networkManager.sendEvent(GameEvent(EventType.GAME_STATE_UPDATE, gameStateJson))
        }
    }

    private fun loadAllCards() {
        val cardPacks = CardLoader.loadCards(getApplication()) ?: return
        allWhiteCards = cardPacks.flatMap { it.white }.shuffled()
        allBlackCards = cardPacks.flatMap { it.black }.shuffled()
    }

    override fun onCleared() {
        super.onCleared()
        networkManager.stop()
    }
}