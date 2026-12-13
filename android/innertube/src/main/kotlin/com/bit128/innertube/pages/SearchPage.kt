package com.bit128.innertube.pages

import com.bit128.innertube.models.Album
import com.bit128.innertube.models.AlbumItem
import com.bit128.innertube.models.Artist
import com.bit128.innertube.models.ArtistItem
import com.bit128.innertube.models.MusicResponsiveListItemRenderer
import com.bit128.innertube.models.PlaylistItem
import com.bit128.innertube.models.SongItem
import com.bit128.innertube.models.YTItem
import com.bit128.innertube.models.oddElements
import com.bit128.innertube.models.splitBySeparator
import com.bit128.innertube.utils.parseTime

data class SearchResult(
  val items: List<YTItem>,
  val continuation: String? = null,
)

object SearchPage {
  fun toYTItem(renderer: MusicResponsiveListItemRenderer): YTItem? {
    val secondaryLine =
      renderer.flexColumns
        .getOrNull(1)
        ?.musicResponsiveListItemFlexColumnRenderer
        ?.text
        ?.runs
        ?.splitBySeparator()
        ?: return null.also {
          println(
            "[UPLOAD_DEBUG] SearchPage.toYTItem FAILED: secondaryLine is null for renderer: $renderer"
          )
        }
    return when {
      renderer.isSong -> {
        // Extract library tokens using the new method that properly handles multiple toggle items
        val libraryTokens =
          PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

        SongItem(
          id =
            renderer.playlistItemData?.videoId
              ?: renderer.navigationEndpoint?.watchEndpoint?.videoId
              ?: renderer.overlay
                ?.musicItemThumbnailOverlayRenderer
                ?.content
                ?.musicPlayButtonRenderer
                ?.playNavigationEndpoint
                ?.watchEndpoint
                ?.videoId
              ?: renderer.flexColumns
                .firstOrNull()
                ?.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.firstOrNull()
                ?.navigationEndpoint
                ?.watchEndpoint
                ?.videoId
              ?: return null.also {
                println(
                  "[UPLOAD_DEBUG] SearchPage.toYTItem FAILED: id is null for renderer: $renderer"
                )
              },
          title =
            renderer.flexColumns
              .firstOrNull()
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.firstOrNull()
              ?.text ?: return null,
          artists =
            secondaryLine.firstOrNull()?.oddElements()?.map {
              Artist(
                name = it.text,
                id = it.navigationEndpoint?.browseEndpoint?.browseId,
              )
            }
              ?: return null.also {
                println(
                  "[UPLOAD_DEBUG] SearchPage.toYTItem FAILED: artists is null for renderer: $renderer"
                )
              },
          album =
            secondaryLine
              .getOrNull(1)
              ?.firstOrNull()
              ?.takeIf { it.navigationEndpoint?.browseEndpoint != null }
              ?.let {
                Album(
                  name = it.text,
                  id = it.navigationEndpoint?.browseEndpoint?.browseId!!,
                )
              },
          duration = secondaryLine.lastOrNull()?.firstOrNull()?.text?.parseTime(),
          musicVideoType = renderer.musicVideoType,
          thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
          explicit =
            renderer.badges?.find {
              it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
            } != null,
          libraryAddToken = libraryTokens.addToken,
          libraryRemoveToken = libraryTokens.removeToken
        )
      }
      renderer.isArtist -> {
        ArtistItem(
          id = renderer.navigationEndpoint?.browseEndpoint?.browseId ?: return null,
          title =
            renderer.flexColumns
              .firstOrNull()
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.firstOrNull()
              ?.text ?: return null,
          thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
          shuffleEndpoint =
            renderer.menu
              ?.menuRenderer
              ?.items
              ?.find { it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE" }
              ?.menuNavigationItemRenderer
              ?.navigationEndpoint
              ?.watchPlaylistEndpoint ?: return null,
          radioEndpoint =
            renderer.menu.menuRenderer.items
              .find { it.menuNavigationItemRenderer?.icon?.iconType == "MIX" }
              ?.menuNavigationItemRenderer
              ?.navigationEndpoint
              ?.watchPlaylistEndpoint ?: return null,
        )
      }
      renderer.isAlbum -> {
        AlbumItem(
          browseId = renderer.navigationEndpoint?.browseEndpoint?.browseId ?: return null,
          playlistId =
            renderer.overlay
              ?.musicItemThumbnailOverlayRenderer
              ?.content
              ?.musicPlayButtonRenderer
              ?.playNavigationEndpoint
              ?.anyWatchEndpoint
              ?.playlistId ?: return null,
          title =
            renderer.flexColumns
              .firstOrNull()
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.firstOrNull()
              ?.text ?: return null,
          artists =
            secondaryLine.getOrNull(1)?.oddElements()?.map {
              Artist(
                name = it.text,
                id = it.navigationEndpoint?.browseEndpoint?.browseId,
              )
            } ?: return null,
          year = secondaryLine.getOrNull(2)?.firstOrNull()?.text?.toIntOrNull(),
          thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
          explicit =
            renderer.badges?.find {
              it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
            } != null,
        )
      }
      renderer.isPlaylist -> {
        PlaylistItem(
          id =
            renderer.navigationEndpoint?.browseEndpoint?.browseId?.removePrefix("VL")
              ?: return null,
          title =
            renderer.flexColumns
              .firstOrNull()
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.firstOrNull()
              ?.text ?: return null,
          author =
            secondaryLine.firstOrNull()?.firstOrNull()?.let {
              Artist(
                name = it.text,
                id = it.navigationEndpoint?.browseEndpoint?.browseId,
              )
            } ?: return null,
          songCountText =
            renderer.flexColumns
              .getOrNull(1)
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.lastOrNull()
              ?.text ?: return null,
          thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
          playEndpoint =
            renderer.overlay
              ?.musicItemThumbnailOverlayRenderer
              ?.content
              ?.musicPlayButtonRenderer
              ?.playNavigationEndpoint
              ?.watchPlaylistEndpoint ?: return null,
          shuffleEndpoint =
            renderer.menu
              ?.menuRenderer
              ?.items
              ?.find { it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE" }
              ?.menuNavigationItemRenderer
              ?.navigationEndpoint
              ?.watchPlaylistEndpoint ?: return null,
          radioEndpoint =
            renderer.menu.menuRenderer.items
              .find { it.menuNavigationItemRenderer?.icon?.iconType == "MIX" }
              ?.menuNavigationItemRenderer
              ?.navigationEndpoint
              ?.watchPlaylistEndpoint ?: return null,
        )
      }
      else -> null
    }
  }
}
