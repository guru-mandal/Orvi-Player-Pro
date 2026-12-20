package app.marlboroadvance.mpvex

import app.marlboroadvance.mpvex.preferences.AudioEqualizerPreset
import app.marlboroadvance.mpvex.preferences.AudioPreferences
import app.marlboroadvance.mpvex.preferences.GaplessAudioMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEnumsTest {
  @Test
  fun eqBandsAndLabels_haveTenMatchingEntries() {
    assertEquals(10, AudioPreferences.EQ_FREQUENCIES.size)
    assertEquals(AudioPreferences.EQ_FREQUENCIES.size, AudioPreferences.EQ_LABELS.size)
  }

  @Test
  fun gaplessModes_mapToValidMpvValues() {
    assertEquals("no", GaplessAudioMode.Off.mpvValue)
    assertEquals("weak", GaplessAudioMode.Auto.mpvValue)
    assertEquals("yes", GaplessAudioMode.Yes.mpvValue)
  }

  @Test
  fun equalizerPresets_includeFlatAndCustom() {
    assertTrue(AudioEqualizerPreset.entries.contains(AudioEqualizerPreset.Flat))
    assertTrue(AudioEqualizerPreset.entries.contains(AudioEqualizerPreset.Custom))
    assertEquals("", AudioEqualizerPreset.Flat.filter)
    assertTrue(AudioEqualizerPreset.BassBoost.filter.contains("bass="))
  }
}
