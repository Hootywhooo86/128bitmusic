package com.bit128.music.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bit128.music.ui.theme.PixelCornerShape

/**
 * 128bit home-screen card: level, XP bar, streak and the closest unfinished quest. Tapping it
 * opens the Save File. Shows nothing until the game state has loaded.
 */
@Composable
fun PlayerCard(onClick: () -> Unit, modifier: Modifier = Modifier, viewModel: GameViewModel = hiltViewModel()) {
  val state by viewModel.state.collectAsState()
  val s = state ?: return
  val nextQuest = s.quests.filter { !it.done }.maxByOrNull { it.progress.toFloat() / it.goal }
  val shape = PixelCornerShape(8.dp)

  Column(
    modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp)
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .border(2.dp, MaterialTheme.colorScheme.primary, shape)
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      PixelAvatar(level = s.level, className = s.className, size = 36.dp)
      Text("LV ${s.level}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
      Text(
        s.className,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Icon(
        Icons.Rounded.LocalFireDepartment,
        contentDescription = null,
        tint = if (s.currentStreak > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(18.dp)
      )
      Text(
        "${s.currentStreak}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary
      )
    }
    PixelBlocks(s.levelProgress, MaterialTheme.colorScheme.primary, height = 12.dp, cells = 24)
    Row {
      Text(
        "${s.xpIntoLevel}/${s.xpToNext} XP",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      val boss = s.boss?.takeIf { !it.defeated }
      if (boss != null) {
        Text(
          "  ·  BOSS: ${boss.kind.title} HP ${boss.hp - boss.damage}/${boss.hp}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.error,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      } else nextQuest?.let { q ->
        Text(
          "  ·  NEXT: ${q.title} ${q.progress}/${q.goal}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}
