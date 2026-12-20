package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.SubtitleSearchHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleSearchHelperTest {
  @Test
  fun cleanTitleForSearch_stripsExtensionAndReleaseNoise() {
    val cleaned = SubtitleSearchHelper.cleanTitleForSearch(
      "Inception.2010.1080p.BluRay.x265.10bit.AAC-YIFY[TGx].mkv",
    )
    assertEquals("Inception 2010", cleaned)
  }

  @Test
  fun cleanTitleForSearch_handlesBlankAndNull() {
    assertEquals("", SubtitleSearchHelper.cleanTitleForSearch(null))
    assertEquals("", SubtitleSearchHelper.cleanTitleForSearch("   "))
  }

  @Test
  fun buildUrls_encodeCleanedQuery() {
    val openSub = SubtitleSearchHelper.buildOpenSubtitlesUrl("Interstellar.2014.4K.HDR.mkv")
    val subDl = SubtitleSearchHelper.buildSubDlUrl("Interstellar.2014.4K.HDR.mkv")
    assertTrue(openSub.startsWith("https://www.opensubtitles.com/"))
    assertTrue(openSub.contains("Interstellar+2014"))
    assertTrue(subDl.startsWith("https://subdl.com/search?query="))
    assertTrue(subDl.contains("Interstellar+2014"))
  }
}
