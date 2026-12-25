package com.bit128.music.updates.updater

import android.content.Context
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bit128.music.updates.UpdateNotificationHelper
import com.bit128.music.updates.updater.downloadmanager.DownloadNotificationManager
import com.bit128.music.updates.updater.downloadmanager.UpdateDownloadWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * PixMix auto-update: every few hours, check GitHub for a newer vNNN release. When one is found
 * it is downloaded in the background (Wi-Fi only) and a "ready to install" notification is
 * posted; Android always asks before installing, so one tap is the minimum.
 */
class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    val ctx = applicationContext
    if (!getAutoUpdateCheckSetting(ctx)) return Result.success()
    var latest: String? = null
    var apkUrl: String? = null
    var size = ""
    var failed = false
    checkForUpdate(
      context = ctx,
      onSuccess = { tag, isAvailable, _, apkSize, _, _, _, url ->
        saveUpdateAvailableState(ctx, isAvailable)
        if (isAvailable) {
          latest = tag
          apkUrl = url
          size = apkSize
        }
      },
      onError = { failed = true },
    )
    if (failed) return Result.retry()
    val version = latest
    val url = apkUrl
    if (version == null || url == null) {
      // Up to date: whatever was downloaded is installed by now.
      if (!isUpdateDownloading(ctx, null)) clearDownloadedApks(ctx)
      return Result.success()
    }

    val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    val lastReminder =
      if (prefs.getString(KEY_REMINDED_VERSION, null) == version) prefs.getLong(KEY_REMINDED_AT, 0L) else 0L
    val ready = downloadedUpdate(ctx, version)
    when (
      decideUpdateAction(
        downloaded = ready != null,
        downloading = isUpdateDownloading(ctx, version),
        autoDownload = getAutoDownloadSetting(ctx),
        notificationsOn = getUpdateNotificationsSetting(ctx),
        msSinceReminder = now - lastReminder,
      )
    ) {
      // The download worker posts "ready to install" when it finishes.
      UpdateAction.DOWNLOAD -> enqueueUpdateDownload(ctx, url, version, size, unmeteredOnly = true)
      UpdateAction.REMIND_INSTALL -> {
        DownloadNotificationManager.initialize(ctx)
        DownloadNotificationManager.showDownloadComplete(version, ready!!.absolutePath)
        saveReminded(ctx, version)
      }
      UpdateAction.NOTIFY -> {
        UpdateNotificationHelper.showUpdateNotification(ctx, version)
        saveReminded(ctx, version)
      }
      UpdateAction.NONE -> {}
    }
    return Result.success()
  }

  companion object {
    private const val PREFS = "pixmix_auto_update"
    private const val KEY_REMINDED_VERSION = "reminded_version"
    private const val KEY_REMINDED_AT = "reminded_at"
    private const val KEY_AUTO_DOWNLOAD = "auto_download"
    private const val WORK_NAME = "pixmix_update_check"

    /** Schedules the background check (every 6 hours, needs a network). Safe to call often. */
    fun schedule(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<UpdateCheckWorker>(6, TimeUnit.HOURS)
          .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
          .build()
      WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Remembers when the user last saw a notification about [version]. */
    fun saveReminded(context: Context, version: String) {
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString(KEY_REMINDED_VERSION, version)
        .putLong(KEY_REMINDED_AT, System.currentTimeMillis())
        .apply()
    }

    fun getAutoDownloadSetting(context: Context): Boolean =
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_DOWNLOAD, true)

    fun saveAutoDownloadSetting(context: Context, enabled: Boolean) {
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putBoolean(KEY_AUTO_DOWNLOAD, enabled).apply()
    }
  }
}

private const val DOWNLOAD_WORK = "update_download"

private fun versionTag(version: String) = "update_version:$version"

/** True while [version] (or any version, when null) is downloading or waiting for Wi-Fi. */
private suspend fun isUpdateDownloading(context: Context, version: String?): Boolean =
  WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(DOWNLOAD_WORK).first().any {
    !it.state.isFinished && (version == null || versionTag(version) in it.tags)
  }

/** Downloads [apkUrl] in the background; the worker shows progress and a tap-to-install notification. */
fun enqueueUpdateDownload(
  context: Context,
  apkUrl: String,
  version: String,
  size: String,
  unmeteredOnly: Boolean,
) {
  val request =
    OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
      .setInputData(workDataOf("apk_url" to apkUrl, "version" to version, "file_size" to size))
      .setConstraints(
        Constraints.Builder()
          .setRequiredNetworkType(if (unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
          .build()
      )
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
      .addTag(DOWNLOAD_WORK)
      .addTag(versionTag(version))
      .build()
  WorkManager.getInstance(context).enqueueUniqueWork(DOWNLOAD_WORK, ExistingWorkPolicy.REPLACE, request)
}

/** Download URL for a release tag when GitHub didn't list an asset. Runs on any phone. */
fun releaseApkUrl(version: String) =
  "https://github.com/Hootywhooo86/128bitmusic/releases/download/$version/pixmixmusic$version.apk"

/** True on 64-bit ARM phones (nearly all of them), which can use the small APK. */
val isArm64Phone: Boolean
  get() = Build.SUPPORTED_ABIS.firstOrNull() == "arm64-v8a"
