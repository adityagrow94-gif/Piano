package com.example.piano.model

import kotlin.math.pow

enum class InstrumentVoice(val displayName: String, val shortLabel: String) {
  GRAND_PIANO("Grand Piano", "Grand"),
  ELECTRIC_PIANO("Electric Piano", "E-Piano"),
  ORGAN("Organ", "Organ"),
}

enum class KeyZoomLevel(val label: String, val visibleWhiteKeys: Float) {
  COMPACT("14 Keys", 14f),
  STANDARD("10 Keys", 10f),
  WIDE("7 Keys", 7f),
}

data class PianoKey(
  val midiNote: Int,
  val noteName: String,
  val octave: Int,
  val fullLabel: String,
  val isBlack: Boolean,
  val frequencyHz: Double,
  val whiteKeyIndex: Int,
  /** Left edge position measured in white-key width units (0f..52f). */
  val positionInWhiteKeys: Float,
)

data class NoteEvent(
  val midiNote: Int,
  val isNoteOn: Boolean,
  val timestampMs: Long,
  val voice: InstrumentVoice,
)

data class PianoRecording(
  val id: String,
  val title: String,
  val createdAtMs: Long,
  val durationMs: Long,
  val voice: InstrumentVoice,
  val events: List<NoteEvent>,
  val isBuiltIn: Boolean = false,
)

data class BeginnerChord(
  val name: String,
  val subtitle: String,
  val midiNotes: List<Int>,
)

object PianoCatalog {
  private val NOTE_NAMES =
    arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
  private val BLACK_SEMITONES = setOf(1, 3, 6, 8, 10)

  val all88Keys: List<PianoKey> by lazy { build88Keys() }
  val whiteKeys: List<PianoKey> by lazy { all88Keys.filter { !it.isBlack } }
  val blackKeys: List<PianoKey> by lazy { all88Keys.filter { it.isBlack } }
  val keysByMidi: Map<Int, PianoKey> by lazy { all88Keys.associateBy { it.midiNote } }

  const val TOTAL_WHITE_KEYS = 52
  const val MIDDLE_C_MIDI = 60

  val beginnerChords: List<BeginnerChord> =
    listOf(
      BeginnerChord("C Maj", "C · E · G", listOf(60, 64, 67)),
      BeginnerChord("G Maj", "G · B · D", listOf(55, 59, 62)),
      BeginnerChord("A Min", "A · C · E", listOf(57, 60, 64)),
      BeginnerChord("F Maj", "F · A · C", listOf(53, 57, 60)),
      BeginnerChord("D Min", "D · F · A", listOf(62, 65, 69)),
      BeginnerChord("E Min", "E · G · B", listOf(64, 67, 71)),
      BeginnerChord("C7", "C · E · G · B♭", listOf(60, 64, 67, 70)),
    )

  val builtInSongs: List<PianoRecording> by lazy {
    listOf(
      buildSong(
        id = "builtin_ode_to_joy",
        title = "Ode to Joy (Beginner)",
        voice = InstrumentVoice.GRAND_PIANO,
        notes =
          listOf(
            // E E F G | G F E D | C C D E | E. D D
            64 to 420L,
            64 to 420L,
            65 to 420L,
            67 to 420L,
            67 to 420L,
            65 to 420L,
            64 to 420L,
            62 to 420L,
            60 to 420L,
            60 to 420L,
            62 to 420L,
            64 to 420L,
            64 to 630L,
            62 to 210L,
            62 to 750L,
          ),
      ),
      buildSong(
        id = "builtin_twinkle",
        title = "Twinkle Twinkle",
        voice = InstrumentVoice.ELECTRIC_PIANO,
        notes =
          listOf(
            60 to 420L,
            60 to 420L,
            67 to 420L,
            67 to 420L,
            69 to 420L,
            69 to 420L,
            67 to 760L,
            65 to 420L,
            65 to 420L,
            64 to 420L,
            64 to 420L,
            62 to 420L,
            62 to 420L,
            60 to 760L,
          ),
      ),
      buildSong(
        id = "builtin_fur_elise",
        title = "Für Elise (Theme)",
        voice = InstrumentVoice.GRAND_PIANO,
        notes =
          listOf(
            76 to 260L,
            75 to 260L,
            76 to 260L,
            75 to 260L,
            76 to 260L,
            71 to 260L,
            74 to 260L,
            72 to 260L,
            69 to 620L,
            60 to 260L,
            64 to 260L,
            69 to 260L,
            71 to 620L,
            64 to 260L,
            68 to 260L,
            71 to 260L,
            72 to 700L,
          ),
      ),
    )
  }

  private fun buildSong(
    id: String,
    title: String,
    voice: InstrumentVoice,
    notes: List<Pair<Int, Long>>,
  ): PianoRecording {
    val events = mutableListOf<NoteEvent>()
    var cursor = 0L
    for ((midi, dur) in notes) {
      events.add(NoteEvent(midi, isNoteOn = true, timestampMs = cursor, voice = voice))
      val releaseAt = cursor + (dur * 85L / 100L)
      events.add(NoteEvent(midi, isNoteOn = false, timestampMs = releaseAt, voice = voice))
      cursor += dur
    }
    return PianoRecording(
      id = id,
      title = title,
      createdAtMs = 0L,
      durationMs = cursor,
      voice = voice,
      events = events,
      isBuiltIn = true,
    )
  }

  private fun build88Keys(): List<PianoKey> {
    val list = ArrayList<PianoKey>(88)
    var whiteIdx = 0
    for (midi in 21..108) {
      val semitone = midi % 12
      val octave = (midi / 12) - 1
      val name = NOTE_NAMES[semitone]
      val isBlack = semitone in BLACK_SEMITONES
      val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)

      val pos =
        if (!isBlack) {
          val p = whiteIdx.toFloat()
          whiteIdx++
          p
        } else {
          // Real piano black-key offset relative to the white key immediately to its left (whiteIdx - 1)
          val centerOffset =
            when (semitone) {
              1 -> 0.63f // C#
              3 -> 0.77f // D#
              6 -> 0.61f // F#
              8 -> 0.70f // G#
              10 -> 0.79f // A#
              else -> 0.70f
            }
          (whiteIdx - 1) + centerOffset - 0.30f // half of 0.60 black key width
        }

      list.add(
        PianoKey(
          midiNote = midi,
          noteName = name,
          octave = octave,
          fullLabel = "$name$octave",
          isBlack = isBlack,
          frequencyHz = freq,
          whiteKeyIndex = if (!isBlack) whiteIdx - 1 else whiteIdx - 1,
          positionInWhiteKeys = pos,
        )
      )
    }
    return list
  }
}
