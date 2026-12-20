package app.marlboroadvance.mpvex.utils.media

import java.net.URLEncoder

object SubtitleSearchHelper {
  private val extensionRegex = Regex("""\.(mkv|mp4|avi|mov|wmv|flv|webm|m4v|ts|mpg|mpeg)$""", RegexOption.IGNORE_CASE)
  private val bracketTagRegex = Regex("""\[[^\]]*]""")
  private val noiseTagRegex = Regex(
    """\b(2160p|1080p|720p|480p|4k|uhd|hdr10\+|hdr10|hdr|dv|dovi|web-?dl|webrip|bluray|blu-ray|bdrip|brrip|hdrip|dvdrip|hdtv|x264|x265|h\.?264|h\.?265|hevc|av1|aac|ac3|eac3|dts|ddp?\d\.\d|truehd|atmos|10bit|8bit|remux|proper|repack|extended|uncut|unrated|dual[ ._-]?audio|multi|sub|esub|hc|yts|rarbg|yify|evo|amzn|nf|dsnp|hmax|atvp)\b""",
    RegexOption.IGNORE_CASE,
  )
  private val separatorRegex = Regex("""[._\-]+""")
  private val multiSpaceRegex = Regex("""\s{2,}""")

  fun cleanTitleForSearch(rawTitle: String?): String {
    if (rawTitle.isNullOrBlank()) return ""
    var cleaned = rawTitle.trim()
    cleaned = extensionRegex.replace(cleaned, "")
    cleaned = bracketTagRegex.replace(cleaned, " ")
    cleaned = separatorRegex.replace(cleaned, " ")
    cleaned = noiseTagRegex.replace(cleaned, " ")
    cleaned = multiSpaceRegex.replace(cleaned, " ").trim()
    return cleaned.ifBlank { rawTitle.trim().substringBeforeLast('.') }
  }

  fun buildOpenSubtitlesUrl(rawTitle: String?): String {
    val query = cleanTitleForSearch(rawTitle)
    val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
    return "https://www.opensubtitles.com/en/search-all/q-$encoded/hearing_impaired-exclude/machine_translated-exclude/trusted_sources-include"
  }

  fun buildSubDlUrl(rawTitle: String?): String {
    val query = cleanTitleForSearch(rawTitle)
    val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
    return "https://subdl.com/search?query=$encoded"
  }
}
