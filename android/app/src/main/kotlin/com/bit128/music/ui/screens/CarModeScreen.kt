package com.bit128.music.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.bit128.music.LocalPlayerConnection
import com.bit128.music.R
import com.bit128.music.ui.theme.PixelCornerShape
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/**
 * Car mode: huge arcade buttons, big text, screen stays on. Works in portrait (phone mount) and
 * landscape (dash mount). Nothing small enough to need a second look.
 */
@Composable
fun CarModeScreen(navController: NavController) {
  val context = LocalContext.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val metadata by playerConnection.mediaMetadata.collectAsState()
  val isPlaying by playerConnection.isPlaying.collectAsState()
  val currentSong by playerConnection.currentSong.collectAsState(initial = null)
  val shuffle by playerConnection.shuffleModeEnabled.collectAsState()
  val haptic = LocalHapticFeedback.current

  DisposableEffect(Unit) {
    val window = (context as? Activity)?.window
    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
  }
  BackHandler { navController.popBackStack() }

  var clock by remember { mutableStateOf("") }
  LaunchedEffect(Unit) {
    val fmt = DateTimeFormatter.ofPattern("h:mm")
    while (true) {
      clock = LocalTime.now().format(fmt)
      delay(5_000)
    }
  }

  val bg = Color(0xFF0B0B16)
  val accent = MaterialTheme.colorScheme.primary
  val accent2 = MaterialTheme.colorScheme.secondary
  fun tap(action: () -> Unit) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    action()
  }

  val info: @Composable (Modifier) -> Unit = { mod ->
    Column(mod, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        Modifier.size(150.dp).clip(PixelCornerShape(8.dp)).background(Color.Black).border(4.dp, accent, PixelCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = metadata?.thumbnailUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().padding(4.dp),
        )
      }
      Text(
        metadata?.title ?: "Nothing playing",
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
      )
      Text(
        metadata?.artists?.joinToString { it.name }.orEmpty(),
        style = MaterialTheme.typography.titleLarge,
        color = accent2,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  val controls: @Composable (Modifier) -> Unit = { mod ->
    Column(mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth().weight(2f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CarButton(R.drawable.skip_previous, "Previous", accent, 64.dp) { tap { playerConnection.seekToPrevious() } }
        CarButton(
          if (isPlaying) R.drawable.pause else R.drawable.play,
          if (isPlaying) "Pause" else "Play",
          accent,
          84.dp,
          filled = true,
          weight = 1.4f,
        ) {
          tap { playerConnection.togglePlayPause() }
        }
        CarButton(R.drawable.skip_next, "Next", accent, 64.dp) { tap { playerConnection.seekToNext() } }
      }
      Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CarButton(
          if (currentSong?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border,
          "Like",
          accent2,
          44.dp,
        ) {
          tap { playerConnection.toggleLike() }
        }
        CarButton(if (shuffle) R.drawable.shuffle_on else R.drawable.shuffle, "Shuffle", accent2, 44.dp, filled = shuffle) {
          tap { playerConnection.player.shuffleModeEnabled = !shuffle }
        }
        CarButton(R.drawable.close, "Exit car mode", MaterialTheme.colorScheme.outline, 44.dp) {
          navController.popBackStack()
        }
      }
    }
  }

  BoxWithConstraints(Modifier.fillMaxSize().background(bg).safeDrawingPadding().padding(16.dp)) {
    val landscape = maxWidth > maxHeight
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("CAR MODE", style = MaterialTheme.typography.labelLarge, color = accent, modifier = Modifier.weight(1f))
        Text(clock, style = MaterialTheme.typography.headlineSmall, color = Color.White)
      }
      if (landscape) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
          info(Modifier.weight(1f))
          controls(Modifier.weight(1.3f).fillMaxHeight())
        }
      } else {
        info(Modifier.fillMaxWidth().padding(vertical = 8.dp))
        controls(Modifier.fillMaxWidth().weight(1f))
      }
    }
  }
}

@Composable
private fun RowScope.CarButton(
  icon: Int,
  label: String,
  color: Color,
  iconSize: Dp,
  filled: Boolean = false,
  weight: Float = 1f,
  onClick: () -> Unit,
) {
  val shape = PixelCornerShape(10.dp)
  Box(
    Modifier.weight(weight)
      .fillMaxHeight()
      .clip(shape)
      .background(if (filled) color else color.copy(alpha = 0.12f))
      .border(4.dp, color, shape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painterResource(icon),
      contentDescription = label,
      tint = if (filled) Color(0xFF0B0B16) else color,
      modifier = Modifier.size(iconSize),
    )
  }
}
