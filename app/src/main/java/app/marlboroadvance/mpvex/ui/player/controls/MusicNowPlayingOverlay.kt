package app.marlboroadvance.mpvex.ui.player.controls

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.preferences.AudioPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState as collectPrefAsState
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.player.PlayerViewModel
import app.marlboroadvance.mpvex.ui.player.RepeatMode
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.util.Locale

private data class AudioMetadataInfo(
  val artist: String? = null,
  val album: String? = null,
  val artwork: Bitmap? = null,
  val topColor: Color = Color(0xFF4F3418),
  val bottomColor: Color = Color(0xFF1A120B),
)

private data class AudioFormatBadge(
  val codec: String,
  val details: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicNowPlayingOverlay(
  viewModel: PlayerViewModel,
  activity: PlayerActivity?,
  mediaTitle: String,
  mediaPath: String?,
  position: Float,
  duration: Float,
  paused: Boolean,
  playbackSpeed: Float,
  onBackPress: () -> Unit,
  onOpenAudioSheet: () -> Unit,
  onOpenMoreSheet: () -> Unit,
  onSeek: (Float) -> Unit,
  onSeekFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val audioPreferences = koinInject<AudioPreferences>()
  val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
  val repeatMode by viewModel.repeatMode.collectAsState()
  val mpvVolume by MPVLib.propInt["volume"].collectAsState()
  val favorites by audioPreferences.favoriteTracks.collectPrefAsState()
  val slowedEnabled by audioPreferences.slowedEnabled.collectPrefAsState()
  val slowedSpeed by audioPreferences.slowedSpeed.collectPrefAsState()
  val slowedReverb by audioPreferences.slowedReverb.collectPrefAsState()
  val slowedBass by audioPreferences.slowedBass.collectPrefAsState()
  val slowedKeepPitch by audioPreferences.slowedKeepPitch.collectPrefAsState()

  var metadata by remember { mutableStateOf(AudioMetadataInfo()) }
  var formatBadge by remember { mutableStateOf<AudioFormatBadge?>(null) }
  var showMenuSheet by remember { mutableStateOf(false) }
  var showSlowedDialog by remember { mutableStateOf(false) }
  var showInfoDialog by remember { mutableStateOf(false) }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPosition by remember { mutableFloatStateOf(position) }
  LaunchedEffect(position, isScrubbing) {
    if (!isScrubbing) scrubPosition = position
  }

  val trackKey = mediaPath ?: mediaTitle
  val isFavorite = trackKey in favorites

  LaunchedEffect(mediaPath) {
    val path = mediaPath?.takeIf { it.isNotBlank() }
    metadata = if (path == null) {
      AudioMetadataInfo()
    } else {
      withContext(Dispatchers.IO) { extractAudioMetadata(context, path) }
    }
  }

  // Live audio quality badge (e.g., OPUS  151 kbps • 48 kHz • Stereo)
  LaunchedEffect(mediaPath, duration) {
    formatBadge = withContext(Dispatchers.IO) { readAudioFormatBadge() }
  }

  // Keep Slowed + Reverb audio FX applied when switching tracks
  LaunchedEffect(mediaPath, slowedEnabled, slowedSpeed, slowedReverb, slowedBass, slowedKeepPitch) {
    if (slowedEnabled) {
      MPVLib.setPropertyFloat("speed", slowedSpeed)
      MPVLib.setPropertyBoolean("audio-pitch-correction", slowedKeepPitch)
    }
    MPVLib.setPropertyString("af", audioPreferences.buildAudioFilterChain())
  }

  val slowedLabel = remember(slowedEnabled, slowedSpeed, slowedReverb, slowedBass) {
    if (!slowedEnabled) {
      "Off"
    } else {
      buildList {
        if (kotlin.math.abs(slowedSpeed - 1f) >= 0.01f) {
          add(String.format(Locale.US, "%.2fx", slowedSpeed).replace(".00x", "x"))
        }
        if (slowedReverb > 0.02f) add("Reverb")
        if (slowedBass > 0.02f) add("Bass")
      }.joinToString(" · ").ifEmpty { "On" }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            metadata.topColor,
            metadata.bottomColor.copy(alpha = 0.96f),
            Color(0xFF0A0A0C),
          ),
        ),
      ),
  ) {
    // Full-bleed upper album artwork smoothly fading into ambient backdrop (OrviTune look)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(430.dp)
        .align(Alignment.TopCenter),
    ) {
      val art = metadata.artwork
      if (art != null) {
        Image(
          bitmap = art.asImageBitmap(),
          contentDescription = "Album Art",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF0EA5E9), Color(0xFF4F46E5), Color(0xFF1E1B4B)),
              ),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(110.dp),
          )
        }
      }
      // Smooth bottom fade into ambient backdrop
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.30f),
              0.50f to Color.Transparent,
              0.78f to metadata.topColor.copy(alpha = 0.72f),
              1.0f to metadata.bottomColor,
            ),
          ),
      )

      // Top grab handle pill
      Box(
        modifier = Modifier
          .statusBarsPadding()
          .padding(top = 8.dp)
          .size(width = 36.dp, height = 4.dp)
          .clip(RoundedCornerShape(50))
          .background(Color.White.copy(alpha = 0.55f))
          .align(Alignment.TopCenter)
          .clickable { onBackPress() },
      )
    }

    // Foreground Player Controls Column
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Bottom,
    ) {
      Spacer(modifier = Modifier.weight(1f))

      // Active FX pill (mirrors OrviTune chip above title)
      if (slowedEnabled) {
        Surface(
          modifier = Modifier
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(50))
            .clickable { showSlowedDialog = true },
          shape = RoundedCornerShape(50),
          color = Color.White.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = slowedLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
            )
          }
        }
      }

      // Title + Artist + Favorite + More Menu (OrviTune row)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = mediaTitle.ifBlank { "Audio Track" },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.basicMarquee(),
          )
          Spacer(modifier = Modifier.height(2.dp))
          val artistLine = listOfNotNull(
            metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" },
            metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" },
          ).joinToString(" • ").ifBlank { "Orvi Player Pro" }
          Text(
            text = artistLine,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Heart (Favorite) circle
        Surface(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable {
              val updated = favorites.toMutableSet()
              if (isFavorite) updated.remove(trackKey) else updated.add(trackKey)
              audioPreferences.favoriteTracks.set(updated)
            },
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Favorite",
              tint = if (isFavorite) Color(0xFFFB7185) else Color.White,
              modifier = Modifier.size(19.dp),
            )
          }
        }

        // More (...) Menu circle
        Surface(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable { showMenuSheet = true },
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.MoreHoriz,
              contentDescription = "Song menu",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Clean white seekbar + elapsed / remaining timers
      val safeDuration = duration.coerceAtLeast(1f)
      val displayPos = (if (isScrubbing) scrubPosition else position).coerceIn(0f, safeDuration)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
      ) {
        Slider(
          value = displayPos,
          onValueChange = {
            isScrubbing = true
            scrubPosition = it
            onSeek(it)
          },
          onValueChangeFinished = {
            isScrubbing = false
            onSeekFinished()
          },
          valueRange = 0f..safeDuration,
          colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
          ),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = Utils.prettyTime(displayPos.toInt(), false),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
          )
          Text(
            text = Utils.prettyTime((displayPos - safeDuration).toInt(), true),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Main Transport Controls (Previous · Large Play/Pause · Next)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { viewModel.playPrevious() },
          modifier = Modifier.size(56.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = "Previous",
            tint = Color.White,
            modifier = Modifier.size(40.dp),
          )
        }
        IconButton(
          onClick = { viewModel.pauseUnpause() },
          modifier = Modifier.size(72.dp),
        ) {
          Icon(
            imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = if (paused) "Play" else "Pause",
            tint = Color.White,
            modifier = Modifier.size(56.dp),
          )
        }
        IconButton(
          onClick = { viewModel.playNext() },
          modifier = Modifier.size(56.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = "Next",
            tint = Color.White,
            modifier = Modifier.size(40.dp),
          )
        }
      }

      // Minimize chevron
      IconButton(onClick = onBackPress, modifier = Modifier.size(32.dp)) {
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Back",
          tint = Color.White.copy(alpha = 0.55f),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Compact Volume Slider row (OrviTune look)
      val maxVol = (100 + audioPreferences.volumeBoostCap.get()).coerceAtLeast(100)
      val curVol = (mpvVolume ?: 100).coerceIn(0, maxVol).toFloat()
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.VolumeDown,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.7f),
          modifier = Modifier.size(18.dp),
        )
        Slider(
          value = curVol,
          onValueChange = { MPVLib.setPropertyInt("volume", it.toInt()) },
          valueRange = 0f..100f.coerceAtLeast(curVol.coerceAtMost(maxVol.toFloat())),
          colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White.copy(alpha = 0.85f),
            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
          ),
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.VolumeUp,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.7f),
          modifier = Modifier.size(18.dp),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Bottom Audio Quality Badge (e.g., OPUS  151 kbps • 48 kHz • Stereo)
      val badge = formatBadge
      if (badge != null) {
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { showInfoDialog = true },
          shape = RoundedCornerShape(50),
          color = Color.White.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.GraphicEq,
              contentDescription = null,
              tint = Color(0xFFFBBF24),
              modifier = Modifier.size(15.dp),
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(0xFFFBBF24).copy(alpha = 0.20f),
            ) {
              Text(
                text = badge.codec,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFDE68A),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (badge.details.isNotBlank()) {
              Text(
                text = badge.details,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }

  // Clean OrviTune-style Song Menu Sheet (NO Download, NO Remove from cache)
  if (showMenuSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showMenuSheet = false },
      sheetState = sheetState,
      containerColor = Color(0xFF161312).copy(alpha = 0.96f),
      contentColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        OrviTuneMenuItem(
          icon = Icons.Filled.Shuffle,
          title = "Shuffle",
          subtitle = if (shuffleEnabled) "On" else "Off",
          onClick = {
            viewModel.toggleShuffle()
            showMenuSheet = false
          },
        )
        OrviTuneMenuItem(
          icon = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
          title = "Repeat mode",
          subtitle = when (repeatMode) {
            RepeatMode.OFF -> "Off"
            RepeatMode.ONE -> "Repeat one"
            RepeatMode.ALL -> "Repeat all"
          },
          onClick = {
            viewModel.cycleRepeatMode()
            showMenuSheet = false
          },
        )
        OrviTuneMenuItem(
          icon = Icons.Filled.Headset,
          title = "Play in background",
          onClick = {
            showMenuSheet = false
            activity?.triggerBackgroundPlayback()
          },
        )
        HorizontalDivider(
          color = Color.White.copy(alpha = 0.10f),
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
        )
        OrviTuneMenuItem(
          icon = Icons.Outlined.Info,
          title = "Song info",
          onClick = {
            showMenuSheet = false
            showInfoDialog = true
          },
        )
        OrviTuneMenuItem(
          icon = Icons.Filled.GraphicEq,
          title = "Equalizer",
          subtitle = "10-Band EQ & Presets",
          onClick = {
            showMenuSheet = false
            onOpenAudioSheet()
          },
        )
        OrviTuneMenuItem(
          icon = Icons.Filled.Tune,
          title = "Slowed + reverb",
          subtitle = slowedLabel,
          onClick = {
            showMenuSheet = false
            showSlowedDialog = true
          },
        )
        OrviTuneMenuItem(
          icon = Icons.Outlined.Timer,
          title = "Sleep timer",
          onClick = {
            showMenuSheet = false
            onOpenMoreSheet()
          },
        )
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }

  // Slowed + Reverb Dialog (matching OrviTube-Pro MeeTuneSlowed presets & sliders)
  if (showSlowedDialog) {
    var enabled by remember { mutableStateOf(slowedEnabled) }
    var speed by remember { mutableFloatStateOf(slowedSpeed) }
    var reverb by remember { mutableFloatStateOf(slowedReverb) }
    var bass by remember { mutableFloatStateOf(slowedBass) }
    var keepPitch by remember { mutableStateOf(slowedKeepPitch) }

    val applySlowed: (Boolean, Float, Float, Float, Boolean) -> Unit = { on, sp, rv, bs, kp ->
      enabled = on
      speed = sp
      reverb = rv
      bass = bs
      keepPitch = kp
      audioPreferences.slowedEnabled.set(on)
      audioPreferences.slowedSpeed.set(sp)
      audioPreferences.slowedReverb.set(rv)
      audioPreferences.slowedBass.set(bs)
      audioPreferences.slowedKeepPitch.set(kp)
      if (on) {
        MPVLib.setPropertyFloat("speed", sp)
        MPVLib.setPropertyBoolean("audio-pitch-correction", kp)
      } else {
        MPVLib.setPropertyFloat("speed", 1f)
        MPVLib.setPropertyBoolean("audio-pitch-correction", audioPreferences.audioPitchCorrection.get())
      }
      MPVLib.setPropertyString(
        "af",
        audioPreferences.buildAudioFilterChain(
          includeSlowedFx = on,
          reverbAmount = rv,
          bassAmount = bs,
        ),
      )
    }

    AlertDialog(
      onDismissRequest = { showSlowedDialog = false },
      title = { Text("Slowed + reverb") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !enabled,
              onClick = { applySlowed(false, 1.0f, 0f, 0f, keepPitch) },
              label = { Text("Off") },
            )
            FilterChip(
              selected = enabled && kotlin.math.abs(speed - 0.85f) < 0.02f,
              onClick = { applySlowed(true, 0.85f, 0.4f, 0.2f, false) },
              label = { Text("Slowed") },
            )
            FilterChip(
              selected = enabled && kotlin.math.abs(speed - 1.25f) < 0.02f,
              onClick = { applySlowed(true, 1.25f, 0f, 0f, false) },
              label = { Text("Nightcore") },
            )
          }

          Text(
            text = String.format(Locale.US, "Speed: %.2fx", speed),
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = speed,
            onValueChange = { applySlowed(true, it, reverb, bass, keepPitch) },
            valueRange = 0.5f..1.5f,
          )

          Text(
            text = "Reverb: ${(reverb * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = reverb,
            onValueChange = { applySlowed(true, speed, it, bass, keepPitch) },
            valueRange = 0f..1f,
          )

          Text(
            text = "Bass: ${(bass * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = bass,
            onValueChange = { applySlowed(true, speed, reverb, it, keepPitch) },
            valueRange = 0f..1f,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Keep original pitch", style = MaterialTheme.typography.bodyMedium)
            Switch(
              checked = keepPitch,
              onCheckedChange = { applySlowed(enabled, speed, reverb, bass, it) },
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSlowedDialog = false }) {
          Text("Done")
        }
      },
    )
  }

  // Song Info Dialog
  if (showInfoDialog) {
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      title = { Text("Song info") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Title: $mediaTitle", style = MaterialTheme.typography.bodySmall)
          metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" }?.let {
            Text("Artist: $it", style = MaterialTheme.typography.bodySmall)
          }
          metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" }?.let {
            Text("Album: $it", style = MaterialTheme.typography.bodySmall)
          }
          formatBadge?.let {
            Text("Format: ${it.codec} • ${it.details}", style = MaterialTheme.typography.bodySmall)
          }
          mediaPath?.takeIf { it.isNotBlank() }?.let {
            Text("Path: $it", style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) {
          Text("OK")
        }
      },
    )
  }
}

@Composable
private fun OrviTuneMenuItem(
  icon: ImageVector,
  title: String,
  onClick: () -> Unit,
  subtitle: String? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = Color.White.copy(alpha = 0.92f),
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.62f),
        )
      }
    }
  }
}

private fun readAudioFormatBadge(): AudioFormatBadge? {
  return try {
    val codecRaw = MPVLib.getPropertyString("audio-codec-name")?.uppercase(Locale.US)?.trim()
      ?: return null
    if (codecRaw.isBlank()) return null
    val bitrateBps = MPVLib.getPropertyInt("audio-bitrate") ?: 0
    val sampleRate = MPVLib.getPropertyInt("audio-params/samplerate") ?: 0
    val channels = MPVLib.getPropertyInt("audio-params/channel-count") ?: 0

    val parts = buildList {
      if (bitrateBps > 0) add("${bitrateBps / 1000} kbps")
      if (sampleRate > 0) {
        if (sampleRate % 1000 == 0) add("${sampleRate / 1000} kHz")
        else add(String.format(Locale.US, "%.1f kHz", sampleRate / 1000.0))
      }
      when (channels) {
        1 -> add("Mono")
        2 -> add("Stereo")
        6 -> add("5.1")
        8 -> add("7.1")
        else -> if (channels > 0) add("$channels ch")
      }
    }
    AudioFormatBadge(codec = codecRaw, details = parts.joinToString(" • "))
  } catch (_: Exception) {
    null
  }
}

private fun extractAudioMetadata(context: Context, path: String): AudioMetadataInfo {
  val isNetwork = listOf("http://", "https://", "rtsp://", "rtmp://", "smb://", "ftp://", "dav://", "davs://")
    .any { path.startsWith(it, ignoreCase = true) }
  if (isNetwork) return AudioMetadataInfo()

  val retriever = MediaMetadataRetriever()
  return try {
    if (path.startsWith("content://", ignoreCase = true)) {
      retriever.setDataSource(context, Uri.parse(path))
    } else {
      retriever.setDataSource(path)
    }
    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
    val artBytes = retriever.embeddedPicture
    val artwork = artBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    val (topColor, bottomColor) = if (artwork != null) {
      sampleAmbientColors(artwork)
    } else {
      Color(0xFF152548) to Color(0xFF0A1020)
    }
    AudioMetadataInfo(
      artist = artist,
      album = album,
      artwork = artwork,
      topColor = topColor,
      bottomColor = bottomColor,
    )
  } catch (_: Exception) {
    AudioMetadataInfo()
  } finally {
    runCatching { retriever.release() }
  }
}

private fun sampleAmbientColors(bitmap: Bitmap): Pair<Color, Color> {
  return try {
    val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    for (y in 0 until 8) {
      for (x in 0 until 8) {
        val px = small.getPixel(x, y)
        rSum += (px shr 16) and 0xFF
        gSum += (px shr 8) and 0xFF
        bSum += px and 0xFF
        count++
      }
    }
    small.recycle()
    val r = (rSum / count).toInt()
    val g = (gSum / count).toInt()
    val b = (bSum / count).toInt()
    val top = Color((r * 0.55f).toInt(), (g * 0.55f).toInt(), (b * 0.55f).toInt())
    val bottom = Color((r * 0.25f).toInt(), (g * 0.25f).toInt(), (b * 0.25f).toInt())
    top to bottom
  } catch (_: Exception) {
    Color(0xFF4F3418) to Color(0xFF1A120B)
  }
}
