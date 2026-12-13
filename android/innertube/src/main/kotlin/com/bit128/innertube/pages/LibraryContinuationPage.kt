package com.bit128.innertube.pages

import com.bit128.innertube.models.YTItem

data class LibraryContinuationPage(
  val items: List<YTItem>,
  val continuation: String?,
)
