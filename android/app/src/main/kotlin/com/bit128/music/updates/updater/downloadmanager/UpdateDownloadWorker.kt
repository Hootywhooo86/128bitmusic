package com.bit128.music.updates.updater.downloadmanager

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bit128.music.R
import com.bit128.music.updates.updater.UpdateCheckWorker
import com.bit128.music.updates.updater.clearDownloadedApks
import com.bit128.music.updates.updater.downloadedUpdate
import com.bit128.music.updates.updater.getDownloadedApksDir
import com.bit128.music.updates.updater.updateApkFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UpdateDownloadWorker(private val context: Context, workerParams: WorkerParameters) :
  CoroutineWorker(context, workerParams) {

  override suspend fun doWork(): Result =
    withContext(Dispatchers.IO) {
      val apkUrl = inputData.getString("apk_url") ?: return@withContext Result.failure()
      val version = inputData.getString("version") ?: "unknown"
      val fileSize = inputData.getString("file_size") ?: ""

      // Background runs never open the Updates screen, so the notifications are set up here.
      DownloadNotificationManager.initialize(context.applicationContext)

      // Already downloaded (the user swiped the notification away): offer it again.
      downloadedUpdate(context, version)?.let {
        DownloadNotificationManager.showDownloadComplete(version, it.absolutePath)
        UpdateCheckWorker.saveReminded(context, version)
        return@withContext Result.success(workDataOf("file_path" to it.absolutePath))
      }

      try {
        val startingNotification =
          DownloadNotificationManager.getDownloadStartingNotification(version, fileSize)
        val foregroundInfo =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
              DownloadNotificationManager.NOTIFICATION_ID,
              startingNotification,
              ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
          } else {
            ForegroundInfo(DownloadNotificationManager.NOTIFICATION_ID, startingNotification)
          }
        setForeground(foregroundInfo)
      } catch (e: Exception) {}

      try {
        val url = URL(apkUrl)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.connect()

        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
          if (connection.responseCode >= 500 && runAttemptCount < MAX_RETRIES) {
            return@withContext Result.retry()
          }
          DownloadNotificationManager.showDownloadFailed(
            version,
            context.getString(R.string.server_error, connection.responseCode)
          )
          return@withContext Result.failure()
        }

        val fileLength = connection.contentLength
        val inputStream = connection.inputStream

        val downloadDir = getDownloadedApksDir(context)
        if (!downloadDir.exists()) {
          downloadDir.mkdirs()
        }

        // Downloaded under a temporary name, so a half-finished file never looks ready.
        val downloadFile = File(downloadDir, "update.part")
        val outputStream = FileOutputStream(downloadFile)

        val buffer = ByteArray(8192)
        var bytesRead: Int
        var totalBytesRead: Long = 0
        var lastProgress = -1
        var lastNotificationTime = 0L

        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
          if (isStopped) {
            outputStream.close()
            inputStream.close()
            connection.disconnect()
            if (downloadFile.exists()) {
              downloadFile.delete()
            }
            return@withContext Result.retry()
          }

          outputStream.write(buffer, 0, bytesRead)
          totalBytesRead += bytesRead

          if (fileLength > 0) {
            val progress = (totalBytesRead.toFloat() / fileLength.toFloat() * 100).toInt()
            val currentTime = System.currentTimeMillis()

            if (progress > lastProgress && currentTime - lastNotificationTime >= 1000) {
              lastProgress = progress
              lastNotificationTime = currentTime

              val progressNotification =
                DownloadNotificationManager.getDownloadProgressNotification(progress, version)
              val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE)
                  as android.app.NotificationManager
              notificationManager.notify(
                DownloadNotificationManager.NOTIFICATION_ID,
                progressNotification
              )

              setProgress(workDataOf("progress" to progress.toFloat() / 100f))
            }
          }
        }

        outputStream.flush()
        outputStream.close()
        inputStream.close()
        connection.disconnect()

        clearDownloadedApks(context) // older versions
        val target = updateApkFile(context, version)
        if (!downloadFile.renameTo(target)) throw IOException("Could not save the update")
        val finalFile =
          downloadedUpdate(context, version) ?: throw IOException("The downloaded file is damaged")

        DownloadNotificationManager.showDownloadComplete(version, finalFile.absolutePath)
        UpdateCheckWorker.saveReminded(context, version)

        Result.success(workDataOf("file_path" to finalFile.absolutePath))
      } catch (e: IOException) {
        // Network trouble: try again quietly a few times, and only then say it failed. The next
        // background check starts over.
        if (runAttemptCount < MAX_RETRIES) return@withContext Result.retry()
        DownloadNotificationManager.showDownloadFailed(
          version,
          e.message ?: context.getString(R.string.download_failed)
        )
        Result.failure()
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        DownloadNotificationManager.showDownloadFailed(
          version,
          e.message ?: context.getString(R.string.download_failed)
        )
        Result.failure()
      }
    }

  private companion object {
    const val MAX_RETRIES = 4
  }
}
