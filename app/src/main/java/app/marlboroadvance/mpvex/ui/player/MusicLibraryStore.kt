package app.marlboroadvance.mpvex.ui.player

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.json.JSONArray

internal data class MusicPlayStat(val count: Int, val lastPlayed: Long)
internal data class OnlineAudioLink(val title: String, val url: String)

/** Local-only metadata for favorites, listening history, and user-entered audio streams. */
internal object MusicLibraryStore {
  private fun prefs(context: Context) = context.getSharedPreferences("music_library_v1", Context.MODE_PRIVATE)
  private var initialized = false
  private val history = MutableStateFlow<Map<String, MusicPlayStat>>(emptyMap())
  private val links = MutableStateFlow<List<OnlineAudioLink>>(emptyList())
  val stats = history.asStateFlow()
  val streams = links.asStateFlow()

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
    links.value = runCatching {
      val a = JSONArray(p.getString("links", "[]") ?: "[]")
      List(a.length()) { i -> a.getJSONObject(i).let { OnlineAudioLink(it.getString("title"), it.getString("url")) } }
    }.getOrDefault(emptyList())
  }

  fun key(source: String): String =
    if (source.startsWith("file://")) Uri.parse(source).path ?: source else source

  @Synchronized
  fun record(context: Context, source: String) {
    initialize(context)
    val k = key(source)
    val next = history.value.toMutableMap()
    next[k] = MusicPlayStat((next[k]?.count ?: 0) + 1, System.currentTimeMillis())
    history.value = next
    val json = JSONObject()
    next.forEach { (id, stat) -> json.put(id, JSONObject().put("count", stat.count).put("lastPlayed", stat.lastPlayed)) }
    prefs(context).edit().putString("stats", json.toString()).apply()
  }

  @Synchronized
  fun addStream(context: Context, title: String, url: String) {
    initialize(context)
    links.value = links.value.filterNot { it.url == url } + OnlineAudioLink(title, url)
    saveStreams(context)
  }

  @Synchronized
  fun removeStream(context: Context, url: String) {
    initialize(context)
    links.value = links.value.filterNot { it.url == url }
    saveStreams(context)
  }

  private fun saveStreams(context: Context) {
    val array = JSONArray()
    links.value.forEach { array.put(JSONObject().put("title", it.title).put("url", it.url)) }
    prefs(context).edit().putString("links", array.toString()).apply()
  }
}
