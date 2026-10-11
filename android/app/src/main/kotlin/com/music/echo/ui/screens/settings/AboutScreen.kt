package echo.music.iad1tya.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import echo.music.iad1tya.BuildConfig
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R
import echo.music.iad1tya.ui.component.IconButton
import echo.music.iad1tya.ui.component.Material3SettingsGroup
import echo.music.iad1tya.ui.component.Material3SettingsItem
import echo.music.iad1tya.ui.theme.PixelCornerShape
import echo.music.iad1tya.ui.utils.backToMain

private const val RepoUrl = "https://github.com/Hootywhooo86/128bitmusic"
private const val KofiUrl = "https://ko-fi.com/128bit"
private const val EchoUrl = "https://github.com/EchoMusicApp/Echo-Music"

/**
 * 128bit Music's About page. The app is a modified version of Echo Music (GPL-3.0); the credit
 * and license links below are required and must stay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  onBack: (() -> Unit)? = null,
  highlightKey: String? = null
) {
  val uriHandler = LocalUriHandler.current

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.about), style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
          IconButton(
            onClick = { onBack?.invoke() ?: navController.navigateUp() },
            onLongClick = navController::backToMain,
          ) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        scrollBehavior = scrollBehavior
      )
    }
  ) { inner ->
    Column(
      Modifier.fillMaxSize()
        .padding(inner)
        .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Spacer(Modifier.height(8.dp))
      Image(
        painter = painterResource(R.drawable.ic_128bit_logo_foreground),
        contentDescription = "128bit Music logo",
        modifier = Modifier.size(160.dp).clip(PixelCornerShape(12.dp)).background(Color.Black)
      )
      Text("128bit Music", style = MaterialTheme.typography.headlineMedium)
      Text(
        BuildConfig.VERSION_NAME,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        "Your music, pixel style. Stream and download from YouTube Music, level up while you listen.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )

      Material3SettingsGroup(
        title = "128BIT",
        items =
          listOf(
            Material3SettingsItem(
              icon = painterResource(R.drawable.coffee),
              title = { Text("Buy me a Ko-fi") },
              description = { Text("ko-fi.com/128bit") },
              onClick = { uriHandler.openUri(KofiUrl) }
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.github),
              title = { Text("Source code") },
              description = { Text("github.com/Hootywhooo86/128bitmusic") },
              onClick = { uriHandler.openUri(RepoUrl) }
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.info),
              title = { Text("All versions") },
              description = { Text("Every 128bitmusic APK release") },
              onClick = { uriHandler.openUri("$RepoUrl/releases") }
            ),
          )
      )

      Material3SettingsGroup(
        title = "CREDITS",
        items =
          listOf(
            Material3SettingsItem(
              icon = painterResource(R.drawable.favorite),
              title = { Text("Based on Echo Music") },
              description = { Text("By iad1tya and contributors. 128bit Music is a modified version.") },
              onClick = { uriHandler.openUri(EchoUrl) }
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.license_echo),
              title = { Text("License: GPL-3.0") },
              description = { Text("Free and open source, same license as Echo Music") },
              onClick = { uriHandler.openUri("$RepoUrl/blob/main/android/LICENSE") }
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.info),
              title = { Text("Fonts") },
              description = { Text("Press Start 2P and Pixelify Sans, SIL Open Font License") },
              onClick = { uriHandler.openUri("$RepoUrl/tree/main/android/fonts-licenses") }
            ),
          )
      )

      Spacer(
        Modifier.height(24.dp)
          .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
      )
    }
  }
}
