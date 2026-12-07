package com.example.piano.data

import android.content.Context
import com.example.piano.model.InstrumentVoice
import com.example.piano.model.KeyZoomLevel
import com.example.piano.model.NoteEvent
import com.example.piano.model.PianoRecording
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class StudioPreferences(
  val voice: InstrumentVoice = InstrumentVoice.GRAND_PIANO,
  val volume: Float = 0.85f,
  val bpm: Int = 100,
  val showLabels: Boolean = true,
  val sustain: Boolean = false,
  val zoom: KeyZoomLevel = KeyZoomLevel.STANDARD,
)

class RecordingRepository(context: Context) {
  private val recordingsFile = File(context.filesDir, "aditya_piano_recordings.json")
  private val prefs = context.getSharedPreferences("aditya_piano_prefs", Context.MODE_PRIVATE)

  fun loadPreferences(): StudioPreferences {
    val voiceName = prefs.getString("voice", InstrumentVoice.GRAND_PIANO.name)
    val zoomName = prefs.getString("zoom", KeyZoomLevel.STANDARD.name)
    return StudioPreferences(
      voice = InstrumentVoice.entries.firstOrNull { it.name == voiceName } ?: InstrumentVoice.GRAND_PIANO,
      volume = prefs.getFloat("volume", 0.85f).coerceIn(0f, 1f),
      bpm = prefs.getInt("bpm", 100).coerceIn(40, 220),
      showLabels = prefs.getBoolean("show_labels", true),
      sustain = prefs.getBoolean("sustain", false),
      zoom = KeyZoomLevel.entries.firstOrNull { it.name == zoomName } ?: KeyZoomLevel.STANDARD,
    )
  }

  fun savePreferences(preferences: StudioPreferences) {
    prefs
      .edit()
      .putString("voice", preferences.voice.name)
      .putFloat("volume", preferences.volume)
      .putInt("bpm", preferences.bpm)
      .putBoolean("show_labels", preferences.showLabels)
      .putBoolean("sustain", preferences.sustain)
      .putString("zoom", preferences.zoom.name)
      .apply()
  }

  fun loadRecordings(): List<PianoRecording> {
    if (!recordingsFile.exists()) return emptyList()
    return runCatching {
        val raw = recordingsFile.readText()
        if (raw.isBlank()) return emptyList()
        val array = JSONArray(raw)
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val eventsJson = obj.getJSONArray("events")
            val events =
              buildList(eventsJson.length()) {
                for (j in 0 until eventsJson.length()) {
                  val e = eventsJson.getJSONObject(j)
                  val vName = e.optString("voice", InstrumentVoice.GRAND_PIANO.name)
                  val v =
                    InstrumentVoice.entries.firstOrNull { it.name == vName }
                      ?: InstrumentVoice.GRAND_PIANO
                  add(
                    NoteEvent(
                      midiNote = e.getInt("midi"),
                      isNoteOn = e.getBoolean("on"),
                      timestampMs = e.getLong("ts"),
                      voice = v,
                    )
                  )
                }
              }
            val recVoiceName = obj.optString("voice", InstrumentVoice.GRAND_PIANO.name)
            val recVoice =
              InstrumentVoice.entries.firstOrNull { it.name == recVoiceName }
                ?: InstrumentVoice.GRAND_PIANO
            add(
              PianoRecording(
                id = obj.getString("id"),
                title = obj.getString("title"),
                createdAtMs = obj.getLong("createdAt"),
                durationMs = obj.getLong("durationMs"),
                voice = recVoice,
                events = events,
                isBuiltIn = false,
              )
            )
          }
        }
      }
      .getOrDefault(emptyList())
  }

  fun saveAllRecordings(recordings: List<PianoRecording>) {
    val array = JSONArray()
    for (rec in recordings.filter { !it.isBuiltIn }) {
      val obj =
        JSONObject().apply {
          put("id", rec.id)
          put("title", rec.title)
          put("createdAt", rec.createdAtMs)
          put("durationMs", rec.durationMs)
          put("voice", rec.voice.name)
          val evArr = JSONArray()
          for (ev in rec.events) {
            evArr.put(
              JSONObject().apply {
                put("midi", ev.midiNote)
                put("on", ev.isNoteOn)
                put("ts", ev.timestampMs)
                put("voice", ev.voice.name)
              }
            )
          }
          put("events", evArr)
        }
      array.put(obj)
    }
    recordingsFile.writeText(array.toString())
  }
}
