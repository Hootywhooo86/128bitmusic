package echo.music.iad1tya.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 128bit now-playing HUD: level, XP bar, streak, "+1 XP/min" while playing, and a stepped pixel
 * equalizer. The equalizer is decorative (no audio capture permission needed); it bounces while
 * music plays and rests flat when paused.
 */
@Composable
fun PlayerHud(
  isPlaying: Boolean,
  color: Color,
  modifier: Modifier = Modifier,
  viewModel: GameViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsState()
  val s = state

  Row(
    modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (s != null) {
      Text("LV ${s.level}", style = MaterialTheme.typography.labelLarge, color = color)
      Box(Modifier.width(72.dp)) {
        PixelBlocks(s.levelProgress, color, height = 8.dp, cells = 9)
      }
      if (s.currentStreak > 0) {
        Icon(
          Icons.Rounded.LocalFireDepartment,
          contentDescription = null,
          tint = color,
          modifier = Modifier.size(14.dp)
        )
        Text("${s.currentStreak}", style = MaterialTheme.typography.labelMedium, color = color)
      }
    }
    Box(Modifier.weight(1f)) {
      PixelEqualizer(isPlaying = isPlaying, color = color.copy(alpha = 0.85f))
    }
    if (isPlaying) {
      Text("+1 XP/min", style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.8f))
    }
  }
}

@Composable
private fun PixelEqualizer(isPlaying: Boolean, color: Color, bars: Int = 10, steps: Int = 5) {
  val t by
    rememberInfiniteTransition(label = "eq")
      .animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
      )
  Canvas(Modifier.fillMaxWidth().height(18.dp)) {
    val gap = 2.dp.toPx()
    val w = (size.width - gap * (bars - 1)) / bars
    val cell = (size.height - gap * (steps - 1)) / steps
    for (i in 0 until bars) {
      val level =
        if (!isPlaying) 1
        else {
          val wave = sin(2 * PI * (t * (1 + i % 3) + i * 0.37)).toFloat()
          ((wave + 1) / 2 * (steps - 1)).roundToInt() + 1
        }
      for (j in 0 until level) {
        drawRect(
          color,
          topLeft = Offset(i * (w + gap), size.height - (j + 1) * cell - j * gap),
          size = Size(w, cell)
        )
      }
    }
  }
}
