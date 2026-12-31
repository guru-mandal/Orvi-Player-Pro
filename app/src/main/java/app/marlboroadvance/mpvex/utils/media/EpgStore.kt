package app.marlboroadvance.mpvex.utils.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.GZIPInputStream

internal data class EpgNowNext(
  val now: EpgProgramme? = null,
  val next: EpgProgramme? = null,
  val nowProgress: Float = 0f,
)

internal object EpgStore {
  private val mutableProgrammes = MutableStateFlow<List<EpgProgramme>>(emptyList())
  val programmes = mutableProgrammes.asStateFlow()
  private const val MAX_BYTES = 12 * 1024 * 1024
  private const val PREFS_NAME = "orvi_epg_prefs"
  private const val KEY_LAST_URL = "last_source_url"
  private const val KEY_LAST_UPDATED = "last_updated_ms"
  const val DEFAULT_REFRESH_INTERVAL_MS = 6L * 60L * 60L * 1000L

  private fun file(context: Context) = context.filesDir.resolve("orvi_xmltv_guide.xml")
  private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  /**
   * Computes the currently airing programme, its clamped progress (0f..1f), and the next upcoming
   * programme for a given channelId at [nowMs]. Pure function for unit testing.
   */
  fun findNowAndNext(
    programmes: List<EpgProgramme>,
    channelId: String?,
    nowMs: Long,
  ): EpgNowNext {
    val key = channelId?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (key.isEmpty() || programmes.isEmpty()) return EpgNowNext()
    val matching = programmes
      .filter { it.channelId.trim().lowercase(Locale.ROOT) == key && it.stopEpochMs > nowMs }
      .sortedBy { it.startEpochMs }
    val now = matching.firstOrNull { nowMs >= it.startEpochMs && nowMs < it.stopEpochMs }
    val next = if (now != null) {
      matching.firstOrNull { it.startEpochMs >= now.stopEpochMs }
        ?: matching.firstOrNull { it !== now && it.startEpochMs > now.startEpochMs }
    } else {
      matching.firstOrNull { it.startEpochMs > nowMs }
    }
    val progress = if (now != null) {
      val duration = (now.stopEpochMs - now.startEpochMs).coerceAtLeast(1L)
      ((nowMs - now.startEpochMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }
    return EpgNowNext(now = now, next = next, nowProgress = progress)
  }

  /** Indexes current + next programmes per normalized channelId in a single pass. */
  fun indexNowAndNext(
    programmes: List<EpgProgramme>,
    nowMs: Long,
  ): Map<String, EpgNowNext> {
    if (programmes.isEmpty()) return emptyMap()
    return programmes
      .groupBy { it.channelId.trim().lowercase(Locale.ROOT) }
      .filterKeys { it.isNotEmpty() }
      .mapValues { (channelKey, items) -> findNowAndNext(items, channelKey, nowMs) }
      .filterValues { it.now != null || it.next != null }
  }

  suspend fun initialize(context: Context) = withContext(Dispatchers.IO) {
    if (mutableProgrammes.value.isEmpty()) {
      mutableProgrammes.value = runCatching {
        val cached = file(context)
        if (cached.isFile && cached.length() <= MAX_BYTES) XmltvEpgParser.parse(cached.readText()) else emptyList()
      }.getOrDefault(emptyList())
    }
  }

  suspend fun refreshIfStale(
    context: Context,
    maxAgeMs: Long = DEFAULT_REFRESH_INTERVAL_MS,
  ): Result<Int>? {
    val p = prefs(context)
    val lastUrl = p.getString(KEY_LAST_URL, null)?.takeIf { it.isNotBlank() } ?: return null
    val lastUpdated = p.getLong(KEY_LAST_UPDATED, 0L)
    if (System.currentTimeMillis() - lastUpdated < maxAgeMs) return null
    return importUrl(context, lastUrl)
  }

  private fun readBounded(input: InputStream): String {
    val stream = BufferedInputStream(input)
    stream.mark(2)
    val first = stream.read()
    val second = stream.read()
    stream.reset()
    val decoded = if (first == 0x1f && second == 0x8b) GZIPInputStream(stream) else stream
    return decoded.use {
      val output = ByteArrayOutputStream()
      val buffer = ByteArray(8192)
      while (true) {
        val count = it.read(buffer)
        if (count == -1) break
        require(output.size() + count <= MAX_BYTES) { "Guide exceeds 12 MB" }
        output.write(buffer, 0, count)
      }
      output.toString("UTF-8")
    }
  }

  private fun install(context: Context, xml: String, sourceUrl: String? = null): Int {
    val parsed = XmltvEpgParser.parse(xml)
    require(parsed.isNotEmpty()) { "No XMLTV programmes found" }
    file(context).writeText(xml)
    prefs(context).edit().apply {
      putLong(KEY_LAST_UPDATED, System.currentTimeMillis())
      if (sourceUrl != null) putString(KEY_LAST_URL, sourceUrl) else remove(KEY_LAST_URL)
    }.apply()
    mutableProgrammes.value = parsed
    return parsed.size
  }

  suspend fun importFile(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val stream = context.contentResolver.openInputStream(uri) ?: error("Unable to open file")
      install(context, stream.use { readBounded(it) }, sourceUrl = null)
    }
  }

  suspend fun importUrl(context: Context, address: String): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val url = URL(address)
      require(url.protocol == "https" || url.protocol == "http") { "Use an HTTP(S) XMLTV URL" }
      val connection = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 15000
      }
      try {
        require(connection.responseCode in 200..299) { "EPG server error" }
        install(context, connection.inputStream.use { readBounded(it) }, sourceUrl = address)
      } finally { connection.disconnect() }
    }
  }
}
