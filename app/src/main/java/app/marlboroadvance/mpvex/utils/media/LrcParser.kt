package app.marlboroadvance.mpvex.utils.media

import java.io.File
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class LrcLine(
  val timestampSec: Float,
  val text: String,
)

object LrcParser {
  private val timestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

  fun findMatchingLrcFile(mediaPath: String?): File? {
    if (mediaPath.isNullOrBlank()) return null
    if (mediaPath.startsWith("content://") || mediaPath.startsWith("http")) return null
    return runCatching {
      val cleanPath = mediaPath.removePrefix("file://")
      val mediaFile = File(cleanPath)
      val parent = mediaFile.parentFile ?: return null
      if (!parent.exists() || !parent.isDirectory) return null
      val baseName = mediaFile.nameWithoutExtension
      val direct = File(parent, "$baseName.lrc")
      if (direct.isFile) return direct
      parent.listFiles()?.firstOrNull { file ->
        file.isFile &&
          file.extension.equals("lrc", ignoreCase = true) &&
          file.nameWithoutExtension.equals(baseName, ignoreCase = true)
      }
    }.getOrNull()
  }

  fun parse(content: String): List<LrcLine> {
    val lines = mutableListOf<LrcLine>()
    content.lineSequence().forEach { rawLine ->
      val matches = timestampRegex.findAll(rawLine).toList()
      if (matches.isEmpty()) return@forEach
      val lyricText = rawLine.replace(timestampRegex, "").trim()
      if (lyricText.isEmpty()) return@forEach
      matches.forEach { match ->
        val minutes = match.groupValues[1].toIntOrNull() ?: return@forEach
        val seconds = match.groupValues[2].toIntOrNull() ?: return@forEach
        val fracRaw = match.groupValues[3]
        val fracSec = when (fracRaw.length) {
          0 -> 0f
          1 -> (fracRaw.toIntOrNull() ?: 0) / 10f
          2 -> (fracRaw.toIntOrNull() ?: 0) / 100f
          else -> (fracRaw.take(3).toIntOrNull() ?: 0) / 1000f
        }
        lines.add(LrcLine(minutes * 60f + seconds + fracSec, lyricText))
      }
    }
    return lines.sortedBy { it.timestampSec }
  }

  fun loadForMedia(context: Context, source: String?, fallbackPath: String? = null): List<LrcLine> {
    val direct = loadForMedia(fallbackPath)
    if (direct.isNotEmpty()) return direct
    if (source.isNullOrBlank()) return emptyList()
    if (!source.startsWith("content://")) return loadForMedia(source)
    // MediaStore's original path resolves sidecar LRC files for content URIs.
    val path = runCatching {
      context.contentResolver.query(Uri.parse(source), arrayOf(MediaStore.MediaColumns.DATA),
        null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      }
    }.getOrNull()
    return loadForMedia(path)
  }

  fun loadForMedia(mediaPath: String?): List<LrcLine> {
    val file = findMatchingLrcFile(mediaPath) ?: return emptyList()
    return runCatching {
      parse(file.readText(Charsets.UTF_8))
    }.getOrDefault(emptyList())
  }
}
