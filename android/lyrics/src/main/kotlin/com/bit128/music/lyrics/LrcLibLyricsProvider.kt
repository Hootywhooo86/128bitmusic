package com.bit128.music.lyrics

import android.content.Context
import com.bit128.lrclib.LrcLib
import com.bit128.music.constants.EnableLrcLibKey
import com.bit128.music.utils.dataStore
import com.bit128.music.utils.get

object LrcLibLyricsProvider : LyricsProvider {
  override val name = "LrcLib"

  override fun isEnabled(context: Context): Boolean = context.dataStore[EnableLrcLibKey] ?: true

  override suspend fun getLyrics(
    id: String,
    title: String,
    artist: String,
    duration: Int,
    album: String?,
  ): Result<String> = LrcLib.getLyrics(title, artist, duration, album)

  override suspend fun getAllLyrics(
    id: String,
    title: String,
    artist: String,
    duration: Int,
    album: String?,
    callback: (String) -> Unit,
  ) {
    LrcLib.getAllLyrics(title, artist, duration, album, callback)
  }
}
