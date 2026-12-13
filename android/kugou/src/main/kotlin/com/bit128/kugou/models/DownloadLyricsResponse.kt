package com.bit128.kugou.models

import kotlinx.serialization.Serializable

@Serializable
data class DownloadLyricsResponse(
  val content: String,
)
