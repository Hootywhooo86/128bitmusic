package com.bit128.innertube.pages

import com.bit128.innertube.models.SongItem

data class PlaylistContinuationPage(
  val songs: List<SongItem>,
  val continuation: String?,
)
