package echo.music.iad1tya.ui.component

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import echo.music.iad1tya.ui.theme.PixelCornerShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.R

@Composable
fun NavigationTitle(
  title: String,
  modifier: Modifier = Modifier,
  label: String? = null,
  thumbnail: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  onPlayAllClick: (() -> Unit)? = null,
) {
  val underlineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
        .clickable(enabled = onClick != null) { onClick?.invoke() }
        .padding(horizontal = 12.dp, vertical = 12.dp)
  ) {
    thumbnail?.invoke()

    // 128bit: square pixel marker in the accent color before every section title.
    androidx.compose.foundation.layout.Box(
      Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary)
    )

    Column(
      verticalArrangement = Arrangement.Center,
      modifier =
        Modifier.weight(1f).drawBehind {
          // Dotted pixel underline under the title.
          val dot = 2.dp.toPx()
          val gap = 4.dp.toPx()
          val y = size.height + 4.dp.toPx()
          var x = 0f
          while (x < size.width) {
            drawRect(
              color = underlineColor,
              topLeft = androidx.compose.ui.geometry.Offset(x, y),
              size = androidx.compose.ui.geometry.Size(dot, dot)
            )
            x += dot + gap
          }
        }
    ) {
      label?.let { label ->
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
      )
    }

    onPlayAllClick?.let { playAllClick ->
      OutlinedButton(
        onClick = playAllClick,
        shape = PixelCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
        colors =
          ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
          ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
        modifier = Modifier.height(24.dp)
      ) {
        Text(text = stringResource(R.string.play_all), style = MaterialTheme.typography.labelSmall)
      }
    }

    if (onClick != null) {
      Icon(
        painter = painterResource(R.drawable.arrow_forward),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
