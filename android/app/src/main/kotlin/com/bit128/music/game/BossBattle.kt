package com.bit128.music.game

import java.time.LocalDate

/**
 * 128bit daily boss battles. Each calendar day has one boss, picked from the date, so everyone
 * fights the same boss on the same day and past days can be scored from play history alone.
 */
enum class BossKind(
  val title: String,
  val task: String,
  val hp: Int,
) {
  SILENCE_GOLEM("SILENCE GOLEM", "Listen for 30 minutes today", 30),
  SHUFFLE_SLIME("SHUFFLE SLIME", "Play 15 different songs today", 15),
  LOOP_WRAITH("LOOP WRAITH", "Play 5 different artists today", 5),
  NEWBIE_GOBLIN("NEWBIE GOBLIN", "Play 3 songs you've never played before", 3),
  NIGHT_BAT("NIGHT BAT", "Listen for 20 minutes after 9pm", 20),
  EARLY_DRAKE("EARLY DRAKE", "Listen for 15 minutes before 10am", 15),
  MARATHON_TITAN("MARATHON TITAN", "Listen for 60 minutes today", 60),
}

data class Boss(
  val kind: BossKind,
  val date: LocalDate,
  /** Damage dealt so far, capped at the boss's HP. */
  val damage: Int,
  val rewardXp: Int = BOSS_REWARD_XP,
) {
  val hp: Int
    get() = kind.hp
  val defeated: Boolean
    get() = damage >= hp
}

const val BOSS_REWARD_XP = 150

fun bossKindFor(date: LocalDate): BossKind {
  val kinds = BossKind.entries
  return kinds[Math.floorMod(date.toEpochDay(), kinds.size.toLong()).toInt()]
}

/**
 * Scores [date]'s boss from that day's plays. [firstPlayDay] maps each song to the day it was
 * first ever played, for the "never played before" boss.
 */
fun fightBoss(date: LocalDate, dayPlays: List<Play>, firstPlayDay: Map<String, LocalDate>): Boss {
  val kind = bossKindFor(date)
  fun minutes(filter: (Play) -> Boolean) = (dayPlays.filter(filter).sumOf { it.playTimeMs } / 60_000).toInt()
  val damage =
    when (kind) {
      BossKind.SILENCE_GOLEM,
      BossKind.MARATHON_TITAN -> minutes { true }
      BossKind.SHUFFLE_SLIME -> dayPlays.map { it.songId }.toSet().size
      BossKind.LOOP_WRAITH -> dayPlays.flatMap { it.artistIds }.toSet().size
      BossKind.NEWBIE_GOBLIN ->
        dayPlays.map { it.songId }.toSet().count { firstPlayDay[it] == date }
      BossKind.NIGHT_BAT -> minutes { it.at.hour >= 21 }
      BossKind.EARLY_DRAKE -> minutes { it.at.hour < 10 }
    }
  return Boss(kind, date, damage.coerceAtMost(kind.hp))
}
