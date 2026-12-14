package com.bit128.music.updates.updater

import android.content.Context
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
import com.bit128.music.updates.updater.downloadmanager.UpdateDownloadWorker
import java.util.concurrent.TimeUnit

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
    val version = latest ?: return Result.success()

    val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (prefs.getString(KEY_HANDLED, null) == version) return Result.success()
    prefs.edit().putString(KEY_HANDLED, version).apply()

    val url = apkUrl
    if (url != null && getAutoDownloadSetting(ctx)) {
      // The download worker posts "ready to install" when it finishes.
      enqueueUpdateDownload(ctx, url, version, size, unmeteredOnly = true)
    } else if (getUpdateNotificationsSetting(ctx)) {
      UpdateNotificationHelper.showUpdateNotification(ctx, version)
    }
    return Result.success()
  }

  companion object {
    private const val PREFS = "pixmix_auto_update"
    private const val KEY_HANDLED = "last_handled_version"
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

    fun getAutoDownloadSetting(context: Context): Boolean =
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_DOWNLOAD, true)

    fun saveAutoDownloadSetting(context: Context, enabled: Boolean) {
      context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putBoolean(KEY_AUTO_DOWNLOAD, enabled).apply()
    }
  }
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
      .addTag("update_download")
      .build()
  WorkManager.getInstance(context).enqueueUniqueWork("update_download", ExistingWorkPolicy.REPLACE, request)
}

/** Download URL for a release tag when GitHub didn't list an asset. */
fun releaseApkUrl(version: String) =
  "https://github.com/Hootywhooo86/128bitmusic/releases/download/$version/pixmixmusic$version.apk"
