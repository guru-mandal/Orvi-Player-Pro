package app.marlboroadvance.mpvex.ui.player

import java.util.Locale

internal data class TrackSignature(
  val id: String,
  val title: String,
  val artist: String,
  val durationMs: Long,
)

/**
 * Pure local-music analytics helpers (smart playlists & duplicate finder) with no Android
 * framework dependencies so they can be verified directly in JUnit.
 */
internal object MusicLibraryHelper {
  /** Returns track IDs ordered by descending play count, breaking ties by most recent play. */
  fun rankMostPlayed(
    stats: Map<String, MusicPlayStat>,
    limit: Int = Int.MAX_VALUE,
  ): List<String> =
    stats.entries
      .filter { it.value.count > 0 }
      .sortedWith(
        compareByDescending<Map.Entry<String, MusicPlayStat>> { it.value.count }
          .thenByDescending { it.value.lastPlayed },
      )
      .take(limit.coerceAtLeast(0))
      .map { it.key }

  /** Returns track IDs ordered by most recent play timestamp. */
  fun rankRecentlyPlayed(
    stats: Map<String, MusicPlayStat>,
    limit: Int = Int.MAX_VALUE,
  ): List<String> =
    stats.entries
      .filter { it.value.lastPlayed > 0L }
      .sortedByDescending { it.value.lastPlayed }
      .take(limit.coerceAtLeast(0))
      .map { it.key }

  /**
   * Groups likely duplicate device audio tracks matching normalized title + artist and a
   * duration bucket of [toleranceMs] (default 2 seconds). Only groups with 2+ items are returned.
   */
  fun findDuplicateGroups(
    tracks: List<TrackSignature>,
    toleranceMs: Long = 2_000L,
  ): List<List<TrackSignature>> {
    val bucket = toleranceMs.coerceAtLeast(1L)
    return tracks
      .filter { it.title.isNotBlank() && it.durationMs > 0L }
      .groupBy { track ->
        val normTitle = track.title.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val normArtist = track.artist.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val durBucket = track.durationMs / bucket
        "$normTitle|$normArtist|$durBucket"
      }
      .values
      .filter { it.size >= 2 }
      .toList()
  }
}
