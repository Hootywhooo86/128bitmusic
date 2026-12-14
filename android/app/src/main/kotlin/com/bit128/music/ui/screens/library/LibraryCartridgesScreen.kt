package com.bit128.music.ui.screens.library

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.bit128.music.LocalPlayerAwareWindowInsets
import com.bit128.music.LocalPlayerConnection
import com.bit128.music.R
import com.bit128.music.constants.AlbumSortType
import com.bit128.music.constants.PlaylistSortType
import com.bit128.music.constants.SongSortType
import com.bit128.music.db.MusicDatabase
import com.bit128.music.extensions.toMediaItem
import com.bit128.music.playback.queues.ListQueue
import com.bit128.music.ui.theme.PixelCornerShape
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One game cartridge on the shelf: a playlist, an album, or one of the built-in lists. */
data class Cartridge(
  val kind: Kind,
  val id: String,
  val title: String,
  val subtitle: String,
  val art: String?,
) {
  enum class Kind { LIKED, DOWNLOADED, PLAYLIST, ALBUM }

  val route: String
    get() =
      when (kind) {
        Kind.LIKED -> "auto_playlist/liked"
        Kind.DOWNLOADED -> "auto_playlist/downloaded"
        Kind.PLAYLIST -> "local_playlist/$id"
        Kind.ALBUM -> "album/$id"
      }
}

@HiltViewModel
class CartridgesViewModel @Inject constructor(private val database: MusicDatabase) : ViewModel() {
  val cartridges: StateFlow<List<Cartridge>> =
    combine(
        database.likedSongs(SongSortType.CREATE_DATE, true),
        database.downloadedSongs(SongSortType.CREATE_DATE, true),
        database.playlists(PlaylistSortType.LAST_UPDATED, true),
        database.albums(AlbumSortType.CREATE_DATE, true),
      ) { liked, downloaded, playlists, albums ->
        buildList {
          if (downloaded.isNotEmpty()) {
            add(Cartridge(Cartridge.Kind.DOWNLOADED, "downloaded", "DOWNLOADS", "${downloaded.size} songs · offline", downloaded.first().song.thumbnailUrl))
          }
          if (liked.isNotEmpty()) {
            add(Cartridge(Cartridge.Kind.LIKED, "liked", "LIKED", "${liked.size} songs", liked.first().song.thumbnailUrl))
          }
          playlists.forEach {
            add(Cartridge(Cartridge.Kind.PLAYLIST, it.id, it.playlist.name, "${it.songCount} songs", it.thumbnails.firstOrNull()))
          }
          albums.forEach {
            add(Cartridge(Cartridge.Kind.ALBUM, it.id, it.album.title, it.artists.joinToString { a -> a.name }, it.thumbnailUrl))
          }
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  /** Songs on a cartridge, in play order. */
  suspend fun songs(c: Cartridge): List<MediaItem> =
    when (c.kind) {
      Cartridge.Kind.LIKED -> database.likedSongs(SongSortType.CREATE_DATE, true).first().map { it.toMediaItem() }
      Cartridge.Kind.DOWNLOADED -> database.downloadedSongs(SongSortType.CREATE_DATE, true).first().map { it.toMediaItem() }
      Cartridge.Kind.PLAYLIST -> database.playlistSongs(c.id).first().map { it.song.toMediaItem() }
      Cartridge.Kind.ALBUM -> database.albumSongs(c.id).first().map { it.toMediaItem() }
    }
}

/** Shell colors, picked per cartridge so the shelf looks like a real collection. */
private val ShellColors =
  listOf(
    Color(0xFF6C6F7D), // classic grey
    Color(0xFFE84A5F), // red
    Color(0xFF2EC4B6), // teal
    Color(0xFFFF9F1C), // orange
    Color(0xFF7B61FF), // purple
    Color(0xFFFF5DA2), // pink
    Color(0xFF3A86FF), // blue
  )

/** Cartridge silhouette: square body with the top-right corner cut off. */
private val CartridgeShape = GenericShape { size, _ ->
  val cut = size.width * 0.14f
  moveTo(0f, 0f)
  lineTo(size.width - cut, 0f)
  lineTo(size.width, cut)
  lineTo(size.width, size.height)
  lineTo(0f, size.height)
  close()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryCartridgesScreen(
  navController: NavController,
  filterContent: @Composable () -> Unit,
  viewModel: CartridgesViewModel = hiltViewModel(),
) {
  val cartridges by viewModel.cartridges.collectAsState()
  val playerConnection = LocalPlayerConnection.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current

  fun insert(c: Cartridge) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    scope.launch {
      val items = viewModel.songs(c)
      if (items.isEmpty()) {
        Toast.makeText(context, "This cartridge is empty", Toast.LENGTH_SHORT).show()
      } else {
        playerConnection?.playQueue(ListQueue(title = c.title, items = items))
        Toast.makeText(context, "Cartridge inserted: ${c.title}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  LazyVerticalGrid(
    columns = GridCells.Adaptive(150.dp),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    modifier = Modifier.fillMaxSize(),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) { filterContent() }
    item(span = { GridItemSpan(maxLineSpan) }) {
      Text(
        "Tap a cartridge to open it. Hold to insert it and play.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
      )
    }
    if (cartridges.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Text(
          "No cartridges yet. Save playlists or albums to your library and they show up here.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
    items(cartridges, key = { "${it.kind}:${it.id}" }) { c ->
      CartridgeView(
        c,
        Modifier.padding(8.dp).combinedClickable(
          onClick = { navController.navigate(c.route) },
          onLongClick = { insert(c) },
        ),
        onInsert = { insert(c) },
      )
    }
  }
}

@Composable
private fun CartridgeView(c: Cartridge, modifier: Modifier, onInsert: () -> Unit) {
  val shell = ShellColors[Math.floorMod(c.id.hashCode(), ShellColors.size)]
  val dark = Color(0xFF0B0B16)
  Column(
    modifier
      .fillMaxWidth()
      .clip(CartridgeShape)
      .background(shell)
      .border(3.dp, dark.copy(alpha = 0.6f), CartridgeShape)
      .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Grip ridges along the top.
    Canvas(Modifier.fillMaxWidth(0.7f).height(10.dp)) {
      val h = 2.dp.toPx()
      for (i in 0 until 3) {
        drawRect(dark.copy(alpha = 0.35f), topLeft = Offset(0f, i * h * 2), size = Size(size.width, h))
      }
    }
    // Label with the real cover art.
    Box(
      Modifier.fillMaxWidth().aspectRatio(1f).clip(PixelCornerShape(4.dp)).background(dark).border(2.dp, Color.White.copy(alpha = 0.8f), PixelCornerShape(4.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(painterResource(R.drawable.library_music), contentDescription = null, tint = shell, modifier = Modifier.size(40.dp))
      if (c.art != null) {
        AsyncImage(
          model = c.art,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          filterQuality = FilterQuality.None,
          modifier = Modifier.fillMaxSize().padding(2.dp),
        )
      }
    }
    Text(
      c.title,
      style = MaterialTheme.typography.labelLarge,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        c.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.8f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Box(
        Modifier.size(28.dp).clip(PixelCornerShape(4.dp)).background(dark).clickable(onClick = onInsert),
        contentAlignment = Alignment.Center,
      ) {
        Icon(painterResource(R.drawable.play), contentDescription = "Insert and play", tint = Color.White, modifier = Modifier.size(18.dp))
      }
    }
    // Contact pins along the bottom edge.
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
      val pins = 10
      val gap = size.width / (pins * 2)
      for (i in 0 until pins) {
        drawRect(Color(0xFFFFD166), topLeft = Offset(gap / 2 + i * gap * 2, 0f), size = Size(gap, size.height))
      }
    }
  }
}
