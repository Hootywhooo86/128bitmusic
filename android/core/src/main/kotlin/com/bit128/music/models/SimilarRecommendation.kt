package com.bit128.music.models

import com.bit128.innertube.models.YTItem
import com.bit128.music.db.entities.LocalItem

data class SimilarRecommendation(
  val title: LocalItem,
  val items: List<YTItem>,
)
