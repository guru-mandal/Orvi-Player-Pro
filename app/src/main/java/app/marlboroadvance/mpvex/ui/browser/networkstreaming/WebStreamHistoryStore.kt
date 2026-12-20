package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class WebStreamBookmark(
  val url: String,
  val title: String,
  val isFavorite: Boolean = false,
  val lastOpenedAt: Long = 0L,
)

/**
 * Lightweight SharedPreferences store for recent and favorite Web Player URLs,
 * matching [app.marlboroadvance.mpvex.utils.media.IptvMetadataStore] (no Room migration needed).
 */
internal object WebStreamHistoryStore {
  private const val PREFS_NAME = "orvi_web_stream_store"
  private const val KEY_ENTRIES = "entries_json"
  internal const val MAX_RECENTS = 15
  internal const val MAX_FAVORITES = 30

  fun displayLabel(url: String, title: String? = null): String {
    val cleanTitle = title?.trim().orEmpty()
    if (cleanTitle.isNotEmpty() && !cleanTitle.equals("about:blank", ignoreCase = true)) {
      return cleanTitle.take(40)
    }
    return WebStreamBlocker.extractHost(url) ?: url.take(40)
  }

  /** Pure-Kotlin merge helper: updates/adds [url], sorts favorites first then recents, and caps size. */
  fun upsertEntry(
    existing: List<WebStreamBookmark>,
    url: String,
    title: String? = null,
    favoriteOverride: Boolean? = null,
    nowMs: Long = System.currentTimeMillis(),
  ): List<WebStreamBookmark> {
    val normalized = url.trim()
    if (!StreamLinkRouter.isHttpUrl(normalized)) return existing
    val prev = existing.firstOrNull { it.url == normalized }
    val newFav = favoriteOverride ?: (prev?.isFavorite == true)
    val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() && !it.equals("about:blank", ignoreCase = true) }
      ?: prev?.title?.takeIf { it.isNotBlank() }
      ?: displayLabel(normalized)
    val updated = WebStreamBookmark(
      url = normalized,
      title = resolvedTitle.take(80),
      isFavorite = newFav,
      lastOpenedAt = nowMs,
    )
    val others = existing.filterNot { it.url == normalized }
    val all = listOf(updated) + others
    val favorites = all.filter { it.isFavorite }.sortedByDescending { it.lastOpenedAt }.take(MAX_FAVORITES)
    val recents = all.filterNot { it.isFavorite }.sortedByDescending { it.lastOpenedAt }.take(MAX_RECENTS)
    return favorites + recents
  }

  fun getAll(context: Context): List<WebStreamBookmark> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_ENTRIES, "[]") ?: "[]"
    val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    val list = mutableListOf<WebStreamBookmark>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val url = obj.optString("u").trim()
      if (!StreamLinkRouter.isHttpUrl(url)) continue
      list += WebStreamBookmark(
        url = url,
        title = obj.optString("t").ifBlank { displayLabel(url) },
        isFavorite = obj.optBoolean("f", false),
        lastOpenedAt = obj.optLong("ts", 0L),
      )
    }
    val favorites = list.filter { it.isFavorite }.sortedByDescending { it.lastOpenedAt }
    val recents = list.filterNot { it.isFavorite }.sortedByDescending { it.lastOpenedAt }
    return favorites + recents
  }

  private fun saveAll(context: Context, entries: List<WebStreamBookmark>) {
    val arr = JSONArray()
    entries.forEach { entry ->
      arr.put(
        JSONObject().apply {
          put("u", entry.url)
          put("t", entry.title)
          put("f", entry.isFavorite)
          put("ts", entry.lastOpenedAt)
        },
      )
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_ENTRIES, arr.toString())
      .apply()
  }

  fun recordRecent(context: Context, url: String, title: String? = null) {
    val next = upsertEntry(getAll(context), url = url, title = title)
    saveAll(context, next)
  }

  fun toggleFavorite(context: Context, url: String, title: String? = null): Boolean {
    val existing = getAll(context)
    val currentlyFav = existing.firstOrNull { it.url == url.trim() }?.isFavorite == true
    val nextFav = !currentlyFav
    saveAll(context, upsertEntry(existing, url = url, title = title, favoriteOverride = nextFav))
    return nextFav
  }

  fun isFavorite(context: Context, url: String): Boolean {
    val trimmed = url.trim()
    return getAll(context).any { it.url == trimmed && it.isFavorite }
  }

  fun remove(context: Context, url: String) {
    val trimmed = url.trim()
    saveAll(context, getAll(context).filterNot { it.url == trimmed })
  }
}
