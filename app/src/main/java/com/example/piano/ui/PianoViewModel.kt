package com.example.piano.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.piano.audio.PolyphonicPianoEngine
import com.example.piano.data.RecordingRepository
import com.example.piano.data.StudioPreferences
import com.example.piano.model.BeginnerChord
import com.example.piano.model.InstrumentVoice
import com.example.piano.model.KeyZoomLevel
import com.example.piano.model.NoteEvent
import com.example.piano.model.PianoCatalog
import com.example.piano.model.PianoRecording
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PlaybackState {
  STOPPED,
  PLAYING,
  PAUSED,
}

data class PianoUiState(
  val selectedVoice: InstrumentVoice = InstrumentVoice.GRAND_PIANO,
  val volume: Float = 0.85f,
  val isMuted: Boolean = false,
  val sustainEnabled: Boolean = false,
  val showNoteLabels: Boolean = true,
  val showBeginnerGuide: Boolean = false,
  val selectedChord: BeginnerChord? = null,
  val zoomLevel: KeyZoomLevel = KeyZoomLevel.STANDARD,
  // Center around Middle C (white key index 23)
  val scrollWhiteKeyOffset: Float = 18.5f,
  val activeUserNotes: Set<Int> = emptySet(),
  val activePlaybackNotes: Set<Int> = emptySet(),
  val metronomeEnabled: Boolean = false,
  val metronomeBpm: Int = 100,
  val currentBeat: Int = 0,
  val isRecording: Boolean = false,
  val recordingElapsedMs: Long = 0L,
  val playbackState: PlaybackState = PlaybackState.STOPPED,
  val loadedTrack: PianoRecording? = PianoCatalog.builtInSongs.firstOrNull(),
  val playbackPositionMs: Long = 0L,
  val userRecordings: List<PianoRecording> = emptyList(),
  val builtInSongs: List<PianoRecording> = PianoCatalog.builtInSongs,
  val lastNoteReadout: String = "C4 · Middle C",
  val statusToast: String? = null,
) {
  val allActiveNotes: Set<Int>
    get() = activeUserNotes + activePlaybackNotes
}

class PianoViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = RecordingRepository(application)

  private val _uiState = MutableStateFlow(PianoUiState())
  val uiState: StateFlow<PianoUiState> = _uiState.asStateFlow()

  private val audioEngine =
    PolyphonicPianoEngine(
      onMetronomeBeat = { beat ->
        _uiState.update { it.copy(currentBeat = beat) }
      }
    )

  private val recordingEvents = mutableListOf<NoteEvent>()
  private var recordingStartMs = 0L
  private var recordingTimerJob: Job? = null
  private var playbackJob: Job? = null
  private var chordPreviewJob: Job? = null
  private var toastJob: Job? = null

  init {
    val prefs = repository.loadPreferences()
    val savedRecordings = repository.loadRecordings()
    val initialTrack = savedRecordings.firstOrNull() ?: PianoCatalog.builtInSongs.firstOrNull()

    _uiState.update {
      it.copy(
        selectedVoice = prefs.voice,
        volume = prefs.volume,
        metronomeBpm = prefs.bpm,
        showNoteLabels = prefs.showLabels,
        sustainEnabled = prefs.sustain,
        zoomLevel = prefs.zoom,
        userRecordings = savedRecordings,
        loadedTrack = initialTrack,
      )
    }

    audioEngine.setVoice(prefs.voice)
    audioEngine.setVolume(prefs.volume)
    audioEngine.setSustain(prefs.sustain)
    audioEngine.setMetronome(false, prefs.bpm)
    audioEngine.start()
  }

  override fun onCleared() {
    super.onCleared()
    recordingTimerJob?.cancel()
    playbackJob?.cancel()
    chordPreviewJob?.cancel()
    audioEngine.allNotesOff()
    audioEngine.stop()
  }

  fun onAppPaused() {
    if (_uiState.value.playbackState == PlaybackState.PLAYING) {
      pausePlayback()
    }
    if (_uiState.value.metronomeEnabled) {
      toggleMetronome()
    }
    releaseAllUserNotes()
  }

  fun selectVoice(voice: InstrumentVoice) {
    audioEngine.setVoice(voice)
    _uiState.update { it.copy(selectedVoice = voice) }
    persistPreferences()
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    val muted = clamped <= 0.005f
    audioEngine.setVolume(if (muted) 0f else clamped)
    _uiState.update { it.copy(volume = clamped, isMuted = muted) }
    persistPreferences()
  }

  fun toggleMute() {
    val state = _uiState.value
    val nextMuted = !state.isMuted
    val targetVol = if (nextMuted) 0f else if (state.volume <= 0.05f) 0.75f else state.volume
    audioEngine.setVolume(targetVol)
    _uiState.update {
      it.copy(
        isMuted = nextMuted,
        volume = if (!nextMuted && state.volume <= 0.05f) 0.75f else state.volume,
      )
    }
    persistPreferences()
  }

  fun toggleSustain() {
    val next = !_uiState.value.sustainEnabled
    audioEngine.setSustain(next)
    _uiState.update { it.copy(sustainEnabled = next) }
    persistPreferences()
  }

  fun toggleNoteLabels() {
    val next = !_uiState.value.showNoteLabels
    _uiState.update { it.copy(showNoteLabels = next) }
    persistPreferences()
  }

  fun toggleBeginnerGuide() {
    _uiState.update {
      val next = !it.showBeginnerGuide
      it.copy(showBeginnerGuide = next, selectedChord = if (next) it.selectedChord else null)
    }
  }

  fun cycleZoomLevel() {
    val entries = KeyZoomLevel.entries
    val current = _uiState.value.zoomLevel
    val next = entries[(entries.indexOf(current) + 1) % entries.size]
    val maxOffset = (PianoCatalog.TOTAL_WHITE_KEYS - next.visibleWhiteKeys).coerceAtLeast(0f)
    _uiState.update {
      it.copy(
        zoomLevel = next,
        scrollWhiteKeyOffset = it.scrollWhiteKeyOffset.coerceIn(0f, maxOffset),
      )
    }
    persistPreferences()
  }

  fun setScrollOffset(offsetWhiteKeys: Float) {
    val visible = _uiState.value.zoomLevel.visibleWhiteKeys
    val maxOffset = (PianoCatalog.TOTAL_WHITE_KEYS - visible).coerceAtLeast(0f)
    _uiState.update {
      it.copy(scrollWhiteKeyOffset = offsetWhiteKeys.coerceIn(0f, maxOffset))
    }
  }

  fun shiftOctave(deltaOctaves: Int) {
    val deltaWhiteKeys = deltaOctaves * 7f
    setScrollOffset(_uiState.value.scrollWhiteKeyOffset + deltaWhiteKeys)
  }

  fun jumpToMiddleC() {
    val visible = _uiState.value.zoomLevel.visibleWhiteKeys
    val target = (23f - visible * 0.45f).coerceAtLeast(0f)
    setScrollOffset(target)
  }

  fun onKeyPressed(midiNote: Int) {
    val key = PianoCatalog.keysByMidi[midiNote] ?: return
    audioEngine.noteOn(midiNote)
    val freqInt = key.frequencyHz.roundToInt()
    val readout =
      if (midiNote == PianoCatalog.MIDDLE_C_MIDI) {
        "${key.fullLabel} · Middle C · ${freqInt}Hz"
      } else {
        "${key.fullLabel} · ${freqInt}Hz"
      }

    if (_uiState.value.isRecording) {
      val ts = (SystemClock.elapsedRealtime() - recordingStartMs).coerceAtLeast(0L)
      synchronized(recordingEvents) {
        recordingEvents.add(
          NoteEvent(
            midiNote = midiNote,
            isNoteOn = true,
            timestampMs = ts,
            voice = _uiState.value.selectedVoice,
          )
        )
      }
    }

    _uiState.update {
      it.copy(
        activeUserNotes = it.activeUserNotes + midiNote,
        lastNoteReadout = readout,
      )
    }
  }

  fun onKeyReleased(midiNote: Int) {
    audioEngine.noteOff(midiNote)
    if (_uiState.value.isRecording) {
      val ts = (SystemClock.elapsedRealtime() - recordingStartMs).coerceAtLeast(0L)
      synchronized(recordingEvents) {
        recordingEvents.add(
          NoteEvent(
            midiNote = midiNote,
            isNoteOn = false,
            timestampMs = ts,
            voice = _uiState.value.selectedVoice,
          )
        )
      }
    }
    _uiState.update { it.copy(activeUserNotes = it.activeUserNotes - midiNote) }
  }

  fun releaseAllUserNotes() {
    val active = _uiState.value.activeUserNotes
    if (active.isEmpty()) return
    active.forEach { midi -> onKeyReleased(midi) }
  }

  fun toggleMetronome() {
    val state = _uiState.value
    val next = !state.metronomeEnabled
    audioEngine.setMetronome(next, state.metronomeBpm)
    _uiState.update {
      it.copy(
        metronomeEnabled = next,
        currentBeat = if (next) it.currentBeat else 0,
      )
    }
  }

  fun setMetronomeBpm(bpm: Int) {
    val clamped = bpm.coerceIn(40, 220)
    val enabled = _uiState.value.metronomeEnabled
    audioEngine.setMetronome(enabled, clamped)
    _uiState.update { it.copy(metronomeBpm = clamped) }
    persistPreferences()
  }

  fun toggleRecording() {
    if (_uiState.value.isRecording) {
      stopRecording()
    } else {
      startRecording()
    }
  }

  private fun startRecording() {
    if (_uiState.value.playbackState == PlaybackState.PLAYING) {
      pausePlayback()
    }
    synchronized(recordingEvents) { recordingEvents.clear() }
    recordingStartMs = SystemClock.elapsedRealtime()
    _uiState.update { it.copy(isRecording = true, recordingElapsedMs = 0L) }

    recordingTimerJob?.cancel()
    recordingTimerJob =
      viewModelScope.launch {
        while (isActive && _uiState.value.isRecording) {
          val elapsed = SystemClock.elapsedRealtime() - recordingStartMs
          _uiState.update { it.copy(recordingElapsedMs = elapsed) }
          delay(50L)
        }
      }
  }

  private fun stopRecording() {
    recordingTimerJob?.cancel()
    val totalMs = (SystemClock.elapsedRealtime() - recordingStartMs).coerceAtLeast(300L)
    val state = _uiState.value

    // Ensure all held notes are closed in the recording
    val captured =
      synchronized(recordingEvents) {
        val list = recordingEvents.toMutableList()
        for (heldMidi in state.activeUserNotes) {
          list.add(NoteEvent(heldMidi, isNoteOn = false, timestampMs = totalMs, voice = state.selectedVoice))
        }
        list.sortedBy { it.timestampMs }
      }

    if (captured.isEmpty()) {
      _uiState.update { it.copy(isRecording = false, recordingElapsedMs = 0L) }
      showStatusToast("No notes captured — tap keys while recording")
      return
    }

    val takeNumber = state.userRecordings.size + 1
    val newRecording =
      PianoRecording(
        id = UUID.randomUUID().toString(),
        title = "Studio Take #$takeNumber",
        createdAtMs = System.currentTimeMillis(),
        durationMs = totalMs,
        voice = state.selectedVoice,
        events = captured,
        isBuiltIn = false,
      )

    val updatedList = listOf(newRecording) + state.userRecordings
    viewModelScope.launch(Dispatchers.IO) { repository.saveAllRecordings(updatedList) }

    _uiState.update {
      it.copy(
        isRecording = false,
        recordingElapsedMs = 0L,
        userRecordings = updatedList,
        loadedTrack = newRecording,
        playbackState = PlaybackState.STOPPED,
        playbackPositionMs = 0L,
      )
    }
    showStatusToast("Saved \"${newRecording.title}\" offline")
  }

  fun togglePlayPause() {
    val state = _uiState.value
    when (state.playbackState) {
      PlaybackState.PLAYING -> pausePlayback()
      PlaybackState.PAUSED -> startPlayback(fromPositionMs = state.playbackPositionMs)
      PlaybackState.STOPPED -> {
        val track = state.loadedTrack ?: state.userRecordings.firstOrNull() ?: state.builtInSongs.firstOrNull()
        if (track != null) {
          _uiState.update { it.copy(loadedTrack = track) }
          startPlayback(fromPositionMs = 0L)
        }
      }
    }
  }

  fun playTrack(track: PianoRecording) {
    stopPlayback()
    _uiState.update { it.copy(loadedTrack = track, playbackPositionMs = 0L) }
    startPlayback(fromPositionMs = 0L)
  }

  fun stopPlayback() {
    playbackJob?.cancel()
    playbackJob = null
    clearPlaybackNotes()
    _uiState.update {
      it.copy(
        playbackState = PlaybackState.STOPPED,
        playbackPositionMs = 0L,
      )
    }
  }

  fun pausePlayback() {
    playbackJob?.cancel()
    playbackJob = null
    clearPlaybackNotes()
    _uiState.update { it.copy(playbackState = PlaybackState.PAUSED) }
  }

  fun seekPlayback(positionMs: Long) {
    val track = _uiState.value.loadedTrack ?: return
    val clamped = positionMs.coerceIn(0L, track.durationMs)
    val wasPlaying = _uiState.value.playbackState == PlaybackState.PLAYING
    playbackJob?.cancel()
    clearPlaybackNotes()
    _uiState.update { it.copy(playbackPositionMs = clamped) }
    if (wasPlaying) {
      startPlayback(fromPositionMs = clamped)
    }
  }

  private fun startPlayback(fromPositionMs: Long) {
    val track = _uiState.value.loadedTrack ?: return
    if (track.events.isEmpty()) return

    if (_uiState.value.isRecording) {
      stopRecording()
    }

    // Center keyboard smoothly on the first note of the track if it's far off-screen
    val firstMidi = track.events.firstOrNull { it.isNoteOn }?.midiNote
    if (firstMidi != null) {
      ensureMidiVisible(firstMidi)
    }

    val sortedEvents = track.events.sortedBy { it.timestampMs }
    var nextIndex = sortedEvents.indexOfFirst { it.timestampMs >= fromPositionMs }
    if (nextIndex < 0) nextIndex = sortedEvents.size

    playbackJob?.cancel()
    _uiState.update {
      it.copy(
        playbackState = PlaybackState.PLAYING,
        playbackPositionMs = fromPositionMs,
      )
    }

    playbackJob =
      viewModelScope.launch {
        val startClock = SystemClock.elapsedRealtime() - fromPositionMs
        val currentTrackVoice = _uiState.value.selectedVoice

        while (isActive) {
          val nowPos = SystemClock.elapsedRealtime() - startClock

          while (nextIndex < sortedEvents.size && sortedEvents[nextIndex].timestampMs <= nowPos) {
            val ev = sortedEvents[nextIndex]
            nextIndex++
            if (ev.isNoteOn) {
              // Respect the track's recorded voice or switch seamlessly
              if (ev.voice != _uiState.value.selectedVoice) {
                audioEngine.setVoice(ev.voice)
                _uiState.update { it.copy(selectedVoice = ev.voice) }
              }
              audioEngine.noteOn(ev.midiNote, velocity = 0.85f)
              val key = PianoCatalog.keysByMidi[ev.midiNote]
              _uiState.update {
                it.copy(
                  activePlaybackNotes = it.activePlaybackNotes + ev.midiNote,
                  lastNoteReadout =
                    key?.let { k -> "${k.fullLabel} · ${k.frequencyHz.roundToInt()}Hz" }
                      ?: it.lastNoteReadout,
                )
              }
            } else {
              audioEngine.noteOff(ev.midiNote)
              _uiState.update {
                it.copy(activePlaybackNotes = it.activePlaybackNotes - ev.midiNote)
              }
            }
          }

          if (nowPos >= track.durationMs && nextIndex >= sortedEvents.size) {
            clearPlaybackNotes()
            _uiState.update {
              it.copy(
                playbackState = PlaybackState.STOPPED,
                playbackPositionMs = 0L,
              )
            }
            // Restore user's voice if different
            audioEngine.setVoice(currentTrackVoice)
            break
          }

          _uiState.update { it.copy(playbackPositionMs = nowPos.coerceAtMost(track.durationMs)) }
          delay(16L)
        }
      }
  }

  private fun clearPlaybackNotes() {
    val active = _uiState.value.activePlaybackNotes
    if (active.isNotEmpty()) {
      active.forEach { audioEngine.noteOff(it) }
      _uiState.update { it.copy(activePlaybackNotes = emptySet()) }
    }
  }

  private fun ensureMidiVisible(midi: Int) {
    val key = PianoCatalog.keysByMidi[midi] ?: return
    val visible = _uiState.value.zoomLevel.visibleWhiteKeys
    val currentOffset = _uiState.value.scrollWhiteKeyOffset
    if (key.positionInWhiteKeys < currentOffset || key.positionInWhiteKeys > currentOffset + visible - 1f) {
      setScrollOffset(key.positionInWhiteKeys - visible * 0.4f)
    }
  }

  fun selectAndPreviewChord(chord: BeginnerChord) {
    val prevChord = _uiState.value.selectedChord
    if (prevChord?.name == chord.name) {
      _uiState.update { it.copy(selectedChord = null) }
      return
    }
    _uiState.update { it.copy(selectedChord = chord) }
    chord.midiNotes.firstOrNull()?.let { ensureMidiVisible(it) }

    chordPreviewJob?.cancel()
    clearPlaybackNotes()
    chordPreviewJob =
      viewModelScope.launch {
        for (midi in chord.midiNotes) {
          audioEngine.noteOn(midi, velocity = 0.8f)
          _uiState.update { it.copy(activePlaybackNotes = it.activePlaybackNotes + midi) }
          delay(55L)
        }
        delay(850L)
        for (midi in chord.midiNotes) {
          audioEngine.noteOff(midi)
          _uiState.update { it.copy(activePlaybackNotes = it.activePlaybackNotes - midi) }
        }
      }
  }

  fun renameRecording(recordingId: String, newTitle: String) {
    val cleanTitle = newTitle.trim()
    if (cleanTitle.isEmpty()) return
    val updated =
      _uiState.value.userRecordings.map {
        if (it.id == recordingId) it.copy(title = cleanTitle) else it
      }
    val updatedLoaded =
      _uiState.value.loadedTrack?.let {
        if (it.id == recordingId) it.copy(title = cleanTitle) else it
      }
    _uiState.update { it.copy(userRecordings = updated, loadedTrack = updatedLoaded) }
    viewModelScope.launch(Dispatchers.IO) { repository.saveAllRecordings(updated) }
  }

  fun deleteRecording(recordingId: String) {
    val state = _uiState.value
    if (state.loadedTrack?.id == recordingId && state.playbackState != PlaybackState.STOPPED) {
      stopPlayback()
    }
    val updated = state.userRecordings.filterNot { it.id == recordingId }
    val nextLoaded =
      if (state.loadedTrack?.id == recordingId) {
        updated.firstOrNull() ?: state.builtInSongs.firstOrNull()
      } else {
        state.loadedTrack
      }
    _uiState.update { it.copy(userRecordings = updated, loadedTrack = nextLoaded) }
    viewModelScope.launch(Dispatchers.IO) { repository.saveAllRecordings(updated) }
  }

  private fun showStatusToast(message: String) {
    toastJob?.cancel()
    _uiState.update { it.copy(statusToast = message) }
    toastJob =
      viewModelScope.launch {
        delay(2600L)
        _uiState.update { it.copy(statusToast = null) }
      }
  }

  private fun persistPreferences() {
    val state = _uiState.value
    repository.savePreferences(
      StudioPreferences(
        voice = state.selectedVoice,
        volume = state.volume,
        bpm = state.metronomeBpm,
        showLabels = state.showNoteLabels,
        sustain = state.sustainEnabled,
        zoom = state.zoomLevel,
      )
    )
  }
}
