package com.bit128.music.updates

import com.bit128.music.updates.updater.UPDATE_REMINDER_INTERVAL_MS
import com.bit128.music.updates.updater.UpdateAction
import com.bit128.music.updates.updater.decideUpdateAction
import com.bit128.music.updates.updater.pickApkAsset
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdatePolicyTest {
  private fun decide(
    downloaded: Boolean = false,
    downloading: Boolean = false,
    auto: Boolean = true,
    notify: Boolean = true,
    since: Long = UPDATE_REMINDER_INTERVAL_MS,
  ) = decideUpdateAction(downloaded, downloading, auto, notify, since)

  @Test
  fun failedDownloadIsTriedAgain() {
    // Nothing on disk and nothing running, even if the user was just notified about it.
    assertEquals(UpdateAction.DOWNLOAD, decide(since = 0))
  }

  @Test
  fun doesNotRestartARunningDownload() {
    assertEquals(UpdateAction.NONE, decide(downloading = true))
  }

  @Test
  fun remindsOnceADayUntilInstalled() {
    assertEquals(UpdateAction.NONE, decide(downloaded = true, since = 1000))
    assertEquals(UpdateAction.REMIND_INSTALL, decide(downloaded = true))
    assertEquals(UpdateAction.REMIND_INSTALL, decide(downloaded = true, since = -5))
  }

  @Test
  fun autoDownloadOffOnlyNotifies() {
    assertEquals(UpdateAction.NOTIFY, decide(auto = false))
    assertEquals(UpdateAction.NONE, decide(auto = false, since = 1000))
    assertEquals(UpdateAction.NONE, decide(auto = false, notify = false))
  }

  @Test
  fun picksTheRightApk() {
    val both = listOf("notes.txt", "pixmixmusicv012_arm64.apk", "pixmixmusicv012.apk")
    assertEquals(1, pickApkAsset(both, isArm64 = true))
    assertEquals(2, pickApkAsset(both, isArm64 = false))
    // Older releases only have the one that runs everywhere.
    assertEquals(0, pickApkAsset(listOf("pixmixmusicv011.apk"), isArm64 = true))
    assertEquals(-1, pickApkAsset(listOf("pixmixmusicv012_arm64.apk"), isArm64 = false))
  }
}
