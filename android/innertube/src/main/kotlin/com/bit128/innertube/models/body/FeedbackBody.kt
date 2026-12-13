package com.bit128.innertube.models.body

import com.bit128.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class FeedbackBody(
  val context: Context,
  val feedbackTokens: List<String>,
  val isFeedbackTokenUnencrypted: Boolean = false,
  val shouldMerge: Boolean = false,
)
