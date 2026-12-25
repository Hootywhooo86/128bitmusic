package com.bit128.music.updates.updater

import android.content.Context
import android.os.Environment
import java.io.File

fun getDownloadedApksDir(context: Context): File {
  return File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "echo_updates")
}

/** Where the APK for [version] is kept once it has fully downloaded. */
fun updateApkFile(context: Context, version: String): File =
  File(getDownloadedApksDir(context), "pixmix-${version.filter { it.isLetterOrDigit() || it == '.' }}.apk")

/** The finished, readable APK for [version], or null when it still has to be downloaded. */
fun downloadedUpdate(context: Context, version: String): File? {
  val file = updateApkFile(context, version)
  if (!file.exists()) return null
  // Reading the package info catches a damaged file before Android's installer does.
  val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
  if (info?.packageName == context.packageName) return file
  file.delete()
  return null
}

fun getDownloadedApkCount(context: Context): Int {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return 0
  return dir
    .listFiles { file -> file.isFile && file.name.endsWith(".apk", ignoreCase = true) }
    ?.size ?: 0
}

fun clearDownloadedApks(context: Context): Boolean {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return true
  var allDeleted = true
  dir
    .listFiles { file -> file.isFile && file.name.endsWith(".apk", ignoreCase = true) }
    ?.forEach { file ->
      if (!file.delete()) {
        allDeleted = false
      }
    }
  return allDeleted
}

fun autoClearOldApks(context: Context) {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return
  // Long enough that an update waiting to be installed isn't thrown away and downloaded again.
  val twoWeeksAgo = System.currentTimeMillis() - 14 * 24 * 60 * 60 * 1000L
  dir
    .listFiles { file ->
      file.isFile &&
        file.name.endsWith(".apk", ignoreCase = true) &&
        file.lastModified() < twoWeeksAgo
    }
    ?.forEach { it.delete() }
}
