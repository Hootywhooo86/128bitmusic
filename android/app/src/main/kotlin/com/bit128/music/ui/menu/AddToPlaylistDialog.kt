package com.bit128.music.ui.menu

import com.bit128.music.ui.theme.PixelCornerShape

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bit128.innertube.YouTube
import com.bit128.innertube.utils.parseCookieString
import com.bit128.music.LocalDatabase
import com.bit128.music.R
import com.bit128.music.constants.AddToPlaylistSortDescendingKey
import com.bit128.music.constants.AddToPlaylistSortTypeKey
import com.bit128.music.constants.InnerTubeCookieKey
import com.bit128.music.constants.ListThumbnailSize
import com.bit128.music.constants.PlaylistSortType
import com.bit128.music.db.entities.Playlist
import com.bit128.music.ui.component.CreatePlaylistDialog
import com.bit128.music.ui.component.DefaultDialog
import com.bit128.music.ui.component.ListDialog
import com.bit128.music.ui.component.ListItem
import com.bit128.music.ui.component.PlaylistListItem
import com.bit128.music.ui.component.SortHeader
import com.bit128.music.utils.listItemShape
import com.bit128.music.utils.rememberEnumPreference
import com.bit128.music.utils.rememberPreference
import com.bit128.music.viewmodels.PlaylistsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AddToPlaylistDialog(
  isVisible: Boolean,
  allowSyncing: Boolean = true,
  initialTextFieldValue: String? = null,
  onGetSong: suspend (Playlist) -> List<String>,
  onDismiss: () -> Unit,
  viewModel: PlaylistsViewModel = hiltViewModel()
) {
  val database = LocalDatabase.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val (sortType, onSortTypeChange) =
    rememberEnumPreference(AddToPlaylistSortTypeKey, PlaylistSortType.NAME)
  val (sortDescending, onSortDescendingChange) =
    rememberPreference(AddToPlaylistSortDescendingKey, false)
  val playlists by viewModel.allPlaylists.collectAsState()
  val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
  val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
  var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }

  var showDuplicateDialog by remember { mutableStateOf(false) }
  var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
  var songIds by remember { mutableStateOf<List<String>?>(null) }
  var duplicates by remember { mutableStateOf(emptyList<String>()) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  val filteredPlaylists =
    remember(playlists, searchQuery) {
      if (searchQuery.isBlank()) {
        playlists
      } else {
        playlists.filter { it.playlist.name.contains(searchQuery, ignoreCase = true) }
      }
    }

  if (isVisible) {
    val totalItemsCount = 1 + filteredPlaylists.size
    ListDialog(
      onDismiss = onDismiss,
    ) {
      item {
        ListItem(
          title = stringResource(R.string.create_playlist),
          thumbnailContent = {
            Image(
              painter = painterResource(R.drawable.add),
              contentDescription = null,
              colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
              modifier = Modifier.size(ListThumbnailSize)
            )
          },
          shape = listItemShape(index = 0, count = totalItemsCount),
          modifier = Modifier.clickable { showCreatePlaylistDialog = true }
        )
      }

      if (playlists.isNotEmpty()) {
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(
                text = stringResource(R.string.search),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
              )
            },
            leadingIcon = {
              Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            },
            singleLine = true,
            shape = PixelCornerShape(24.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor =
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                cursorColor = MaterialTheme.colorScheme.primary,
              ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
          )
        }
      }

      if (playlists.isNotEmpty()) {
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp),
          ) {
            SortHeader(
              sortType = sortType,
              sortDescending = sortDescending,
              onSortTypeChange = onSortTypeChange,
              onSortDescendingChange = onSortDescendingChange,
              sortTypeText = { sortType ->
                when (sortType) {
                  PlaylistSortType.CREATE_DATE -> R.string.sort_by_create_date
                  PlaylistSortType.NAME -> R.string.sort_by_name
                  PlaylistSortType.SONG_COUNT -> R.string.sort_by_song_count
                  PlaylistSortType.LAST_UPDATED -> R.string.sort_by_last_updated
                }
              },
            )
          }
        }
      }

      if (filteredPlaylists.isEmpty() && searchQuery.isNotEmpty()) {
        item {
          Text(
            text = stringResource(R.string.no_results_found),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            textAlign = TextAlign.Center
          )
        }
      }

      itemsIndexed(filteredPlaylists) { index, playlist ->
        PlaylistListItem(
          playlist = playlist,
          shape = listItemShape(index = index + 1, count = totalItemsCount),
          modifier =
            Modifier.clickable {
              selectedPlaylist = playlist
              coroutineScope.launch(Dispatchers.IO) {
                if (songIds == null) {
                  songIds = onGetSong(playlist)
                }
                // In chunks: older Android versions allow at most 999 values in one query.
                duplicates =
                  songIds!!.chunked(900).flatMap { database.playlistDuplicates(playlist.id, it) }
                if (duplicates.isNotEmpty()) {
                  showDuplicateDialog = true
                } else {
                  onDismiss()
                  database.addSongToPlaylist(playlist, songIds!!)

                  playlist.playlist.browseId?.let { plist ->
                    songIds?.forEach { YouTube.addToPlaylist(plist, it) }
                  }
                  withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.added_to_playlist, playlist.playlist.name),
                        Toast.LENGTH_SHORT
                      )
                      .show()
                  }
                }
              }
            }
        )
      }
    }
  }

  if (showCreatePlaylistDialog) {
    CreatePlaylistDialog(
      onDismiss = { showCreatePlaylistDialog = false },
      initialTextFieldValue = initialTextFieldValue,
      allowSyncing = allowSyncing
    )
  }

  if (showDuplicateDialog) {
    DefaultDialog(
      title = { Text(stringResource(R.string.duplicates)) },
      buttons = {
        TextButton(
          onClick = {
            showDuplicateDialog = false
            onDismiss()
            database.transaction {
              addSongToPlaylist(selectedPlaylist!!, songIds!!.filter { !duplicates.contains(it) })
            }
            Toast.makeText(
                context,
                context.getString(R.string.added_to_playlist, selectedPlaylist!!.playlist.name),
                Toast.LENGTH_SHORT
              )
              .show()
          }
        ) {
          Text(stringResource(R.string.skip_duplicates))
        }

        TextButton(
          onClick = {
            showDuplicateDialog = false
            onDismiss()
            database.transaction { addSongToPlaylist(selectedPlaylist!!, songIds!!) }
            Toast.makeText(
                context,
                context.getString(R.string.added_to_playlist, selectedPlaylist!!.playlist.name),
                Toast.LENGTH_SHORT
              )
              .show()
          }
        ) {
          Text(stringResource(R.string.add_anyway))
        }

        TextButton(onClick = { showDuplicateDialog = false }) {
          Text(stringResource(android.R.string.cancel))
        }
      },
      onDismiss = { showDuplicateDialog = false }
    ) {
      Text(
        text =
          if (duplicates.size == 1) {
            stringResource(R.string.duplicates_description_single)
          } else {
            stringResource(R.string.duplicates_description_multiple, duplicates.size)
          },
        textAlign = TextAlign.Start,
        modifier = Modifier.align(Alignment.Start)
      )
    }
  }
}
