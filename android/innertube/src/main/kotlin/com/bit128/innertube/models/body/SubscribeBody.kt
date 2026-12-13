package com.bit128.innertube.models.body

import com.bit128.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class SubscribeBody(
  val channelIds: List<String>,
  val context: Context,
)
