package com.bit128.innertube.models.body

import com.bit128.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetTranscriptBody(
  val context: Context,
  val params: String,
)
