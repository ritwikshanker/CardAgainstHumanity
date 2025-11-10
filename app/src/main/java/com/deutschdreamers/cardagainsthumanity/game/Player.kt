package com.deutschdreamers.cardagainsthumanity.game

import kotlinx.serialization.Serializable

@Serializable
data class Player(
    val id: String,
    val name: String,
    val isCardCzar: Boolean = false,
    val isHost: Boolean = false
)
