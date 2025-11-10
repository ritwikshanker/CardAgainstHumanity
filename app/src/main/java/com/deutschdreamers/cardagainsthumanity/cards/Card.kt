package com.deutschdreamers.cardagainsthumanity.cards

import kotlinx.serialization.Serializable

@Serializable
data class WhiteCard(
    val text: String,
    val pack: Int
)

@Serializable
data class BlackCard(
    val text: String,
    val pick: Int, // Number of white cards to pick
    val pack: Int
)

@Serializable
data class CardPack(
    val name: String,
    val white: List<WhiteCard>,
    val black: List<BlackCard>,
    val official: Boolean
)
