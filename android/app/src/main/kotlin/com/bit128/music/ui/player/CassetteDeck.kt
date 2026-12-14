package com.bit128.music.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import coil3.compose.AsyncImage
import com.bit128.music.LocalPlayerConnection
import com.bit128.music.ui.theme.PixelCornerShape
import kotlin.math.floor

/** Settings → PixMix → Cassette deck player. */
val CassetteDeckKey = booleanPreferencesKey("cassette_deck_player")

private val TapePink = Color(0xFFFF5D8F)
private val TapePinkDark = Color(0xFFC23A6B)
private val TapeHighlight = Color(0xFFFFB3CB)
private val LabelCream = Color(0xFFF4F1FF)
private val StripeOrange = Color(0xFFFF9F1C)
private val Navy = Color(0xFF0B0B16)
private val WindowNavy = Color(0xFF141428)
private val ReelTeal = Color(0xFF2DD4BF)

/**
 * PixMix cassette deck: the player artwork drawn as the pink PixMix tape. The song's cover art
 * and title sit on the tape label; the reels turn in pixel steps while [spin] is on.
 * Coordinates use a 32-unit grid across the square.
 */
@Composable
fun CassetteDeck(
  artworkUri: String?,
  title: String,
  artist: String,
  spin: Boolean,
  modifier: Modifier = Modifier,
) {
  val angle by
    rememberInfiniteTransition(label = "reels")
      .animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "reelAngle"
      )
  // 8 positions per turn: stepped like a sprite animation, not smooth.
  val reelAngle = if (spin) floor(angle / 45f) * 45f else 0f

  BoxWithConstraints(modifier.fillMaxSize()) {
    val side = minOf(maxWidth, maxHeight)
    val u = side / 32
    Canvas(Modifier.size(side)) { drawTape(this.size.minDimension / 32f, reelAngle) }

    // Label: cover art on the left, title and artist on the right.
    AsyncImage(
      model = artworkUri,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      filterQuality = FilterQuality.Low,
      modifier =
        Modifier.offset(x = u * 5, y = u * 8.5f)
          .size(u * 9)
          .clip(PixelCornerShape(2.dp))
    )
    Column(Modifier.offset(x = u * 15f, y = u * 9.5f).width(u * 12.5f)) {
      Text(
        title,
        color = Navy,
        fontSize = (u.value * 1.6f).sp,
        lineHeight = (u.value * 2.2f).sp,
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 1,
        overflow = TextOverflow.Clip,
        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, repeatDelayMillis = 1500)
      )
      Text(
        artist,
        color = TapePinkDark,
        fontSize = (u.value * 1.7f).sp,
        lineHeight = (u.value * 2.2f).sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        "SIDE A  ·  PIXMIX",
        color = Navy.copy(alpha = 0.55f),
        fontSize = (u.value * 1.2f).sp,
        lineHeight = (u.value * 2f).sp,
        maxLines = 1,
      )
    }
  }
}

private fun DrawScope.drawTape(u: Float, reelAngle: Float) {
  fun box(x: Float, y: Float, w: Float, h: Float, c: Color) =
    drawRect(c, Offset(x * u, y * u), Size(w * u, h * u))

  box(0f, 0f, 32f, 32f, Navy)
  // Body, with a hard shadow edge and a highlight in the top-left corner.
  box(2.5f, 6.5f, 28f, 20f, TapePinkDark)
  box(2f, 6f, 27.5f, 19.5f, TapePink)
  box(3f, 7f, 2f, 1f, TapeHighlight)
  box(3f, 8f, 1f, 1f, TapeHighlight)
  // Label and stripe.
  box(4f, 8f, 24f, 10f, LabelCream)
  box(4f, 17.5f, 24f, 1f, StripeOrange)
  // Reel window.
  box(9f, 19.5f, 14f, 4.5f, WindowNavy)
  box(13.5f, 21.25f, 5f, 1f, Color(0xFF3B2A20)) // tape between the reels
  reel(11.5f * u, 21.75f * u, u, reelAngle)
  reel(20.5f * u, 21.75f * u, u, reelAngle)
  // Bottom trapezoid with screw holes.
  box(8f, 24f, 16f, 1.5f, TapePinkDark)
  box(7f, 25f, 18f, 0.5f, TapePinkDark)
  box(10f, 24.5f, 1f, 0.75f, Navy)
  box(21f, 24.5f, 1f, 0.75f, Navy)
}

private fun DrawScope.reel(cx: Float, cy: Float, u: Float, angle: Float) {
  drawRect(ReelTeal, Offset(cx - 1.75f * u, cy - 1.75f * u), Size(3.5f * u, 3.5f * u))
  drawRect(WindowNavy, Offset(cx - 0.75f * u, cy - 0.75f * u), Size(1.5f * u, 1.5f * u))
  rotate(angle, Offset(cx, cy)) {
    // Spokes: three teeth that make the turning visible.
    for (k in 0 until 3) {
      rotate(k * 120f, Offset(cx, cy)) {
        drawRect(Navy, Offset(cx - 0.25f * u, cy - 1.75f * u), Size(0.5f * u, 0.9f * u))
      }
    }
  }
}

/** Cassette for the player artwork slot, reading play state from the player. */
@Composable
fun PlayerCassette(artworkUri: String?, title: String, artist: String, isCurrent: Boolean) {
  val playerConnection = LocalPlayerConnection.current
  val playing by
    (playerConnection?.isPlaying ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) })
      .collectAsState()
  Box(Modifier.fillMaxSize()) {
    CassetteDeck(artworkUri, title, artist, spin = isCurrent && playing)
  }
}
