package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.ui.player.computeFadeInVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackFadeInTest {
  @Test
  fun computeFadeInVolume_rampsSmoothlyFromLowToTarget() {
    val start = computeFadeInVolume(targetVolume = 100.0, step = 0, totalSteps = 20, minFraction = 0.10)
    val mid = computeFadeInVolume(targetVolume = 100.0, step = 10, totalSteps = 20, minFraction = 0.10)
    val end = computeFadeInVolume(targetVolume = 100.0, step = 20, totalSteps = 20, minFraction = 0.10)

    assertEquals(10.0, start, 0.01)
    assertTrue("Midpoint should be strictly between start and end: $mid", mid > start && mid < end)
    assertEquals(100.0, end, 0.01)
  }

  @Test
  fun computeFadeInVolume_handlesZeroOrMutedTarget() {
    assertEquals(0.0, computeFadeInVolume(0.0, 0, 20), 0.001)
    assertEquals(0.0, computeFadeInVolume(0.0, 10, 20), 0.001)
  }

  @Test
  fun computeFadeInVolume_preservesCustomTargetVolume() {
    assertEquals(7.5, computeFadeInVolume(75.0, 0, 28, 0.10), 0.01)
    assertEquals(75.0, computeFadeInVolume(75.0, 28, 28, 0.10), 0.01)
  }
}
