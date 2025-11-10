package com.deutschdreamers.cardagainsthumanity.network

import com.deutschdreamers.cardagainsthumanity.game.GameState
import kotlinx.serialization.Serializable

@Serializable
data class GameEvent(
    val eventType: EventType,
    val payload: String? = null // JSON-encoded payload
)

@Serializable
enum class EventType {
    PLAYER_JOINED,
    GAME_STATE_UPDATE,
    CARD_SUBMITTED,
    WINNER_SELECTED
}
