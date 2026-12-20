package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.M3UParseResult
import app.marlboroadvance.mpvex.utils.media.M3UParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3UParserTest {
  @Test
  fun parseContent_extendedIptvPlaylist_extractsChannelsAndMetadata() {
    val sample = """
      #EXTM3U
      #EXTINF:-1 tvg-logo="https://example.com/news.png" group-title="News",Sample News HD
      https://example.com/streams/news.m3u8
      #EXTINF:-1 group-title="Sports",Sports Live
      https://example.com/streams/sports.m3u8
    """.trimIndent()

    val result = M3UParser.parseContent(sample, "https://example.com/iptv.m3u")
    assertTrue(result is M3UParseResult.Success)
    val ok = result as M3UParseResult.Success
    assertEquals(2, ok.items.size)
    assertEquals("Sample News HD", ok.items[0].title)
    assertEquals("News", ok.items[0].groupTitle)
    assertEquals("https://example.com/news.png", ok.items[0].tvgLogo)
    assertEquals("https://example.com/streams/news.m3u8", ok.items[0].url)
    assertEquals("Sports Live", ok.items[1].title)
  }

  @Test
  fun parseContent_empty_returnsError() {
    assertTrue(M3UParser.parseContent("   ") is M3UParseResult.Error)
  }
}
