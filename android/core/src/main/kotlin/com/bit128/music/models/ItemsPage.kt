package com.bit128.music.models

import com.bit128.innertube.models.YTItem

data class ItemsPage(
  val items: List<YTItem>,
  val continuation: String?,
)
