package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.media.XtreamCodesHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XtreamCodesHelperTest {
  @Test
  fun buildM3uPlusUrl_normalizesServerAndEncodesCredentials() {
    val url = XtreamCodesHelper.buildM3uPlusUrl(
      serverUrl = "tv.example.com:8080/",
      username = "user name",
      password = "p@ss",
    )
    assertEquals(
      "http://tv.example.com:8080/get.php?username=user+name&password=p%40ss&type=m3u_plus&output=ts",
      url,
    )
  }

  @Test
  fun buildM3uPlusUrl_rejectsMissingFields() {
    assertNull(XtreamCodesHelper.buildM3uPlusUrl("", "u", "p"))
    assertNull(XtreamCodesHelper.buildM3uPlusUrl("http://a.com", "", "p"))
    assertNull(XtreamCodesHelper.buildM3uPlusUrl("http://a.com", "u", " "))
  }
}
