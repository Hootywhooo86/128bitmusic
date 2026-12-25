package com.bit128.music.game

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** Gives screens the shared [GameRepository] state. Null until loaded. */
@HiltViewModel
class GameViewModel @Inject constructor(repository: GameRepository) : ViewModel() {
  val state: StateFlow<GameState?> = repository.state
}

/** Highest level the player has already been told about, so "LEVEL UP!" shows once per level. */
val GameLastLevelKey = androidx.datastore.preferences.core.intPreferencesKey("game_last_level")

/** Settings → 128bit → Quests. Off hides quests and stops quest XP. */
val QuestsEnabledKey = androidx.datastore.preferences.core.booleanPreferencesKey("game_quests_enabled")
