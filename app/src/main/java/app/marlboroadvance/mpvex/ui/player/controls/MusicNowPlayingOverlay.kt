package app.marlboroadvance.mpvex.ui.player.controls

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size as AndroidSize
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.marlboroadvance.mpvex.presentation.components.OrviSlider as Slider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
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
import java.io.File
import java.util.Date
import java.util.Locale

private val MusicBg = Color(0xFF0F1514)
private val MusicSurface = Color(0xFF1A2221)
private val MusicSurfaceBorder = Color(0xFF283432)
private val MusicTeal = Color(0xFF80D5C8)
private val MusicOnTeal = Color(0xFF0B201D)
private val MusicMuted = Color(0xFFA7B7B4)

private data class MusicDynamicTheme(
  val bgTop: Color = Color(0xFF151E1D),
  val bgBottom: Color = MusicBg,
  val surface: Color = MusicSurface,
  val border: Color = MusicSurfaceBorder,
  val accent: Color = MusicTeal,
  val onAccent: Color = MusicOnTeal,
  val muted: Color = MusicMuted,
)

private val DefaultMusicTheme = MusicDynamicTheme()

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
  onOpenPlaylist: () -> Unit,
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

  // Keep metadata keyed by the original URI, not recycled mpv fd paths.
  val artworkSource = activity?.musicSourceUri ?: mediaPath
  var metadata by remember(artworkSource) {
    mutableStateOf(artworkSource?.let { musicArtworkCache.get(it) } ?: AudioMetadataInfo())
  }
  var formatBadge by remember(mediaPath, mediaTitle) { mutableStateOf<AudioFormatBadge?>(null) }
  val outputDevice = rememberAudioOutput(context)
  var previousOutput by remember { mutableStateOf<AudioOutputInfo?>(null) }
  // Alternate format and the current output name automatically, across track changes.
  var showOutput by remember { mutableStateOf(false) }
  var showMenuSheet by remember { mutableStateOf(false) }
  var showSlowedDialog by remember { mutableStateOf(false) }
  var showInfoDialog by remember { mutableStateOf(false) }
  var showLyricsSheet by remember { mutableStateOf(false) }
  var showQueueSheet by remember { mutableStateOf(false) }
  var lyricsLines by remember(artworkSource) { mutableStateOf<List<app.marlboroadvance.mpvex.utils.media.LrcLine>>(emptyList()) }
  var plainLyrics by remember(artworkSource) { mutableStateOf<String?>(null) }
  val lyricsScope = rememberCoroutineScope()
  val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) lyricsScope.launch {
      val text = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
          val buffer = CharArray(200_000)
          val count = reader.read(buffer)
          if (count > 0) String(buffer, 0, count) else ""
        } }.getOrNull()
      }
      if (!text.isNullOrBlank()) {
        lyricsLines = app.marlboroadvance.mpvex.utils.media.LrcParser.parse(text)
        plainLyrics = text.takeIf { lyricsLines.isEmpty() }
      }
    }
  }

  LaunchedEffect(artworkSource, mediaTitle) {
    val localPath = activity?.musicLocalPath
    lyricsLines = withContext(Dispatchers.IO) {
      app.marlboroadvance.mpvex.utils.media.LrcParser.loadForMedia(context, artworkSource, localPath)
    }
    if (lyricsLines.isEmpty()) {
      delay(300)
      val embedded = withContext(Dispatchers.IO) {
        listOf("metadata/by-key/lyrics", "metadata/by-key/unsyncedlyrics", "metadata/lyrics")
          .firstNotNullOfOrNull { key -> runCatching { MPVLib.getPropertyString(key) }.getOrNull()?.takeIf { it.isNotBlank() } }
      }
      if (!embedded.isNullOrBlank()) {
        lyricsLines = app.marlboroadvance.mpvex.utils.media.LrcParser.parse(embedded)
        plainLyrics = embedded.takeIf { lyricsLines.isEmpty() }
      }
    }
  }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPosition by remember { mutableFloatStateOf(position) }
  LaunchedEffect(position, isScrubbing) {
    if (!isScrubbing) scrubPosition = position
  }

  val trackKey = activity?.musicItemKey ?: artworkSource ?: mediaTitle
  val favoriteKeys = listOfNotNull(trackKey, artworkSource, activity?.musicLocalPath).toSet()
  val isFavorite = favoriteKeys.any { it in favorites }

  LaunchedEffect(artworkSource) {
    val source = artworkSource?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
    val cached = musicArtworkCache.get(source)
    if (cached != null) {
      metadata = cached
      return@LaunchedEffect
    }
    val appContext = context.applicationContext
    val loaded = withContext(Dispatchers.IO) { loadAndCacheAudioMetadata(appContext, source) }
    metadata = loaded
    // Retry a transient provider/decoder failure once. Missing art is not cached.
    if (loaded.artwork == null && loaded.artist == null && loaded.album == null && isLocalArtworkSource(source)) {
      delay(400)
      metadata = withContext(Dispatchers.IO) { loadAndCacheAudioMetadata(appContext, source) }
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
    // Begin with the format on the phone; a new route immediately shows its name.
    showOutput = previousOutput != outputDevice && (previousOutput != null || outputDevice.external)
    previousOutput = outputDevice
    while (isActive) {
      delay(5_000)
      showOutput = !showOutput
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

  val art = metadata.artwork
  // Share the independently decoded cover with the media notification as well.
  LaunchedEffect(artworkSource, art) {
    if (art != null) activity?.updateMusicNotificationArtwork(artworkSource, art)
  }
  val artworkBitmap = remember(art) { art?.asImageBitmap() }
  // A tiny artwork-derived ambient layer smoothly extends the cover beyond its own edges.
  // The original full-resolution cover remains separate and uncropped.
  val ambientArtwork = remember(art) {
    art?.let { bitmap ->
      Bitmap.createScaledBitmap(bitmap, 12, 12, true).asImageBitmap()
    }
  }
  val rawTheme = remember(art) { extractMusicTheme(art) }
  val themeSpec = tween<Color>(durationMillis = 650)
  val bgTop by animateColorAsState(rawTheme.bgTop, animationSpec = themeSpec, label = "music_bg_top")
  val bgBottom by animateColorAsState(rawTheme.bgBottom, animationSpec = themeSpec, label = "music_bg_bottom")
  val surfaceColor by animateColorAsState(rawTheme.surface, animationSpec = themeSpec, label = "music_surface")
  val borderColor by animateColorAsState(rawTheme.border, animationSpec = themeSpec, label = "music_border")
  val accentColor by animateColorAsState(rawTheme.accent, animationSpec = themeSpec, label = "music_accent")
  val onAccentColor by animateColorAsState(rawTheme.onAccent, animationSpec = themeSpec, label = "music_on_accent")
  val mutedColor by animateColorAsState(rawTheme.muted, animationSpec = themeSpec, label = "music_muted")

  val displayTitle = remember(mediaTitle) {
    cleanAudioDisplayTitle(mediaTitle)
  }

  // Pull down from the top of Now Playing to reuse the normal in-app minimize route.
  // Horizontal seeking and scrolling on compact displays keep their own gestures.
  val playerScrollState = rememberScrollState()
  val latestMinimize by rememberUpdatedState(onBackPress)
  val dismissThreshold = with(LocalDensity.current) { 100.dp.toPx() }
  var pullOffset by remember { mutableFloatStateOf(0f) }
  var pullingPlayer by remember { mutableStateOf(false) }
  val playerPull = remember(playerScrollState, dismissThreshold) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (pullOffset <= 0f && (available.y <= 0f || playerScrollState.value > 0)) return Offset.Zero
        val old = pullOffset
        pullOffset = (old + available.y).coerceIn(0f, dismissThreshold * 2f)
        pullingPlayer = true
        return Offset(0f, pullOffset - old)
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (pullOffset <= 0f) {
          pullingPlayer = false
          return Velocity.Zero
        }
        val shouldMinimize = pullOffset >= dismissThreshold
        pullingPlayer = false
        pullOffset = 0f
        if (shouldMinimize) latestMinimize()
        return Velocity(0f, available.y) // The pull is dismissed instead of scrolling/flinging.
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        pullingPlayer = false
        pullOffset = 0f
        return Velocity.Zero
      }
    }
  }
  val animatedPullOffset by animateFloatAsState(
    targetValue = pullOffset,
    animationSpec = if (pullingPlayer) snap() else tween(180),
    label = "music_pull_to_minimize",
  )
  val pullProgress = (animatedPullOffset / (dismissThreshold * 2f)).coerceIn(0f, 1f)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer {
        val s = 1f - (pullProgress * 0.06f)
        translationY = animatedPullOffset
        scaleX = s
        scaleY = s
        alpha = 1f - (pullProgress * 0.25f)
      }
      .nestedScroll(playerPull)
      .background(
        Brush.verticalGradient(
          0f to bgTop,
          0.52f to bgTop,
          1f to bgBottom,
        ),
      ),
  ) {
    val artworkHeight = (maxHeight * 0.40f).coerceIn(140.dp, 430.dp)
    val artworkWidth = maxWidth
    if (ambientArtwork != null) {
      Image(
        bitmap = ambientArtwork,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
          .fillMaxSize()
          .blur(40.dp),
      )
      Box(
        Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0f to bgTop.copy(alpha = 0.52f),
              0.32f to bgTop.copy(alpha = 0.56f),
              0.56f to bgTop.copy(alpha = 0.90f),
              0.78f to bgBottom,
              1f to bgBottom,
            ),
          ),
      )
    }
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(playerScrollState)
        .padding(horizontal = 22.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Subtle pill handle + clean frosted top bar (pull down smoothly to minimize)
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .padding(bottom = 10.dp)
            .size(width = 40.dp, height = 4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.42f)),
        )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          onClick = onBackPress,
          modifier = Modifier.size(42.dp),
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.34f),
          border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Surface(
          modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = viewModel.hasPlaylistSupport(), onClick = { showQueueSheet = true }),
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.30f),
          border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "NOW PLAYING",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.1.sp,
              color = Color.White.copy(alpha = 0.90f),
            )
            viewModel.getPlaylistInfo()?.let { queuePos ->
              Text(
                text = "•",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall,
              )
              Text(
                text = queuePos,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            onClick = onOpenAudioSheet,
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.34f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "Equalizer",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Surface(
            onClick = { showMenuSheet = true },
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.34f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
      }

      // Fit the entire cover into its natural aspect ratio and feather just its edges
      // into the artwork-derived background, rather than zooming it or showing a hard card.
      BoxWithConstraints(
        modifier = Modifier
          .requiredWidth(artworkWidth)
          .height(artworkHeight),
        contentAlignment = Alignment.Center,
      ) {
        if (art != null && artworkBitmap != null) {
          val aspect = art.width.toFloat() / art.height.coerceAtLeast(1)
          val fittedWidth = minOf(maxWidth, maxHeight * aspect)
          val fittedHeight = minOf(maxHeight, maxWidth / aspect)
          Image(
            bitmap = artworkBitmap,
            contentDescription = "Album artwork",
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center,
            modifier = Modifier
              .size(fittedWidth, fittedHeight)
              .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
              .drawWithContent {
                drawContent()
                drawRect(
                  brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.055f to Color.White,
                    0.945f to Color.White,
                    1f to Color.Transparent,
                  ),
                  blendMode = BlendMode.DstIn,
                )
                drawRect(
                  brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.045f to Color.White,
                    0.88f to Color.White,
                    1f to Color.Transparent,
                  ),
                  blendMode = BlendMode.DstIn,
                )
              },
          )
        } else {
          Surface(
            modifier = Modifier.size(210.dp),
            shape = RoundedCornerShape(32.dp),
            color = surfaceColor.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
            shadowElevation = 16.dp,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Surface(
                modifier = Modifier.size(112.dp),
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "No album artwork",
                    tint = accentColor,
                    modifier = Modifier.size(56.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Clean Song Title (no file extension) + Artist • Album + Frosted Heart button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.headlineSmall.copy(
              fontSize = 24.sp,
              lineHeight = 30.sp,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.basicMarquee(),
          )
          Spacer(modifier = Modifier.height(5.dp))
          val artistLine = listOfNotNull(
            metadata.artist?.takeIf { it.isNotBlank() && it != "<unknown>" },
            metadata.album?.takeIf { it.isNotBlank() && it != "<unknown>" },
          ).joinToString(" • ").ifBlank { "Orvi Player" }
          Text(
            text = artistLine,
            style = MaterialTheme.typography.bodyMedium,
            color = mutedColor.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable {
              val updated = favorites.toMutableSet()
              if (isFavorite) updated.removeAll(favoriteKeys) else updated.add(trackKey)
              audioPreferences.favoriteTracks.set(updated)
            },
          shape = CircleShape,
          color = if (isFavorite) Color(0xFFFB7185).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f),
          border = BorderStroke(
            width = 1.dp,
            color = if (isFavorite) Color(0xFFFB7185).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
          ),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Favorite",
              tint = if (isFavorite) Color(0xFFFB7185) else Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Refined Seekbar + Monospace Elapsed / Remaining Timers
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
          valueLabel = { Utils.prettyTime(it.toInt(), false) },
          colors = SliderDefaults.colors(
            thumbColor = accentColor,
            activeTrackColor = accentColor,
            inactiveTrackColor = Color.White.copy(alpha = 0.18f),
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
            fontFamily = FontFamily.Monospace,
            color = mutedColor,
          )
          Text(
            text = Utils.prettyTime((displayPos - safeDuration).toInt(), true),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = mutedColor,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Main Transport Controls: Shuffle · Prev · Elevated Squircle Play/Pause · Next · Repeat
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(onClick = { viewModel.toggleShuffle() }) {
            Icon(
              imageVector = Icons.Filled.Shuffle,
              contentDescription = "Shuffle",
              tint = if (shuffleEnabled) accentColor else Color.White.copy(alpha = 0.72f),
              modifier = Modifier.size(23.dp),
            )
          }
          Box(
            modifier = Modifier
              .size(4.dp)
              .clip(CircleShape)
              .background(if (shuffleEnabled) accentColor else Color.Transparent),
          )
        }
        MusicTransportControls(
          paused = paused,
          accentColor = accentColor,
          onAccentColor = onAccentColor,
          onPrevious = { viewModel.playPrevious() },
          onNext = { viewModel.playNext() },
          onPlayPause = { viewModel.pauseUnpause() },
          modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(onClick = { viewModel.cycleRepeatMode() }) {
            Icon(
              imageVector = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
              contentDescription = "Repeat",
              tint = if (repeatMode != RepeatMode.OFF) accentColor else Color.White.copy(alpha = 0.72f),
              modifier = Modifier.size(23.dp),
            )
          }
          Box(
            modifier = Modifier
              .size(4.dp)
              .clip(CircleShape)
              .background(if (repeatMode != RepeatMode.OFF) accentColor else Color.Transparent),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Live audio format & output device pill
      MusicQualityBadge(
        format = formatBadge,
        playing = !paused,
        accent = accentColor,
        outputDevice = outputDevice,
        showOutput = showOutput,
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Sleek frosted Quick-Action Dock: Queue · Lyrics · FX · Timer
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MusicDockButton(
            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
            label = "Queue",
            active = false,
            accent = accentColor,
            onClick = { showQueueSheet = true },
          )
          MusicDockButton(
            icon = Icons.Outlined.Lyrics,
            label = "Lyrics",
            active = lyricsLines.isNotEmpty(),
            accent = accentColor,
            onClick = { showLyricsSheet = true },
          )
          MusicDockButton(
            icon = Icons.Filled.Tune,
            label = "FX",
            active = slowedEnabled,
            accent = accentColor,
            onClick = { showSlowedDialog = true },
          )
          MusicDockButton(
            icon = Icons.Outlined.Timer,
            label = "Timer",
            active = false,
            accent = accentColor,
            onClick = onOpenMoreSheet,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }

  // Music player menu sheet (10-Band EQ + Slowed + Reverb)
  if (showMenuSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showMenuSheet = false },
      sheetState = sheetState,
      containerColor = surfaceColor.copy(alpha = 0.96f),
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
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            onOpenAudioSheet()
          },
        )
        MusicMenuItem(
          icon = Icons.Filled.Tune,
          title = "Slowed + reverb",
          subtitle = slowedLabel,
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            showSlowedDialog = true
          },
        )
        MusicMenuItem(
          icon = Icons.Outlined.Lyrics,
          title = "Synced lyrics",
          subtitle = if (lyricsLines.isNotEmpty()) "${lyricsLines.size} lines loaded (.lrc)" else "Auto-loads matching .lrc file",
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            showLyricsSheet = true
          },
        )
        MusicMenuItem(
          icon = Icons.AutoMirrored.Filled.PlaylistPlay,
          title = "Playing queue",
          subtitle = viewModel.getPlaylistInfo()?.let { "Track $it" } ?: "View & jump in current queue",
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            showQueueSheet = true
          },
        )
        HorizontalDivider(
          color = borderColor,
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
        )
        MusicMenuItem(
          icon = Icons.Filled.Shuffle,
          title = "Shuffle",
          subtitle = if (shuffleEnabled) "On" else "Off",
          accentColor = accentColor,
          mutedColor = mutedColor,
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
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            viewModel.cycleRepeatMode()
            showMenuSheet = false
          },
        )
        MusicMenuItem(
          icon = Icons.Filled.Headset,
          title = "Minimize player",
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            activity?.triggerBackgroundPlayback()
          },
        )
        MusicMenuItem(
          icon = Icons.Outlined.Timer,
          title = "Sleep timer",
          subtitle = "Presets or stop at end of track",
          accentColor = accentColor,
          mutedColor = mutedColor,
          onClick = {
            showMenuSheet = false
            onOpenMoreSheet()
          },
        )
        MusicMenuItem(
          icon = Icons.Outlined.Info,
          title = "Song info",
          subtitle = formatBadge?.fullDetails,
          accentColor = accentColor,
          mutedColor = mutedColor,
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

  // Synced Lyrics Sheet (.lrc auto-scroll + tap-to-seek)
  if (showLyricsSheet) {
    val lyricsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val activeIndex = remember(lyricsLines, position) {
      if (lyricsLines.isEmpty()) -1
      else lyricsLines.indexOfLast { it.timestampSec <= position + 0.15f }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIndex) {
      if (activeIndex >= 0) {
        listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
      }
    }

    ModalBottomSheet(
      onDismissRequest = { showLyricsSheet = false },
      sheetState = lyricsSheetState,
      containerColor = surfaceColor.copy(alpha = 0.96f),
      contentColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .height(440.dp)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp),
      ) {
        Text(
          text = "Synced Lyrics",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (lyricsLines.isNotEmpty()) "Tap any line to jump" else if (plainLyrics != null) "Embedded / imported lyrics" else "No matching lyrics found",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = { lyricsPicker.launch(arrayOf("*/*")) }) { Text("Import LRC / text", color = accentColor) }
        if (lyricsLines.isEmpty() && plainLyrics != null) {
          Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(plainLyrics.orEmpty(), color = Color.White, style = MaterialTheme.typography.bodyLarge)
          }
        } else if (lyricsLines.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Place a .lrc file with the same name as this audio track in the same folder to enable live synced lyrics.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.72f),
            )
          }
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            itemsIndexed(lyricsLines) { idx, line ->
              val isCurrent = idx == activeIndex
              Text(
                text = line.text,
                style = if (isCurrent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    MPVLib.setPropertyDouble("time-pos", line.timestampSec.toDouble())
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  // Playing Queue Sheet (view, reorder, remove, clear upcoming & jump directly)
  if (showQueueSheet) {
    val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var queueRefreshKey by remember { mutableIntStateOf(0) }
    val queueItems = remember(mediaPath, mediaTitle, queueRefreshKey) {
      viewModel.getPlaylistData().orEmpty()
    }
    val queueListState = rememberLazyListState()
    var dragSource by remember(mediaPath, mediaTitle, queueRefreshKey) { mutableIntStateOf(-1) }
    var dragTarget by remember(mediaPath, mediaTitle, queueRefreshKey) { mutableIntStateOf(-1) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragGrabOffset by remember { mutableFloatStateOf(0f) }
    val edgeScrollPx = with(LocalDensity.current) { 52.dp.toPx() }
    val reorderQueue by rememberUpdatedState<(Int, Int) -> Unit> { from, to ->
      if (from != to && from in queueItems.indices && to in queueItems.indices) {
        // Manual queue order takes precedence over random shuffle order.
        if (viewModel.shuffleEnabled.value) {
          viewModel.toggleShuffle()
          Toast.makeText(context, "Shuffle off · Manual queue order", Toast.LENGTH_SHORT).show()
        }
        viewModel.movePlaylistItem(queueItems[from].index, queueItems[to].index)
        queueRefreshKey++
      }
    }
    fun updateDragTarget() {
      val visible = queueListState.layoutInfo.visibleItemsInfo
      dragTarget = visible.minByOrNull {
        kotlin.math.abs(dragY - (it.offset + it.size / 2f))
      }?.index ?: dragTarget
    }
    LaunchedEffect(dragSource) {
      if (dragSource < 0) return@LaunchedEffect
      while (isActive) {
        val info = queueListState.layoutInfo
        val scroll = when {
          dragY < info.viewportStartOffset + edgeScrollPx -> -edgeScrollPx / 7f
          dragY > info.viewportEndOffset - edgeScrollPx -> edgeScrollPx / 7f
          else -> 0f
        }
        if (scroll != 0f) {
          queueListState.scrollBy(scroll)
          updateDragTarget()
        }
        delay(16)
      }
    }
    LaunchedEffect(mediaPath, mediaTitle) {
      val currentIdx = queueItems.indexOfFirst { it.isPlaying }
      if (currentIdx >= 0) {
        queueListState.scrollToItem((currentIdx - 2).coerceAtLeast(0))
      }
    }

    ModalBottomSheet(
      onDismissRequest = { showQueueSheet = false },
      sheetState = queueSheetState,
      containerColor = surfaceColor.copy(alpha = 0.96f),
      contentColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .height(460.dp)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Playing Queue",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = if (queueItems.isNotEmpty()) "${queueItems.size} tracks · Hold & drag to reorder" else "Single track playing",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.65f),
              modifier = Modifier.padding(horizontal = 4.dp),
            )
          }
          val playingIdx = queueItems.indexOfFirst { it.isPlaying }
          val queueScope = rememberCoroutineScope()
          val playlistRepository = koinInject<app.marlboroadvance.mpvex.database.repository.PlaylistRepository>()
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (queueItems.isNotEmpty()) {
              TextButton(
                onClick = {
                  val snapshot = queueItems.map { it.uri.toString() to it.title }
                  queueScope.launch {
                    val plName = "Queue ${java.text.SimpleDateFormat("MMM d HH:mm", Locale.US).format(Date())}"
                    val id = playlistRepository.createPlaylist(plName)
                    playlistRepository.addItemsToPlaylist(id.toInt(), snapshot)
                    Toast.makeText(context, "Saved as \"$plName\"", Toast.LENGTH_SHORT).show()
                  }
                },
              ) {
                Text("Save", color = accentColor)
              }
            }
            if (playingIdx >= 0 && playingIdx < queueItems.lastIndex) {
              TextButton(
                onClick = {
                  viewModel.clearUpcomingPlaylist()
                  queueRefreshKey++
                },
              ) {
                Text("Clear", color = accentColor)
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (queueItems.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = mediaTitle,
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        } else {
          LazyColumn(
            state = queueListState,
            modifier = Modifier
              .weight(1f)
              .pointerInput(mediaPath, mediaTitle, queueRefreshKey) {
                detectDragGesturesAfterLongPress(
                  onDragStart = { point ->
                    val row = queueListState.layoutInfo.visibleItemsInfo.firstOrNull {
                      point.y >= it.offset && point.y < it.offset + it.size
                    }
                    if (row != null) {
                      dragSource = row.index
                      dragTarget = row.index
                      dragY = point.y
                      dragGrabOffset = point.y - row.offset
                    }
                  },
                  onDrag = { change, amount ->
                    if (dragSource >= 0) {
                      change.consume()
                      dragY += amount.y
                      updateDragTarget()
                    }
                  },
                  onDragEnd = {
                    val from = dragSource
                    val to = dragTarget
                    dragSource = -1
                    dragTarget = -1
                    reorderQueue(from, to)
                  },
                  onDragCancel = {
                    dragSource = -1
                    dragTarget = -1
                  },
                )
              },
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            itemsIndexed(queueItems, key = { idx, item -> "${item.uri}_$idx" }) { listPos, item ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .zIndex(if (listPos == dragSource) 1f else 0f)
                  .graphicsLayer {
                    if (listPos == dragSource) {
                      val rowOffset = queueListState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.index == listPos }?.offset
                      translationY = if (rowOffset != null) dragY - dragGrabOffset - rowOffset else 0f
                    } else {
                      translationY = 0f
                    }
                  }
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    when {
                      listPos == dragSource -> surfaceColor
                      dragSource >= 0 && listPos == dragTarget -> accentColor.copy(alpha = 0.25f)
                      item.isPlaying -> Color.White.copy(alpha = 0.14f)
                      else -> Color.Transparent
                    },
                  )
                  .clickable {
                    viewModel.playPlaylistItem(item.index)
                    showQueueSheet = false
                  }
                  .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = if (item.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                  contentDescription = null,
                  tint = if (item.isPlaying) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f),
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (item.isPlaying) FontWeight.Bold else FontWeight.Normal,
                    color = if (item.isPlaying) Color.White else Color.White.copy(alpha = 0.82f),
                  )
                  if (item.duration.isNotBlank()) {
                    Text(
                      text = item.duration,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.55f),
                    )
                  }
                }
                if (listPos > 0) {
                  IconButton(
                    onClick = {
                      reorderQueue(listPos, listPos - 1)
                    },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.KeyboardArrowUp,
                      contentDescription = "Move up",
                      tint = Color.White.copy(alpha = 0.7f),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                if (listPos < queueItems.lastIndex) {
                  IconButton(
                    onClick = {
                      reorderQueue(listPos, listPos + 1)
                    },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.KeyboardArrowDown,
                      contentDescription = "Move down",
                      tint = Color.White.copy(alpha = 0.7f),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                if (!item.isPlaying) {
                  IconButton(
                    onClick = {
                      viewModel.removePlaylistItem(item.index)
                      queueRefreshKey++
                    },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Remove from queue",
                      tint = Color.White.copy(alpha = 0.55f),
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}


// Strips common audio file extensions so song titles look crisp and clean in Now Playing.
private val audioExtensionSuffixRegex = Regex(
  """\.(mp3|m4a|flac|opus|ogg|wav|aac|wma|alac|mka|ape|wv|amr|aiff|aif)$""",
  RegexOption.IGNORE_CASE,
)

private fun cleanAudioDisplayTitle(rawTitle: String): String {
  val trimmed = rawTitle.trim()
  if (trimmed.isEmpty()) return "Audio Track"
  return trimmed.replace(audioExtensionSuffixRegex, "").ifBlank { trimmed }
}

@Composable
private fun MusicDockButton(
  icon: ImageVector,
  label: String,
  active: Boolean,
  accent: Color,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 7.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (active) accent else Color.White.copy(alpha = 0.82f),
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = label,
      fontSize = 10.sp,
      fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
      color = if (active) accent else Color.White.copy(alpha = 0.68f),
      maxLines = 1,
    )
  }
}

/** Match OrviTune's approved 1.2-second gather, directional skip, and group reveal. */
private data class TransportFrame(
  val x: Float = 0f,
  val y: Float = 0f,
  val alpha: Float = 1f,
  val scale: Float = 1f,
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

private fun Modifier.transportMotion(frame: TransportFrame) = graphicsLayer {
  translationX = frame.x
  translationY = frame.y
  alpha = frame.alpha
  scaleX = frame.scale
  scaleY = frame.scale
  clip = false
}

@Composable
private fun MusicTransportControls(
  paused: Boolean,
  accentColor: Color,
  onAccentColor: Color,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onPlayPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var direction by remember { mutableStateOf(0) }
  var sequence by remember { mutableStateOf(0L) }
  var startedSequence by remember { mutableStateOf(0L) }
  val progress = remember { Animatable(1f) }
  LaunchedEffect(sequence) {
    if (sequence != 0L) {
      progress.snapTo(0f)
      startedSequence = sequence
      progress.animateTo(1f, animationSpec = tween(1200, easing = LinearEasing))
    }
  }
  BoxWithConstraints(modifier = modifier.height(80.dp)) {
    val density = LocalDensity.current
    val distance = with(density) { (maxWidth / 3).toPx() }
    val dp = density.density
    val t = if (sequence != startedSequence) 0f else progress.value
    val previous = transportFrame(t, 0, direction, distance, dp)
    val play = transportFrame(t, 1, direction, distance, dp)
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
            .size(74.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = play.alpha > .6f, onClick = onPlayPause),
          shape = RoundedCornerShape(24.dp),
          color = accentColor,
          shadowElevation = 10.dp,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
              contentDescription = if (paused) "Play" else "Pause",
              tint = onAccentColor,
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
) {
  Surface(
    modifier = Modifier
      .widthIn(max = 500.dp)
      .clip(CircleShape),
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
      // format and route alternate every five seconds without affecting playback.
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
  Slider(
    value = value.coerceIn(range.start, range.endInclusive),
    onValueChange = onChange,
    valueRange = range,
    colors = SliderDefaults.colors(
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
  accentColor: Color = MusicTeal,
  mutedColor: Color = MusicMuted,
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
      tint = accentColor,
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
          color = mutedColor,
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

// Extract a cohesive ambient theme (background gradient, surface, accent) from the album artwork.
private fun extractMusicTheme(artwork: Bitmap?): MusicDynamicTheme = runCatching {
  if (artwork == null || artwork.width == 0 || artwork.height == 0) return@runCatching DefaultMusicTheme
  val grid = 24
  val hsv = FloatArray(3)
  val bins = FloatArray(12)

  var lowerR = 0L; var lowerG = 0L; var lowerB = 0L; var lowerCount = 0
  var allR = 0L; var allG = 0L; var allB = 0L; var allCount = 0

  for (gy in 0 until grid) {
    val py = (gy * artwork.height / grid).coerceIn(0, artwork.height - 1)
    for (gx in 0 until grid) {
      val px = (gx * artwork.width / grid).coerceIn(0, artwork.width - 1)
      val pixel = artwork.getPixel(px, py)
      val r = android.graphics.Color.red(pixel)
      val g = android.graphics.Color.green(pixel)
      val b = android.graphics.Color.blue(pixel)
      allR += r; allG += g; allB += b; allCount++
      if (gy >= (grid * 55) / 100) {
        lowerR += r; lowerG += g; lowerB += b; lowerCount++
      }
      android.graphics.Color.colorToHSV(pixel, hsv)
      if (hsv[1] > 0.16f && hsv[2] > 0.16f) {
        bins[(hsv[0] / 30f).toInt().coerceIn(0, 11)] += hsv[1] * hsv[2]
      }
    }
  }

  val midHsv = FloatArray(3)
  val lr = if (lowerCount > 0) (lowerR / lowerCount).toInt() else 21
  val lg = if (lowerCount > 0) (lowerG / lowerCount).toInt() else 30
  val lb = if (lowerCount > 0) (lowerB / lowerCount).toInt() else 29
  android.graphics.Color.RGBToHSV(lr, lg, lb, midHsv)
  midHsv[1] = midHsv[1].coerceIn(0.08f, 0.42f)
  midHsv[2] = midHsv[2].coerceIn(0.24f, 0.42f)
  val bgTop = Color(android.graphics.Color.HSVToColor(midHsv))

  val botHsv = FloatArray(3)
  val ar = if (allCount > 0) (allR / allCount).toInt() else 15
  val ag = if (allCount > 0) (allG / allCount).toInt() else 21
  val ab = if (allCount > 0) (allB / allCount).toInt() else 20
  android.graphics.Color.RGBToHSV(ar, ag, ab, botHsv)
  botHsv[1] = botHsv[1].coerceIn(0.10f, 0.48f)
  botHsv[2] = botHsv[2].coerceIn(0.12f, 0.22f)
  val bgBottom = Color(android.graphics.Color.HSVToColor(botHsv))

  val topBin = bins.indices.maxByOrNull { bins[it] } ?: 0
  val accent = if (bins[topBin] < 6f) {
    Color(android.graphics.Color.HSVToColor(floatArrayOf(midHsv[0], 0.35f, 0.92f)))
  } else {
    Color(android.graphics.Color.HSVToColor(floatArrayOf(topBin * 30f + 15f, 0.62f, 0.96f)))
  }
  val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0E1312) else Color.White
  val surface = lerp(bgBottom, Color.White, 0.08f).copy(alpha = 0.80f)
  val border = lerp(accent, Color.White, 0.38f).copy(alpha = 0.24f)
  val muted = lerp(Color.White, accent, 0.16f).copy(alpha = 0.76f)

  MusicDynamicTheme(
    bgTop = bgTop,
    bgBottom = bgBottom,
    surface = surface,
    border = border,
    accent = accent,
    onAccent = onAccent,
    muted = muted,
  )
}.getOrDefault(DefaultMusicTheme)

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

// Bounded process cache: revisiting tracks does not repeatedly decode large covers.
private val musicArtworkCache = object : LruCache<String, AudioMetadataInfo>(32 * 1024 * 1024) {
  override fun sizeOf(key: String, value: AudioMetadataInfo): Int =
    (value.artwork?.allocationByteCount ?: 0) + 256
}

private fun isLocalArtworkSource(source: String): Boolean =
  source.startsWith("/") || source.startsWith("content://", ignoreCase = true) ||
    source.startsWith("file://", ignoreCase = true)

internal fun loadSessionArtwork(context: Context, source: String): Bitmap? =
  loadAndCacheAudioMetadata(context, source).artwork

private fun loadAndCacheAudioMetadata(context: Context, source: String): AudioMetadataInfo {
  musicArtworkCache.get(source)?.let { return it }
  val result = extractAudioMetadata(context, source)
  // Do not permanently cache a failed cover lookup.
  if (result.artwork != null) musicArtworkCache.put(source, result)
  return result
}

private const val MaxArtworkDimension = 1536

private fun artworkSampleSize(width: Int, height: Int): Int {
  var sample = 1
  while (maxOf(width, height) / sample > MaxArtworkDimension) sample *= 2
  return sample
}

private fun decodeEmbeddedArtwork(bytes: ByteArray): Bitmap? {
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
  val options = BitmapFactory.Options().apply {
    inSampleSize = artworkSampleSize(bounds.outWidth, bounds.outHeight)
    inPreferredConfig = Bitmap.Config.ARGB_8888
  }
  return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

private fun decodeCoverFile(file: File): Bitmap? {
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeFile(file.absolutePath, bounds)
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
  return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply {
    inSampleSize = artworkSampleSize(bounds.outWidth, bounds.outHeight)
    inPreferredConfig = Bitmap.Config.ARGB_8888
  })
}

private fun extractAudioMetadata(context: Context, source: String): AudioMetadataInfo {
  if (!isLocalArtworkSource(source)) return AudioMetadataInfo()
  val uri = Uri.parse(source)
  val isContent = uri.scheme == "content"
  val filePath = when {
    uri.scheme == "file" -> uri.path
    source.startsWith("/") -> source
    else -> null
  }
  var artist: String? = null
  var album: String? = null
  var artwork: Bitmap? = null
  val retriever = MediaMetadataRetriever()
  try {
    if (isContent) {
      retriever.setDataSource(context, uri)
    } else if (filePath != null) {
      retriever.setDataSource(filePath)
    }
    artist = runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) }.getOrNull()
    album = runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) }.getOrNull()
    artwork = runCatching { retriever.embeddedPicture?.let(::decodeEmbeddedArtwork) }.getOrNull()
  } catch (_: Exception) {
    // The MediaStore/sidecar fallback below can still recover an image.
  } finally {
    runCatching { retriever.release() }
  }

  if (isContent) {
    // Some providers supply album art and tags separately from embedded metadata.
    if (artist == null || album == null) {
      runCatching {
        context.contentResolver.query(
          uri, arrayOf(MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM),
          null, null, null,
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            if (artist == null) artist = cursor.getString(0)
            if (album == null) album = cursor.getString(1)
          }
        }
      }
    }
    if (artwork == null && Build.VERSION.SDK_INT >= 29) {
      artwork = runCatching {
        context.contentResolver.loadThumbnail(uri, AndroidSize(MaxArtworkDimension, MaxArtworkDimension), null)
          .let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
      }.getOrNull()
    }
  }

  if (artwork == null && filePath != null && !filePath.startsWith("/proc/")) {
    // Common companion covers for songs without embedded pictures.
    val file = File(filePath)
    val directory = file.parentFile
    if (directory != null) {
      val names = listOf(
        "${file.nameWithoutExtension}.jpg", "${file.nameWithoutExtension}.png",
        "cover.jpg", "cover.jpeg", "cover.png", "folder.jpg", "folder.png", "front.jpg",
      )
      for (name in names) {
        val cover = File(directory, name)
        if (!cover.isFile) continue
        artwork = runCatching { decodeCoverFile(cover) }.getOrNull()
        if (artwork != null) break
      }
    }
  }
  return AudioMetadataInfo(artist = artist, album = album, artwork = artwork)
}
