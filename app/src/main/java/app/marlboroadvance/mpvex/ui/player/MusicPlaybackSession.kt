package app.marlboroadvance.mpvex.ui.player

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

internal data class MiniMusicState(val title: String, val paused: Boolean)

/** In-process link to the existing player; restoring never starts a second MPV engine. */
internal object MusicPlaybackSession {
  private var owner: WeakReference<PlayerActivity>? = null
  private val mutableState = MutableStateFlow<MiniMusicState?>(null)
  val state = mutableState.asStateFlow()

  fun publish(activity: PlayerActivity, title: String, paused: Boolean) {
    owner = WeakReference(activity)
    mutableState.value = MiniMusicState(title, paused)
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
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    })
  }

  fun toggle() { owner?.get()?.toggleMusicFromMiniPlayer() }
  fun stop() { owner?.get()?.stopMusicFromMiniPlayer() }
}
