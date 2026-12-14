package com.bit128.music.game

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bit128.music.LocalPlayerConnection
import com.bit128.music.ui.theme.PixelCornerShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Focus Dungeon: pick a run length, your music keeps playing, and when the timer runs out the
 * floor's monster is beaten. The run keeps going if you leave the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusDungeonScreen(navController: NavController) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val playerConnection = LocalPlayerConnection.current
  val nowPlaying = playerConnection?.mediaMetadata?.collectAsState()
  val stats by FocusDungeon.stats(context).collectAsState(FocusStats())
  val run by FocusDungeon.activeRun(context).collectAsState(null)
  var length by rememberSaveable { mutableIntStateOf(25) }
  var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var confirmGiveUp by remember { mutableStateOf(false) }
  var lastClear by remember { mutableStateOf<Pair<Int, Int>?>(null) }
  val notifPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

  // Tick once a second while a run is going, and clear the floor the moment it ends.
  LaunchedEffect(run) {
    val r = run ?: return@LaunchedEffect
    while (true) {
      now = System.currentTimeMillis()
      if (now >= r.first) {
        val reward = FocusDungeon.completeIfDone(context)
        if (reward > 0) lastClear = (stats.floorsCleared + 1) to reward
        break
      }
      delay(1_000)
    }
  }

  val floor = stats.floorsCleared + 1
  val monster = FocusRules.monsterFor(floor)

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("FOCUS DUNGEON", style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
          }
        }
      )
    }
  ) { inner ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(inner),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Panel("FLOOR $floor") {
          Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BossSprite(
              kind = monster,
              defeated = false,
              size = 128.dp,
              modifier = Modifier.clip(PixelCornerShape(8.dp)).background(Color(0xFF0B0B16)).padding(8.dp),
            )
            Text(monster.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            val r = run
            if (r != null) {
              val total = r.second * 60_000L
              val left = (r.first - now).coerceAtLeast(0)
              Text(
                "%02d:%02d".format(left / 60_000, (left / 1000) % 60),
                style = MaterialTheme.typography.displayMedium,
              )
              Text("MONSTER HP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
              PixelBlocks(if (total > 0) left.toFloat() / total else 0f, MaterialTheme.colorScheme.error, height = 14.dp)
              Text(
                "Stay focused. Your music keeps playing and you can leave the app. We'll tell you when the floor is clear.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
              )
              BigButton("GIVE UP", MaterialTheme.colorScheme.outline) { confirmGiveUp = true }
            } else {
              Text("Pick how long you want to focus:", style = MaterialTheme.typography.bodyMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusRules.LENGTHS.forEach { m ->
                  val selected = m == length
                  val shape = PixelCornerShape(6.dp)
                  Column(
                    Modifier.weight(1f)
                      .clip(shape)
                      .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                      .border(2.dp, MaterialTheme.colorScheme.primary, shape)
                      .clickable { length = m }
                      .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    Text("$m MIN", style = MaterialTheme.typography.labelLarge, color = fg)
                    Text("+${FocusRules.rewardXp(m)} XP", style = MaterialTheme.typography.labelSmall, color = fg)
                  }
                }
              }
              BigButton("ENTER FLOOR $floor", MaterialTheme.colorScheme.primary) {
                if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                scope.launch { FocusDungeon.start(context, length) }
                playerConnection?.let { if (!it.isPlaying.value) it.play() }
              }
              if (nowPlaying?.value == null) {
                Text(
                  "Tip: start a playlist first so you have music for the run.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }
      }
      item {
        Panel("DUNGEON RECORD") {
          StatLine("Floors cleared", "${stats.floorsCleared}")
          StatLine("Time focused", "%.1f h".format(stats.minutes / 60f))
          StatLine("XP earned here", "%,d".format(stats.xp))
        }
      }
    }
  }

  if (confirmGiveUp) {
    AlertDialog(
      onDismissRequest = { confirmGiveUp = false },
      title = { Text("Give up?") },
      text = { Text("The monster stays on floor $floor and this run earns no XP.") },
      confirmButton = {
        TextButton(onClick = {
          confirmGiveUp = false
          scope.launch { FocusDungeon.giveUp(context) }
        }) { Text("GIVE UP") }
      },
      dismissButton = { TextButton(onClick = { confirmGiveUp = false }) { Text("KEEP GOING") } },
    )
  }

  lastClear?.let { (f, xp) ->
    AlertDialog(
      onDismissRequest = { lastClear = null },
      title = { Text("FLOOR $f CLEARED!") },
      text = { Text("Nice focus. +$xp XP. Floor ${f + 1} is waiting.") },
      confirmButton = { TextButton(onClick = { lastClear = null }) { Text("OK") } },
    )
  }
}

@Composable
private fun BigButton(label: String, color: Color, onClick: () -> Unit) {
  val shape = PixelCornerShape(6.dp)
  Text(
    label,
    style = MaterialTheme.typography.titleMedium,
    color = color,
    textAlign = TextAlign.Center,
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .border(3.dp, color, shape)
        .clickable(onClick = onClick)
        .padding(vertical = 14.dp),
  )
}

@Composable
private fun StatLine(label: String, value: String) {
  Row(Modifier.fillMaxWidth()) {
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
  }
}
