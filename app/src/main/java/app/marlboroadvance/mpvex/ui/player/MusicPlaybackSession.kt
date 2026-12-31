package app.marlboroadvance.mpvex.ui.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

internal data class MiniMusicState(val key: String?, val title: String, val paused: Boolean, val artwork: Bitmap? = null)

/** In-process link to the existing player; restoring never starts a second MPV engine. */
internal object MusicPlaybackSession {
  private var owner: WeakReference<PlayerActivity>? = null
  private val mutableState = MutableStateFlow<MiniMusicState?>(null)
  val state = mutableState.asStateFlow()

  fun publish(activity: PlayerActivity, title: String, paused: Boolean) {
    owner = WeakReference(activity)
    val key = activity.musicItemKey
    val art = mutableState.value?.takeIf { it.key == key }?.artwork
    mutableState.value = MiniMusicState(key, title, paused, art)
  }

  fun clear(activity: PlayerActivity) {
    if (owner?.get() === activity) {
      owner = null
      mutableState.value = null
    }
  }

  fun open(context: Context) {
    if (owner?.get() == null) return
    context.startActivity(Intent(context, PlayerActivity::class.java).apply {
      action = "app.marlboroadvance.mpvex.RESUME_PLAYER"
      addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
  }

  fun updateArtwork(activity: PlayerActivity, artwork: Bitmap) {
    if (owner?.get() === activity) mutableState.value = mutableState.value?.copy(artwork = artwork)
  }

  fun next(): Boolean = owner?.get()?.skipMusicFromExternalControl(true) ?: false
  fun previous(): Boolean = owner?.get()?.skipMusicFromExternalControl(false) ?: false
  fun toggle() { owner?.get()?.toggleMusicFromMiniPlayer() }
  fun stop() { owner?.get()?.stopMusicFromMiniPlayer() }
  fun progressFraction(): Float? = owner?.get()?.musicProgressFraction()
}
