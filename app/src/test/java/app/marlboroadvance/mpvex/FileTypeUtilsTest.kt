package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.utils.storage.FileTypeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTypeUtilsTest {
  @Test
  fun allVideoExtensions_haveMediaMimeType() {
    assertEquals(24, FileTypeUtils.VIDEO_EXTENSIONS.size)
    FileTypeUtils.VIDEO_EXTENSIONS.forEach { ext ->
      assertTrue("Expected video extension $ext", FileTypeUtils.isVideoExtension(ext))
      assertNotNull("Missing MIME type for video .$ext", FileTypeUtils.getMediaMimeTypeFromExtension(ext))
    }
  }

  @Test
  fun allAudioExtensions_haveAudioMimeType() {
    assertEquals(26, FileTypeUtils.AUDIO_EXTENSIONS.size)
    FileTypeUtils.AUDIO_EXTENSIONS.forEach { ext ->
      assertTrue("Expected audio extension $ext", FileTypeUtils.isAudioExtension(ext))
      val mime = FileTypeUtils.getMediaMimeTypeFromExtension(ext)
      assertNotNull("Missing MIME type for audio .$ext", mime)
      assertTrue("Expected audio/* MIME for .$ext, got $mime", mime!!.startsWith("audio/"))
    }
  }

  @Test
  fun subtitleExtensions_includeExtendedFormats() {
    assertTrue(FileTypeUtils.SUBTITLE_EXTENSIONS.containsAll(listOf("srt", "ass", "ssa", "vtt", "sub", "idx", "sup", "smi", "ttml")))
  }

  @Test
  fun nonMediaExtensions_returnNullMediaMimeType() {
    assertNull(FileTypeUtils.getMediaMimeTypeFromExtension("zip"))
    assertNull(FileTypeUtils.getMediaMimeTypeFromExtension("pdf"))
    assertNull(FileTypeUtils.getMediaMimeTypeFromExtension("txt"))
  }
}
