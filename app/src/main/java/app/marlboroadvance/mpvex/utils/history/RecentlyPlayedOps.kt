package app.marlboroadvance.mpvex.utils.history

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import app.marlboroadvance.mpvex.database.entities.RecentlyPlayedEntity
import app.marlboroadvance.mpvex.domain.recentlyplayed.repository.RecentlyPlayedRepository
import app.marlboroadvance.mpvex.preferences.AdvancedPreferences
import app.marlboroadvance.mpvex.utils.storage.FileTypeUtils
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import org.koin.java.KoinJavaComponent.inject

object RecentlyPlayedOps {
  private val repository: RecentlyPlayedRepository by inject(RecentlyPlayedRepository::class.java)
  private val preferences: AdvancedPreferences by inject(AdvancedPreferences::class.java)

  suspend fun addRecentlyPlayed(
    filePath: String,
    fileName: String,
    videoTitle: String? = null,
    duration: Long = 0,
    fileSize: Long = 0,
    width: Int = 0,
    height: Int = 0,
    launchSource: String? = null,
    playlistId: Int? = null,
  ) {
    // Check if recently played feature is enabled
    if (!preferences.enableRecentlyPlayed.get()) return

    val uri = Uri.parse(filePath)

    if (uri.scheme in listOf("smb", "ftp", "ftps", "webdav", "webdavs")) return
    if (uri.host?.lowercase() in listOf("127.0.0.1", "localhost", "0.0.0.0")) return

    repository.addRecentlyPlayed(
      filePath,
      fileName,
      videoTitle,
      duration,
      fileSize,
      width,
      height,
      launchSource,
      playlistId,
    )
  }

  suspend fun clearAll() {
    repository.clearAll()
  }

  suspend fun updateVideoTitle(
    filePath: String,
    videoTitle: String,
  ) {
    repository.updateVideoTitle(filePath, videoTitle)
  }

  suspend fun updateVideoMetadata(
    filePath: String,
    videoTitle: String?,
    duration: Long,
    fileSize: Long,
    width: Int,
    height: Int,
  ) {
    repository.updateVideoMetadata(filePath, videoTitle, duration, fileSize, width, height)
  }

  suspend fun getLastPlayed(): String? {
    return withContext(Dispatchers.IO) {
      val recent = kotlin.runCatching { repository.getRecentlyPlayed(limit = 50) }.getOrDefault(emptyList())
      for (entity in recent) {
        val path = entity.filePath
        if (isNonFileUri(path)) {
          return@withContext path
        }
        if (fileExists(path)) {
          return@withContext path
        } else {
          kotlin.runCatching { repository.deleteByFilePath(path) }
        }
      }
      null
    }
  }

  /**
   * Returns true when a recently-played entry is an audio/music track rather than a video.
   * Used to keep music playback out of the Continue Watching card and video highlight.
   */
  internal fun isAudioEntry(
    filePath: String,
    fileName: String,
    launchSource: String? = null,
  ): Boolean {
    val src = launchSource?.trim()?.lowercase(Locale.ROOT)
    if (src == "audio_library" || src == "music" || src == "audio") return true
    if (filePath.contains("/audio/media/", ignoreCase = true)) return true
    val cleanPath = filePath.substringBefore('?').substringBefore('#')
    val pathExt = cleanPath.substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
    val nameExt = fileName.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase(Locale.ROOT)
    return FileTypeUtils.isAudioExtension(pathExt) || FileTypeUtils.isAudioExtension(nameExt)
  }

  // Unknown legacy entries with no video metadata are not eligible for Continue Watching.
  internal fun isVideoEntry(entity: RecentlyPlayedEntity): Boolean {
    if (isAudioEntry(entity.filePath, entity.fileName, entity.launchSource)) return false
    val names = listOfNotNull(entity.filePath, entity.fileName, entity.videoTitle)
    if (names.any { isAudioEntry(it, it, null) }) return false
    return entity.width > 0 && entity.height > 0 || names.any { name ->
      val extension = name.substringBefore('?').substringBefore('#').substringAfterLast('.', "")
      FileTypeUtils.isVideoExtension(extension)
    } || entity.filePath.contains("/video/media/", ignoreCase = true)
  }

  suspend fun getLastPlayedEntity(): RecentlyPlayedEntity? = getLastPlayedVideoEntity()

  suspend fun getLastPlayedVideoEntity(context: Context? = null): RecentlyPlayedEntity? {
    return withContext(Dispatchers.IO) {
      val recent = kotlin.runCatching { repository.getRecentlyPlayed(limit = 50) }.getOrDefault(emptyList())
      for (entity in recent) {
        if (!isVideoEntry(entity)) continue
        val path = entity.filePath
        if (context != null && path.startsWith("content://", ignoreCase = true)) {
          val mime = runCatching { context.contentResolver.getType(Uri.parse(path)) }.getOrNull()
          if (mime?.startsWith("audio/", ignoreCase = true) == true) continue
        }
        if (isNonFileUri(path)) {
          return@withContext entity
        }
        if (fileExists(path)) {
          return@withContext entity
        } else {
          kotlin.runCatching { repository.deleteByFilePath(path) }
        }
      }
      null
    }
  }

  suspend fun hasRecentlyPlayed(): Boolean = withContext(Dispatchers.IO) {
    if (!preferences.enableRecentlyPlayed.get()) return@withContext false
    getLastPlayed() != null
  }
  suspend fun getRecentlyPlayed(limit: Int = 50): List<RecentlyPlayedEntity> {
    return repository.getRecentlyPlayed(limit)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  fun observeLastPlayedPath(): Flow<String?> =
    repository
      .observeLastPlayedForHighlight()
      .mapLatest { entity ->
        if (entity != null && isVideoEntry(entity) && fileExists(entity.filePath)) {
          entity.filePath
        } else {
          getLastPlayedVideoEntity()?.filePath
        }
      }.distinctUntilChanged()
      .flowOn(Dispatchers.IO)

  suspend fun onVideoDeleted(filePath: String) {
    if (filePath.isBlank()) return
    withContext(Dispatchers.IO) {
      kotlin.runCatching { repository.deleteByFilePath(filePath) }
    }
  }

  suspend fun onVideoRenamed(
    oldPath: String,
    newPath: String,
  ) {
    if (oldPath.isBlank() || newPath.isBlank()) return

    val newFileName = java.io.File(newPath).name
    kotlin
      .runCatching {
        repository.updateFilePath(oldPath, newPath, newFileName)
        android.util.Log.d("RecentlyPlayedOps", "Updated history: $oldPath -> $newPath")
      }.onFailure { e ->
        android.util.Log.w("RecentlyPlayedOps", "Failed to update history path: ${e.message}")
      }
  }

  @SuppressLint("UseKtx")
  private fun fileExists(path: String): Boolean =
    kotlin.runCatching {
      // For file paths, don't use Uri.parse as it treats # as fragment separator
      // Instead, check if it looks like a file path directly
      if (path.startsWith("/") || path.startsWith("file://")) {
        // It's a local file path - use it directly
        val filePath = if (path.startsWith("file://")) {
          path.removePrefix("file://")
        } else {
          path
        }
        java.io.File(filePath).exists()
      } else {
        // It's likely a network URI - parse it normally
        val uri = Uri.parse(path)
        val scheme = uri.scheme
        if (scheme == null || scheme.equals("file", ignoreCase = true)) {
          java.io.File(path).exists()
        } else {
          true
        }
      }
    }.getOrDefault(false)

  @SuppressLint("UseKtx")
  private fun isNonFileUri(path: String): Boolean =
    kotlin.runCatching {
      // For file paths starting with / or file://, don't parse as URI
      if (path.startsWith("/") || path.startsWith("file://")) {
        false
      } else {
        // For other paths, check if they have a non-file scheme
        val scheme = Uri.parse(path).scheme
        scheme != null && !scheme.equals("file", ignoreCase = true)
      }
    }.getOrDefault(false)
}
