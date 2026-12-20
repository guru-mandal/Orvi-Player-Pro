package app.marlboroadvance.mpvex.ui.player

import app.marlboroadvance.mpvex.utils.storage.FileTypeUtils
import java.util.Locale

/** Shared playback decisions for the lifecycle and player overlays. */
internal object PlaybackPolicy {
  private val networkSchemes = setOf(
    "http", "https", "rtmp", "rtmps", "rtp", "rtsp", "rtsps",
    "mms", "mmst", "mmsh", "tcp", "udp", "ftp", "ftps", "sftp",
    "smb", "webdav", "webdavs", "dav", "davs", "srt", "rist", "icy",
  )

  fun isNetworkSource(source: String?): Boolean =
    source?.substringBefore(':', "")?.lowercase(Locale.ROOT)?.let { it in networkSchemes } == true

  fun isMusic(launchSource: String?, mimeType: String?, source: String?, title: String?): Boolean =
    launchSource == "audio_library" ||
      mimeType?.startsWith("audio/", ignoreCase = true) == true ||
      listOfNotNull(source, title).any { name ->
        val extension = name.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
        FileTypeUtils.isAudioExtension(extension)
      }

  fun shouldPauseOnBackground(
    isMusic: Boolean,
    automaticBackground: Boolean,
    manualBackground: Boolean,
    userFinishing: Boolean,
  ): Boolean = !manualBackground && (userFinishing || (!isMusic && !automaticBackground))
}
