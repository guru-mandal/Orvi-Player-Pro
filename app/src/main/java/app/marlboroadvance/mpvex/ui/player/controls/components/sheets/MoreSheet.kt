package app.marlboroadvance.mpvex.ui.player.controls.components.sheets

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.domain.anime4k.Anime4KManager
import app.marlboroadvance.mpvex.preferences.AdvancedPreferences
import app.marlboroadvance.mpvex.preferences.DecoderPreferences
import app.marlboroadvance.mpvex.preferences.FolderSkipRule
import app.marlboroadvance.mpvex.preferences.PlayerPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState
import app.marlboroadvance.mpvex.presentation.components.PlayerSheet
import app.marlboroadvance.mpvex.ui.player.Debanding
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.theme.spacing
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MoreSheet(
  remainingTime: Int,
  onStartTimer: (Int) -> Unit,
  onDismissRequest: () -> Unit,
  onEnterFiltersPanel: () -> Unit,
  onAnime4KChanged: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val advancedPreferences = koinInject<AdvancedPreferences>()
  val decoderPreferences = koinInject<DecoderPreferences>()
  val playerPreferences = koinInject<PlayerPreferences>()
  val anime4kManager = koinInject<Anime4KManager>()
  val statisticsPage by advancedPreferences.enabledStatisticsPage.collectAsState()
  val customSkipDuration by playerPreferences.customSkipDuration.collectAsState()
  
  val enableAnime4K by decoderPreferences.enableAnime4K.collectAsState()
  val anime4kMode by decoderPreferences.anime4kMode.collectAsState()
  val anime4kQuality by decoderPreferences.anime4kQuality.collectAsState()
  val gpuNext by decoderPreferences.gpuNext.collectAsState()
  val useVulkan by decoderPreferences.useVulkan.collectAsState()
  
  val context = LocalContext.current
val scope = rememberCoroutineScope()

  PlayerSheet(
    onDismissRequest,
    modifier,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(MaterialTheme.spacing.medium)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(id = R.string.player_sheets_more_title),
          style = MaterialTheme.typography.headlineMedium,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
        ) {
          var isSleepTimerDialogShown by remember { mutableStateOf(false) }
          TextButton(onClick = { isSleepTimerDialogShown = true }) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
              Text(
                text =
                  when {
                    remainingTime == 0 -> stringResource(R.string.timer_title)
                    remainingTime == -1 -> "End of video"
                    else -> stringResource(
                      R.string.timer_remaining,
                      DateUtils.formatElapsedTime(remainingTime.toLong()),
                    )
                  },
              )
              if (isSleepTimerDialogShown) {
                TimePickerDialog(
                  remainingTime = remainingTime,
                  onDismissRequest = { isSleepTimerDialogShown = false },
                  onTimeSelect = onStartTimer,
                )
              }
            }
          }
          TextButton(onClick = onEnterFiltersPanel) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Default.Tune, contentDescription = null)
              Text(text = stringResource(id = R.string.player_sheets_filters_title))
            }
          }
        }
      }


      Text(
        text = "Quick Skip",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        val skipOptions = listOf(-customSkipDuration, 30, 60, customSkipDuration).distinct()
        items(skipOptions) { delta ->
          FilterChip(
            selected = false,
            onClick = {
              MPVLib.command("seek", delta.toString(), "relative")
            },
            label = { Text(if (delta > 0) "+${delta}s" else "${delta}s") },
            leadingIcon = null,
          )
        }
      }

      Text(
        text = "Quick Tools",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      var showJumpToTimeDialog by remember { mutableStateOf(false) }
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        item {
          FilterChip(
            selected = false,
            onClick = { showJumpToTimeDialog = true },
            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
            label = { Text("Jump to Time") },
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = {
              onDismissRequest()
              (context as? PlayerActivity)?.triggerBackgroundPlayback()
            },
            leadingIcon = { Icon(Icons.Filled.Headset, contentDescription = null) },
            label = { Text("Play as Audio") },
          )
        }
      }

      if (showJumpToTimeDialog) {
        val currentPos = MPVLib.getPropertyInt("time-pos") ?: 0
        val durationSec = MPVLib.getPropertyInt("duration") ?: 0
        var timeInput by remember { mutableStateOf(DateUtils.formatElapsedTime(currentPos.toLong())) }
        var timeError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
          onDismissRequest = { showJumpToTimeDialog = false },
          title = { Text("Jump to Time") },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = timeInput,
                onValueChange = {
                  timeInput = it
                  timeError = null
                },
                label = { Text("HH:MM:SS, MM:SS, or seconds") },
                supportingText = {
                  val text = timeError
                    ?: if (durationSec > 0) "Duration: ${DateUtils.formatElapsedTime(durationSec.toLong())}" else "e.g. 1:15:30 or 45:20"
                  Text(text)
                },
                isError = timeError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          },
          confirmButton = {
            TextButton(
              onClick = {
                val parsed = parseJumpTimeSeconds(timeInput)
                if (parsed == null) {
                  timeError = "Enter a valid time (e.g. 12:30 or 1:05:00)"
                } else {
                  val target = if (durationSec > 0) parsed.coerceIn(0, durationSec) else parsed.coerceAtLeast(0)
                  MPVLib.command("seek", target.toString(), "absolute")
                  showJumpToTimeDialog = false
                  onDismissRequest()
                }
              },
            ) {
              Text("Jump")
            }
          },
          dismissButton = {
            TextButton(onClick = { showJumpToTimeDialog = false }) {
              Text("Cancel")
            }
          },
        )
      }

      Text(
        text = "Deinterlace",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      var deinterlaceMode by remember {
        mutableStateOf(
          when (MPVLib.getPropertyString("deinterlace")?.lowercase()) {
            "yes", "true" -> "yes"
            "no", "false" -> "no"
            else -> "auto"
          },
        )
      }
      val deinterlaceOptions = remember {
        listOf(
          "Off" to "no",
          "Auto" to "auto",
          "On" to "yes",
        )
      }
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(deinterlaceOptions) { (label, value) ->
          FilterChip(
            selected = deinterlaceMode == value,
            onClick = {
              deinterlaceMode = value
              MPVLib.setPropertyString("deinterlace", value)
            },
            label = { Text(label) },
          )
        }
      }

      Text(
        text = "Debanding",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      val activeDeband by decoderPreferences.debanding.collectAsState()
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(Debanding.entries) { mode ->
          FilterChip(
            selected = activeDeband == mode,
            onClick = {
              decoderPreferences.debanding.set(mode)
              when (mode) {
                Debanding.None -> {
                  MPVLib.setOptionString("deband", "no")
                  MPVLib.command("vf", "remove", "@deband")
                }
                Debanding.CPU -> {
                  MPVLib.setOptionString("deband", "no")
                  MPVLib.command("vf", "add", "@deband:gradfun=radius=12")
                }
                Debanding.GPU -> {
                  MPVLib.setOptionString("deband", "yes")
                  MPVLib.command("vf", "remove", "@deband")
                }
              }
            },
            label = { Text(stringResource(mode.titleRes)) },
          )
        }
      }

      val folderSkipKey = remember {
        val raw = MPVLib.getPropertyString("path") ?: ""
        if (raw.startsWith("http") || raw.isBlank()) ""
        else java.io.File(raw.removePrefix("file://")).parent.orEmpty()
      }
      if (folderSkipKey.isNotBlank()) {
        var skipRule by remember(folderSkipKey) {
          mutableStateOf(playerPreferences.getFolderSkipRule(folderSkipKey))
        }
        Text(
          text = "Series Intro / Outro Skip",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = "Applies to all videos in this folder",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(listOf(0, 30, 60, 85, 90, 120)) { sec ->
            FilterChip(
              selected = skipRule.introSeconds == sec,
              onClick = {
                val updated = skipRule.copy(introSeconds = sec)
                skipRule = updated
                playerPreferences.setFolderSkipRule(folderSkipKey, updated)
              },
              label = { Text(if (sec == 0) "Intro Off" else "Intro ${sec}s") },
            )
          }
        }
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(listOf(0, 30, 60, 90)) { sec ->
            FilterChip(
              selected = skipRule.outroSeconds == sec,
              onClick = {
                val updated = skipRule.copy(outroSeconds = sec)
                skipRule = updated
                playerPreferences.setFolderSkipRule(folderSkipKey, updated)
              },
              label = { Text(if (sec == 0) "Outro Off" else "Outro ${sec}s") },
            )
          }
          item {
            FilterChip(
              selected = skipRule.autoSkip,
              onClick = {
                val updated = skipRule.copy(autoSkip = !skipRule.autoSkip)
                skipRule = updated
                playerPreferences.setFolderSkipRule(folderSkipKey, updated)
              },
              label = { Text(if (skipRule.autoSkip) "Auto-skip: On" else "Auto-skip: Off") },
            )
          }
        }
      }

      Text(
        text = "Scene Bookmarks",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      val currentPathKey = remember { MPVLib.getPropertyString("path") ?: MPVLib.getPropertyString("media-title") ?: "" }
      var bookmarks by remember(currentPathKey) { mutableStateOf(playerPreferences.getBookmarks(currentPathKey)) }
      var showAddBookmarkDialog by remember { mutableStateOf(false) }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = false,
          onClick = { showAddBookmarkDialog = true },
          leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null) },
          label = {
            val posSec = MPVLib.getPropertyInt("time-pos") ?: 0
            Text("Add at ${DateUtils.formatElapsedTime(posSec.toLong())}")
          },
        )
      }

      if (bookmarks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          bookmarks.forEach { bm ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              TextButton(
                onClick = {
                  MPVLib.command("seek", bm.positionSeconds.toString(), "absolute")
                  onDismissRequest()
                },
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(bm.label)
                  Text(DateUtils.formatElapsedTime(bm.positionSeconds.toLong()))
                }
              }
              IconButton(
                onClick = {
                  bookmarks = playerPreferences.removeBookmark(currentPathKey, bm.id)
                },
              ) {
                Icon(
                  imageVector = Icons.Filled.Delete,
                  contentDescription = "Delete bookmark",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }

      if (showAddBookmarkDialog) {
        val posSec = MPVLib.getPropertyInt("time-pos") ?: 0
        var labelInput by remember { mutableStateOf("Scene ${bookmarks.size + 1}") }
        AlertDialog(
          onDismissRequest = { showAddBookmarkDialog = false },
          title = { Text("Add Scene Bookmark") },
          text = {
            OutlinedTextField(
              value = labelInput,
              onValueChange = { labelInput = it },
              label = { Text("Label (${DateUtils.formatElapsedTime(posSec.toLong())})") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          },
          confirmButton = {
            TextButton(
              onClick = {
                bookmarks = playerPreferences.addBookmark(currentPathKey, posSec, labelInput)
                showAddBookmarkDialog = false
              },
            ) {
              Text("Save")
            }
          },
          dismissButton = {
            TextButton(onClick = { showAddBookmarkDialog = false }) {
              Text("Cancel")
            }
          },
        )
      }

      Text(
        text = stringResource(R.string.player_sheets_stats_page_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(6) { page ->
          FilterChip(
            label = {
              Text(
                stringResource(
                  if (page ==
                    0
                  ) {
                    R.string.player_sheets_tracks_off
                  } else {
                    R.string.player_sheets_stats_page_chip
                  },
                  page,
                ),
              )
            },
            onClick = {
              if ((page == 0) xor (statisticsPage == 0)) MPVLib.command("script-binding", "stats/display-stats-toggle")
              if (page != 0) MPVLib.command("script-binding", "stats/display-page-$page")
              advancedPreferences.enabledStatisticsPage.set(page)
            },
            selected = statisticsPage == page,
            leadingIcon = null,
          )
        }
      }
      
      // Shaders Controls
      if (enableAnime4K && (!gpuNext || useVulkan)) {
        // Auto-detect resolution to disable for 4K+
        val width = MPVLib.getPropertyInt("video-params/w") ?: 0
        val height = MPVLib.getPropertyInt("video-params/h") ?: 0
        val isHighRes = width >= 3840 || height >= 2160

        // Presets (Mode) - Now on Top
        Text(
            text = stringResource(R.string.anime4k_mode_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        
        if (isHighRes) {
            Text(
                text = "Not available for 4K/8K video",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(Anime4KManager.Mode.entries) { mode ->
            FilterChip(
              label = { Text(stringResource(mode.titleRes)) },
              selected = anime4kMode == mode.name,
              enabled = !isHighRes,
              leadingIcon = null,
              onClick = {
                decoderPreferences.anime4kMode.set(mode.name)
                
                // Apply shaders immediately (runtime change)
                scope.launch(Dispatchers.IO) {
                  runCatching {
                    val qualityStr = decoderPreferences.anime4kQuality.get()
                    val quality = try {
                      Anime4KManager.Quality.valueOf(qualityStr)
                    } catch (e: IllegalArgumentException) {
                      Anime4KManager.Quality.BALANCED
                    }
                    val currentMode = try {
                        Anime4KManager.Mode.valueOf(mode.name)
                    } catch (e: IllegalArgumentException) {
                        Anime4KManager.Mode.OFF
                    }

                    val shaderChain = anime4kManager.getShaderChain(currentMode, quality)

                    // Use setPropertyString for runtime changes
                    MPVLib.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                    onAnime4KChanged()
                  }
                }
              }
            )
          }
        }

        Text(
            text = stringResource(R.string.anime4k_quality_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(Anime4KManager.Quality.entries) { quality ->
             FilterChip(
              label = { Text(stringResource(quality.titleRes)) },
              selected = anime4kQuality == quality.name,
              enabled = anime4kMode != "OFF" && !isHighRes,
              leadingIcon = null,
              onClick = {
                decoderPreferences.anime4kQuality.set(quality.name)

                // Apply shaders immediately (runtime change)
                scope.launch(Dispatchers.IO) {
                  runCatching {
                    val modeStr = decoderPreferences.anime4kMode.get()
                    val modeEnum = try {
                      Anime4KManager.Mode.valueOf(modeStr)
                    } catch (e: IllegalArgumentException) {
                      Anime4KManager.Mode.OFF
                    }
                    val currentQuality = try {
                        Anime4KManager.Quality.valueOf(quality.name)
                    } catch (e: IllegalArgumentException) {
                        Anime4KManager.Quality.BALANCED
                    }

                    val shaderChain = anime4kManager.getShaderChain(modeEnum, currentQuality)

                    // Use setPropertyString for runtime changes
                    MPVLib.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                    onAnime4KChanged()
                  }
                }
              }
            )
          }
        }
      }
    }
  }
}

private fun parseJumpTimeSeconds(input: String): Int? {
  val trimmed = input.trim()
  if (trimmed.isEmpty()) return null
  val parts = trimmed.split(":")
  val seconds: Long = when (parts.size) {
    1 -> parts[0].trim().toLongOrNull() ?: return null
    2 -> {
      val m = parts[0].trim().toLongOrNull() ?: return null
      val s = parts[1].trim().toLongOrNull() ?: return null
      if (m < 0 || s < 0) return null
      m * 60 + s
    }
    3 -> {
      val h = parts[0].trim().toLongOrNull() ?: return null
      val m = parts[1].trim().toLongOrNull() ?: return null
      val s = parts[2].trim().toLongOrNull() ?: return null
      if (h < 0 || m < 0 || s < 0) return null
      h * 3600 + m * 60 + s
    }
    else -> return null
  }
  return seconds.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimePickerDialog(
  onDismissRequest: () -> Unit,
  onTimeSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  remainingTime: Int = 0,
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      modifier = modifier
          .width(360.dp) // Fixed wide width to fit presets
          .padding(MaterialTheme.spacing.medium),
    ) {
      Column(
        modifier =
          Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
              text = stringResource(R.string.timer_title), // "Sleep Timer"
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.timer_picker_enter_timer),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
        }

        val state =
          rememberTimePickerState(
            remainingTime.coerceAtLeast(0) / 3600,
            (remainingTime.coerceAtLeast(0) % 3600) / 60,
            is24Hour = true,
          )

        TimeInput(state = state)
        
        // Quick Presets
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Quick Presets",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presets = listOf(15, 30, 45, 60)
                presets.forEach { minutes ->
                    FilterChip(
                        selected = false,
                        onClick = { 
                            onTimeSelect(minutes * 60)
                            onDismissRequest()
                        },
                        label = { Text("${minutes}m") },
                        leadingIcon = null,
                    )
                }
                FilterChip(
                    selected = remainingTime == -1,
                    onClick = {
                        onTimeSelect(-1)
                        onDismissRequest()
                    },
                    label = { Text("End of video") },
                    leadingIcon = null,
                )
            }
        }

        // Actions
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          TextButton(onClick = {
             onTimeSelect(0)
             onDismissRequest()
          }) {
              Text(stringResource(id = R.string.generic_reset))
          }
          Spacer(Modifier.weight(1f))
          Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TextButton(onClick = onDismissRequest) {
              Text(stringResource(id = R.string.generic_cancel))
            }
            Button(
              onClick = {
                onTimeSelect(state.hour * 3600 + state.minute * 60)
                onDismissRequest()
              },
            ) {
              Text(stringResource(id = R.string.generic_ok))
            }
          }
        }
      }
    }
  }
  }




