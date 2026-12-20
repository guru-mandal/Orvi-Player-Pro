package app.marlboroadvance.mpvex.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPolicyTest {
  @Test fun musicContinuesWhenMinimizedEvenWithVideoBackgroundDisabled() {
    assertFalse(PlaybackPolicy.shouldPauseOnBackground(true, false, false, false))
    assertTrue(PlaybackPolicy.shouldPauseOnBackground(true, false, false, true))
  }

  @Test fun videoStillHonorsBackgroundPreference() {
    assertTrue(PlaybackPolicy.shouldPauseOnBackground(false, false, false, false))
    assertFalse(PlaybackPolicy.shouldPauseOnBackground(false, true, false, false))
    assertFalse(PlaybackPolicy.shouldPauseOnBackground(false, false, true, false))
    assertTrue(PlaybackPolicy.shouldPauseOnBackground(false, true, false, true))
  }

  @Test fun detectsMusicFromLibraryMimeTypeOrOriginalFileName() {
    assertTrue(PlaybackPolicy.isMusic("audio_library", null, "content://media/123", null))
    assertTrue(PlaybackPolicy.isMusic(null, "audio/flac", "content://media/123", null))
    assertTrue(PlaybackPolicy.isMusic(null, null, "fd://42", "Song.FLAC"))
    assertTrue(PlaybackPolicy.isMusic(null, null, "https://example.com/song.mp3?token=abc", null))
    assertFalse(PlaybackPolicy.isMusic(null, "video/mp4", "file:///movie.mp4", "Movie"))
  }

  @Test fun networkSourcesAreDistinctFromLocalVideos() {
    listOf("https://example.com/live.m3u8", "HTTP://127.0.0.1:8080/video",
      "rtsp://example.com/live", "rtmp://example.com/live", "udp://239.0.0.1:1234",
      "smb://server/video.mkv", "webdav://server/video.mkv", "ftp://server/video.mkv",
      "mmst://server/live", "rtp://example.com/live").forEach { assertTrue(it, PlaybackPolicy.isNetworkSource(it)) }
    listOf("/storage/emulated/0/movie.mp4", "file:///movie.mkv", "content://media/123", "fd://42")
      .forEach { assertFalse(it, PlaybackPolicy.isNetworkSource(it)) }
    assertFalse(PlaybackPolicy.isNetworkSource(null))
  }
}
