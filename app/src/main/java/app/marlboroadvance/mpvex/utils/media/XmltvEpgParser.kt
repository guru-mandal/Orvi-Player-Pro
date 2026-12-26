package app.marlboroadvance.mpvex.utils.media

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class EpgProgramme(
  val channelId: String,
  val title: String,
  val startEpochMs: Long,
  val stopEpochMs: Long,
)

/**
 * Lightweight XMLTV EPG parser (no external XML library required).
 */
object XmltvEpgParser {
  private val programmeRegex = Regex(
    """<programme\b([^>]*)>(.*?)</programme>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
  )
  private val titleRegex = Regex(
    """<title\b[^>]*>(.*?)</title>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
  )

  fun parse(xmlContent: String): List<EpgProgramme> {
    if (xmlContent.isBlank()) return emptyList()
    return programmeRegex.findAll(xmlContent).mapNotNull { match ->
      val attrs = match.groupValues[1]
      fun attr(name: String): String? = Regex("""\b${name}\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        .find(attrs)?.groupValues?.get(1)
      val startMs = attr("start")?.let(::parseXmltvTime) ?: return@mapNotNull null
      val stopMs = attr("stop")?.let(::parseXmltvTime) ?: return@mapNotNull null
      val channelId = attr("channel").orEmpty().trim()
      val title = titleRegex.find(match.groupValues[2])?.groupValues?.get(1)?.trim()
        ?.replace("&amp;", "&")
        ?.replace("&lt;", "<")
        ?.replace("&gt;", ">")
        ?.replace("&quot;", "\"")
        ?.replace("&apos;", "'")
        ?: return@mapNotNull null
      if (channelId.isEmpty() || title.isEmpty()) return@mapNotNull null
      EpgProgramme(channelId = channelId, title = title, startEpochMs = startMs, stopEpochMs = stopMs)
    }.toList()
  }

  fun findCurrentProgramme(
    programmes: List<EpgProgramme>,
    channelId: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): EpgProgramme? =
    programmes.firstOrNull {
      it.channelId.equals(channelId, ignoreCase = true) &&
        nowEpochMs >= it.startEpochMs &&
        nowEpochMs < it.stopEpochMs
    }

  internal fun parseXmltvTime(raw: String): Long? {
    val trimmed = raw.trim()
    val withTz = Regex("""^(\d{14})\s*([+-]\d{4})$""").matchEntire(trimmed)
    return runCatching {
      if (withTz != null) {
        val fmt = SimpleDateFormat("yyyyMMddHHmmssZ", Locale.US)
        fmt.parse(withTz.groupValues[1] + withTz.groupValues[2])?.time
      } else {
        val digits = trimmed.take(14)
        if (digits.length < 14) return null
        val fmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        fmt.parse(digits)?.time
      }
    }.getOrNull()
  }
}
