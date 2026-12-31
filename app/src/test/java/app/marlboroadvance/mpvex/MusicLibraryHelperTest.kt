package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.ui.player.MusicLibraryHelper
import app.marlboroadvance.mpvex.ui.player.MusicPlayStat
import app.marlboroadvance.mpvex.ui.player.TrackSignature
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicLibraryHelperTest {
  @Test
  fun ranksMostPlayedWithRecentTieBreaker() {
    val stats = mapOf(
      "a" to MusicPlayStat(count = 2, lastPlayed = 100L),
      "b" to MusicPlayStat(count = 5, lastPlayed = 200L),
      "c" to MusicPlayStat(count = 5, lastPlayed = 500L),
      "d" to MusicPlayStat(count = 0, lastPlayed = 999L),
    )
    assertEquals(listOf("c", "b", "a"), MusicLibraryHelper.rankMostPlayed(stats))
    assertEquals(listOf("c", "b"), MusicLibraryHelper.rankMostPlayed(stats, limit = 2))
  }

  @Test
  fun ranksRecentlyPlayedDescending() {
    val stats = mapOf(
      "a" to MusicPlayStat(count = 1, lastPlayed = 100L),
      "b" to MusicPlayStat(count = 1, lastPlayed = 400L),
      "c" to MusicPlayStat(count = 1, lastPlayed = 0L),
    )
    assertEquals(listOf("b", "a"), MusicLibraryHelper.rankRecentlyPlayed(stats))
  }

  @Test
  fun detectsDuplicateGroupsByNormalizedMetadataAndDurationBucket() {
    val tracks = listOf(
      TrackSignature("1", "Kesariya", "Arijit Singh", 268_100L),
      TrackSignature("2", "  kesariya  ", "arijit  singh", 268_900L),
      TrackSignature("3", "Kesariya", "Arijit Singh", 290_000L),
      TrackSignature("4", "Unique Song", "Artist", 180_000L),
    )
    val groups = MusicLibraryHelper.findDuplicateGroups(tracks, toleranceMs = 2_000L)
    assertEquals(1, groups.size)
    assertEquals(listOf("1", "2"), groups[0].map { it.id })
  }
}
