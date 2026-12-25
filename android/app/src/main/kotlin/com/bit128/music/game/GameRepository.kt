package com.bit128.music.game

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.bit128.music.db.MusicDatabase
import com.bit128.music.db.entities.HistoryMark
import com.bit128.music.db.entities.PlayRow
import com.bit128.music.db.entities.PlayedSongArtist
import com.bit128.music.di.ApplicationScope
import com.bit128.music.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The one shared game state. Every screen reads this, so history is scored once per change, not
 * once per screen, and only new plays are read from the database after the first load.
 */
@Singleton
class GameRepository
@Inject
constructor(
  database: MusicDatabase,
  @ApplicationContext context: Context,
  @ApplicationScope scope: CoroutineScope,
) {
  private val history = PlayHistoryCache(database::playRowsAfter, database::playedSongArtists)

  /** Null until loaded. */
  val state: StateFlow<GameState?> =
    combine(
        database.historyMark().distinctUntilChanged().conflate().map { history.update(it) },
        context.dataStore.data.map { it[QuestsEnabledKey] ?: true }.distinctUntilChanged(),
        FocusDungeon.stats(context),
        currentDate(context),
      ) { plays, questsEnabled, focus, today ->
        computeGameState(plays, today, questsEnabled, focus)
      }
      .flowOn(Dispatchers.Default)
      .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Keeps the history rows in memory and reads only what was added since the last update. */
internal class PlayHistoryCache(
  private val rowsAfter: suspend (Long) -> List<PlayRow>,
  private val songArtists: suspend () -> List<PlayedSongArtist>,
) {
  private var rows: List<PlayRow> = emptyList()

  suspend fun update(mark: HistoryMark): List<Play> {
    val added = rowsAfter(rows.lastOrNull()?.id ?: 0L)
    // A count that doesn't add up means something was deleted: start over.
    rows = if (rows.size + added.size == mark.total) rows + added else rowsAfter(0L)
    val artists = songArtists().groupBy { it.songId }
    return rows.map { r ->
      val a = artists[r.songId].orEmpty()
      Play(
        at = r.timestamp,
        playTimeMs = r.playTime,
        songId = r.songId,
        songTitle = r.title,
        artistIds = a.map { it.artistId },
        artistNames = a.map { it.name },
        artistThumbs = a.map { it.thumbnailUrl },
      )
    }
  }
}

/** Today's date, updated at midnight and when the clock or time zone changes. */
private fun currentDate(context: Context): Flow<LocalDate> =
  callbackFlow {
      val receiver =
        object : BroadcastReceiver() {
          override fun onReceive(c: Context?, i: Intent?) {
            trySend(LocalDate.now())
          }
        }
      val filter =
        IntentFilter(Intent.ACTION_TIME_TICK).apply { // every minute, only while the phone is awake
          addAction(Intent.ACTION_TIME_CHANGED)
          addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
      ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
      trySend(LocalDate.now())
      awaitClose { context.unregisterReceiver(receiver) }
    }
    .distinctUntilChanged()
