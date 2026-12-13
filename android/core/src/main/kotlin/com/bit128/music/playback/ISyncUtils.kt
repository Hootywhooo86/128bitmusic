package com.bit128.music.playback

import com.bit128.music.db.entities.SongEntity

interface ISyncUtils {
  fun likeSong(song: SongEntity)
}
