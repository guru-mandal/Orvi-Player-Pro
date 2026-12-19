package app.marlboroadvance.mpvex.ui.player.controls

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marlboroadvance.mpvex.preferences.AudioPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState as collectPrefAsState
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.player.PlayerViewModel
import app.marlboroadvance.mpvex.ui.player.RepeatMode
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.util.Locale

private val MusicBg = Color(0xFF0F1514)
private val MusicSurface = Color(0xFF1A2221)
private val MusicSurfaceBorder = Color(0xFF283432)
private val MusicTeal = Color(0xFF80D5C8)
private val MusicOnTeal = Color(0xFF0B201D)
private val MusicMuted = Color(0xFFA7B7B4)

private data class AudioMetadataInfo(
  val artist: String? = null,
  val album: String? = null,
  val artwork: Bitmap? = null,
)

private data class AudioFormatBadge(
  val codec: String,
  val specs: String,
) {
  val fullDetails: String get() = listOf(codec, specs).filter { it.isNotBlank() }.joinToString(" · ")
}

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
  val favorites by audioPreferences.favoriteTracks.collectPrefAsState()
  val slowedEnabled by audioPreferences.slowedEnabled.collectPrefAsState()
  val slowedSpeed by audioPreferences.slowedSpeed.collectPrefAsState()
  val slowedReverb by audioPreferences.slowedReverb.collectPrefAsState()
  val slowedBass by audioPreferences.slowedBass.collectPrefAsState()
  val slowedKeepPitch by audioPreferences.slowedKeepPitch.collectPrefAsState()

  var metadata by remember(mediaPath) { mutableStateOf(AudioMetadataInfo()) }
  var formatBadge by remember(mediaPath, mediaTitle) { mutableStateOf<AudioFormatBadge?>(null) }
  val outputDevice = rememberAudioOutput(context)
  var previousOutput by remember { mutableStateOf<AudioOutputInfo?>(null) }
  // Keep the ten-second device display across track changes, as in OrviTune.
  var showOutput by remember { mutableStateOf(false) }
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

  // MPV may publish audio parameters after the file is opened or when the track changes.
  LaunchedEffect(mediaPath, mediaTitle) {
    while (isActive) {
      formatBadge = withContext(Dispatchers.IO) { readAudioFormatBadge() }
      delay(1000)
    }
  }
  LaunchedEffect(outputDevice) {
    if (previousOutput != outputDevice && (previousOutput != null || outputDevice.external)) showOutput = true
    previousOutput = outputDevice
  }
  LaunchedEffect(showOutput, outputDevice) {
    if (showOutput) {
      delay(10_000)
      showOutput = false
    }
  }

  // Keep Slowed + Reverb FX applied seamlessly across track switches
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

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(MusicBg),
  ) {
    val artworkHeight = (maxHeight * 0.39f).coerceIn(140.dp, 420.dp)
    val art = metadata.artwork
    if (art != null) {
      // Edge-to-edge art behind the entire screen; shading keeps controls legible.
      Image(
        bitmap = art.asImageBitmap(),
        contentDescription = "Album artwork",
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        Modifier.matchParentSize().background(
          Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.23f),
            0.12f to Color.Transparent,
            0.34f to Color.Black.copy(alpha = 0.10f),
            0.55f to MusicBg.copy(alpha = 0.74f),
            0.78f to MusicBg.copy(alpha = 0.88f),
            1f to MusicBg.copy(alpha = 0.94f),
          ),
        ),
      )
    }
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Bar: Back · "Music" pill · Equalizer icon · 3-dot Menu
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onBackPress) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
          )
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = MusicSurface,
          border = BorderStroke(1.dp, MusicSurfaceBorder),
        ) {
          Text(
            text = "Music",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenAudioSheet) {
            Icon(
              imageVector = Icons.Filled.GraphicEq,
              contentDescription = "Equalizer",
              tint = Color.White,
            )
          }
          IconButton(onClick = { showMenuSheet = true }) {
            Icon(
              imageVector = Icons.Filled.MoreVert,
              contentDescription = "More options",
              tint = Color.White,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // The artwork occupies the screen itself, rather than a rounded thumbnail.
      Box(
        modifier = Modifier.fillMaxWidth().height(artworkHeight),
        contentAlignment = Alignment.Center,
      ) {
        if (art == null) {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = "No album artwork",
            tint = MusicTeal.copy(alpha = 0.85f),
            modifier = Modifier.size(96.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Song Title + Artist • Album + Heart Favorite button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = mediaTitle.ifBlank { "Audio Track" },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.basicMarquee(),
          )
          Spacer(modifier = Modifier.height(4.dp))
          val artistLine = listOfNotNull(
            metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" },
            metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" },
          ).joinToString(" • ").ifBlank { "Orvi Player Pro" }
          Text(
            text = artistLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MusicMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable {
              val updated = favorites.toMutableSet()
              if (isFavorite) updated.remove(trackKey) else updated.add(trackKey)
              audioPreferences.favoriteTracks.set(updated)
            },
          shape = CircleShape,
          color = MusicSurface,
          border = BorderStroke(1.dp, MusicSurfaceBorder),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Favorite",
              tint = if (isFavorite) Color(0xFFFB7185) else Color.White,
              modifier = Modifier.size(21.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Clean Teal-Mint Seekbar + Elapsed / Remaining timers
      val safeDuration = duration.coerceAtLeast(1f)
      val displayPos = (if (isScrubbing) scrubPosition else position).coerceIn(0f, safeDuration)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp),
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
            thumbColor = MusicTeal,
            activeTrackColor = MusicTeal,
            inactiveTrackColor = MusicSurfaceBorder,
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
            color = MusicMuted,
          )
          Text(
            text = Utils.prettyTime((displayPos - safeDuration).toInt(), true),
            style = MaterialTheme.typography.labelSmall,
            color = MusicMuted,
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Main Transport Controls: Shuffle · Prev · Teal Squircle Play/Pause · Next · Repeat
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = { viewModel.toggleShuffle() }) {
          Icon(
            imageVector = Icons.Filled.Shuffle,
            contentDescription = "Shuffle",
            tint = if (shuffleEnabled) MusicTeal else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(24.dp),
          )
        }
        MusicTransportControls(
          paused = paused,
          onPrevious = { viewModel.playPrevious() },
          onNext = { viewModel.playNext() },
          onPlayPause = { viewModel.pauseUnpause() },
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { viewModel.cycleRepeatMode() }) {
          Icon(
            imageVector = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            contentDescription = "Repeat",
            tint = if (repeatMode != RepeatMode.OFF) MusicTeal else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Only the complete audio quality badge is visible; other functions stay in the menu.
      MusicQualityBadge(
        format = formatBadge,
        playing = !paused,
        accent = remember(metadata.artwork) { artworkBadgeAccent(metadata.artwork) },
        outputDevice = outputDevice,
        showOutput = showOutput,
        onClick = { showOutput = !showOutput },
      )

      Spacer(modifier = Modifier.height(8.dp))
    }
  }

  // Music player menu sheet (10-Band EQ + Slowed + Reverb)
  if (showMenuSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showMenuSheet = false },
      sheetState = sheetState,
      containerColor = MusicSurface,
      contentColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        MusicMenuItem(
          icon = Icons.Filled.GraphicEq,
          title = "10-Band Equalizer",
          subtitle = "Presets, preamp & custom bands",
          onClick = {
            showMenuSheet = false
            onOpenAudioSheet()
          },
        )
        MusicMenuItem(
          icon = Icons.Filled.Tune,
          title = "Slowed + reverb",
          subtitle = slowedLabel,
          onClick = {
            showMenuSheet = false
            showSlowedDialog = true
          },
        )
        HorizontalDivider(
          color = MusicSurfaceBorder,
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
        )
        MusicMenuItem(
          icon = Icons.Filled.Shuffle,
          title = "Shuffle",
          subtitle = if (shuffleEnabled) "On" else "Off",
          onClick = {
            viewModel.toggleShuffle()
            showMenuSheet = false
          },
        )
        MusicMenuItem(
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
        MusicMenuItem(
          icon = Icons.Filled.Headset,
          title = "Play in background",
          onClick = {
            showMenuSheet = false
            activity?.triggerBackgroundPlayback()
          },
        )
        MusicMenuItem(
          icon = Icons.Outlined.Timer,
          title = "Sleep timer",
          subtitle = "Presets or stop at end of track",
          onClick = {
            showMenuSheet = false
            onOpenMoreSheet()
          },
        )
        MusicMenuItem(
          icon = Icons.Outlined.Info,
          title = "Song info",
          subtitle = formatBadge?.fullDetails,
          onClick = {
            showMenuSheet = false
            showInfoDialog = true
          },
        )
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }

  // Slowed + Reverb Dialog (presets & live sliders)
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
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            SlowedPreset(Icons.Filled.FastRewind, "Slowed", enabled && kotlin.math.abs(speed - 0.85f) < 0.02f) {
              applySlowed(true, 0.85f, 0.4f, 0.2f, false)
            }
            SlowedPreset(Icons.Filled.FastForward, "Nightcore", enabled && kotlin.math.abs(speed - 1.25f) < 0.02f) {
              applySlowed(true, 1.25f, 0f, 0f, false)
            }
            SlowedPreset(Icons.Filled.Block, "Off", !enabled) {
              applySlowed(false, 1.0f, 0f, 0f, keepPitch)
            }
          }

          SlowedSlider("Speed", String.format(Locale.US, "%.2fx", speed), speed, 0.5f..1.5f) {
            applySlowed(true, it, reverb, bass, keepPitch)
          }
          SlowedSlider("Reverb", "${(reverb * 100).toInt()}%", reverb, 0f..1f) {
            applySlowed(true, speed, it, bass, keepPitch)
          }
          SlowedSlider("Bass", "${(bass * 100).toInt()}%", bass, 0f..1f) {
            applySlowed(true, speed, reverb, it, keepPitch)
          }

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

  // Song Info Dialog (full codec/bitrate/sample rate/channels + path)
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
            Text("Quality: ${it.fullDetails}", style = MaterialTheme.typography.bodySmall)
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

/** Match OrviTune's approved 1.2-second gather, directional skip, and group reveal. */
private data class TransportFrame(
  val x: Float = 0f,
  val y: Float = 0f,
  val alpha: Float = 1f,
  val scale: Float = 1f,
  val rotation: Float = 0f,
)

private fun motionPart(t: Float, start: Float, end: Float): Float {
  val x = ((t - start) / (end - start)).coerceIn(0f, 1f)
  return x * x * (3f - 2f * x)
}

private fun motionMix(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun transportFrame(t: Float, index: Int, direction: Int, distance: Float, dp: Float): TransportFrame {
  if (direction == 0 || t >= 1f) return TransportFrame()
  if (t >= .69f) {
    val reveal = motionPart(t, .69f, .89f)
    val settle = motionPart(t, .89f, 1f)
    return TransportFrame(
      y = motionMix(13f * dp, -3f * dp, reveal) * (1f - settle),
      alpha = reveal,
      scale = motionMix(.52f, 1.12f, reveal) - .12f * settle,
    )
  }
  val gather = (1 - index) * distance
  val selected = if (direction > 0) 2 else 0
  if (index != selected) {
    val collapse = motionPart(t, 0f, .24f)
    return TransportFrame(x = gather * collapse, alpha = 1f - collapse,
      scale = motionMix(1f, .2f, collapse))
  }
  val enter = motionPart(t, 0f, .25f)
  val exit = motionPart(t, .39f, .58f)
  val fade = motionPart(t, .58f, .65f)
  val x = motionMix(gather * enter, direction * 12f * dp, exit) + direction * 8f * dp * fade
  val scale = motionMix(1f + .48f * enter, 1.05f, exit)
  return TransportFrame(x = x, alpha = 1f - fade, scale = motionMix(scale, .55f, fade))
}

// Same 350 ms morph and icon swap point as the OrviTune Java player.
private const val PlayMorphSwap = 120f / 350f

private fun playMorphFrame(t: Float): TransportFrame {
  if (t >= 1f) return TransportFrame()
  if (t < PlayMorphSwap) {
    val out = motionPart(t, 0f, PlayMorphSwap)
    return TransportFrame(alpha = 1f - out, scale = motionMix(1f, .35f, out), rotation = -12f * out)
  }
  val enter = motionPart(t, PlayMorphSwap, .79f)
  val settle = motionPart(t, .79f, 1f)
  return TransportFrame(
    alpha = enter,
    scale = motionMix(.38f, 1.16f, enter) - .16f * settle,
    rotation = motionMix(12f, -3f, enter) + 3f * settle,
  )
}

private fun Modifier.transportMotion(frame: TransportFrame) = graphicsLayer {
  translationX = frame.x
  translationY = frame.y
  alpha = frame.alpha
  scaleX = frame.scale
  scaleY = frame.scale
  rotationZ = frame.rotation
  clip = false
}

@Composable
private fun MusicTransportControls(
  paused: Boolean,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onPlayPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var direction by remember { mutableStateOf(0) }
  var sequence by remember { mutableStateOf(0L) }
  var startedSequence by remember { mutableStateOf(0L) }
  var oldPaused by remember { mutableStateOf(paused) }
  val progress = remember { Animatable(1f) }
  LaunchedEffect(sequence) {
    if (sequence != 0L) {
      val duration = if (direction == 0) 350 else 1200
      progress.snapTo(0f)
      startedSequence = sequence
      progress.animateTo(1f, animationSpec = tween(duration, easing = LinearEasing))
    }
  }
  BoxWithConstraints(modifier = modifier.height(80.dp)) {
    val density = LocalDensity.current
    val distance = with(density) { (maxWidth / 3).toPx() }
    val dp = density.density
    val t = if (sequence != startedSequence) 0f else progress.value
    val previous = transportFrame(t, 0, direction, distance, dp)
    val morphing = direction == 0 && sequence != 0L && t < 1f
    val play = if (morphing) playMorphFrame(t) else transportFrame(t, 1, direction, distance, dp)
    val shownPaused = if (morphing && t < PlayMorphSwap) oldPaused else paused
    val next = transportFrame(t, 2, direction, distance, dp)
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        IconButton(
          onClick = {
            direction = -1
            sequence++
            onPrevious()
          },
          enabled = previous.alpha > .6f,
          modifier = Modifier.transportMotion(previous).size(48.dp),
        ) {
          Icon(Icons.Filled.SkipPrevious, "Previous", tint = Color.White,
            modifier = Modifier.size(32.dp))
        }
      }
      Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Surface(
          modifier = Modifier.transportMotion(play)
            .size(72.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = play.alpha > .6f) {
              oldPaused = paused
              direction = 0
              sequence++
              onPlayPause()
            },
          shape = RoundedCornerShape(22.dp),
          color = MusicTeal,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (shownPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
              contentDescription = if (paused) "Play" else "Pause",
              tint = MusicOnTeal,
              modifier = Modifier.size(36.dp),
            )
          }
        }
      }
      Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        IconButton(
          onClick = {
            direction = 1
            sequence++
            onNext()
          },
          enabled = next.alpha > .6f,
          modifier = Modifier.transportMotion(next).size(48.dp),
        ) {
          Icon(Icons.Filled.SkipNext, "Next", tint = Color.White,
            modifier = Modifier.size(32.dp))
        }
      }
    }
  }
}

/** Live audio quality pill using MPV stream parameters. */
@Composable
private fun MusicQualityBadge(
  format: AudioFormatBadge?,
  playing: Boolean,
  accent: Color,
  outputDevice: AudioOutputInfo,
  showOutput: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .widthIn(max = 500.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    shape = CircleShape,
    color = accent.copy(alpha = 0.15f),
    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.42f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      MusicQualityBars(playing, accent)
      val shift = with(LocalDensity.current) { 6.dp.roundToPx() }
      // Device name (including route changes) slides into the pill, then the
      // format returns automatically after ten seconds without affecting playback.
      AnimatedContent(
        targetState = if (showOutput) outputDevice.name else null,
        modifier = Modifier.weight(1f, fill = false),
        transitionSpec = {
          (fadeIn(tween(220, delayMillis = 80)) +
            slideInVertically(tween(220, delayMillis = 80)) { shift }) togetherWith
            (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -shift })
        },
        contentAlignment = Alignment.Center,
        label = "Audio quality or output device",
      ) { deviceName ->
        if (deviceName != null) {
          Text(
            text = deviceName,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = accent.copy(alpha = 0.18f),
              border = BorderStroke(0.75.dp, accent.copy(alpha = 0.5f)),
            ) {
              Text(
                text = format?.codec ?: "AUDIO",
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
            Text(
              text = format?.specs?.takeIf { it.isNotBlank() } ?: "Format unavailable",
              fontSize = 11.sp,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
          }
        }
      }
      if (outputDevice.external) {
        Icon(Icons.Filled.Headset, contentDescription = "External audio output", tint = Color.White,
          modifier = Modifier.size(14.dp))
      }
    }
  }
}

@Composable
private fun MusicQualityBars(playing: Boolean, accent: Color) {
  val active = playing && LocalWindowInfo.current.isWindowFocused
  val phase = if (active) {
    val animation = rememberInfiniteTransition(label = "Quality bars")
    val value by animation.animateFloat(
      initialValue = 0f,
      targetValue = (2 * Math.PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing)),
      label = "Bar phase",
    )
    value
  } else 0f
  Canvas(modifier = Modifier.size(15.dp)) {
    val width = size.width / 9f
    val rest = floatArrayOf(0.33f, 0.58f, 0.83f, 0.58f, 0.33f)
    for (index in rest.indices) {
      val level = if (active) 0.25f + 0.75f * kotlin.math.abs(
        kotlin.math.sin(phase + index * 1.2f),
      ) else rest[index]
      val height = size.height * level
      drawRoundRect(
        color = accent,
        topLeft = Offset(index * width * 2f, (size.height - height) / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2f),
      )
    }
  }
}

@Composable
private fun SlowedPreset(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
  Column(
    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
    Text(label, color = tint, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun SlowedSlider(label: String, valueLabel: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Text(valueLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
  }
  // Classic thin track and rounded thumb, using the existing dialog's blue accent.
  androidx.compose.material.Slider(
    value = value.coerceIn(range.start, range.endInclusive),
    onValueChange = onChange,
    valueRange = range,
    colors = androidx.compose.material.SliderDefaults.colors(
      thumbColor = Color.White,
      activeTrackColor = MaterialTheme.colorScheme.primary,
      inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
    ),
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun MusicMenuItem(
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
      tint = MusicTeal,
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
          color = MusicMuted,
        )
      }
    }
  }
}

/** Map MPV codec names to user-facing audio format fields. */
private fun readAudioFormatBadge(): AudioFormatBadge? = try {
  val raw = MPVLib.getPropertyString("audio-codec-name")
    ?.trim()?.takeIf { it.isNotEmpty() }
    ?: MPVLib.getPropertyString("audio-codec")?.trim()?.takeIf { it.isNotEmpty() }
  val name = raw?.lowercase(Locale.US)?.removePrefix("audio/").orEmpty()
  if (name.isBlank()) {
    null
  } else {
    val codec = when {
      name.startsWith("opus") -> "OPUS"
      name.contains("eac3") || name.contains("e-ac-3") || name.contains("ac3") || name.contains("ac-3") -> "DOLBY"
      name.startsWith("aac") || name.startsWith("mp4a") -> "AAC"
      name.startsWith("mp3") || name.contains("mpeg audio layer 3") -> "MP3"
      name.startsWith("flac") -> "FLAC"
      name.startsWith("vorbis") -> "VORBIS"
      name.startsWith("pcm") -> "PCM"
      else -> name.substringBefore(" ").uppercase(Locale.US)
    }
    val bps = MPVLib.getPropertyDouble("audio-bitrate")
      ?: MPVLib.getPropertyInt("audio-bitrate")?.toDouble() ?: 0.0
    val rate = MPVLib.getPropertyInt("audio-params/samplerate") ?: 0
    val channels = MPVLib.getPropertyInt("audio-params/channel-count") ?: 0
    val details = mutableListOf<String>()
    if (bps.isFinite() && bps > 0) details += "${kotlin.math.round(bps / 1000).toInt()} kbps"
    if (rate > 0) {
      val kHz = if (rate % 1000 == 0) (rate / 1000).toString()
        else String.format(Locale.US, "%.1f", rate / 1000.0)
      details += "$kHz kHz"
    }
    when (channels) {
      1 -> details += "Mono"
      2 -> details += "Stereo"
      6 -> details += "5.1"
      8 -> details += "7.1"
      else -> if (channels > 0) details += "$channels ch"
    }
    AudioFormatBadge(codec, details.joinToString(" · "))
  }
} catch (_: Exception) {
  null
}

// Derive a readable badge tint from the album art, without changing the player theme.
private fun artworkBadgeAccent(artwork: Bitmap?): Color = runCatching {
  if (artwork == null || artwork.width == 0 || artwork.height == 0) return@runCatching MusicTeal
  val hsv = FloatArray(3)
  val bins = FloatArray(12)
  for (y in 0 until 16) for (x in 0 until 16) {
    val pixel = artwork.getPixel(x * artwork.width / 16, y * artwork.height / 16)
    android.graphics.Color.colorToHSV(pixel, hsv)
    if (hsv[1] > 0.18f && hsv[2] > 0.18f) {
      bins[(hsv[0] / 30f).toInt().coerceIn(0, 11)] += hsv[1] * hsv[2]
    }
  }
  val index = bins.indices.maxByOrNull { bins[it] } ?: 0
  if (bins[index] < 4f) MusicTeal else Color(android.graphics.Color.HSVToColor(floatArrayOf(index * 30f + 15f, 0.65f, 1f)))
}.getOrDefault(MusicTeal)

private data class AudioOutputInfo(val name: String, val external: Boolean, val id: Int = 0)

@Composable
private fun rememberAudioOutput(context: Context): AudioOutputInfo {
  val appContext = context.applicationContext
  val audio = remember(appContext) { appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
  var output by remember(audio) { mutableStateOf(readAudioOutput(appContext, audio)) }
  DisposableEffect(audio) {
    val callback = object : AudioDeviceCallback() {
      override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
        output = readAudioOutput(appContext, audio)
      }
      override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
        output = readAudioOutput(appContext, audio)
      }
    }
    val registered = runCatching {
      audio.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }.isSuccess
    onDispose {
      if (registered) runCatching { audio.unregisterAudioDeviceCallback(callback) }
    }
  }
  // Routing can also change between two already-connected devices.
  LaunchedEffect(audio) {
    while (isActive) {
      output = readAudioOutput(appContext, audio)
      delay(1000)
    }
  }
  return output
}

private fun readAudioOutput(context: Context, audio: AudioManager): AudioOutputInfo {
  val phone = runCatching {
    Settings.Global.getString(context.contentResolver, "device_name")
  }.getOrNull()?.takeIf { it.isNotBlank() } ?: Build.MODEL.takeIf { it.isNotBlank() } ?: "This phone"
  val fallback = AudioOutputInfo(phone, false)
  return runCatching {
    val routed = if (Build.VERSION.SDK_INT >= 33) {
      audio.getAudioDevicesForAttributes(AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
    } else emptyList()
    val outputs = routed.ifEmpty { audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }
    val priority = listOf(
      AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
      AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_USB_HEADSET,
      AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
      AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_HEARING_AID,
      AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC,
      AudioDeviceInfo.TYPE_HDMI_EARC, AudioDeviceInfo.TYPE_LINE_ANALOG,
    )
    val device = priority.firstNotNullOfOrNull { type -> outputs.firstOrNull { it.type == type } }
    if (device == null) fallback else {
      val name = device.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        ?: when (device.type) {
          AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
          AudioDeviceInfo.TYPE_BLE_SPEAKER -> "Bluetooth audio"
          AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio"
          AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC,
          AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI audio"
          else -> "External audio"
        }
      AudioOutputInfo(name, true, device.id)
    }
  }.getOrDefault(fallback)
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
    AudioMetadataInfo(artist = artist, album = album, artwork = artwork)
  } catch (_: Exception) {
    AudioMetadataInfo()
  } finally {
    runCatching { retriever.release() }
  }
}
