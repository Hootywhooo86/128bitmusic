package com.bit128.innertube.pages

import com.bit128.innertube.models.AlbumItem

data class ExplorePage(
  val newReleaseAlbums: List<AlbumItem>,
  val moodAndGenres: List<MoodAndGenres.Item>,
)
