package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamLinkRouterTest {
  @Test fun directMediaStaysNative() {
    listOf("https://example.com/stream.m3u8?token=abc", "https://example.com/video.MP4",
      "http://example.com/manifest.mpd", "https://example.com/song.flac").forEach {
      assertTrue(it, StreamLinkRouter.isDirectMediaUrl(it))
    }
    assertFalse(StreamLinkRouter.isDirectMediaUrl("https://example.com/?id=live"))
    assertFalse(StreamLinkRouter.isDirectMediaUrl("rtsp://example.com/live"))
  }

  @Test fun onlyOrdinaryHttpLinksAreAllowedInWebPlayer() {
    assertTrue(StreamLinkRouter.isHttpUrl("https://example.com/?id=live"))
    assertTrue(StreamLinkRouter.isHttpUrl("http://192.168.1.2:8080/player"))
    listOf("file:///sdcard/file.html", "content://media/file", "javascript:alert(1)",
      "intent://example.com", "https://user:secret@example.com/", "https://").forEach {
      assertFalse(it, StreamLinkRouter.isHttpUrl(it))
    }
  }

  @Test fun recognizesHtmlButNotMediaContentTypes() {
    assertTrue(StreamLinkRouter.isHtmlContentType("text/html; charset=utf-8"))
    assertTrue(StreamLinkRouter.isHtmlContentType("Application/XHTML+XML"))
    assertFalse(StreamLinkRouter.isHtmlContentType("application/vnd.apple.mpegurl"))
    assertFalse(StreamLinkRouter.isHtmlContentType("video/mp4"))
    assertFalse(StreamLinkRouter.isHtmlContentType(null))
  }
}
