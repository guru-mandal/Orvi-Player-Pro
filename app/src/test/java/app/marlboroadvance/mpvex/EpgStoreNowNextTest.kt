package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.EpgProgramme
import app.marlboroadvance.mpvex.utils.media.EpgStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EpgStoreNowNextTest {
  private val sample = listOf(
    EpgProgramme("DD.News", "Morning Bulletin", "Headlines", 1_000L, 2_000L),
    EpgProgramme("dd.news", "Late News", "Wrap up", 3_000L, 4_000L),
    EpgProgramme("dd.news", "Live Debate", "Panel", 2_000L, 3_000L),
    EpgProgramme("StarSports", "Cricket Live", "IND vs AUS", 1_500L, 3_500L),
  )

  @Test
  fun findsNowNextAndProgressCaseInsensitively() {
    val result = EpgStore.findNowAndNext(sample, "  DD.NEWS ", 2_250L)
    assertNotNull(result.now)
    assertEquals("Live Debate", result.now?.title)
    assertEquals("Late News", result.next?.title)
    assertEquals(0.25f, result.nowProgress, 0.0001f)
  }

  @Test
  fun returnsNextWhenBetweenProgrammes() {
    val result = EpgStore.findNowAndNext(sample, "DD.News", 500L)
    assertNull(result.now)
    assertEquals("Morning Bulletin", result.next?.title)
    assertEquals(0f, result.nowProgress, 0.0001f)
  }

  @Test
  fun returnsEmptyWhenAllProgrammesEndedOrChannelBlank() {
    val ended = EpgStore.findNowAndNext(sample, "DD.News", 5_000L)
    assertNull(ended.now)
    assertNull(ended.next)

    val blank = EpgStore.findNowAndNext(sample, "   ", 2_250L)
    assertNull(blank.now)
    assertNull(blank.next)
  }

  @Test
  fun indexNowAndNextGroupsMultipleChannels() {
    val indexed = EpgStore.indexNowAndNext(sample, 2_500L)
    assertEquals(2, indexed.size)
    assertTrue(indexed.containsKey("dd.news"))
    assertTrue(indexed.containsKey("starsports"))
    assertEquals("Live Debate", indexed["dd.news"]?.now?.title)
    assertEquals("Late News", indexed["dd.news"]?.next?.title)
    assertEquals(0.5f, indexed["starsports"]?.nowProgress ?: 0f, 0.0001f)
  }
}
