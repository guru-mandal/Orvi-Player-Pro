package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.ExtendedPlaylistParser
import app.marlboroadvance.mpvex.utils.media.M3UParseResult
import app.marlboroadvance.mpvex.utils.media.M3UParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedPlaylistParserTest {
  @Test
  fun parsePls_extractsOrderedEntries() {
    val pls = """
      [playlist]
      File2=https://example.com/two.mp3
      Title2=Second Stream
      Length2=120
      File1=https://example.com/one.mp3
      Title1=First Stream
      Length1=-1
      NumberOfEntries=2
    """.trimIndent()

    val res = ExtendedPlaylistParser.parsePls(pls)
    assertTrue(res is M3UParseResult.Success)
    val ok = res as M3UParseResult.Success
    assertEquals(2, ok.items.size)
    assertEquals("First Stream", ok.items[0].title)
    assertEquals("Second Stream", ok.items[1].title)
    assertEquals(120, ok.items[1].duration)
  }

  @Test
  fun parseXspf_extractsTracksAndDuration() {
    val xspf = """
      <?xml version="1.0" encoding="UTF-8"?>
      <playlist version="1" xmlns="http://xspf.org/ns/0/">
        <trackList>
          <track>
            <location>https://example.com/live.m3u8</location>
            <title>Live &amp; Direct</title>
            <duration>95000</duration>
          </track>
        </trackList>
      </playlist>
    """.trimIndent()

    val res = M3UParser.parseContent(xspf, "channels.xspf")
    assertTrue(res is M3UParseResult.Success)
    val ok = res as M3UParseResult.Success
    assertEquals(1, ok.items.size)
    assertEquals("Live & Direct", ok.items[0].title)
    assertEquals(95, ok.items[0].duration)
  }

  @Test
  fun parseCue_extractsTracks() {
    val cue = """
      FILE "album.flac" WAVE
        TRACK 01 AUDIO
          TITLE "Intro"
          PERFORMER "Artist A"
        TRACK 02 AUDIO
          TITLE "Main"
          PERFORMER "Artist A"
    """.trimIndent()

    val res = ExtendedPlaylistParser.parseCue(cue)
    assertTrue(res is M3UParseResult.Success)
    val ok = res as M3UParseResult.Success
    assertEquals(2, ok.items.size)
    assertEquals("Artist A - Intro", ok.items[0].title)
    assertEquals("album.flac", ok.items[1].url)
  }
}
