package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
  @Test
  fun parse_standardAndFractionalTimestamps_returnsSortedLines() {
    val content = """
      [ti:Sample Song]
      [ar:Test Artist]
      [00:12.50]Second line
      [00:05.1]First line
      [01:02.250]Third line
      [00:20.00]
      [00:08.00][00:30.00]Chorus line
    """.trimIndent()

    val result = LrcParser.parse(content)

    assertEquals(5, result.size)
    assertEquals("First line", result[0].text)
    assertEquals(5.1f, result[0].timestampSec, 0.01f)
    assertEquals("Chorus line", result[1].text)
    assertEquals(8.0f, result[1].timestampSec, 0.01f)
    assertEquals("Second line", result[2].text)
    assertEquals(12.5f, result[2].timestampSec, 0.01f)
    assertEquals("Chorus line", result[3].text)
    assertEquals(30.0f, result[3].timestampSec, 0.01f)
    assertEquals("Third line", result[4].text)
    assertEquals(62.25f, result[4].timestampSec, 0.01f)
  }

  @Test
  fun parse_emptyInput_returnsEmptyList() {
    assertTrue(LrcParser.parse("").isEmpty())
    assertTrue(LrcParser.parse("no timestamps here").isEmpty())
  }

  @Test
  fun findMatchingLrcFile_ignoresStreamsAndBlankPaths() {
    assertNull(LrcParser.findMatchingLrcFile(null))
    assertNull(LrcParser.findMatchingLrcFile(""))
    assertNull(LrcParser.findMatchingLrcFile("https://example.com/song.mp3"))
    assertNull(LrcParser.findMatchingLrcFile("content://media/external/audio/media/1"))
  }
}
