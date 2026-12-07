package com.example.piano.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.piano.model.InstrumentVoice
import com.example.piano.model.PianoCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time polyphonic PCM audio engine using AudioTrack + wavetable additive synthesis.
 * Produces Grand Piano, Electric Piano, and Organ timbres plus sample-accurate metronome clicks.
 */
class PolyphonicPianoEngine(
  private val onMetronomeBeat: (Int) -> Unit = {},
) {
  companion object {
    private const val SAMPLE_RATE = 44100
    private const val TABLE_SIZE = 4096
    private const val TABLE_MASK = TABLE_SIZE - 1
    private const val MAX_VOICES = 24
    private const val FRAMES_PER_BUFFER = 512

    private val SINE_TABLE =
      FloatArray(TABLE_SIZE) { idx ->
        sin(2.0 * PI * idx.toDouble() / TABLE_SIZE.toDouble()).toFloat()
      }

    private fun fastSin(phaseNorm: Float): Float {
      val fIdx = (phaseNorm - kotlin.math.floor(phaseNorm)) * TABLE_SIZE
      val i0 = fIdx.toInt() and TABLE_MASK
      val i1 = (i0 + 1) and TABLE_MASK
      val frac = fIdx - i0.toFloat()
      val s0 = SINE_TABLE[i0]
      return s0 + (SINE_TABLE[i1] - s0) * frac
    }
  }

  private class VoiceState {
    var active = false
    var midiNote = 0
    var voice = InstrumentVoice.GRAND_PIANO
    var baseFreq = 440f
    var phase1 = 0f
    var phase2 = 0f
    var phaseInc = 0f
    var phaseInc2 = 0f
    var ageSamples = 0
    var released = false
    var releaseSamples = 0
    var envelope = 0f
    var brightness = 0.5f
    var gain = 1f
  }

  private val voices = Array(MAX_VOICES) { VoiceState() }
  private val voiceLock = Any()

  @Volatile private var currentVoice = InstrumentVoice.GRAND_PIANO
  @Volatile private var masterVolume = 0.85f
  @Volatile private var sustainPedal = false
  @Volatile private var metronomeEnabled = false
  @Volatile private var metronomeBpm = 100

  // Metronome synthesis state (audio-thread only)
  private var metroSampleCounter = 0
  private var metroBeatIndex = 0
  private var metroClickRemaining = 0
  private var metroClickPhase = 0f
  private var metroClickFreq = 1000f
  private var metroClickAmp = 0f

  @Volatile private var isRunning = false
  private var audioThread: Thread? = null
  private var audioTrack: AudioTrack? = null

  fun start() {
    if (isRunning) return
    isRunning = true
    audioThread =
      Thread(
          {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
            val minBufBytes =
              AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
              )
            if (minBufBytes <= 0) {
              isRunning = false
              return@Thread
            }
            val bufferBytes = maxOf(minBufBytes, FRAMES_PER_BUFFER * 2 * 2)
            val track =
              try {
                AudioTrack.Builder()
                  .setAudioAttributes(
                    AudioAttributes.Builder()
                      .setUsage(AudioAttributes.USAGE_MEDIA)
                      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                      .build()
                  )
                  .setAudioFormat(
                    AudioFormat.Builder()
                      .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                      .setSampleRate(SAMPLE_RATE)
                      .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                      .build()
                  )
                  .setBufferSizeInBytes(bufferBytes)
                  .setTransferMode(AudioTrack.MODE_STREAM)
                  .build()
              } catch (_: Throwable) {
                isRunning = false
                return@Thread
              }

            audioTrack = track
            try {
              track.play()
            } catch (_: Throwable) {
              isRunning = false
              track.release()
              return@Thread
            }

            val pcmBuffer = ShortArray(FRAMES_PER_BUFFER)
            while (isRunning) {
              renderBlock(pcmBuffer)
              val written = track.write(pcmBuffer, 0, pcmBuffer.size)
              if (written < 0) break
            }

            try {
              track.stop()
            } catch (_: Throwable) {}
            track.release()
            audioTrack = null
          },
          "AdityaPianoAudioThread",
        )
        .apply { start() }
  }

  fun stop() {
    isRunning = false
    audioThread?.join(300)
    audioThread = null
  }

  fun setVoice(voice: InstrumentVoice) {
    currentVoice = voice
  }

  fun setVolume(volume: Float) {
    masterVolume = volume.coerceIn(0f, 1f)
  }

  fun setSustain(enabled: Boolean) {
    sustainPedal = enabled
    if (!enabled) {
      synchronized(voiceLock) {
        for (v in voices) {
          if (v.active && v.released && v.releaseSamples == 0) {
            v.releaseSamples = 1
          }
        }
      }
    }
  }

  fun setMetronome(enabled: Boolean, bpm: Int) {
    val clampedBpm = bpm.coerceIn(40, 220)
    val wasEnabled = metronomeEnabled
    metronomeBpm = clampedBpm
    metronomeEnabled = enabled
    if (enabled && !wasEnabled) {
      metroSampleCounter = 0
      metroBeatIndex = 0
    }
  }

  fun noteOn(midiNote: Int, velocity: Float = 0.88f) {
    val key = PianoCatalog.keysByMidi[midiNote] ?: return
    val freq = key.frequencyHz.toFloat()
    val voiceType = currentVoice

    synchronized(voiceLock) {
      // Retrigger existing active voice for the same note cleanly, or allocate free slot
      var target = voices.firstOrNull { it.active && it.midiNote == midiNote }
      if (target == null) {
        target = voices.firstOrNull { !it.active }
      }
      if (target == null) {
        // Steal oldest released voice, or oldest voice overall
        target =
          voices.filter { it.released }.maxByOrNull { it.ageSamples }
            ?: voices.maxByOrNull { it.ageSamples }
            ?: voices[0]
      }

      target.active = true
      target.midiNote = midiNote
      target.voice = voiceType
      target.baseFreq = freq
      target.phase1 = 0f
      target.phase2 = 0f
      target.phaseInc = freq / SAMPLE_RATE.toFloat()
      target.phaseInc2 = (freq * 1.0009f) / SAMPLE_RATE.toFloat()
      target.ageSamples = 0
      target.released = false
      target.releaseSamples = 0
      target.envelope = 0f
      // Low notes carry richer overtones; high notes roll off smoothly to avoid aliasing
      target.brightness = ((108 - midiNote).toFloat() / 87f).coerceIn(0.12f, 1.0f)
      // Slight Fletcher-Munson compensation so bass & high treble feel balanced on phone speakers
      val pitchBalance =
        when {
          midiNote < 42 -> 1.18f
          midiNote > 84 -> 0.88f
          else -> 1.0f
        }
      target.gain = velocity.coerceIn(0.2f, 1.0f) * pitchBalance * 0.34f
    }
  }

  fun noteOff(midiNote: Int) {
    synchronized(voiceLock) {
      for (v in voices) {
        if (v.active && v.midiNote == midiNote && !v.released) {
          v.released = true
          v.releaseSamples = if (sustainPedal && v.voice != InstrumentVoice.ORGAN) 0 else 1
        }
      }
    }
  }

  fun allNotesOff() {
    synchronized(voiceLock) {
      for (v in voices) {
        if (v.active) {
          v.released = true
          v.releaseSamples = 1
        }
      }
    }
  }

  private fun renderBlock(out: ShortArray) {
    val vol = masterVolume
    val metroOn = metronomeEnabled
    val samplesPerBeat = (SAMPLE_RATE * 60) / metronomeBpm.coerceIn(40, 220)

    for (i in out.indices) {
      var mix = 0f

      synchronized(voiceLock) {
        for (v in voices) {
          if (!v.active) continue
          mix += synthesizeVoiceSample(v)
        }
      }

      if (metroOn) {
        if (metroSampleCounter == 0) {
          val beatNumber = (metroBeatIndex % 4) + 1
          metroBeatIndex++
          metroClickRemaining = (SAMPLE_RATE * 0.032f).toInt()
          metroClickPhase = 0f
          metroClickFreq = if (beatNumber == 1) 1320f else 880f
          metroClickAmp = if (beatNumber == 1) 0.42f else 0.28f
          onMetronomeBeat(beatNumber)
        }
        metroSampleCounter++
        if (metroSampleCounter >= samplesPerBeat) {
          metroSampleCounter = 0
        }

        if (metroClickRemaining > 0) {
          val env = metroClickRemaining.toFloat() / (SAMPLE_RATE * 0.032f)
          val clickSample =
            fastSin(metroClickPhase) * env * env * metroClickAmp
          metroClickPhase += metroClickFreq / SAMPLE_RATE.toFloat()
          if (metroClickPhase >= 1f) metroClickPhase -= 1f
          metroClickRemaining--
          mix += clickSample
        }
      }

      // Apply master volume and soft saturation to keep multi-finger chords warm & clip-free
      val scaled = mix * vol
      val softClipped = scaled / (1f + abs(scaled) * 0.45f)
      val pcm = (softClipped * 32767f).toInt().coerceIn(-32767, 32767)
      out[i] = pcm.toShort()
    }
  }

  private fun synthesizeVoiceSample(v: VoiceState): Float {
    val ageSec = v.ageSamples.toFloat() / SAMPLE_RATE.toFloat()
    v.ageSamples++

    val p1 = v.phase1
    val p2 = v.phase2
    v.phase1 = (p1 + v.phaseInc).let { if (it >= 1f) it - 1f else it }
    v.phase2 = (p2 + v.phaseInc2).let { if (it >= 1f) it - 1f else it }

    val rawSample: Float
    val env: Float

    when (v.voice) {
      InstrumentVoice.GRAND_PIANO -> {
        val attackSamples = 180f // ~4ms crisp hammer strike
        val attack = if (v.ageSamples < attackSamples) v.ageSamples / attackSamples else 1f
        val decayRate = 0.85f + (1f - v.brightness) * 1.45f
        val bodyDecay = exp(-ageSec * decayRate)
        val hammerBright = exp(-ageSec * 18f) * v.brightness

        // Rich acoustic harmonics with pitch-aware rolloff
        val h1 = fastSin(p1) * 0.62f + fastSin(p2) * 0.18f
        val h2 = fastSin(p1 * 2f) * (0.28f * v.brightness + 0.06f)
        val h3 = fastSin(p1 * 3f) * (0.14f * v.brightness)
        val h4 = if (v.baseFreq * 4f < 14000f) fastSin(p1 * 4f) * (0.08f * hammerBright) else 0f
        val h5 = if (v.baseFreq * 5f < 14000f) fastSin(p1 * 5f) * (0.045f * hammerBright) else 0f
        val thump = if (ageSec < 0.015f) fastSin(p1 * 0.5f) * 0.14f * (1f - ageSec / 0.015f) else 0f

        rawSample = h1 + h2 + h3 + h4 + h5 + thump
        env = computeReleaseEnvelope(v, attack * bodyDecay, releaseSpeed = 0.00028f)
      }

      InstrumentVoice.ELECTRIC_PIANO -> {
        val attackSamples = 220f
        val attack = if (v.ageSamples < attackSamples) v.ageSamples / attackSamples else 1f
        val bodyDecay = exp(-ageSec * 1.05f)
        val tineEnv = exp(-ageSec * 11.5f)
        val tremolo = 0.88f + 0.12f * fastSin(ageSec * 4.5f)

        val warmBody = fastSin(p1) * 0.72f + fastSin(p1 * 2f) * 0.16f + fastSin(p2) * 0.12f
        val bellTine =
          if (v.baseFreq * 7f < 15000f) {
            fastSin(p1 * 7f) * 0.18f * tineEnv * v.brightness
          } else 0f

        rawSample = (warmBody + bellTine) * tremolo
        env = computeReleaseEnvelope(v, attack * bodyDecay, releaseSpeed = 0.00024f)
      }

      InstrumentVoice.ORGAN -> {
        val attackSamples = 320f
        val attack = if (v.ageSamples < attackSamples) v.ageSamples / attackSamples else 1f
        val keyClick = if (ageSec < 0.009f) fastSin(p1 * 5f) * 0.12f * (1f - ageSec / 0.009f) else 0f

        // Tonewheel drawbar recipe: 16' + 8' + 5 1/3' + 4' + 2 2/3' + 2'
        val sub = fastSin(p1 * 0.5f) * 0.25f
        val fund = fastSin(p1) * 0.45f
        val fifth = fastSin(p1 * 1.5f) * 0.16f * v.brightness
        val oct = fastSin(p1 * 2f) * 0.22f * v.brightness
        val twelfth = if (v.baseFreq * 3f < 14000f) fastSin(p1 * 3f) * 0.10f * v.brightness else 0f
        val superOct = if (v.baseFreq * 4f < 14000f) fastSin(p1 * 4f) * 0.08f * v.brightness else 0f

        rawSample = sub + fund + fifth + oct + twelfth + superOct + keyClick
        env = computeReleaseEnvelope(v, attack, releaseSpeed = 0.00065f)
      }
    }

    if (env <= 0.0008f && (v.released || ageSec > 0.2f)) {
      v.active = false
      return 0f
    }

    return rawSample * env * v.gain
  }

  private fun computeReleaseEnvelope(
    v: VoiceState,
    sustainTarget: Float,
    releaseSpeed: Float,
  ): Float {
    if (!v.released) {
      v.envelope = sustainTarget
      return sustainTarget
    }
    // If sustain pedal is down and voice wasn't hard-stopped, let it decay naturally
    if (v.releaseSamples == 0) {
      v.envelope = sustainTarget
      return sustainTarget
    }
    v.releaseSamples++
    v.envelope = (v.envelope * (1f - releaseSpeed * 6f)).coerceAtLeast(0f)
    return v.envelope
  }
}
