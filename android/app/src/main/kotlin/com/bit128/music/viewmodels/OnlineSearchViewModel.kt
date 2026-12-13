package com.bit128.music.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bit128.innertube.YouTube
import com.bit128.innertube.models.filterExplicit
import com.bit128.innertube.models.filterVideoSongs
import com.bit128.innertube.models.filterYoutubeShorts
import com.bit128.innertube.pages.SearchSummaryPage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.bit128.music.constants.HideExplicitKey
import com.bit128.music.constants.HideVideoSongsKey
import com.bit128.music.constants.HideYoutubeShortsKey
import com.bit128.music.models.ItemsPage
import com.bit128.music.utils.dataStore
import com.bit128.music.utils.get
import com.bit128.music.utils.reportException
import java.net.URLDecoder
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class OnlineSearchViewModel
@Inject
constructor(
  @ApplicationContext val context: Context,
  savedStateHandle: SavedStateHandle,
) : ViewModel() {
  val query =
    try {
      URLDecoder.decode(savedStateHandle.get<String>("query")!!, "UTF-8")
    } catch (e: IllegalArgumentException) {
      savedStateHandle.get<String>("query")!!
    }
  val filter = MutableStateFlow<YouTube.SearchFilter?>(null)
  var summaryPage by mutableStateOf<SearchSummaryPage?>(null)
  val viewStateMap = mutableStateMapOf<String, ItemsPage?>()

  init {
    viewModelScope.launch {
      filter.collect { filter ->
        if (filter == null) {
          if (summaryPage == null) {
            YouTube.searchSummary(query)
              .onSuccess {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                summaryPage =
                  it
                    .filterExplicit(
                      hideExplicit,
                    )
                    .filterVideoSongs(hideVideoSongs)
                    .filterYoutubeShorts(hideYoutubeShorts)
              }
              .onFailure { reportException(it) }
          }
        } else {
          if (viewStateMap[filter.value] == null) {
            YouTube.search(query, filter)
              .onSuccess { result ->
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                viewStateMap[filter.value] =
                  ItemsPage(
                    result.items
                      .distinctBy { it.id }
                      .filterExplicit(
                        hideExplicit,
                      )
                      .let { items ->
                        if (filter.value == YouTube.SearchFilter.FILTER_VIDEO.value) items
                        else items.filterVideoSongs(hideVideoSongs)
                      }
                      .filterYoutubeShorts(hideYoutubeShorts),
                    result.continuation,
                  )
              }
              .onFailure { reportException(it) }
          }
        }
      }
    }
  }

  fun loadMore() {
    val filter = filter.value?.value
    viewModelScope.launch {
      if (filter == null) return@launch
      val viewState = viewStateMap[filter] ?: return@launch
      val continuation = viewState.continuation
      if (continuation != null) {
        val searchResult = YouTube.searchContinuation(continuation).getOrNull() ?: return@launch
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
        val newItems =
          searchResult.items
            .filterExplicit(hideExplicit)
            .let { items ->
              if (filter == YouTube.SearchFilter.FILTER_VIDEO.value) items
              else items.filterVideoSongs(hideVideoSongs)
            }
            .filterYoutubeShorts(hideYoutubeShorts)
        viewStateMap[filter] =
          ItemsPage((viewState.items + newItems).distinctBy { it.id }, searchResult.continuation)
      }
    }
  }
}
