package com.bit128.innertube.pages

import com.bit128.innertube.models.Album
import com.bit128.innertube.models.Artist
import com.bit128.innertube.models.MusicResponsiveListItemRenderer
import com.bit128.innertube.models.PlaylistItem
import com.bit128.innertube.models.SongItem
import com.bit128.innertube.models.YTItem
import com.bit128.innertube.models.oddElements
import com.bit128.innertube.models.splitBySeparator
import com.bit128.innertube.utils.parseTime

data class PlaylistPage(
  val playlist: PlaylistItem,
  val songs: List<SongItem>,
  val songsContinuation: String?,
  val continuation: String?,
  val related: List<YTItem>? = null,
) {
  companion object {
    fun fromMusicResponsiveListItemRenderer(renderer: MusicResponsiveListItemRenderer): SongItem? {
      // Extract library tokens using the new method that properly handles multiple toggle items
      val libraryTokens =
        PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)

      // Split the secondary line by bullet separator to separate artists from other metadata (like
      // views)
      val secondaryLineRuns =
        renderer.flexColumns
          .getOrNull(1)
          ?.musicResponsiveListItemFlexColumnRenderer
          ?.text
          ?.runs
          ?.splitBySeparator()

      return SongItem(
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
            ?: return null,
        title =
          renderer.flexColumns
            .firstOrNull()
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.text ?: return null,
        artists =
          secondaryLineRuns
            ?.firstOrNull()
            ?.oddElements()
            ?.map {
              Artist(
                name = it.text,
                id = it.navigationEndpoint?.browseEndpoint?.browseId,
              )
            }
            .orEmpty(),
        album =
          renderer.flexColumns
            .getOrNull(2)
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.let {
              Album(
                name = it.text,
                id = it.navigationEndpoint?.browseEndpoint?.browseId ?: return@let null
              )
            },
        duration =
          renderer.fixedColumns
            ?.firstOrNull()
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.text
            ?.parseTime(),
        musicVideoType = renderer.musicVideoType,
        thumbnail = renderer.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
        explicit =
          renderer.badges?.find {
            it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
          } != null,
        endpoint =
          renderer.overlay
            ?.musicItemThumbnailOverlayRenderer
            ?.content
            ?.musicPlayButtonRenderer
            ?.playNavigationEndpoint
            ?.watchEndpoint,
        setVideoId =
          renderer.playlistItemData?.playlistSetVideoId
            ?: renderer.navigationEndpoint?.watchEndpoint?.playlistSetVideoId
            ?: renderer.overlay
              ?.musicItemThumbnailOverlayRenderer
              ?.content
              ?.musicPlayButtonRenderer
              ?.playNavigationEndpoint
              ?.watchEndpoint
              ?.playlistSetVideoId
            ?: renderer.flexColumns
              .firstOrNull()
              ?.musicResponsiveListItemFlexColumnRenderer
              ?.text
              ?.runs
              ?.firstOrNull()
              ?.navigationEndpoint
              ?.watchEndpoint
              ?.playlistSetVideoId,
        libraryAddToken = libraryTokens.addToken,
        libraryRemoveToken = libraryTokens.removeToken
      )
    }
  }
}
