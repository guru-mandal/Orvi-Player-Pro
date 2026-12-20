package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.XmltvEpgParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class XmltvEpgParserTest {
  @Test
  fun parseAndFindCurrentProgramme_matchesActiveWindow() {
    val xml = """
      <tv>
        <programme start="20261220050000 +0000" stop="20261220070000 +0000" channel="news.in">
          <title>Morning News &amp; Weather</title>
        </programme>
      </tv>
    """.trimIndent()

    val programmes = XmltvEpgParser.parse(xml)
    assertEquals(1, programmes.size)
    assertEquals("Morning News & Weather", programmes[0].title)

    val inside = programmes[0].startEpochMs + 60_000L
    val after = programmes[0].stopEpochMs + 60_000L
    assertNotNull(XmltvEpgParser.findCurrentProgramme(programmes, "news.in", inside))
    assertNull(XmltvEpgParser.findCurrentProgramme(programmes, "news.in", after))
  }
}
