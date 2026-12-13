package com.bit128.innertube.models.body

import com.bit128.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class SearchBody(
  val context: Context,
  val query: String?,
  val params: String?,
)
