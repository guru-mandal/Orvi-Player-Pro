package app.marlboroadvance.mpvex.ui.browser.cards

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.database.entities.RecentlyPlayedEntity
import app.marlboroadvance.mpvex.domain.playbackstate.repository.PlaybackStateRepository
import app.marlboroadvance.mpvex.utils.history.RecentlyPlayedOps
import app.marlboroadvance.mpvex.utils.media.MediaIdentifier
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.io.File

@Composable
fun ContinueWatchingHeroCard(
  refreshKey: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val playbackStateRepository = koinInject<PlaybackStateRepository>()

  var lastItem by remember { mutableStateOf<RecentlyPlayedEntity?>(null) }
  var progress by remember { mutableFloatStateOf(0f) }
  var remainingLabel by remember { mutableStateOf<String?>(null) }
  var thumbnail by remember { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(refreshKey) {
    val loaded = withContext(Dispatchers.IO) {
      val entity = RecentlyPlayedOps.getLastPlayedVideoEntity(context) ?: return@withContext null
      val isLocal = !entity.filePath.contains("://") || entity.filePath.startsWith("file://")
      if (isLocal) {
        val cleanPath = entity.filePath.removePrefix("file://")
        if (!File(cleanPath).exists()) return@withContext null
      }
      val mime = runCatching { context.contentResolver.getType(Uri.parse(entity.filePath)) }.getOrNull()
      if (mime?.startsWith("audio/", ignoreCase = true) == true || !RecentlyPlayedOps.isVideoEntry(entity)) {
        return@withContext null
      }

      val state = playbackStateRepository.getVideoDataByTitle(
        MediaIdentifier.forLocalPath(entity.filePath),
      )
      val totalSec = if (entity.duration > 0L) {
        (entity.duration / 1000L).toFloat()
      } else if (state != null) {
        (state.lastPosition + state.timeRemaining).toFloat()
      } else {
        0f
      }
      val posSec = (state?.lastPosition ?: 0).toFloat()
      val pct = if (totalSec > 0f && posSec > 0f) (posSec / totalSec).coerceIn(0f, 1f) else 0f
      val remSec = if (state != null && state.timeRemaining > 0) {
        state.timeRemaining
      } else if (totalSec > posSec) {
        (totalSec - posSec).toInt()
      } else {
        0
      }
      val remText = when {
        remSec >= 3600 -> "${remSec / 3600}h ${(remSec % 3600) / 60}m left"
        remSec >= 60 -> "${remSec / 60}m left"
        remSec > 0 -> "${remSec}s left"
        else -> null
      }
      val bmp = loadHeroThumbnail(context, entity.filePath, posSec.toLong())
      Triple(entity, pct to remText, bmp)
    }

    if (loaded != null) {
      lastItem = loaded.first
      progress = loaded.second.first
      remainingLabel = loaded.second.second
      thumbnail = loaded.third
    } else {
      lastItem = null
    }
  }

  val item = lastItem ?: return

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .height(172.dp)
      .clip(RoundedCornerShape(24.dp))
      .clickable {
        MediaUtils.playFile(item.filePath, context, "recently_played_button")
      },
    shape = RoundedCornerShape(24.dp),
    color = Color(0xFF0D1424),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    shadowElevation = 8.dp,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      thumbnail?.let { bmp ->
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } ?: Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF0C2A45), Color(0xFF1E224A), Color(0xFF090E1A)),
            ),
          ),
      )

      // Cinematic dark gradient scrim for crisp legibility
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.15f),
              0.45f to Color.Black.copy(alpha = 0.42f),
              1.0f to Color(0xFF060A14).copy(alpha = 0.92f),
            ),
          ),
      )

      // Top label pill
      Surface(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(14.dp),
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.48f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
      ) {
        Text(
          text = "CONTINUE WATCHING",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF38BDF8),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }

      // Bottom title + remaining time + play button + progress bar
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            remainingLabel?.let { rem ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = rem,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
              text = item.videoTitle?.takeIf { it.isNotBlank() } ?: item.fileName.substringBeforeLast('.'),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Resume",
                tint = Color(0xFF060A14),
                modifier = Modifier.size(28.dp),
              )
            }
          }
        }

        if (progress > 0f) {
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { progress },
            color = Color(0xFF38BDF8),
            trackColor = Color.White.copy(alpha = 0.24f),
            strokeCap = StrokeCap.Round,
            modifier = Modifier
              .fillMaxWidth()
              .height(4.dp)
              .clip(RoundedCornerShape(50)),
          )
        }
      }
    }
  }
}

private fun loadHeroThumbnail(context: Context, path: String, positionSeconds: Long): Bitmap? {
  val isNetwork = listOf("http://", "https://", "rtsp://", "rtmp://", "smb://", "ftp://", "dav://", "davs://")
    .any { path.startsWith(it, ignoreCase = true) }
  if (isNetwork) return null

  val retriever = MediaMetadataRetriever()
  return try {
    if (path.startsWith("content://", ignoreCase = true)) {
      retriever.setDataSource(context, Uri.parse(path))
    } else {
      retriever.setDataSource(path.removePrefix("file://"))
    }
    val timeUs = (positionSeconds.coerceAtLeast(3L)) * 1_000_000L
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 640, 360)
    } else {
      retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    }
  } catch (_: Exception) {
    null
  } finally {
    runCatching { retriever.release() }
  }
}
