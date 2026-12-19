package app.marlboroadvance.mpvex.ui.player.controls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.preferences.SeekbarStyle
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.player.PlayerViewModel
import app.marlboroadvance.mpvex.ui.player.RepeatMode
import app.marlboroadvance.mpvex.ui.player.controls.components.SeekbarWithTimers
import `is`.xyz.mpv.MPVLib
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale

private data class AudioMetadataInfo(
  val artist: String? = null,
  val album: String? = null,
  val artwork: Bitmap? = null,
)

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
  val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
  val repeatMode by viewModel.repeatMode.collectAsState()
  val abLoopA by viewModel.abLoopA.collectAsState()
  val abLoopB by viewModel.abLoopB.collectAsState()

  var metadata by remember { mutableStateOf(AudioMetadataInfo()) }

  LaunchedEffect(mediaPath) {
    val path = mediaPath?.takeIf { it.isNotBlank() }
    if (path == null) {
      metadata = AudioMetadataInfo()
      return@LaunchedEffect
    }
    metadata = withContext(Dispatchers.IO) {
      extractAudioMetadata(context, path)
    }
  }

  // Slow vinyl rotation while playing, freezes smoothly in place when paused
  val rotation = remember { Animatable(0f) }
  LaunchedEffect(paused) {
    while (!paused && isActive) {
      val current = rotation.value % 360f
      rotation.snapTo(current)
      rotation.animateTo(
        targetValue = current + 360f,
        animationSpec = tween(durationMillis = 18_000, easing = LinearEasing),
      )
    }
  }

  // Live clock & battery HUD
  var batteryPct by remember { mutableIntStateOf(-1) }
  var isCharging by remember { mutableStateOf(false) }
  var clockText by remember { mutableStateOf(DateFormat.getTimeFormat(context).format(Date())) }

  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) batteryPct = (level * 100) / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
      }
    }
    context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    onDispose { runCatching { context.unregisterReceiver(receiver) } }
  }

  LaunchedEffect(Unit) {
    while (true) {
      clockText = DateFormat.getTimeFormat(context).format(Date())
      delay(15_000L)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(
            Color(0xFF14213D),
            Color(0xFF0A1020),
            Color(0xFF060A14),
          ),
          radius = 1200f,
        ),
      ),
  ) {
    // Subtle aurora violet ambient glow behind album disc
    Box(
      modifier = Modifier
        .size(340.dp)
        .align(Alignment.Center)
        .background(
          Brush.radialGradient(
            colors = listOf(
              Color(0xFF818CF8).copy(alpha = 0.24f),
              Color(0xFF38BDF8).copy(alpha = 0.14f),
              Color.Transparent,
            ),
          ),
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Music Bar (no video clutter)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        GlassCircleButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          onClick = onBackPress,
        )

        Surface(
          shape = RoundedCornerShape(50),
          color = Color.White.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "NOW PLAYING",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF38BDF8),
            )
            Text(
              text = "•  $clockText",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.85f),
            )
            if (batteryPct in 0..100) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(
                  imageVector = if (isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                  contentDescription = null,
                  tint = if (batteryPct <= 15 && !isCharging) Color(0xFFF87171) else Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "$batteryPct%",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassCircleButton(
            icon = Icons.Filled.GraphicEq,
            contentDescription = "Equalizer & Audio",
            onClick = onOpenAudioSheet,
          )
          GlassCircleButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = "More",
            onClick = onOpenMoreSheet,
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Rotating Album Art / Glowing Vinyl Disc
      Box(
        modifier = Modifier
          .size(236.dp)
          .clip(CircleShape)
          .background(
            Brush.sweepGradient(
              listOf(
                Color(0xFF38BDF8).copy(alpha = 0.55f),
                Color(0xFF818CF8).copy(alpha = 0.55f),
                Color(0xFFA855F7).copy(alpha = 0.45f),
                Color(0xFF38BDF8).copy(alpha = 0.55f),
              ),
            ),
          )
          .padding(3.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .rotate(rotation.value)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFF1E1B4B)),
              ),
            ),
          contentAlignment = Alignment.Center,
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
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(88.dp),
            )
          }
          // Subtle vinyl center hole accent
          Box(
            modifier = Modifier
              .size(26.dp)
              .clip(CircleShape)
              .background(Color(0xFF060A14).copy(alpha = 0.85f)),
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Title + Artist/Album
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = mediaTitle.ifBlank { "Audio Track" },
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.basicMarquee(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        val subtitle = listOfNotNull(
          metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" },
          metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" },
        ).joinToString(" • ").ifBlank { "Orvi Player Pro Audio" }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFF94A3B8),
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Same Aurora Cyan -> Violet gradient seekbar
      SeekbarWithTimers(
        position = position,
        duration = duration,
        onValueChange = onSeek,
        onValueChangeFinished = onSeekFinished,
        timersInverted = Pair(false, false),
        positionTimerOnClick = {},
        durationTimerOnCLick = {},
        chapters = persistentListOf(),
        paused = paused,
        seekbarStyle = SeekbarStyle.Standard,
        loopStart = abLoopA?.toFloat(),
        loopEnd = abLoopB?.toFloat(),
        videoPath = null, // No video frame thumbnails for audio-only tracks
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Main Transport Controls
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassCircleButton(
          icon = Icons.Filled.Shuffle,
          contentDescription = "Shuffle",
          tint = if (shuffleEnabled) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.72f),
          onClick = { viewModel.toggleShuffle() },
        )

        GlassCircleButton(
          icon = Icons.Filled.SkipPrevious,
          contentDescription = "Previous",
          size = 52.dp,
          onClick = { viewModel.playPrevious() },
        )

        Surface(
          modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .clickable { viewModel.pauseUnpause() },
          shape = CircleShape,
          color = Color.White,
          shadowElevation = 12.dp,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
              contentDescription = if (paused) "Play" else "Pause",
              tint = Color(0xFF060A14),
              modifier = Modifier.size(38.dp),
            )
          }
        }

        GlassCircleButton(
          icon = Icons.Filled.SkipNext,
          contentDescription = "Next",
          size = 52.dp,
          onClick = { viewModel.playNext() },
        )

        GlassCircleButton(
          icon = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
          contentDescription = "Repeat",
          tint = if (repeatMode != RepeatMode.OFF) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.72f),
          onClick = { viewModel.cycleRepeatMode() },
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Pure Music Quick Action Chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MusicActionPill(
          icon = Icons.Filled.Headset,
          label = "Background",
          onClick = { activity?.triggerBackgroundPlayback() },
        )
        MusicActionPill(
          icon = Icons.Filled.GraphicEq,
          label = "EQ",
          onClick = onOpenAudioSheet,
        )
        MusicActionPill(
          icon = Icons.Outlined.Timer,
          label = "Sleep",
          onClick = onOpenMoreSheet,
        )
        MusicActionPill(
          icon = Icons.Filled.Speed,
          label = String.format(Locale.US, "%.2gx", playbackSpeed),
          onClick = {
            val presets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            val currentIdx = presets.indexOfFirst { kotlin.math.abs(it - playbackSpeed) < 0.05f }
            val next = presets[(currentIdx + 1) % presets.size]
            MPVLib.setPropertyFloat("speed", next)
          },
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun GlassCircleButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: androidx.compose.ui.unit.Dp = 44.dp,
  tint: Color = Color.White,
) {
  Surface(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    shape = CircleShape,
    color = Color.White.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size * 0.50f),
      )
    }
  }
}

@Composable
private fun MusicActionPill(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = Color.White.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color(0xFF38BDF8),
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = Color.White,
      )
    }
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
    AudioMetadataInfo(artist = artist, album = album, artwork = artwork)
  } catch (_: Exception) {
    AudioMetadataInfo()
  } finally {
    runCatching { retriever.release() }
  }
}
