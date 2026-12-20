package app.marlboroadvance.mpvex.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.BuildConfig
import app.marlboroadvance.mpvex.R

@Composable
fun WhatsNewDialog(
  onDismiss: () -> Unit,
) {
  val versionName = BuildConfig.VERSION_NAME.substringBefore('-')
  val items = listOf(
    "Music Now Playing: seamless full-bleed album art blend & dynamic auto-changing album theme",
    "Music Library tabs: browse by Songs, Artists & Albums + quick track Share",
    "Gapless Audio Playback mode (Off / Auto / Always on) in Audio settings",
    "Upgraded Playing Queue: move tracks up/down, remove items & clear upcoming",
    "Subtitle Quick Sync (-500ms / -100ms / 0 / +100ms / +500ms) & online subtitle search (OpenSubtitles & SubDL)",
    "Hindi language support (values-hi) & localized player button labels",
    "In-app What's New dialog & automated unit tests for core utilities",
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.AutoAwesome,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.whats_new_title, versionName),
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items.forEach { line ->
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = line,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text(stringResource(R.string.generic_ok))
      }
    },
  )
}
