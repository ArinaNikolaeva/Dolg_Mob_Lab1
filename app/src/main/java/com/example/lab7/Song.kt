package com.example.lab7

import java.io.Serializable
import java.util.UUID

data class Song(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var artist: String,
    var duration: String,
    var genre: String,
    var artistId: Int = 0
) : Serializable


