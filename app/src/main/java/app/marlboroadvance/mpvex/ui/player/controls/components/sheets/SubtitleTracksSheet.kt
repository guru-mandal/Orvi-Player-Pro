package app.marlboroadvance.mpvex.ui.player.controls.components.sheets

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import app.marlboroadvance.mpvex.presentation.components.OrviSlider as Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.preferences.SubtitleEncoding
import app.marlboroadvance.mpvex.preferences.SubtitlesPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState
import app.marlboroadvance.mpvex.ui.player.TrackNode
import app.marlboroadvance.mpvex.ui.theme.spacing
import app.marlboroadvance.mpvex.utils.media.SubtitleSearchHelper
import `is`.xyz.mpv.MPVLib
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.koin.compose.koinInject
import java.util.Locale

sealed class SubtitleItem {
  data class Track(val node: TrackNode) : SubtitleItem()
  data class Header(val title: String) : SubtitleItem()
  object Divider : SubtitleItem()
}

@Composable
fun SubtitlesSheet(
  tracks: ImmutableList<TrackNode>,
  onToggleSubtitle: (Int) -> Unit,
  isSubtitleSelected: (Int) -> Boolean,
  onAddSubtitle: () -> Unit,
  onOpenSubtitleSettings: () -> Unit,
  onOpenSubtitleDelay: () -> Unit,
  onRemoveSubtitle: (Int) -> Unit,
  onDismissRequest: () -> Unit,
  onEnterSubtitleGestureMode: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val subtitlesPreferences = koinInject<SubtitlesPreferences>()
  val items = remember(tracks) {
    val list = mutableListOf<SubtitleItem>()
    
    // Internal/Local tracks section
    val internal = tracks.filter { it.external != true }
    val external = tracks.filter { it.external == true }
    
    if (internal.isNotEmpty() || external.isNotEmpty()) {
        list.add(SubtitleItem.Header(if (internal.isNotEmpty()) "Embedded Subtitles" else "Local Subtitles"))
        list.addAll(internal.map { SubtitleItem.Track(it) })
        if (internal.isNotEmpty() && external.isNotEmpty()) {
          list.add(SubtitleItem.Header("External Subtitles"))
        }
        list.addAll(external.map { SubtitleItem.Track(it) })
    }

    list.toImmutableList()
  }

  GenericTracksSheet(
    tracks = items,
    onDismissRequest = onDismissRequest,
    header = {
      AddTrackRow(
        stringResource(R.string.player_sheets_add_ext_sub),
        onAddSubtitle,
        actions = {
          IconButton(onClick = onOpenSubtitleSettings) {
            Icon(Icons.Default.Palette, null)
          }
          IconButton(onClick = onOpenSubtitleDelay) {
            Icon(Icons.Default.MoreTime, null)
          }
        },
      )
    },
    track = { item ->
      when (item) {
        is SubtitleItem.Track -> {
          val track = item.node
          SubtitleTrackRow(
            title = getTrackTitle(track),
            isSelected = isSubtitleSelected(track.id),
            isExternal = track.external == true,
            onToggle = { onToggleSubtitle(track.id) },
            onRemove = { onRemoveSubtitle(track.id) },
          )
        }
        is SubtitleItem.Header -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        SubtitleItem.Divider -> {
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
      }
    },
    footer = {
      var liveScale by remember { mutableFloatStateOf(MPVLib.getPropertyFloat("sub-scale") ?: subtitlesPreferences.subScale.get()) }
      var livePos by remember { mutableFloatStateOf((MPVLib.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()).toFloat()) }
      var liveDelaySec by remember { mutableDoubleStateOf(MPVLib.getPropertyDouble("sub-delay") ?: 0.0) }
      val selectedEncoding by subtitlesPreferences.subtitleEncoding.collectAsState()
      val context = LocalContext.current
      val mediaTitle = remember {
        MPVLib.getPropertyString("media-title")?.takeIf { it.isNotBlank() }
          ?: MPVLib.getPropertyString("filename").orEmpty()
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.smaller),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Quick Sync",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = String.format(Locale.US, "%+.0f ms", liveDelaySec * 1000.0),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(-500 to "-500ms", -100 to "-100ms", 0 to "Reset", 100 to "+100ms", 500 to "+500ms")) { (deltaMs, label) ->
            AssistChip(
              onClick = {
                val next = if (deltaMs == 0) 0.0 else liveDelaySec + (deltaMs / 1000.0)
                liveDelaySec = next
                MPVLib.setPropertyDouble("sub-delay", next)
              },
              label = { Text(label) },
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val url = SubtitleSearchHelper.buildOpenSubtitlesUrl(mediaTitle)
              runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("OpenSubtitles", maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              val url = SubtitleSearchHelper.buildSubDlUrl(mediaTitle)
              runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("SubDL", maxLines = 1)
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Size & Position",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          FilledTonalButton(
            onClick = {
              onDismissRequest()
              onEnterSubtitleGestureMode()
            },
          ) {
            Icon(Icons.Default.PanTool, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Touch Adjust")
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Size", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
          Slider(
            value = liveScale,
            onValueChange = {
              liveScale = it
              subtitlesPreferences.subScale.set(it)
              MPVLib.setPropertyFloat("sub-scale", it)
            },
            valueRange = 0.4f..2.5f,
            modifier = Modifier.weight(1f),
          )
          Text(String.format(Locale.US, "%.1fx", liveScale), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pos", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
          Slider(
            value = livePos,
            onValueChange = {
              livePos = it
              val p = it.toInt()
              subtitlesPreferences.subPos.set(p)
              MPVLib.setPropertyInt("sub-pos", p)
            },
            valueRange = 0f..100f,
            modifier = Modifier.weight(1f),
          )
          Text("${livePos.toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Text Encoding",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(SubtitleEncoding.entries) { encoding ->
            FilterChip(
              selected = selectedEncoding.equals(encoding.codepage, ignoreCase = true),
              onClick = {
                subtitlesPreferences.subtitleEncoding.set(encoding.codepage)
                MPVLib.setPropertyString("sub-codepage", encoding.codepage)
                val activeSid = MPVLib.getPropertyInt("sid") ?: 0
                if (activeSid > 0) {
                  MPVLib.command("sub-reload")
                }
              },
              label = { Text(encoding.label) },
            )
          }
        }
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))
      }
    },
    modifier = modifier,
  )
}

@Composable
fun SubtitleTrackRow(
  title: String,
  isSelected: Boolean,
  isExternal: Boolean,
  onToggle: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Checkbox(checked = isSelected, onCheckedChange = { onToggle() })
    Text(title, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
    if (isExternal) {
      IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, contentDescription = null) }
    }
  }
}
