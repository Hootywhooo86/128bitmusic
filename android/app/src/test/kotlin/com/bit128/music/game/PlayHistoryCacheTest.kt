package com.bit128.music.game

import com.bit128.music.db.entities.HistoryMark
import com.bit128.music.db.entities.PlayRow
import com.bit128.music.db.entities.PlayedSongArtist
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayHistoryCacheTest {
  private val table = mutableListOf<PlayRow>()
  private val reads = mutableListOf<Long>()
  private val cache =
    PlayHistoryCache(
      rowsAfter = { after -> reads += after; table.filter { it.id > after } },
      songArtists = { listOf(PlayedSongArtist("s1", "a1", "One", "t1"), PlayedSongArtist("s1", "a2", "Two", null)) },
    )

  private fun add(id: Long, song: String = "s1") {
    table += PlayRow(id, LocalDateTime.of(2026, 12, 1, 12, 0), 60_000, song, "Song")
  }

  private fun update() = runBlocking { cache.update(HistoryMark(table.lastOrNull()?.id ?: 0, table.size)) }

  @Test
  fun readsOnlyNewPlaysAfterTheFirstLoad() {
    add(1); add(2)
    assertEquals(2, update().size)
    add(3)
    assertEquals(3, update().size)
    assertEquals(listOf(0L, 2L), reads)
  }

  @Test
  fun deletingHistoryReloads() {
    add(1); add(2); add(3)
    update()
    table.removeAt(1)
    assertEquals(2, update().size)
    // One removed and one added keeps the total the same, and still has to be right.
    table.removeAt(0)
    add(4)
    assertEquals(2, update().size)
    table.clear()
    assertEquals(0, update().size)
  }

  @Test
  fun carriesArtists() {
    add(1); add(2, "unknown")
    val plays = update()
    assertEquals(listOf("a1", "a2"), plays[0].artistIds)
    assertEquals(listOf("t1", null), plays[0].artistThumbs)
    assertEquals(emptyList<String>(), plays[1].artistIds)
  }

  @Test
  fun stateFollowsTheDate() {
    val day = LocalDate.of(2026, 12, 1)
    val a = computeGameState(emptyList(), day)
    val b = computeGameState(emptyList(), day.plusDays(1))
    assertEquals(day.plusDays(1), b.today)
    assertEquals(bossKindFor(day.plusDays(1)), b.boss!!.kind)
    assertEquals(bossKindFor(day), a.boss!!.kind)
  }
}
