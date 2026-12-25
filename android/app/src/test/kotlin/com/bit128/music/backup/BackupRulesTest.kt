package com.bit128.music.backup

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRulesTest {
  @Test
  fun keepsTheNewestFourAndNeverTouchesOtherFiles() {
    val auto = (1..6).map { autoBackupName(LocalDate.of(2026, 12, it)) }
    val others = listOf("PixMix Music_20261201.backup", "photo.jpg", "PixMix_auto_notes.backup")
    assertEquals(setOf(auto[0], auto[1]), autoBackupsToDelete((auto + others).shuffled()).toSet())
  }

  @Test
  fun leavesSignInsOut() {
    listOf(
        "innerTubeCookie", "visitorData", "dataSyncId", "savedAccounts", "accountEmail",
        "discord_token", "discord_refresh_token", "spotify_access_token", "lastfmSession",
        "lastfmUsername", "listenbrainz_token", "openRouterApiKey", "deeplApiKey",
        "proxyUsername", "proxyPassword", "proxyUrl", "listenTogetherSessionToken",
      )
      .forEach { assertTrue(it, isPrivateSetting(it)) }
  }

  @Test
  fun keepsGameAndLookSettings() {
    listOf("game_last_level", "game_quests_enabled", "focus_floors", "focus_xp", "cassette_deck_player")
      .forEach { assertFalse(it, isPrivateSetting(it)) }
  }
}
