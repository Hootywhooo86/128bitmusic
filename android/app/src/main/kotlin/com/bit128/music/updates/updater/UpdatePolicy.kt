package com.bit128.music.updates.updater

/** Pure update decisions, so they can be unit-tested. */

/** What the background check does about a newer version. */
enum class UpdateAction {
  /** Already downloading, or the user was reminded recently. */
  NONE,
  DOWNLOAD,
  /** Downloaded but not installed: post "ready to install" again. */
  REMIND_INSTALL,
  /** Auto-download is off: say that a new version exists. */
  NOTIFY,
}

const val UPDATE_REMINDER_INTERVAL_MS = 24 * 60 * 60 * 1000L

/**
 * Decided from what is true right now (is it on disk, is it downloading), never from "we already
 * dealt with this version", so a failed download or a swiped-away notification is never final.
 */
fun decideUpdateAction(
  downloaded: Boolean,
  downloading: Boolean,
  autoDownload: Boolean,
  notificationsOn: Boolean,
  msSinceReminder: Long,
): UpdateAction {
  // A negative gap means the phone's clock was set back; treat it as due.
  val reminderDue = msSinceReminder < 0 || msSinceReminder >= UPDATE_REMINDER_INTERVAL_MS
  return when {
    downloaded -> if (reminderDue) UpdateAction.REMIND_INSTALL else UpdateAction.NONE
    downloading -> UpdateAction.NONE
    autoDownload -> UpdateAction.DOWNLOAD
    notificationsOn && reminderDue -> UpdateAction.NOTIFY
    else -> UpdateAction.NONE
  }
}

/** Name ending of the small APK that only holds code for 64-bit ARM phones. */
const val ARM64_SUFFIX = "_arm64.apk"

/**
 * Index of the release file this phone should download, or -1. 64-bit ARM phones get the small
 * APK when the release has one; everything else gets the APK that runs on any phone.
 */
fun pickApkAsset(names: List<String>, isArm64: Boolean): Int {
  fun isApk(n: String) = n.endsWith(".apk", ignoreCase = true) && !n.contains("debug", ignoreCase = true)
  if (isArm64) {
    val small = names.indexOfFirst { isApk(it) && it.endsWith(ARM64_SUFFIX, ignoreCase = true) }
    if (small >= 0) return small
  }
  return names.indexOfFirst { isApk(it) && !it.endsWith(ARM64_SUFFIX, ignoreCase = true) }
}
