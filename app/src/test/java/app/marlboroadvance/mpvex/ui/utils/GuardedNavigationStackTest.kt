package app.marlboroadvance.mpvex.ui.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedNavigationStackTest {
  @Test fun rapidTapsCannotDuplicateRoutesOrRemoveRoot() {
    var now = 0L
    val raw = mutableListOf("home")
    val guarded = GuardedNavigationStack(raw) { now }
    assertTrue(guarded.add("settings"))
    assertFalse(guarded.add("settings"))
    assertFalse(guarded.add("about"))
    now = 300L
    assertTrue(guarded.add("about"))
    now = 600L
    guarded.removeAt(2)
    guarded.removeAt(1)
    assertEquals(listOf("home", "settings"), raw)
    now = 900L
    guarded.removeAt(1)
    now = 1200L
    guarded.removeAt(0)
    assertEquals(listOf("home"), raw)
  }
}
