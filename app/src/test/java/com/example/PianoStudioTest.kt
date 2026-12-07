package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.piano.data.RecordingRepository
import com.example.piano.data.StudioPreferences
import com.example.piano.model.InstrumentVoice
import com.example.piano.model.KeyZoomLevel
import com.example.piano.model.NoteEvent
import com.example.piano.model.PianoCatalog
import com.example.piano.model.PianoRecording
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PianoStudioTest {

  @Test
  fun pianoCatalog_hasExact88KeysAndFrequencies() {
    assertEquals(88, PianoCatalog.all88Keys.size)
    assertEquals(52, PianoCatalog.whiteKeys.size)
    assertEquals(36, PianoCatalog.blackKeys.size)

    val a0 = PianoCatalog.keysByMidi[21]!!
    assertEquals("A0", a0.fullLabel)
    assertEquals(27.5, a0.frequencyHz, 0.01)
    assertFalse(a0.isBlack)

    val a4 = PianoCatalog.keysByMidi[69]!!
    assertEquals("A4", a4.fullLabel)
    assertEquals(440.0, a4.frequencyHz, 0.001)

    val c8 = PianoCatalog.keysByMidi[108]!!
    assertEquals("C8", c8.fullLabel)
    assertEquals(4186.01, c8.frequencyHz, 0.05)

    assertTrue(PianoCatalog.builtInSongs.isNotEmpty())
  }

  @Test
  fun recordingRepository_persistsRecordingsAndPrefsOffline() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = RecordingRepository(context)

    val prefs =
      StudioPreferences(
        voice = InstrumentVoice.ELECTRIC_PIANO,
        volume = 0.65f,
        bpm = 128,
        showLabels = false,
        sustain = true,
        zoom = KeyZoomLevel.WIDE,
      )
    repo.savePreferences(prefs)
    val loadedPrefs = repo.loadPreferences()
    assertEquals(InstrumentVoice.ELECTRIC_PIANO, loadedPrefs.voice)
    assertEquals(128, loadedPrefs.bpm)
    assertTrue(loadedPrefs.sustain)
    assertEquals(KeyZoomLevel.WIDE, loadedPrefs.zoom)

    val recording =
      PianoRecording(
        id = "rec_1",
        title = "Test Take",
        createdAtMs = 1000L,
        durationMs = 800L,
        voice = InstrumentVoice.ORGAN,
        events =
          listOf(
            NoteEvent(60, true, 0L, InstrumentVoice.ORGAN),
            NoteEvent(60, false, 700L, InstrumentVoice.ORGAN),
          ),
      )
    repo.saveAllRecordings(listOf(recording))
    val loaded = repo.loadRecordings()
    assertEquals(1, loaded.size)
    assertEquals("Test Take", loaded[0].title)
    assertEquals(InstrumentVoice.ORGAN, loaded[0].voice)
    assertEquals(2, loaded[0].events.size)
  }
}
