package com.bit128.music.db.entities

import java.time.LocalDateTime

/** One listening event with just what the game layer needs. */
data class PlayRow(
  val id: Long,
  val timestamp: LocalDateTime,
  val playTime: Long,
  val songId: String,
  val title: String,
)

/** An artist of a song that has been played. */
data class PlayedSongArtist(
  val songId: String,
  val artistId: String,
  val name: String,
  val thumbnailUrl: String?,
)

/** Changes whenever history is added or removed, without loading any of it. */
data class HistoryMark(val lastId: Long, val total: Int)
