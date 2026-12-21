package app.marlboroadvance.mpvex.utils.history

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentlyPlayedOpsTest {
  @Test
  fun identifiesAudioEntriesAcrossSourceUriAndExtensions() {
    assertTrue(RecentlyPlayedOps.isAudioEntry("/storage/emulated/0/Music/song.mp3", "Sathi Re", "audio_library"))
    assertTrue(RecentlyPlayedOps.isAudioEntry("/storage/emulated/0/Music/track", "My Song", "music"))
    assertTrue(RecentlyPlayedOps.isAudioEntry("content://media/external/audio/media/42", "Sathi Re", "normal"))
    assertTrue(RecentlyPlayedOps.isAudioEntry("/storage/emulated/0/Download/track.FLAC", "track", "normal"))
    assertTrue(RecentlyPlayedOps.isAudioEntry("https://cdn.example.com/song.m4a?token=1", "song", "normal"))
    assertTrue(RecentlyPlayedOps.isAudioEntry("content://downloads/123", "song.opus", "playlist"))
  }

  @Test
  fun keepsVideoEntriesInContinueWatching() {
    assertFalse(RecentlyPlayedOps.isAudioEntry("/storage/emulated/0/Movies/movie.mp4", "movie.mp4", "normal"))
    assertFalse(RecentlyPlayedOps.isAudioEntry("/storage/emulated/0/Movies/ep1.mkv", "Episode 1", "video_list"))
    assertFalse(RecentlyPlayedOps.isAudioEntry("content://media/external/video/media/99", "Clip", "normal"))
    assertFalse(RecentlyPlayedOps.isAudioEntry("https://cdn.example.com/live/stream.m3u8", "Live TV", "normal"))
  }
}
