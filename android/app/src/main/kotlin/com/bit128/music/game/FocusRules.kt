package com.bit128.music.game

/**
 * Focus Dungeon: a focus timer that runs while your music plays. Finish a run and you clear a
 * dungeon floor for XP. Give up and the floor stays put. Pure rules here; storage and the timer
 * live in FocusDungeon.kt.
 */
object FocusRules {
  /** Run lengths offered, in minutes. */
  val LENGTHS = listOf(15, 25, 50)

  /** XP for clearing a floor with a run of [minutes]: a 10 XP clear bonus plus 1 XP a minute. */
  fun rewardXp(minutes: Int): Int = 10 + minutes

  /** Floor monster: cycles through the boss roster so every floor looks different. */
  fun monsterFor(floor: Int): BossKind = BossKind.entries[Math.floorMod(floor, BossKind.entries.size)]
}

/** What the dungeon has paid out so far. Stored in DataStore, fed into the game state. */
data class FocusStats(val floorsCleared: Int = 0, val xp: Int = 0, val minutes: Int = 0)
