package com.bit128.music.backup

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bit128.music.R
import com.bit128.music.db.InternalDatabase
import com.bit128.music.db.MusicDatabase
import com.bit128.music.utils.dataStore
import com.bit128.music.utils.reportException
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

const val BACKUP_SETTINGS_ENTRY = "settings.preferences_pb"

/** Weekly backup of playlists, history (so XP too) and settings to a folder the user picked. */
object AutoBackup {
  private const val PREFS = "pixmix_auto_backup"
  private const val KEY_FOLDER = "folder"
  private const val KEY_LAST_OK = "last_ok"
  private const val KEY_FAILED = "failed"
  private const val WORK = "pixmix_auto_backup"

  data class Status(val enabled: Boolean, val lastOkAt: Long, val failed: Boolean)

  private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun status(context: Context): Status =
    prefs(context).let { Status(it.contains(KEY_FOLDER), it.getLong(KEY_LAST_OK, 0L), it.getBoolean(KEY_FAILED, false)) }

  internal fun folder(context: Context): Uri? = prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse)

  internal fun saveResult(context: Context, ok: Boolean) {
    prefs(context).edit().apply {
      putBoolean(KEY_FAILED, !ok)
      if (ok) putLong(KEY_LAST_OK, System.currentTimeMillis())
    }.apply()
  }

  /** Turns backups on. The first one runs right away, then one every week. */
  fun enable(context: Context, folder: Uri) {
    context.contentResolver.takePersistableUriPermission(folder, ACCESS)
    folder(context)?.takeIf { it != folder }?.let { release(context, it) }
    prefs(context).edit().clear().putString(KEY_FOLDER, folder.toString()).apply()
    val request =
      PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
        .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
        .build()
    WorkManager.getInstance(context)
      .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
  }

  /** Turns backups off. Files already in the folder stay there. */
  fun disable(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(WORK)
    folder(context)?.let { release(context, it) }
    prefs(context).edit().clear().apply()
  }

  private const val ACCESS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

  private fun release(context: Context, uri: Uri) {
    runCatching { context.contentResolver.releasePersistableUriPermission(uri, ACCESS) }
  }

  /** Writes a backup zip that the normal Import screen can restore. */
  suspend fun write(context: Context, database: MusicDatabase, out: OutputStream) =
    withContext(Dispatchers.IO) {
      val dir = File(context.cacheDir, "auto_backup").apply { deleteRecursively(); mkdirs() }
      try {
        val settings = File(dir, BACKUP_SETTINGS_ENTRY)
        writePublicSettings(context, settings)
        val db = File(dir, "db")
        snapshotDatabase(database, db)
        ZipOutputStream(out.buffered()).use { zip ->
          for ((name, file) in listOf(BACKUP_SETTINGS_ENTRY to settings, InternalDatabase.DB_NAME to db)) {
            zip.putNextEntry(ZipEntry(name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
          }
        }
      } finally {
        dir.deleteRecursively()
      }
    }

  /** Copies the settings without sign-ins, tokens and keys. */
  private suspend fun writePublicSettings(context: Context, target: File) {
    val public = context.dataStore.data.first().toMutablePreferences()
    public.asMap().keys.filter { isPrivateSetting(it.name) }.forEach { public.remove(it) }
    val job = Job()
    try {
      PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { target }
        .updateData { public }
    } finally {
      job.cancelAndJoin() // releases the temporary file
    }
  }

  /** A consistent copy of the database, even while music is playing and history is being saved. */
  private fun snapshotDatabase(database: MusicDatabase, target: File) {
    val db = database.openHelper.writableDatabase
    if (Build.VERSION.SDK_INT >= 30) {
      try {
        db.execSQL("VACUUM INTO '${target.absolutePath.replace("'", "''")}'")
        return
      } catch (e: android.database.SQLException) {
        reportException(e) // fall back to a plain copy
        target.delete()
      }
    }
    // No VACUUM INTO before Android 11: flush, then copy with writers held off.
    database.checkpoint()
    db.beginTransaction()
    try {
      File(db.path!!).copyTo(target, overwrite = true)
    } finally {
      db.endTransaction()
    }
  }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  @EntryPoint
  @InstallIn(SingletonComponent::class)
  interface Deps {
    fun database(): MusicDatabase
  }

  override suspend fun doWork(): Result =
    withContext(Dispatchers.IO) {
      val ctx = applicationContext
      val tree = AutoBackup.folder(ctx) ?: return@withContext Result.success()
      try {
        backUp(ctx, tree)
        AutoBackup.saveResult(ctx, ok = true)
        Result.success()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        reportException(e)
        // Folder deleted or access taken away: trying again won't help, the user has to act.
        val folderGone = e is SecurityException || e is FileNotFoundException || e is IllegalArgumentException
        if (!folderGone && runAttemptCount < 3) return@withContext Result.retry()
        AutoBackup.saveResult(ctx, ok = false)
        notifyFailed(ctx)
        Result.success() // stay scheduled for next week
      }
    }

  private suspend fun backUp(ctx: Context, tree: Uri) {
    val resolver = ctx.contentResolver
    val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val name = autoBackupName(LocalDate.now())
    val before = list(ctx, tree)
    val doc =
      DocumentsContract.createDocument(resolver, root, "application/octet-stream", "$name.part")
        ?: throw IOException("Could not create the backup file")
    try {
      val out = resolver.openOutputStream(doc) ?: throw IOException("Could not open the backup file")
      val database = EntryPointAccessors.fromApplication(ctx, Deps::class.java).database()
      out.use { AutoBackup.write(ctx, database, it) }
      // Only a complete backup gets the real name and replaces one from earlier today.
      before.filter { it.second == name }.forEach { DocumentsContract.deleteDocument(resolver, it.first) }
      DocumentsContract.renameDocument(resolver, doc, name)
    } catch (e: Exception) {
      runCatching { DocumentsContract.deleteDocument(resolver, doc) }
      throw e
    }
    val now = list(ctx, tree)
    val old = autoBackupsToDelete(now.map { it.second }).toSet()
    now.filter { it.second in old }.forEach {
      runCatching { DocumentsContract.deleteDocument(resolver, it.first) }
    }
  }

  /** (document, file name) of everything directly in the folder. */
  private fun list(ctx: Context, tree: Uri): List<Pair<Uri, String>> {
    val children =
      DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
    return ctx.contentResolver.query(children, columns, null, null, null)?.use { c ->
      buildList {
        while (c.moveToNext()) {
          add(DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)) to c.getString(1).orEmpty())
        }
      }
    } ?: throw FileNotFoundException("Backup folder is not available")
  }

  private fun notifyFailed(ctx: Context) {
    if (
      Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) return
    ctx.getSystemService(NotificationManager::class.java)
      .createNotificationChannel(
        NotificationChannel("auto_backup", "Backups", NotificationManager.IMPORTANCE_DEFAULT)
      )
    val open =
      ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
        PendingIntent.getActivity(ctx, 4129, it, PendingIntent.FLAG_IMMUTABLE)
      }
    NotificationManagerCompat.from(ctx)
      .notify(
        4129,
        NotificationCompat.Builder(ctx, "auto_backup")
          .setSmallIcon(R.drawable.ic_stat_pixmix)
          .setContentTitle("PixMix backup didn't work")
          .setContentText("Pick the folder again in Settings → Backup and restore.")
          .setContentIntent(open)
          .setAutoCancel(true)
          .build(),
      )
  }
}
