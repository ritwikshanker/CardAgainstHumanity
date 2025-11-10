package com.deutschdreamers.cardagainsthumanity.cards

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object CardLoader {

    fun loadCards(context: Context): List<CardPack>? {
        return try {
            val jsonString = context.assets.open("cah-cards-full.json")
                .bufferedReader()
                .use { it.readText() }
            Json.decodeFromString<List<CardPack>>(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
