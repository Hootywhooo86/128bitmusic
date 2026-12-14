package com.bit128.music.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.bit128.music.ui.theme.PixelCornerShape

val Rarity.color: Color
  get() =
    when (this) {
      Rarity.COMMON -> Color(0xFF9AA0A6)
      Rarity.UNCOMMON -> Color(0xFF4ADE80)
      Rarity.RARE -> Color(0xFF38BDF8)
      Rarity.EPIC -> Color(0xFFC084FC)
      Rarity.LEGENDARY -> Color(0xFFFFC94A)
    }

private enum class DexSort(val label: String) {
  NUMBER("#"),
  RARITY("RARITY"),
  NAME("A-Z"),
}

/** Artist Dex: every artist you've played as a collectible card. Tap a card to open the artist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDexScreen(navController: NavController, viewModel: GameViewModel = hiltViewModel()) {
  val loaded by viewModel.state.collectAsState()
  val dex = loaded?.dex.orEmpty()
  var filter by rememberSaveable { mutableStateOf<Rarity?>(null) }
  var sort by rememberSaveable { mutableStateOf(DexSort.NUMBER) }
  val shown =
    remember(dex, filter, sort) {
      val f = if (filter == null) dex else dex.filter { it.rarity == filter }
      when (sort) {
        DexSort.NUMBER -> f
        DexSort.RARITY -> f.sortedWith(compareByDescending<DexCard> { it.plays }.thenBy { it.number })
        DexSort.NAME -> f.sortedBy { it.name.lowercase() }
      }
    }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("ARTIST DEX", style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
          }
        }
      )
    }
  ) { inner ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(104.dp),
      modifier = Modifier.fillMaxSize().padding(inner),
      contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 120.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }) { DexSummary(dex) }
      item(span = { GridItemSpan(maxLineSpan) }) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item { DexChip("ALL", filter == null, MaterialTheme.colorScheme.primary) { filter = null } }
          items(Rarity.entries.reversed()) { r ->
            DexChip(r.label, filter == r, r.color) { filter = if (filter == r) null else r }
          }
          item { Box(Modifier.size(12.dp)) }
          items(DexSort.entries) { s ->
            DexChip("SORT ${s.label}", sort == s, MaterialTheme.colorScheme.secondary) { sort = s }
          }
        }
      }
      if (dex.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Text(
            "No cards yet. Play some music and every artist you hear lands here.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
      items(shown, key = { it.artistId }) { card ->
        DexCardView(card) { navController.navigate("artist/${card.artistId}") }
      }
    }
  }
}

@Composable
private fun DexSummary(dex: List<DexCard>) {
  Panel("${dex.size} CARDS COLLECTED") {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Rarity.entries.reversed().forEach { r ->
        val n = dex.count { it.rarity == r }
        Column(
          Modifier.weight(1f).clip(PixelCornerShape(4.dp)).border(2.dp, r.color, PixelCornerShape(4.dp)).padding(vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text("$n", style = MaterialTheme.typography.titleMedium, color = r.color)
          Text(r.label.take(4), style = MaterialTheme.typography.labelSmall, color = r.color)
        }
      }
    }
    Text(
      "Cards level up as you play: 5 plays UNCOMMON, 15 RARE, 40 EPIC, 100 LEGENDARY.",
      style = MaterialTheme.typography.bodySmall,
    )
  }
}

@Composable
private fun DexChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
  val shape = PixelCornerShape(4.dp)
  Text(
    label,
    style = MaterialTheme.typography.labelMedium,
    color = if (selected) Color(0xFF0B0B16) else color,
    modifier =
      Modifier.clip(shape)
        .background(if (selected) color else Color.Transparent)
        .border(2.dp, color, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
  )
}

@Composable
private fun DexCardView(card: DexCard, onClick: () -> Unit) {
  val shape = PixelCornerShape(6.dp)
  val color = card.rarity.color
  // Legendary cards shimmer.
  val glow =
    if (card.rarity == Rarity.LEGENDARY) {
      val t = rememberInfiniteTransition(label = "legend")
      t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow").value
    } else 1f
  Column(
    Modifier.fillMaxWidth()
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .border((2 + card.rarity.ordinal / 2).dp, color.copy(alpha = glow), shape)
      .clickable(onClick = onClick)
      .padding(6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      "#%03d".format(card.number),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.outline,
    )
    Box(
      Modifier.fillMaxWidth().aspectRatio(1f).clip(PixelCornerShape(4.dp)).background(Color(0xFF0B0B16)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.Person, contentDescription = null, tint = color.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
      if (card.thumbnailUrl != null) {
        AsyncImage(
          model = card.thumbnailUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          filterQuality = FilterQuality.None,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
    Text(
      card.name,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(card.rarity.label, style = MaterialTheme.typography.labelSmall, color = color)
    val next = card.rarity.next
    if (next != null) {
      PixelBlocks(
        (card.plays - card.rarity.minPlays).toFloat() / (next.minPlays - card.rarity.minPlays),
        next.color,
        height = 6.dp,
        cells = 8,
      )
    }
    Text(
      "${card.plays} plays",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Start,
    )
  }
}
