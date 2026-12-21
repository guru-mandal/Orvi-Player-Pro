package app.marlboroadvance.mpvex.ui.browser.cards

import android.content.Context
import android.provider.MediaStore
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.utils.history.RecentlyPlayedOps
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SmartLibraryMode(val label: String) {
  InProgress("In Progress"),
  RecentlyAdded("Recently Added"),
  Duplicates("Duplicates"),
}

private data class SmartVideoEntry(
  val title: String,
  val path: String,
  val sizeBytes: Long,
  val durationMs: Long,
  val groupTag: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartLibraryBar(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  var activeMode by remember { mutableStateOf<SmartLibraryMode?>(null) }

  LazyRow(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item {
      FilterChip(
        selected = activeMode == SmartLibraryMode.InProgress,
        onClick = { activeMode = SmartLibraryMode.InProgress },
        leadingIcon = {
          Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        label = { Text("In Progress") },
      )
    }
    item {
      FilterChip(
        selected = activeMode == SmartLibraryMode.RecentlyAdded,
        onClick = { activeMode = SmartLibraryMode.RecentlyAdded },
        leadingIcon = {
          Icon(Icons.Filled.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        label = { Text("Recently Added") },
      )
    }
    item {
      FilterChip(
        selected = activeMode == SmartLibraryMode.Duplicates,
        onClick = { activeMode = SmartLibraryMode.Duplicates },
        leadingIcon = {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        label = { Text("Duplicates") },
      )
    }
  }

  val mode = activeMode
  if (mode != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isLoading by remember(mode) { mutableStateOf(true) }
    var entries by remember(mode) { mutableStateOf<List<SmartVideoEntry>>(emptyList()) }
    var reclaimableBytes by remember(mode) { mutableStateOf(0L) }

    LaunchedEffect(mode) {
      isLoading = true
      withContext(Dispatchers.IO) {
        when (mode) {
          SmartLibraryMode.InProgress -> {
            val recent = runCatching { RecentlyPlayedOps.getRecentlyPlayed(limit = 30) }.getOrDefault(emptyList())
            entries = recent
              .filter {
                !it.filePath.startsWith("http") &&
                  !it.filePath.endsWith(".m3u", true) &&
                  !it.filePath.endsWith(".m3u8", true) &&
                  !RecentlyPlayedOps.isAudioEntry(it.filePath, it.fileName, it.launchSource)
              }
              .map {
                SmartVideoEntry(
                  title = it.videoTitle?.takeIf { t -> t.isNotBlank() } ?: it.fileName,
                  path = it.filePath,
                  sizeBytes = it.fileSize,
                  durationMs = it.duration,
                )
              }
            reclaimableBytes = 0L
          }
          SmartLibraryMode.RecentlyAdded -> {
            entries = queryRecentlyAddedVideos(context)
            reclaimableBytes = 0L
          }
          SmartLibraryMode.Duplicates -> {
            val (dups, reclaim) = queryDuplicateVideos(context)
            entries = dups
            reclaimableBytes = reclaim
          }
        }
      }
      isLoading = false
    }

    ModalBottomSheet(
      onDismissRequest = { activeMode = null },
      sheetState = sheetState,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .height(440.dp)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp),
      ) {
        Text(
          text = mode.label,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = when {
            isLoading -> "Scanning library..."
            mode == SmartLibraryMode.Duplicates && reclaimableBytes > 0L ->
              "${entries.size} matching files • ${Formatter.formatFileSize(context, reclaimableBytes)} potential duplicates"
            else -> "${entries.size} videos"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        if (isLoading) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        } else if (entries.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = when (mode) {
                SmartLibraryMode.Duplicates -> "No duplicate videos found."
                SmartLibraryMode.InProgress -> "No recent videos yet."
                SmartLibraryMode.RecentlyAdded -> "No recently added videos found."
              },
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
          ) {
            items(entries) { entry ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    activeMode = null
                    MediaUtils.playFile(entry.path, context, "smart_${mode.name.lowercase()}")
                  }
                  .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = entry.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                  val details = buildList {
                    entry.groupTag?.let { add(it) }
                    if (entry.sizeBytes > 0) add(Formatter.formatFileSize(context, entry.sizeBytes))
                    if (entry.durationMs > 0) add(DateUtils.formatElapsedTime(entry.durationMs / 1000L))
                    val folderName = entry.path.substringBeforeLast('/').substringAfterLast('/')
                    if (folderName.isNotBlank()) add(folderName)
                  }.joinToString(" • ")
                  if (details.isNotBlank()) {
                    Text(
                      text = details,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

private fun queryRecentlyAddedVideos(context: Context): List<SmartVideoEntry> {
  val results = mutableListOf<SmartVideoEntry>()
  val projection = arrayOf(
    MediaStore.Video.Media.DISPLAY_NAME,
    MediaStore.Video.Media.DATA,
    MediaStore.Video.Media.SIZE,
    MediaStore.Video.Media.DURATION,
  )
  runCatching {
    context.contentResolver.query(
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
      projection,
      null,
      null,
      "${MediaStore.Video.Media.DATE_ADDED} DESC",
    )?.use { cursor ->
      val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
      val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
      val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
      val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
      while (cursor.moveToNext() && results.size < 30) {
        val path = cursor.getString(dataCol) ?: continue
        if (path.isBlank()) continue
        results.add(
          SmartVideoEntry(
            title = cursor.getString(nameCol) ?: path.substringAfterLast('/'),
            path = path,
            sizeBytes = cursor.getLong(sizeCol),
            durationMs = cursor.getLong(durCol),
          ),
        )
      }
    }
  }
  return results
}

private fun queryDuplicateVideos(context: Context): Pair<List<SmartVideoEntry>, Long> {
  val all = mutableListOf<SmartVideoEntry>()
  val projection = arrayOf(
    MediaStore.Video.Media.DISPLAY_NAME,
    MediaStore.Video.Media.DATA,
    MediaStore.Video.Media.SIZE,
    MediaStore.Video.Media.DURATION,
  )
  runCatching {
    context.contentResolver.query(
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
      projection,
      null,
      null,
      "${MediaStore.Video.Media.SIZE} DESC",
    )?.use { cursor ->
      val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
      val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
      val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
      val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
      while (cursor.moveToNext()) {
        val path = cursor.getString(dataCol) ?: continue
        val size = cursor.getLong(sizeCol)
        val dur = cursor.getLong(durCol)
        if (path.isBlank() || size < 1_000_000L || dur < 1_000L) continue
        all.add(
          SmartVideoEntry(
            title = cursor.getString(nameCol) ?: path.substringAfterLast('/'),
            path = path,
            sizeBytes = size,
            durationMs = dur,
          ),
        )
      }
    }
  }
  val grouped = all.groupBy { it.sizeBytes to (it.durationMs / 1000L) }.filter { it.value.size > 1 }
  var reclaimable = 0L
  val out = mutableListOf<SmartVideoEntry>()
  var groupIdx = 1
  grouped.values.forEach { items ->
    reclaimable += items.first().sizeBytes * (items.size - 1)
    items.forEach { item ->
      out.add(item.copy(groupTag = "Set #$groupIdx"))
    }
    groupIdx++
  }
  return out to reclaimable
}
