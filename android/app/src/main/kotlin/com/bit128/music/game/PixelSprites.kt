package com.bit128.music.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A 16x16 pixel sprite: rows of characters plus the color each character stands for. */
class Sprite(val rows: List<String>, val colors: Map<Char, Color>)

/** Draws a [Sprite] with hard square pixels, scaled to fill [size]. */
@Composable
fun PixelSprite(sprite: Sprite, size: Dp, modifier: Modifier = Modifier) {
  Canvas(modifier.size(size)) {
    val n = sprite.rows.size
    val cell = this.size.minDimension / n
    sprite.rows.forEachIndexed { y, row ->
      row.forEachIndexed { x, c ->
        val color = sprite.colors[c] ?: return@forEachIndexed
        // +0.5px overlap hides hairline seams between cells on fractional densities.
        drawRect(color, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
      }
    }
  }
}

// ---------------------------------------------------------------------------------------------
// Player avatar: outfit color follows the listener class, gear unlocks with level.
// ---------------------------------------------------------------------------------------------

private val AVATAR_BASE =
  listOf(
    "................",
    "................",
    ".....HHHHHH.....",
    "....HHHHHHHH....",
    "....HSSSSSSH....",
    "....SSKSSKSS....",
    "....SSSSSSSS....",
    ".....SSKKSS.....",
    "......SSSS......",
    "....OOOOOOOO....",
    "...OOOOOOOOOO...",
    "...SOOOOOOOOS...",
    "...SooOOOOooS...",
    "....OOOOOOOO....",
    "....BB....BB....",
    "....BB....BB....",
  )

private fun outfitColor(className: String): Color =
  when (className) {
    "BARD" -> Color(0xFF4CAF50)
    "NIGHT OWL" -> Color(0xFF7B5CFF)
    "SUPERFAN" -> Color(0xFFFF5D8F)
    "CRATE DIGGER" -> Color(0xFFFF9F1C)
    "DAILY GRINDER" -> Color(0xFF2DD4BF)
    else -> Color(0xFF8A90A0)
  }

/** Gear unlocked at a level, shown on the Save File so players know what's next. */
val AVATAR_UNLOCKS = listOf(3 to "Headphones", 10 to "Shades", 25 to "Cap", 50 to "Crown", 100 to "Aura")

fun avatarSprite(level: Int, className: String): Sprite {
  val g = AVATAR_BASE.map { it.toCharArray() }
  fun put(x: Int, y: Int, c: Char) {
    if (y in g.indices && x in g[y].indices) g[y][x] = c
  }
  if (level >= 25) { // cap
    for (x in 4..11) put(x, 1, 'C')
    for (x in 4..11) put(x, 2, 'C')
    for (x in 10..13) put(x, 3, 'C')
  }
  if (level >= 50) { // crown replaces the cap's top
    for (x in 4..11) put(x, 1, 'Y')
    listOf(4, 6, 9, 11).forEach { put(it, 0, 'Y') }
  }
  if (level >= 3) { // headphones
    if (level < 25) for (x in 5..10) put(x, 1, 'P')
    put(4, 2, 'P'); put(11, 2, 'P')
    for (y in 4..6) { put(3, y, 'P'); put(12, y, 'P') }
  }
  if (level >= 10) { // shades
    for (x in 5..10) put(x, 5, 'G')
    put(6, 5, 'W')
  }
  if (level >= 100) { // aura sparkles
    listOf(1 to 2, 14 to 3, 1 to 12, 14 to 11, 2 to 7, 13 to 8).forEach { (x, y) -> put(x, y, 'W') }
  }
  val outfit = outfitColor(className)
  val phones = if (className == "DAILY GRINDER") Color(0xFFFF5D8F) else Color(0xFF2DD4BF)
  return Sprite(
    g.map { String(it) },
    mapOf(
      'H' to Color(0xFF3B2A20),
      'S' to Color(0xFFF2C9A0),
      'K' to Color(0xFF0B0B16),
      'O' to outfit,
      'o' to outfit.copy(red = outfit.red * 0.7f, green = outfit.green * 0.7f, blue = outfit.blue * 0.7f),
      'B' to Color(0xFF1E2340),
      'P' to phones,
      'G' to Color(0xFF0B0B16),
      'W' to Color(0xFFF4F1FF),
      'C' to Color(0xFFFF5D8F),
      'Y' to Color(0xFFFFD23F),
    )
  )
}

@Composable
fun PixelAvatar(level: Int, className: String, size: Dp = 64.dp, modifier: Modifier = Modifier) {
  val sprite = remember(level, className) { avatarSprite(level, className) }
  PixelSprite(sprite, size, modifier)
}

// ---------------------------------------------------------------------------------------------
// Daily bosses.
// ---------------------------------------------------------------------------------------------

private fun pad(rows: List<String>): List<String> =
  rows.map { it.padEnd(16, '.') } + List(16 - rows.size) { "................" }

private val BOSS_ROWS: Map<BossKind, List<String>> =
  mapOf(
    BossKind.SHUFFLE_SLIME to
      listOf(
        "................", "................", "................", "......XXXX......",
        "....XXXXXXXX....", "...XXXXXXXXXX...", "..XXXEEXXEEXXX..", "..XXXEKXXEKXXX..",
        ".XXXXXXXXXXXXXX.", ".XXXXXXKKXXXXXX.", ".XXXXXXXXXXXXXX.", ".xXXXXXXXXXXXXx.",
        "..xxxxxxxxxxxx..",
      ),
    BossKind.LOOP_WRAITH to
      listOf(
        "................", ".....XXXXXX.....", "....XXXXXXXX....", "...XXXXXXXXXX...",
        "...XXEEXXEEXX...", "...XXKEXXKEXX...", "...XXXXXXXXXX...", "...XXXXKKXXXX...",
        "...XXXXXXXXXX...", "...XXXXXXXXXX...", "...XXXXXXXXXX...", "...xXXXXXXXXx...",
        "...xx.xxx.xxx...", "...x...x...xx...",
      ),
    BossKind.NIGHT_BAT to
      listOf(
        "................", "................", "......X..X......", "......XXXX......",
        "X....XEXXEX....X", "XX..XXKXXKXX..XX", "XXXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXXX",
        ".XXXXXXXXXXXXXX.", "..xxx.xxxx.xxx..", "..xx...xx...xx..", "..x..........x..",
      ),
    BossKind.NEWBIE_GOBLIN to
      listOf(
        "................", "................", ".....XXXXXX.....", "X...XXXXXXXX...X",
        "XX.XXXXXXXXXX.XX", ".XXXXEEXXEEXXXX.", "..XXXKEXXKEXXX..", "...XXXXXXXXXX...",
        "...XXKKKKKKXX...", "...XXKEKKEKXX...", "....xXXXXXXx....", ".....xxxxxx.....",
      ),
    BossKind.SILENCE_GOLEM to
      listOf(
        "................", "....XXXXXXXX....", "...XXXXXXXXXX...", "...XXEEXXEEXX...",
        "...XXXXXXXXXX...", "...XXXKKKKXXX...", ".XXXXXXXXXXXXXX.", "XXXXXXXXXXXXXXXX",
        "XXX.XXXXXXXX.XXX", "XXX.XXXXXXXX.XXX", "....xXXXXXXx....", "....xxx..xxx....",
        "...xxxx..xxxx...",
      ),
    BossKind.EARLY_DRAKE to
      listOf(
        "................", "..X.............", "..XX.....XXXX...", "...XX...XXXXXX..",
        "...XXX.XXEXXXXX.", "....XXXXXKXXXXXX", "....XXXXXXXXKKK.", "...XXXXXXXXXX...",
        "..XXXXXXXXX.....", ".XXXXXXXXXX.....", "XX.xxxxxxx......", "x...xx..xx......",
      ),
    BossKind.MARATHON_TITAN to
      listOf(
        ".....XXXXXX.....", ".....XEXXEX.....", ".....XXXXXX.....", "......XKKX......",
        "..XXXXXXXXXXXX..", ".XXXXXXXXXXXXXX.", ".XX.XXXXXXXX.XX.", ".XX.XXXXXXXX.XX.",
        ".XX.XXXXXXXX.XX.", "....XXXXXXXX....", "....xxx..xxx....", "....xxx..xxx....",
        "...xxxx..xxxx...",
      ),
  )

private fun bossColor(kind: BossKind): Color =
  when (kind) {
    BossKind.SHUFFLE_SLIME -> Color(0xFF4CD964)
    BossKind.LOOP_WRAITH -> Color(0xFF9B7BFF)
    BossKind.NIGHT_BAT -> Color(0xFF6B4BA8)
    BossKind.NEWBIE_GOBLIN -> Color(0xFF7CB342)
    BossKind.SILENCE_GOLEM -> Color(0xFF8A90A0)
    BossKind.EARLY_DRAKE -> Color(0xFFFF9F1C)
    BossKind.MARATHON_TITAN -> Color(0xFFE53935)
  }

fun bossSprite(kind: BossKind, defeated: Boolean = false): Sprite {
  val body = if (defeated) Color(0xFF555A6A) else bossColor(kind)
  return Sprite(
    pad(BOSS_ROWS.getValue(kind)),
    mapOf(
      'X' to body,
      'x' to body.copy(red = body.red * 0.65f, green = body.green * 0.65f, blue = body.blue * 0.65f),
      'E' to Color(0xFFF4F1FF),
      'K' to Color(0xFF0B0B16),
    )
  )
}

@Composable
fun BossSprite(kind: BossKind, defeated: Boolean, size: Dp = 64.dp, modifier: Modifier = Modifier) {
  val sprite = remember(kind, defeated) { bossSprite(kind, defeated) }
  PixelSprite(sprite, size, modifier)
}
