package com.bit128.music.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

/**
 * Counts 0, 1, ... [steps] - 1 and wraps, one step every [stepMs], for sprite-style animation.
 * Only runs while [running], holds its position when stopped, and pauses with the app in the
 * background. Read the value while drawing, not composing, so a step only redraws.
 */
@Composable
fun rememberPixelTicker(running: Boolean, steps: Int, stepMs: Long): IntState {
  val step = remember { mutableIntStateOf(0) }
  LaunchedEffect(running, steps, stepMs) {
    while (running) {
      delay(stepMs)
      withFrameNanos {} // suspends while the app isn't visible
      step.intValue = (step.intValue + 1) % steps
    }
  }
  return step
}
