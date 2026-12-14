package com.bit128.music.game

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistDexTest {
  private val today = LocalDate.of(2026, 10, 5)

  private fun play(day: LocalDate, hour: Int, minutes: Int, artist: String, thumb: String? = null) =
    Play(
      day.atTime(hour, 0),
      minutes * 60_000L,
      "s-$artist-$hour",
      "Song",
      listOf(artist),
      listOf("Artist $artist"),
      listOf(thumb),
    )

  @Test
  fun cardsAreNumberedInDiscoveryOrder() {
    val dex =
      buildArtistDex(
        listOf(
          play(today, 15, 3, "b"),
          play(today.minusDays(2), 10, 3, "a"),
          play(today.minusDays(1), 10, 3, "c"),
          play(today, 16, 3, "a"),
        )
      )
    assertEquals(listOf("a", "c", "b"), dex.map { it.artistId })
    assertEquals(listOf(1, 2, 3), dex.map { it.number })
    assertEquals(2, dex[0].plays)
    assertEquals(6L, dex[0].minutes)
    assertEquals(today.minusDays(2), dex[0].firstHeard)
  }

  @Test
  fun rarityClimbsWithPlays() {
    assertEquals(Rarity.COMMON, rarityFor(1))
    assertEquals(Rarity.COMMON, rarityFor(4))
    assertEquals(Rarity.UNCOMMON, rarityFor(5))
    assertEquals(Rarity.RARE, rarityFor(15))
    assertEquals(Rarity.EPIC, rarityFor(40))
    assertEquals(Rarity.LEGENDARY, rarityFor(100))
    assertEquals(Rarity.LEGENDARY, rarityFor(5000))
  }

  @Test
  fun playsToNextCountsDownAndStopsAtLegendary() {
    val plays = (0 until 12).map { play(today, it, 1, "a") }
    val card = buildArtistDex(plays).single()
    assertEquals(Rarity.UNCOMMON, card.rarity)
    assertEquals(3, card.playsToNext)
    val legend = buildArtistDex((0 until 100).map { play(today.minusDays(it.toLong()), 1, 1, "a") }).single()
    assertEquals(0, legend.playsToNext)
  }

  @Test
  fun keepsLatestThumbnail() {
    val dex = buildArtistDex(listOf(play(today, 1, 1, "a", "old"), play(today, 2, 1, "a", null), play(today, 3, 1, "a", "new")))
    assertEquals("new", dex.single().thumbnailUrl)
  }

  @Test
  fun heatLevels() {
    assertEquals(listOf(0, 1, 2, 3, 4), listOf(0L, 5L, 10L, 30L, 90L).map(::heatLevel))
  }

  @Test
  fun focusFloorsAddXpAndBadge() {
    val base = computeGameState(emptyList(), today)
    val s = computeGameState(emptyList(), today, focus = FocusStats(floorsCleared = 10, xp = 350, minutes = 250))
    assertEquals(base.totalXp + 350, s.totalXp)
    assertTrue(s.badges.first { it.id == "dungeon" }.unlocked)
    assertEquals(35, FocusRules.rewardXp(25))
  }

  @Test
  fun gameStateCarriesDexAndHeatmap() {
    val s = computeGameState(listOf(play(today, 12, 20, "a"), play(today.minusDays(1), 12, 5, "b")), today)
    assertEquals(2, s.dex.size)
    assertEquals(20L, s.dayMinutes[today])
    assertEquals(5L, s.dayMinutes[today.minusDays(1)])
  }
}
