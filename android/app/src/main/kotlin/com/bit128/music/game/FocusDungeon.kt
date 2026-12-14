package com.bit128.music.game

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bit128.music.R
import com.bit128.music.utils.dataStore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Focus Dungeon storage and timer. A run is just "ends at" + "length" in DataStore, so it keeps
 * going if the app is closed. When the time is up the floor is cleared exactly once, by whichever
 * gets there first: the open Focus screen or the background worker (which also notifies you).
 */
object FocusDungeon {
  val FloorsKey = intPreferencesKey("focus_floors")
  val XpKey = intPreferencesKey("focus_xp")
  val MinutesKey = intPreferencesKey("focus_minutes")
  val EndAtKey = longPreferencesKey("focus_end_at")
  val LengthKey = intPreferencesKey("focus_length")

  private const val WORK = "pixmix_focus_run"
  private const val CHANNEL = "focus_dungeon"
  private const val NOTIFICATION_ID = 4128

  fun stats(context: Context): Flow<FocusStats> =
    context.dataStore.data
      .map { FocusStats(it[FloorsKey] ?: 0, it[XpKey] ?: 0, it[MinutesKey] ?: 0) }
      .distinctUntilChanged()

  /** (end time in ms, length in minutes) of the run in progress, or null. */
  fun activeRun(context: Context): Flow<Pair<Long, Int>?> =
    context.dataStore.data
      .map { p -> p[EndAtKey]?.takeIf { it > 0 }?.let { it to (p[LengthKey] ?: 0) } }
      .distinctUntilChanged()

  suspend fun start(context: Context, minutes: Int) {
    val endAt = System.currentTimeMillis() + minutes * 60_000L
    context.dataStore.edit {
      it[EndAtKey] = endAt
      it[LengthKey] = minutes
    }
    WorkManager.getInstance(context)
      .enqueueUniqueWork(
        WORK,
        ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<FocusFinishWorker>()
          .setInitialDelay(minutes * 60_000L + 1_000L, TimeUnit.MILLISECONDS)
          .build(),
      )
  }

  suspend fun giveUp(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(WORK)
    context.dataStore.edit {
      it.remove(EndAtKey)
      it.remove(LengthKey)
    }
  }

  /** Clears the floor if the run in progress has finished. Returns the reward, or 0. */
  suspend fun completeIfDone(context: Context): Int {
    var reward = 0
    context.dataStore.edit {
      val endAt = it[EndAtKey] ?: return@edit
      if (endAt <= 0 || System.currentTimeMillis() < endAt) return@edit
      val minutes = it[LengthKey] ?: 0
      reward = FocusRules.rewardXp(minutes)
      it[FloorsKey] = (it[FloorsKey] ?: 0) + 1
      it[XpKey] = (it[XpKey] ?: 0) + reward
      it[MinutesKey] = (it[MinutesKey] ?: 0) + minutes
      it.remove(EndAtKey)
      it.remove(LengthKey)
    }
    return reward
  }

  fun notifyCleared(context: Context, floor: Int, reward: Int) {
    if (
      Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) return
    val nm = context.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL, "Focus Dungeon", NotificationManager.IMPORTANCE_DEFAULT)
    )
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
    val pending =
      launch?.let {
        PendingIntent.getActivity(context, NOTIFICATION_ID, it, PendingIntent.FLAG_IMMUTABLE)
      }
    val n =
      NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_pixmix)
        .setContentTitle("FLOOR $floor CLEARED!")
        .setContentText("Focus run done. +$reward XP")
        .setContentIntent(pending)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n)
  }
}

class FocusFinishWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val reward = FocusDungeon.completeIfDone(applicationContext)
    if (reward > 0) {
      val floors = applicationContext.dataStore.data.first()[FocusDungeon.FloorsKey] ?: 0
      FocusDungeon.notifyCleared(applicationContext, floors, reward)
    }
    return Result.success()
  }
}
