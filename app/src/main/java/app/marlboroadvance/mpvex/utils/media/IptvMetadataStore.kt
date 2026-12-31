package app.marlboroadvance.mpvex.utils.media

import android.content.Context
import org.json.JSONObject

data class IptvChannelMeta(
  val groupTitle: String? = null,
  val tvgLogo: String? = null,
  val tvgId: String? = null,
)

/**
 * Lightweight SharedPreferences store for IPTV channel group-title and tvg-logo
 * metadata so we don't require a Room schema migration.
 */
object IptvMetadataStore {
  private const val PREFS_NAME = "orvi_iptv_meta"
  private const val KEY_MAP = "channel_meta_json"

  fun saveAll(context: Context, items: List<M3UPlaylistItem>) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val root = runCatching { JSONObject(prefs.getString(KEY_MAP, "{}") ?: "{}") }.getOrDefault(JSONObject())
    items.forEach { item ->
      if (!item.groupTitle.isNullOrBlank() || !item.tvgLogo.isNullOrBlank() || !item.tvgId.isNullOrBlank()) {
        val obj = JSONObject().apply {
          if (!item.groupTitle.isNullOrBlank()) put("g", item.groupTitle)
          if (!item.tvgLogo.isNullOrBlank()) put("l", item.tvgLogo)
          if (!item.tvgId.isNullOrBlank()) put("id", item.tvgId)
        }
        root.put(item.url, obj)
      }
    }
    prefs.edit().putString(KEY_MAP, root.toString()).apply()
  }

  fun getAll(context: Context): Map<String, IptvChannelMeta> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val root = runCatching { JSONObject(prefs.getString(KEY_MAP, "{}") ?: "{}") }.getOrDefault(JSONObject())
    val map = mutableMapOf<String, IptvChannelMeta>()
    val keys = root.keys()
    while (keys.hasNext()) {
      val key = keys.next()
      val obj = root.optJSONObject(key) ?: continue
      map[key] = IptvChannelMeta(
        groupTitle = obj.optString("g").takeIf { it.isNotBlank() },
        tvgLogo = obj.optString("l").takeIf { it.isNotBlank() },
        tvgId = obj.optString("id").takeIf { it.isNotBlank() },
      )
    }
    return map
  }
}
