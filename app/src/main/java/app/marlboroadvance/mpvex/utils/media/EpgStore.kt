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
import java.util.zip.GZIPInputStream

internal object EpgStore {
  private val mutableProgrammes = MutableStateFlow<List<EpgProgramme>>(emptyList())
  val programmes = mutableProgrammes.asStateFlow()
  private const val MAX_BYTES = 12 * 1024 * 1024
  private fun file(context: Context) = context.filesDir.resolve("orvi_xmltv_guide.xml")

  suspend fun initialize(context: Context) = withContext(Dispatchers.IO) {
    if (mutableProgrammes.value.isEmpty()) {
      mutableProgrammes.value = runCatching {
        val cached = file(context)
        if (cached.isFile && cached.length() <= MAX_BYTES) XmltvEpgParser.parse(cached.readText()) else emptyList()
      }.getOrDefault(emptyList())
    }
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

  private fun install(context: Context, xml: String): Int {
    val parsed = XmltvEpgParser.parse(xml)
    require(parsed.isNotEmpty()) { "No XMLTV programmes found" }
    file(context).writeText(xml)
    mutableProgrammes.value = parsed
    return parsed.size
  }

  suspend fun importFile(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val stream = context.contentResolver.openInputStream(uri) ?: error("Unable to open file")
      install(context, stream.use { readBounded(it) })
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
        install(context, connection.inputStream.use { readBounded(it) })
      } finally { connection.disconnect() }
    }
  }
}
