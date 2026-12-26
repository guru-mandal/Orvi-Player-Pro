package app.marlboroadvance.mpvex.ui.utils

import android.os.SystemClock
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import app.marlboroadvance.mpvex.presentation.Screen

// Route writes from tapping controls are debounced; the actual NavBackStack remains
// the state-backed list used by NavDisplay. Never pop its root or insert duplicate keys.
internal class GuardedNavigationStack<T>(
  private val delegate: MutableList<T>,
  private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) : MutableList<T> by delegate {
  private var lastMutation: Long? = null

  private fun mayMutate(): Boolean {
    val now = clock()
    if (lastMutation?.let { now - it < 260L } == true) return false
    lastMutation = now
    return true
  }

  override fun add(element: T): Boolean {
    if (element in delegate || !mayMutate()) return false
    return delegate.add(element)
  }

  override fun add(index: Int, element: T) {
    if (element !in delegate && mayMutate()) delegate.add(index, element)
  }

  override fun removeAt(index: Int): T {
    val existing = delegate[index]
    return if (delegate.size > 1 && mayMutate()) delegate.removeAt(index) else existing
  }
}

val LocalBackStack: ProvidableCompositionLocal<MutableList<Screen>> =
  compositionLocalOf { error("LocalBackStack not initialized!") }
