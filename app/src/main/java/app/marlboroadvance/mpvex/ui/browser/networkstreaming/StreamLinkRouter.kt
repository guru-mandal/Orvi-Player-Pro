package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import app.marlboroadvance.mpvex.utils.storage.FileTypeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.util.Locale

/** Routes ordinary HTTP(S) HTML documents to the embedded web player, without extracting streams. */
internal object StreamLinkRouter {
  private val playlistExtensions = setOf("m3u", "m3u8", "mpd", "pls", "xspf", "sdp")

  private fun parseHttpUrl(url: String): URI? =
    runCatching { URI(url.trim()) }.getOrNull()?.takeIf {
      (it.scheme.equals("http", ignoreCase = true) || it.scheme.equals("https", ignoreCase = true)) &&
        !it.host.isNullOrBlank() && it.userInfo == null
    }

  fun isHttpUrl(url: String): Boolean = parseHttpUrl(url) != null

  fun isDirectMediaUrl(url: String): Boolean {
    val uri = parseHttpUrl(url) ?: return false
    val extension = uri.path.orEmpty().substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
    return extension in playlistExtensions ||
      FileTypeUtils.isVideoExtension(extension) || FileTypeUtils.isAudioExtension(extension)
  }

  fun isHtmlContentType(contentType: String?): Boolean =
    contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)?.let {
      it == "text/html" || it == "application/xhtml+xml"
    } == true

  suspend fun shouldUseWebPlayer(
    url: String,
    userAgent: String? = null,
    referer: String? = null,
  ): Boolean = withContext(Dispatchers.IO) {
    val uri = parseHttpUrl(url) ?: return@withContext false
    // Preserve native handling for recognized direct media and playlist URLs.
    if (isDirectMediaUrl(url)) return@withContext false
    val extension = uri.path.orEmpty().substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (extension == "html" || extension == "htm" || extension == "xhtml") return@withContext true

    // Only inspect response headers; do not download a stream body or scrape a page.
    val head = probe(uri, "HEAD", userAgent, referer)
    if (isHtmlContentType(head?.second)) return@withContext true
    // Some origins reject HEAD or return no type. A minimal 1-byte Range GET probe handles those.
    if (head == null || head.first !in 200..299 || head.second.isNullOrBlank()) {
      val get = probe(uri, "GET", userAgent, referer)
      return@withContext get != null && get.first in 200..299 && isHtmlContentType(get.second)
    }
    false
  }

  private fun probe(
    uri: URI,
    method: String,
    userAgent: String?,
    referer: String?,
  ): Pair<Int, String?>? {
    val connection = runCatching { uri.toURL().openConnection() as HttpURLConnection }.getOrNull() ?: return null
    return try {
      connection.requestMethod = method
      connection.connectTimeout = 3500
      connection.readTimeout = 3500
      connection.instanceFollowRedirects = true
      connection.useCaches = false
      userAgent?.trim()?.takeIf { it.isNotEmpty() }?.let {
        connection.setRequestProperty("User-Agent", it)
      }
      referer?.trim()?.takeIf { isHttpUrl(it) }?.let {
        connection.setRequestProperty("Referer", it)
      }
      if (method == "GET") {
        connection.setRequestProperty("Range", "bytes=0-0")
      }
      val status = connection.responseCode
      status to connection.contentType
    } catch (_: Exception) {
      null
    } finally {
      connection.disconnect()
    }
  }
}
