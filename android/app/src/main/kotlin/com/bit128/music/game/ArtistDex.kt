package com.bit128.music.game

import java.time.LocalDate

/**
 * Artist Dex: every artist you have ever played becomes a collectible card. Cards are numbered in
 * the order you discovered them (#001 is the first artist you ever played) and level up in rarity
 * the more you play them. Pure Kotlin, computed from play history, unit-tested.
 */
enum class Rarity(val label: String, val minPlays: Int) {
  COMMON("COMMON", 1),
  UNCOMMON("UNCOMMON", 5),
  RARE("RARE", 15),
  EPIC("EPIC", 40),
  LEGENDARY("LEGENDARY", 100);

  val next: Rarity?
    get() = entries.getOrNull(ordinal + 1)
}

fun rarityFor(plays: Int): Rarity = Rarity.entries.last { plays >= it.minPlays }

data class DexCard(
  /** Discovery order, starting at 1. */
  val number: Int,
  val artistId: String,
  val name: String,
  val thumbnailUrl: String?,
  val plays: Int,
  val minutes: Long,
  val firstHeard: LocalDate,
  val rarity: Rarity,
) {
  /** Plays still needed to reach the next rarity, or 0 at LEGENDARY. */
  val playsToNext: Int
    get() = rarity.next?.let { it.minPlays - plays } ?: 0
}

fun buildArtistDex(plays: List<Play>): List<DexCard> {
  data class Acc(
    val first: Play,
    var name: String,
    var thumb: String?,
    var plays: Int = 0,
    var ms: Long = 0,
  )
  val byArtist = LinkedHashMap<String, Acc>()
  for (p in plays.sortedBy { it.at }) {
    p.artistIds.forEachIndexed { i, id ->
      val acc = byArtist.getOrPut(id) { Acc(p, p.artistNames.getOrElse(i) { "?" }, null) }
      acc.plays++
      acc.ms += p.playTimeMs
      // Keep the newest non-null name/thumbnail, YouTube changes them over time.
      p.artistNames.getOrNull(i)?.let { acc.name = it }
      p.artistThumbs.getOrNull(i)?.let { acc.thumb = it }
    }
  }
  return byArtist.entries.mapIndexed { i, (id, a) ->
    DexCard(
      number = i + 1,
      artistId = id,
      name = a.name,
      thumbnailUrl = a.thumb,
      plays = a.plays,
      minutes = a.ms / 60_000,
      firstHeard = a.first.at.toLocalDate(),
      rarity = rarityFor(a.plays),
    )
  }
}

/**
 * Heatmap brightness 0..4 for a day with [minutes] of listening. 0 = nothing, 1 = a little,
 * 2 = a streak day, 3 = half an hour, 4 = an hour or more.
 */
fun heatLevel(minutes: Long): Int =
  when {
    minutes <= 0 -> 0
    minutes < GameRules.STREAK_DAY_MINUTES -> 1
    minutes < 30 -> 2
    minutes < 60 -> 3
    else -> 4
  }
