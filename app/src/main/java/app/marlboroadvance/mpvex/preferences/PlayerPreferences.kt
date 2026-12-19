
package app.marlboroadvance.mpvex.preferences

import app.marlboroadvance.mpvex.preferences.preference.PreferenceStore
import app.marlboroadvance.mpvex.preferences.preference.getEnum
import app.marlboroadvance.mpvex.ui.player.PlayerOrientation
import app.marlboroadvance.mpvex.ui.player.RepeatMode
import app.marlboroadvance.mpvex.ui.player.VideoAspect

class PlayerPreferences(
  preferenceStore: PreferenceStore,
) {
  val orientation = preferenceStore.getEnum("player_orientation", PlayerOrientation.Video)
  val invertDuration = preferenceStore.getBoolean("invert_duration")
  val holdForMultipleSpeed = preferenceStore.getFloat("hold_for_multiple_speed", 2f)
  val showDynamicSpeedOverlay = preferenceStore.getBoolean("show_dynamic_speed_overlay", true)
  val showDoubleTapOvals = preferenceStore.getBoolean("show_double_tap_ovals", true)
  val showSeekTimeWhileSeeking = preferenceStore.getBoolean("show_seek_time_while_seeking", true)
  val usePreciseSeeking = preferenceStore.getBoolean("use_precise_seeking", false)

  val brightnessGesture = preferenceStore.getBoolean("gestures_brightness", true)
  val volumeGesture = preferenceStore.getBoolean("volume_brightness", true)
  val pinchToZoomGesture = preferenceStore.getBoolean("pinch_to_zoom_gesture", true)
  val horizontalSwipeToSeek = preferenceStore.getBoolean("horizontal_swipe_to_seek", true)
  val horizontalSwipeSensitivity = preferenceStore.getFloat("horizontal_swipe_sensitivity", 0.05f)

  val customAspectRatios = preferenceStore.getStringSet("custom_aspect_ratios", emptySet())

  val defaultSpeed = preferenceStore.getFloat("default_speed", 1f)
  val speedPresets =
    preferenceStore.getStringSet(
      "default_speed_presets",
      setOf("0.25", "0.5", "0.75", "1.0", "1.25", "1.5", "1.75", "2.0", "2.5", "3.0", "3.5", "4.0"),
    )
  val displayVolumeAsPercentage = preferenceStore.getBoolean("display_volume_as_percentage", true)
  val swapVolumeAndBrightness = preferenceStore.getBoolean("display_volume_on_right")
  val showLoadingCircle = preferenceStore.getBoolean("show_loading_circle", true)
  val savePositionOnQuit = preferenceStore.getBoolean("save_position", true)

  val closeAfterReachingEndOfVideo = preferenceStore.getBoolean("close_after_eof", true)

  val rememberBrightness = preferenceStore.getBoolean("remember_brightness")
  val defaultBrightness = preferenceStore.getFloat("default_brightness", -1f)

  val allowGesturesInPanels = preferenceStore.getBoolean("allow_gestures_in_panels")
  val showSystemStatusBar = preferenceStore.getBoolean("show_system_status_bar")
  val showSystemNavigationBar = preferenceStore.getBoolean("show_system_navigation_bar")
  val reduceMotion = preferenceStore.getBoolean("reduce_motion", true)
  val playerTimeToDisappear = preferenceStore.getInt("player_time_to_disappear", 4000)

  val defaultVideoZoom = preferenceStore.getFloat("default_video_zoom", 0f)
  val panAndZoomEnabled = preferenceStore.getBoolean("pan_and_zoom_enabled", false)

  val includeSubtitlesInSnapshot = preferenceStore.getBoolean("include_subtitles_in_snapshot", false)

  val playlistMode = preferenceStore.getBoolean("playlist_mode", true)
  val playlistViewMode = preferenceStore.getBoolean("playlist_view_mode_list", true) // true = list, false = grid

  val useWavySeekbar = preferenceStore.getBoolean("use_wavy_seekbar", true)

  val customSkipDuration = preferenceStore.getInt("custom_skip_duration", 90)

  val repeatMode = preferenceStore.getEnum("repeat_mode", RepeatMode.OFF)
  val shuffleEnabled = preferenceStore.getBoolean("shuffle_enabled", false)

  // New: autoplay next video when current file ends
  val autoplayNextVideo = preferenceStore.getBoolean("autoplay_next_video", true)

  val autoPiPOnNavigation = preferenceStore.getBoolean("auto_pip_on_navigation", false)

  val keepScreenOnWhenPaused = preferenceStore.getBoolean("keep_screen_on_when_paused", false)

  // Persist aspect ratio setting (default to Fit)
  val defaultVideoAspect = preferenceStore.getEnum("default_video_aspect", VideoAspect.Fit)
  val defaultCustomAspectRatio = preferenceStore.getObject(
    key = "default_custom_aspect_ratio",
    defaultValue = -1.0,
    serializer = { it.toString() },
    deserializer = { it.toDoubleOrNull() ?: -1.0 }
  )

  // Scene Bookmarks stored per video key as JSON (automatically included in XML backup/restore)
  val sceneBookmarks = preferenceStore.getString("scene_bookmarks_json", "{}")

  fun getBookmarks(videoKey: String): List<SceneBookmark> {
    if (videoKey.isBlank()) return emptyList()
    return try {
      val root = org.json.JSONObject(sceneBookmarks.get().ifBlank { "{}" })
      val arr = root.optJSONArray(videoKey) ?: return emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            SceneBookmark(
              id = obj.optString("id", i.toString()),
              positionSeconds = obj.optInt("pos", 0),
              label = obj.optString("label", "Bookmark"),
            ),
          )
        }
      }.sortedBy { it.positionSeconds }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun addBookmark(videoKey: String, positionSeconds: Int, label: String): List<SceneBookmark> {
    if (videoKey.isBlank()) return emptyList()
    val updated = getBookmarks(videoKey).toMutableList()
    val cleanLabel = label.trim().ifBlank { "Scene at ${positionSeconds}s" }
    updated.add(
      SceneBookmark(
        id = java.util.UUID.randomUUID().toString(),
        positionSeconds = positionSeconds.coerceAtLeast(0),
        label = cleanLabel,
      ),
    )
    saveBookmarks(videoKey, updated)
    return updated.sortedBy { it.positionSeconds }
  }

  fun removeBookmark(videoKey: String, id: String): List<SceneBookmark> {
    if (videoKey.isBlank()) return emptyList()
    val updated = getBookmarks(videoKey).filterNot { it.id == id }
    saveBookmarks(videoKey, updated)
    return updated
  }

  private fun saveBookmarks(videoKey: String, list: List<SceneBookmark>) {
    try {
      val root = org.json.JSONObject(sceneBookmarks.get().ifBlank { "{}" })
      val arr = org.json.JSONArray()
      list.sortedBy { it.positionSeconds }.forEach { bm ->
        arr.put(
          org.json.JSONObject().apply {
            put("id", bm.id)
            put("pos", bm.positionSeconds)
            put("label", bm.label)
          },
        )
      }
      if (arr.length() == 0) root.remove(videoKey) else root.put(videoKey, arr)
      sceneBookmarks.set(root.toString())
    } catch (_: Exception) {
      // ignore malformed JSON
    }
  }
  // Stream URL history (JSON array of strings, newest first)
  val streamUrlHistory = preferenceStore.getString("stream_url_history_json", "[]")

  fun getStreamHistory(): List<String> {
    return try {
      val arr = org.json.JSONArray(streamUrlHistory.get().ifBlank { "[]" })
      buildList {
        for (i in 0 until arr.length()) {
          val url = arr.optString(i).trim()
          if (url.isNotEmpty()) add(url)
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun addStreamHistory(url: String) {
    val clean = url.trim()
    if (clean.isEmpty()) return
    val updated = (listOf(clean) + getStreamHistory().filterNot { it == clean }).take(20)
    saveStreamHistory(updated)
  }

  fun removeStreamHistory(url: String) {
    saveStreamHistory(getStreamHistory().filterNot { it == url })
  }

  fun clearStreamHistory() {
    streamUrlHistory.set("[]")
  }

  private fun saveStreamHistory(urls: List<String>) {
    val arr = org.json.JSONArray()
    urls.forEach { arr.put(it) }
    streamUrlHistory.set(arr.toString())
  }

  // Per-folder Intro / Outro auto-skip rules (JSON map: folderPath -> {intro, outro, auto})
  val folderSkipRules = preferenceStore.getString("folder_skip_rules_json", "{}")

  fun getFolderSkipRule(folderKey: String): FolderSkipRule {
    if (folderKey.isBlank()) return FolderSkipRule()
    return try {
      val root = org.json.JSONObject(folderSkipRules.get().ifBlank { "{}" })
      val obj = root.optJSONObject(folderKey) ?: return FolderSkipRule()
      FolderSkipRule(
        introSeconds = obj.optInt("intro", 0).coerceAtLeast(0),
        outroSeconds = obj.optInt("outro", 0).coerceAtLeast(0),
        autoSkip = obj.optBoolean("auto", false),
      )
    } catch (_: Exception) {
      FolderSkipRule()
    }
  }

  fun setFolderSkipRule(folderKey: String, rule: FolderSkipRule) {
    if (folderKey.isBlank()) return
    try {
      val root = org.json.JSONObject(folderSkipRules.get().ifBlank { "{}" })
      if (rule.introSeconds <= 0 && rule.outroSeconds <= 0) {
        root.remove(folderKey)
      } else {
        root.put(
          folderKey,
          org.json.JSONObject().apply {
            put("intro", rule.introSeconds.coerceAtLeast(0))
            put("outro", rule.outroSeconds.coerceAtLeast(0))
            put("auto", rule.autoSkip)
          },
        )
      }
      folderSkipRules.set(root.toString())
    } catch (_: Exception) {
      // ignore malformed JSON
    }
  }
}

data class FolderSkipRule(
  val introSeconds: Int = 0,
  val outroSeconds: Int = 0,
  val autoSkip: Boolean = false,
)

data class SceneBookmark(
  val id: String,
  val positionSeconds: Int,
  val label: String,
)
