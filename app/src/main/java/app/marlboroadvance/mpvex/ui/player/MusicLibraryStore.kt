package app.marlboroadvance.mpvex.ui.player

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

internal data class MusicPlayStat(val count: Int, val lastPlayed: Long)

/** Local-only metadata for device music listening history. */
internal object MusicLibraryStore {
  private fun prefs(context: Context) = context.getSharedPreferences("music_library_v1", Context.MODE_PRIVATE)
  private var initialized = false
  private val history = MutableStateFlow<Map<String, MusicPlayStat>>(emptyMap())
  val stats = history.asStateFlow()

  @Synchronized
  fun initialize(context: Context) {
    if (initialized) return
    initialized = true
    val p = prefs(context)
    history.value = runCatching {
      val json = JSONObject(p.getString("stats", "{}") ?: "{}")
      json.keys().asSequence().associateWith { key ->
        val entry = json.getJSONObject(key)
        MusicPlayStat(entry.optInt("count"), entry.optLong("lastPlayed"))
      }
    }.getOrDefault(emptyMap())
  }

  fun isDeviceSource(uri: Uri): Boolean = uri.scheme?.lowercase() in setOf("content", "file") || (uri.scheme == null && uri.path?.startsWith("/") == true)

  fun key(source: String): String =
    if (source.startsWith("file://")) Uri.parse(source).path ?: source else source

  @Synchronized
  fun record(context: Context, source: String) {
    if (!isDeviceSource(Uri.parse(source))) return
    initialize(context)
    val k = key(source)
    val next = history.value.toMutableMap()
    next[k] = MusicPlayStat((next[k]?.count ?: 0) + 1, System.currentTimeMillis())
    history.value = next
    val json = JSONObject()
    next.forEach { (id, stat) -> json.put(id, JSONObject().put("count", stat.count).put("lastPlayed", stat.lastPlayed)) }
    prefs(context).edit().putString("stats", json.toString()).apply()
  }

}
