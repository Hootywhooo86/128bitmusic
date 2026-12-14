package com.bit128.music.lifelink

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.bit128.music.game.GameState

/**
 * 128bitLife link: PixMix publishes the player's game stats (no song or artist names) so other
 * 128bit apps, and 128bitLife itself, can count music XP.
 *
 * Read:  content://<applicationId>.lifelink/stats   (one row; columns in [COLUMNS])
 * Watch: broadcast [ACTION_STATS_CHANGED] with the same values as extras.
 * Both need the normal permission [PERMISSION], which any 128bit app can declare.
 */
object LifeLink {
  const val PERMISSION = "com.bit128.permission.READ_LIFE_STATS"
  const val ACTION_STATS_CHANGED = "com.bit128.life.ACTION_STATS_CHANGED"
  const val APP_ID = "pixmix_music"
  val COLUMNS =
    arrayOf(
      "app", "level", "total_xp", "xp_into_level", "xp_to_next", "current_streak", "best_streak",
      "class_name", "badges_unlocked", "bosses_defeated", "updated_at",
    )

  /** Settings → PixMix → Share stats with 128bitLife. */
  val EnabledKey = booleanPreferencesKey("lifelink_enabled")

  private const val PREFS = "lifelink"

  /** Saves [s] for the provider and tells listening 128bit apps it changed. */
  fun publish(context: Context, s: GameState) {
    val now = System.currentTimeMillis()
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val badges = s.badges.count { it.unlocked }
    val unchanged =
      prefs.getInt("level", -1) == s.level && prefs.getInt("total_xp", -1) == s.totalXp &&
        prefs.getInt("current_streak", -1) == s.currentStreak && prefs.getInt("badges_unlocked", -1) == badges &&
        prefs.getInt("bosses_defeated", -1) == s.bossesDefeated && prefs.getString("class_name", null) == s.className
    if (unchanged) return
    prefs.edit()
      .putInt("level", s.level).putInt("total_xp", s.totalXp)
      .putInt("xp_into_level", s.xpIntoLevel).putInt("xp_to_next", s.xpToNext)
      .putInt("current_streak", s.currentStreak).putInt("best_streak", s.bestStreak)
      .putString("class_name", s.className).putInt("badges_unlocked", badges)
      .putInt("bosses_defeated", s.bossesDefeated).putLong("updated_at", now)
      .apply()
    context.sendBroadcast(
      Intent(ACTION_STATS_CHANGED)
        .putExtra("app", APP_ID).putExtra("level", s.level).putExtra("total_xp", s.totalXp)
        .putExtra("current_streak", s.currentStreak).putExtra("class_name", s.className)
        .putExtra("badges_unlocked", badges).putExtra("bosses_defeated", s.bossesDefeated)
        .putExtra("updated_at", now),
      PERMISSION
    )
  }

  /** Removes published stats (when the user turns sharing off). */
  fun clear(context: Context) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
  }

  internal fun read(context: Context): Array<Any?>? {
    val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!p.contains("level")) return null
    return arrayOf(
      APP_ID, p.getInt("level", 1), p.getInt("total_xp", 0), p.getInt("xp_into_level", 0),
      p.getInt("xp_to_next", 0), p.getInt("current_streak", 0), p.getInt("best_streak", 0),
      p.getString("class_name", ""), p.getInt("badges_unlocked", 0), p.getInt("bosses_defeated", 0),
      p.getLong("updated_at", 0L),
    )
  }
}

/** Read-only provider behind content://<applicationId>.lifelink/stats. */
class LifeLinkProvider : ContentProvider() {
  override fun onCreate() = true

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor {
    val cursor = MatrixCursor(LifeLink.COLUMNS)
    if (uri.lastPathSegment == "stats") {
      context?.let { LifeLink.read(it) }?.let { cursor.addRow(it) }
    }
    return cursor
  }

  override fun getType(uri: Uri) = "vnd.android.cursor.item/vnd.com.bit128.life.stats"
  override fun insert(uri: Uri, values: ContentValues?): Uri? = null
  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
  override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
