package app.marlboroadvance.mpvex.utils.media

/**
 * Lightweight parsers for non-M3U playlist formats: .pls, .xspf, and .cue.
 */
object ExtendedPlaylistParser {
  fun parsePls(content: String, playlistName: String = "PLS Playlist"): M3UParseResult {
    val files = mutableMapOf<Int, String>()
    val titles = mutableMapOf<Int, String>()
    val lengths = mutableMapOf<Int, Int>()
    val fileRegex = Regex("""^File(\d+)=(.+)$""", RegexOption.IGNORE_CASE)
    val titleRegex = Regex("""^Title(\d+)=(.+)$""", RegexOption.IGNORE_CASE)
    val lengthRegex = Regex("""^Length(\d+)=(-?\d+)$""", RegexOption.IGNORE_CASE)

    content.lineSequence().map { it.trim() }.forEach { line ->
      fileRegex.matchEntire(line)?.let { m ->
        files[m.groupValues[1].toInt()] = m.groupValues[2].trim()
      }
      titleRegex.matchEntire(line)?.let { m ->
        titles[m.groupValues[1].toInt()] = m.groupValues[2].trim()
      }
      lengthRegex.matchEntire(line)?.let { m ->
        lengths[m.groupValues[1].toInt()] = m.groupValues[2].toIntOrNull() ?: -1
      }
    }

    val items = files.entries.sortedBy { it.key }.mapNotNull { (idx, url) ->
      if (url.isBlank()) null else M3UPlaylistItem(
        url = url,
        title = titles[idx] ?: url.substringAfterLast('/').ifBlank { "Item $idx" },
        duration = lengths[idx] ?: -1,
      )
    }
    return if (items.isEmpty()) {
      M3UParseResult.Error("No valid entries found in PLS playlist")
    } else {
      M3UParseResult.Success(playlistName, items)
    }
  }

  fun parseXspf(content: String, playlistName: String = "XSPF Playlist"): M3UParseResult {
    val trackRegex = Regex("""<track\b[^>]*>(.*?)</track>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val locRegex = Regex("""<location\b[^>]*>(.*?)</location>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val titleRegex = Regex("""<title\b[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val durRegex = Regex("""<duration\b[^>]*>(\d+)</duration>""", RegexOption.IGNORE_CASE)

    val items = trackRegex.findAll(content).mapNotNull { match ->
      val body = match.groupValues[1]
      val url = locRegex.find(body)?.groupValues?.get(1)?.trim()?.unescapeXml() ?: return@mapNotNull null
      if (url.isBlank()) return@mapNotNull null
      val title = titleRegex.find(body)?.groupValues?.get(1)?.trim()?.unescapeXml()
      val durationMs = durRegex.find(body)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
      M3UPlaylistItem(
        url = url,
        title = title?.ifBlank { null } ?: url.substringAfterLast('/').ifBlank { "Track" },
        duration = if (durationMs > 0) (durationMs / 1000L).toInt() else -1,
      )
    }.toList()

    return if (items.isEmpty()) {
      M3UParseResult.Error("No valid tracks found in XSPF playlist")
    } else {
      M3UParseResult.Success(playlistName, items)
    }
  }

  fun parseCue(content: String, playlistName: String = "CUE Sheet"): M3UParseResult {
    val fileRegex = Regex("""^FILE\s+"([^"]+)"(?:\s+\S+)?$""", RegexOption.IGNORE_CASE)
    val trackRegex = Regex("""^TRACK\s+(\d+)\s+""", RegexOption.IGNORE_CASE)
    val titleRegex = Regex("""^TITLE\s+"([^"]+)"$""", RegexOption.IGNORE_CASE)
    val performerRegex = Regex("""^PERFORMER\s+"([^"]+)"$""", RegexOption.IGNORE_CASE)

    var currentFile: String? = null
    var currentTrackTitle: String? = null
    var currentPerformer: String? = null
    var inTrack = false
    val items = mutableListOf<M3UPlaylistItem>()

    fun flushTrack() {
      val file = currentFile ?: return
      if (!inTrack) return
      val display = listOfNotNull(currentPerformer, currentTrackTitle)
        .filter { it.isNotBlank() }
        .joinToString(" - ")
        .ifBlank { file.substringAfterLast('/') }
      items.add(M3UPlaylistItem(url = file, title = display))
      currentTrackTitle = null
      currentPerformer = null
    }

    content.lineSequence().map { it.trim() }.forEach { line ->
      fileRegex.matchEntire(line)?.let {
        flushTrack()
        inTrack = false
        currentFile = it.groupValues[1].trim()
      }
      trackRegex.find(line)?.let {
        flushTrack()
        inTrack = true
      }
      titleRegex.matchEntire(line)?.let {
        if (inTrack) currentTrackTitle = it.groupValues[1].trim()
      }
      performerRegex.matchEntire(line)?.let {
        if (inTrack) currentPerformer = it.groupValues[1].trim()
      }
    }
    flushTrack()

    return if (items.isEmpty()) {
      M3UParseResult.Error("No valid tracks found in CUE sheet")
    } else {
      M3UParseResult.Success(playlistName, items)
    }
  }

  private fun String.unescapeXml(): String = this
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&apos;", "'")
}
