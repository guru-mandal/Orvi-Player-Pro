package app.marlboroadvance.mpvex.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Queue data stays in app-private storage instead of crossing the Binder transaction limit. */
internal object MusicQueueStore {
  const val EXTRA_TOKEN = "music_queue_token"
  data class Snapshot(val token: String, val uris: List<Uri>, val index: Int, val title: String, val titles: Map<String, String>)
  private val pending = LinkedHashMap<String, Snapshot>()

  private fun prefs(context: Context) = context.getSharedPreferences("music_queue_v1", Context.MODE_PRIVATE)

  @Synchronized
  fun save(context: Context, uris: List<Uri>, index: Int, title: String, titles: Map<String, String> = emptyMap(), token: String = UUID.randomUUID().toString()): Snapshot? {
    if (index !in uris.indices || uris.any { !MusicLibraryStore.isDeviceSource(it) }) return null
    val snapshot = Snapshot(token, uris.toList(), index, title, titles.toMap())
    val json = JSONObject().put("token", token).put("index", index).put("title", title)
      .put("uris", JSONArray(uris.map { it.toString() })).put("titles", JSONObject(titles))
    prefs(context).edit().putString("snapshot", json.toString()).apply()
    return snapshot
  }

  @Synchronized
  fun last(context: Context): Snapshot? = runCatching {
    val raw = prefs(context).getString("snapshot", null) ?: return null
    val json = JSONObject(raw)
    val arr = json.getJSONArray("uris")
    val uris = List(arr.length()) { Uri.parse(arr.getString(it)) }
    val index = json.getInt("index")
    if (index !in uris.indices || uris.any { !MusicLibraryStore.isDeviceSource(it) }) return null
    val storedTitles = json.optJSONObject("titles") ?: JSONObject()
    val titles = storedTitles.keys().asSequence().associateWith { storedTitles.optString(it) }
    Snapshot(json.getString("token"), uris, index, json.optString("title"), titles)
  }.getOrNull()

  @Synchronized
  fun resolve(context: Context, token: String?): Snapshot? {
    if (token.isNullOrBlank()) return null
    return pending.remove(token) ?: last(context)?.takeIf { it.token == token }
  }

  @Synchronized
  fun open(context: Context, uris: List<Uri>, index: Int, title: String, filePath: String? = null, titles: Map<String, String> = emptyMap()) {
    val snapshot = save(context, uris, index, title, titles) ?: return
    pending[snapshot.token] = snapshot
    while (pending.size > 4) pending.remove(pending.keys.first())
    val intent = Intent(Intent.ACTION_VIEW, uris[index]).apply {
      setClass(context, PlayerActivity::class.java)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      putExtra("internal_launch", true)
      filePath?.takeIf { it.isNotBlank() }?.let { putExtra("file_path", it) }
      putExtra("title", title)
      putExtra("launch_source", "audio_library")
      putExtra(EXTRA_TOKEN, snapshot.token)
      putExtra("playlist_index", index)
    }
    MediaUtils.launchPlayer(context, intent)
  }

  fun restore(context: Context) {
    last(context)?.let { open(context, it.uris, it.index, it.title, titles = it.titles) }
  }
}
