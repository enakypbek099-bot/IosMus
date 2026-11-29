package com.iosmus.app.data

data class Track(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val genre: String,
    val album: String,
    val durationMs: Long,
    val coverPath: String?,
    val fav: Boolean = false,
)
