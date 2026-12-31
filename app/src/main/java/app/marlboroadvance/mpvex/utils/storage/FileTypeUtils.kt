package app.marlboroadvance.mpvex.utils.storage

import java.io.File
import java.util.Locale

/**
 * File Type Utilities
 * Handles video file detection and MIME type resolution.
 */
object FileTypeUtils {

  val VIDEO_EXTENSIONS: Set<String> = setOf(
    "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "3gp", "3g2",
    "mpg", "mpeg", "m2v", "ogv", "ts", "mts", "m2ts", "vob", "divx", "xvid",
    "f4v", "rm", "rmvb", "asf"
  )

  val AUDIO_EXTENSIONS: Set<String> = setOf(
    "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav", "wma",
    "alac", "ape", "dsf", "dff", "aiff", "mka", "aif", "aifc", "oga", "m4b",
    "amr", "ac3", "eac3", "mp2", "caf", "au", "mid", "midi"
  )

  val SUBTITLE_EXTENSIONS: List<String> = listOf(
    "srt", "ass", "ssa", "vtt", "sub", "idx", "sup", "smi", "ttml"
  )

  /**
   * Checks if a file is a video based on extension
   */
  fun isVideoFile(file: File): Boolean {
    val extension = file.extension.lowercase(Locale.getDefault())
    return VIDEO_EXTENSIONS.contains(extension)
  }

  /**
   * Checks if an extension represents a video file
   */
  fun isVideoExtension(extension: String): Boolean {
    return VIDEO_EXTENSIONS.contains(extension.lowercase(Locale.getDefault()))
  }

  /**
   * Checks if an extension represents an audio file
   */
  fun isAudioExtension(extension: String): Boolean {
    return AUDIO_EXTENSIONS.contains(extension.lowercase(Locale.getDefault()))
  }

  /**
   * Gets MIME type for video or audio files, or null for unsupported extensions.
   */
  fun getMediaMimeTypeFromExtension(extension: String): String? =
    when (extension.lowercase(Locale.getDefault())) {
      "mp4", "m4v" -> "video/mp4"
      "mkv" -> "video/x-matroska"
      "avi", "divx", "xvid" -> "video/x-msvideo"
      "mov" -> "video/quicktime"
      "webm" -> "video/webm"
      "flv", "f4v" -> "video/x-flv"
      "wmv" -> "video/x-ms-wmv"
      "asf" -> "video/x-ms-asf"
      "3gp" -> "video/3gpp"
      "3g2" -> "video/3gpp2"
      "mpg", "mpeg", "m2v" -> "video/mpeg"
      "ogv" -> "video/ogg"
      "ts", "mts", "m2ts" -> "video/mp2t"
      "vob" -> "video/dvd"
      "rm", "rmvb" -> "application/vnd.rn-realmedia"
      "mp3" -> "audio/mpeg"
      "flac" -> "audio/flac"
      "m4a", "alac" -> "audio/mp4"
      "aac" -> "audio/aac"
      "ogg" -> "audio/ogg"
      "opus" -> "audio/opus"
      "wav" -> "audio/wav"
      "wma" -> "audio/x-ms-wma"
      "ape" -> "audio/x-ape"
      "dsf", "dff" -> "audio/dsd"
      "aiff" -> "audio/aiff"
      "mka" -> "audio/x-matroska"
      "aif", "aifc" -> "audio/aiff"
      "oga" -> "audio/ogg"
      "m4b" -> "audio/mp4"
      "amr" -> "audio/amr"
      "ac3" -> "audio/ac3"
      "eac3" -> "audio/eac3"
      "mp2" -> "audio/mpeg"
      "caf" -> "audio/x-caf"
      "au" -> "audio/basic"
      "mid", "midi" -> "audio/midi"
      else -> null
    }

  /**
   * Gets MIME type from file extension
   */
  fun getMimeTypeFromExtension(extension: String): String =
    getMediaMimeTypeFromExtension(extension) ?: "video/*"
}
