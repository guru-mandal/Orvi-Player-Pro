package app.marlboroadvance.mpvex.preferences

import androidx.annotation.StringRes
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.preferences.preference.PreferenceStore
import app.marlboroadvance.mpvex.preferences.preference.getEnum

class AudioPreferences(
  preferenceStore: PreferenceStore,
) {
  val preferredLanguages = preferenceStore.getString("audio_preferred_languages")
  val defaultAudioDelay = preferenceStore.getInt("audio_delay_default")
  val audioPitchCorrection = preferenceStore.getBoolean("audio_pitch_correction", true)
  val audioChannels = preferenceStore.getEnum("audio_channels", AudioChannels.AutoSafe)
  val volumeBoostCap = preferenceStore.getInt("audio_volume_boost_cap", 30)
  val automaticBackgroundPlayback = preferenceStore.getBoolean("automatic_background_playback", false)
  val volumeNormalization = preferenceStore.getBoolean("audio_volume_normalization", false)
  val audioEqualizerPreset = preferenceStore.getEnum("audio_equalizer_preset", AudioEqualizerPreset.Flat)
  val eqPreampDb = preferenceStore.getFloat("audio_eq_preamp_db", 0f)
  val eqBands = preferenceStore.getString("audio_eq_bands", "0,0,0,0,0,0,0,0,0,0")

  fun getEqBandGains(): List<Float> {
    val parsed = eqBands.get().split(",").mapNotNull { it.trim().toFloatOrNull() }
    return List(EQ_FREQUENCIES.size) { index ->
      parsed.getOrNull(index)?.coerceIn(-12f, 12f) ?: 0f
    }
  }

  fun setEqBandGain(index: Int, gainDb: Float) {
    val updated = getEqBandGains().toMutableList()
    if (index in updated.indices) {
      updated[index] = gainDb.coerceIn(-12f, 12f)
      eqBands.set(updated.joinToString(","))
    }
  }

  fun resetCustomEq() {
    eqPreampDb.set(0f)
    eqBands.set("0,0,0,0,0,0,0,0,0,0")
  }

  fun buildAudioFilterChain(
    channels: AudioChannels = audioChannels.get(),
    normalize: Boolean = volumeNormalization.get(),
    eqPreset: AudioEqualizerPreset = audioEqualizerPreset.get(),
    preampDb: Float = eqPreampDb.get(),
    bandGains: List<Float> = getEqBandGains(),
  ): String {
    val filters = mutableListOf<String>()
    if (channels == AudioChannels.ReverseStereo) {
      filters.add(channels.value)
    }
    val lavfiParts = mutableListOf<String>()
    if (normalize) {
      lavfiParts.add("dynaudnorm")
    }
    if (eqPreset == AudioEqualizerPreset.Custom) {
      if (kotlin.math.abs(preampDb) >= 0.5f) {
        lavfiParts.add("volume=${String.format(java.util.Locale.US, "%.1f", preampDb)}dB")
      }
      bandGains.forEachIndexed { idx, gain ->
        if (kotlin.math.abs(gain) >= 0.5f && idx in EQ_FREQUENCIES.indices) {
          val freq = EQ_FREQUENCIES[idx]
          lavfiParts.add("equalizer=f=$freq:width_type=o:width=1:g=${String.format(java.util.Locale.US, "%.1f", gain)}")
        }
      }
    } else if (eqPreset.filter.isNotEmpty()) {
      lavfiParts.add(eqPreset.filter)
    }
    if (lavfiParts.isNotEmpty()) {
      filters.add("lavfi=[${lavfiParts.joinToString(",")}]")
    }
    return filters.joinToString(",")
  }

  companion object {
    val EQ_FREQUENCIES = listOf(31, 63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val EQ_LABELS = listOf("31Hz", "63Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
  }
}

enum class AudioEqualizerPreset(
  val label: String,
  val filter: String,
) {
  Flat("Flat", ""),
  BassBoost("Bass Boost", "bass=g=8:f=110:w=0.6"),
  VocalBoost("Vocal Boost", "equalizer=f=1000:width_type=h:width=800:g=4,equalizer=f=3000:width_type=h:width=1000:g=5"),
  Cinema("Cinema", "bass=g=5:f=100:w=0.7,equalizer=f=2000:width_type=h:width=1200:g=3,treble=g=3:f=8000:w=0.6"),
  Music("Music", "bass=g=4:f=90:w=0.7,equalizer=f=250:width_type=h:width=200:g=2,treble=g=4:f=10000:w=0.7"),
  TrebleBoost("Treble Boost", "treble=g=6:f=6000:w=0.6"),
  Custom("Custom", ""),
}

enum class AudioChannels(
  @StringRes val title: Int,
  val property: String,
  val value: String,
) {
  Auto(R.string.pref_audio_channels_auto, "audio-channels", "auto-safe"),
  AutoSafe(R.string.pref_audio_channels_auto_safe, "audio-channels", "auto"),
  Mono(R.string.pref_audio_channels_mono, "audio-channels", "mono"),
  Stereo(R.string.pref_audio_channels_stereo, "audio-channels", "stereo"),
  ReverseStereo(R.string.pref_audio_channels_stereo_reversed, "af", "pan=[stereo|c0=c1|c1=c0]"),
}
