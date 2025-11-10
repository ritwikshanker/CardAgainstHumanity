package com.deutschdreamers.cardagainsthumanity.game

import com.deutschdreamers.cardagainsthumanity.cards.BlackCard
import com.deutschdreamers.cardagainsthumanity.cards.WhiteCard
import kotlinx.serialization.Serializable

@Serializable
data class GameState(
    val players: List<Player> = emptyList(),
    val currentBlackCard: BlackCard? = null,
    val playerHands: Map<String, List<WhiteCard>> = emptyMap(), // Player ID -> Hand
    val submittedCards: Map<String, List<WhiteCard>> = emptyMap(), // Player ID -> Submission
    val scores: Map<String, Int> = emptyMap(), // Player ID -> Score
    val gamePhase: GamePhase = GamePhase.WAITING,
    val roundWinner: String? = null, // Player ID
    val winningSubmission: List<WhiteCard>? = null
)

@Serializable
enum class GamePhase {
    WAITING,
    SUBMITTING,
    JUDGING,
    END_ROUND
}
