package com.example.piano.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.piano.model.BeginnerChord
import com.example.piano.model.InstrumentVoice
import com.example.piano.model.PianoCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCrimson
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSapphire
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun StudioTopHeader(
  lastNoteReadout: String,
  recordingsCount: Int,
  isCompactHeight: Boolean,
  onOpenLibrary: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = stringResource(R.string.brand_title),
        style =
          MaterialTheme.typography.headlineMedium.copy(
            fontSize = if (isCompactHeight) 17.sp else 20.sp
          ),
        color = ChampagneGold,
        maxLines = 1,
      )
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(StudioEmerald))
          Text(
            text = stringResource(R.string.offline_ready_badge),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextSecondary,
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
      ) {
        Text(
          text = lastNoteReadout,
          style = MaterialTheme.typography.labelMedium,
          color = ChampagneGold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }

      Surface(
        onClick = onOpenLibrary,
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_recordings_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LibraryMusic,
            contentDescription = stringResource(R.string.recordings_library),
            tint = ChampagneGold,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (recordingsCount > 0) "$recordingsCount" else "Songs",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
        }
      }
    }
  }
}

@Composable
fun VoiceSelectorBar(
  selectedVoice: InstrumentVoice,
  onSelectVoice: (InstrumentVoice) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = StudioSurface,
    border = BorderStroke(1.dp, StudioBorder),
  ) {
    Row(
      modifier = Modifier.padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      InstrumentVoice.entries.forEach { voice ->
        val selected = voice == selectedVoice
        val bg by
          animateColorAsState(
            targetValue = if (selected) ChampagneGold else Color.Transparent,
            animationSpec = tween(180),
            label = "voiceBg",
          )
        val fg by
          animateColorAsState(
            targetValue = if (selected) Color(0xFF14110A) else TextSecondary,
            animationSpec = tween(180),
            label = "voiceFg",
          )
        val icon =
          when (voice) {
            InstrumentVoice.GRAND_PIANO -> Icons.Filled.Piano
            InstrumentVoice.ELECTRIC_PIANO -> Icons.Filled.ElectricBolt
            InstrumentVoice.ORGAN -> Icons.Filled.GraphicEq
          }

        Row(
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 40.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(bg)
              .clickable { onSelectVoice(voice) }
              .testTag("voice_${voice.name.lowercase()}")
              .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = voice.displayName,
            tint = fg,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = voice.displayName,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun TransportAndStudioRack(
  uiState: PianoUiState,
  onToggleRecord: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onStopPlayback: () -> Unit,
  onOpenLibrary: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleMute: () -> Unit,
  onToggleMetronome: () -> Unit,
  onBpmChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showTempoSlider by remember { mutableStateOf(false) }

  val pulseTransition = rememberInfiniteTransition(label = "recPulse")
  val recAlpha by
    pulseTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.35f,
      animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
      label = "recAlpha",
    )

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Row 1: Record + Play/Pause/Stop + Loaded Track Pill
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = StudioSurface,
      border = BorderStroke(1.dp, StudioBorder),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Record Button
        Surface(
          onClick = onToggleRecord,
          shape = RoundedCornerShape(10.dp),
          color = if (uiState.isRecording) StudioCrimson.copy(alpha = 0.2f) else StudioSurfaceElevated,
          border =
            BorderStroke(
              1.dp,
              if (uiState.isRecording) StudioCrimson else StudioBorder,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("record_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (uiState.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
              contentDescription =
                if (uiState.isRecording) stringResource(R.string.record_stop)
                else stringResource(R.string.record_start),
              tint = StudioCrimson,
              modifier = Modifier.size(16.dp).alpha(if (uiState.isRecording) recAlpha else 1f),
            )
            Text(
              text =
                if (uiState.isRecording) formatDuration(uiState.recordingElapsedMs)
                else stringResource(R.string.record_start),
              style = MaterialTheme.typography.labelLarge,
              color = if (uiState.isRecording) StudioCrimson else TextPrimary,
            )
          }
        }

        // Play / Pause Button
        val isPlaying = uiState.playbackState == PlaybackState.PLAYING
        Surface(
          onClick = onTogglePlayPause,
          shape = RoundedCornerShape(10.dp),
          color = if (isPlaying) StudioEmerald.copy(alpha = 0.2f) else StudioSurfaceElevated,
          border =
            BorderStroke(
              1.dp,
              if (isPlaying) StudioEmerald else StudioBorder,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("play_pause_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription =
                if (isPlaying) stringResource(R.string.pause_action)
                else stringResource(R.string.play_action),
              tint = if (isPlaying) StudioEmerald else ChampagneGold,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                if (isPlaying) stringResource(R.string.pause_action)
                else stringResource(R.string.play_action),
              style = MaterialTheme.typography.labelLarge,
              color = if (isPlaying) StudioEmerald else TextPrimary,
            )
          }
        }

        if (uiState.playbackState != PlaybackState.STOPPED) {
          IconButton(
            onClick = onStopPlayback,
            modifier = Modifier.size(40.dp).testTag("stop_playback_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Stop,
              contentDescription = stringResource(R.string.stop_action),
              tint = TextSecondary,
            )
          }
        }

        // Loaded track info + progress
        val track = uiState.loadedTrack
        Column(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable { onOpenLibrary() }
              .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
          Text(
            text = track?.title ?: "Ready to Record",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val total = track?.durationMs ?: 0L
          val pos = uiState.playbackPositionMs
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${formatDuration(pos)} / ${formatDuration(total)}",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
            if (total > 0L) {
              val progress = (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
              Box(
                modifier =
                  Modifier.weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(StudioSurfaceHighlight)
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(progress)
                      .height(3.dp)
                      .background(if (isPlaying) StudioEmerald else ChampagneGold)
                )
              }
            }
          }
        }
      }
    }

    // Row 2: Metronome + Master Volume
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Metronome card
      Surface(
        modifier = Modifier.weight(1.15f),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border =
          BorderStroke(
            1.dp,
            if (uiState.metronomeEnabled) ChampagneGold.copy(alpha = 0.65f) else StudioBorder,
          ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable { onToggleMetronome() }
                .minimumInteractiveComponentSize()
                .padding(horizontal = 6.dp)
                .testTag("metronome_toggle_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Timer,
              contentDescription = stringResource(R.string.metronome_title),
              tint = if (uiState.metronomeEnabled) ChampagneGold else TextSecondary,
              modifier = Modifier.size(16.dp),
            )
            // 4-Beat LED dots
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              for (b in 1..4) {
                val activeBeat = uiState.metronomeEnabled && uiState.currentBeat == b
                val dotColor =
                  when {
                    activeBeat && b == 1 -> ChampagneGold
                    activeBeat -> StudioEmerald
                    else -> StudioSurfaceHighlight
                  }
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onBpmChange(uiState.metronomeBpm - 5) },
              modifier = Modifier.size(34.dp).testTag("bpm_decrease_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = "Decrease tempo",
                tint = TextSecondary,
                modifier = Modifier.size(15.dp),
              )
            }
            Text(
              text = "${uiState.metronomeBpm}",
              style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
              color = if (uiState.metronomeEnabled) ChampagneGold else TextPrimary,
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .clickable { showTempoSlider = !showTempoSlider }
                  .padding(horizontal = 4.dp, vertical = 4.dp)
                  .testTag("bpm_value_button"),
            )
            IconButton(
              onClick = { onBpmChange(uiState.metronomeBpm + 5) },
              modifier = Modifier.size(34.dp).testTag("bpm_increase_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Increase tempo",
                tint = TextSecondary,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }
      }

      // Master Volume card
      Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onToggleMute,
            modifier = Modifier.size(36.dp).testTag("volume_mute_button"),
          ) {
            Icon(
              imageVector =
                if (uiState.isMuted || uiState.volume <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff
                else Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = stringResource(R.string.volume_label),
              tint = if (uiState.isMuted) StudioCrimson else ChampagneGold,
              modifier = Modifier.size(17.dp),
            )
          }
          Slider(
            value = if (uiState.isMuted) 0f else uiState.volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors =
              SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = StudioSurfaceHighlight,
              ),
            modifier = Modifier.weight(1f).height(28.dp).testTag("volume_slider"),
          )
          Text(
            text = "${((if (uiState.isMuted) 0f else uiState.volume) * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(end = 4.dp),
          )
        }
      }
    }

    // Optional expandable fine-tempo slider
    AnimatedVisibility(
      visible = showTempoSlider,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.metronome_bpm_format, uiState.metronomeBpm),
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGold,
          )
          Slider(
            value = uiState.metronomeBpm.toFloat(),
            onValueChange = { onBpmChange(it.roundToInt()) },
            valueRange = 40f..220f,
            colors =
              SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = StudioSurfaceHighlight,
              ),
            modifier = Modifier.weight(1f).height(28.dp),
          )
        }
      }
    }
  }
}

@Composable
fun KeyboardUtilityStrip(
  uiState: PianoUiState,
  onShiftOctave: (Int) -> Unit,
  onJumpMiddleC: () -> Unit,
  onToggleSustain: () -> Unit,
  onToggleLabels: () -> Unit,
  onToggleBeginnerGuide: () -> Unit,
  onCycleZoom: () -> Unit,
  onSelectChord: (BeginnerChord) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Octave Left / Middle C / Right
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { onShiftOctave(-1) },
            modifier = Modifier.size(38.dp).testTag("octave_down_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = stringResource(R.string.octave_down),
              tint = TextPrimary,
            )
          }
          Text(
            text = "C4",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ChampagneGold,
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .clickable { onJumpMiddleC() }
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("jump_middle_c_button"),
          )
          IconButton(
            onClick = { onShiftOctave(1) },
            modifier = Modifier.size(38.dp).testTag("octave_up_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = stringResource(R.string.octave_up),
              tint = TextPrimary,
            )
          }
        }
      }

      UtilityToggleChip(
        label = stringResource(R.string.sustain_label),
        icon = Icons.Filled.Tune,
        active = uiState.sustainEnabled,
        activeColor = ChampagneGold,
        onClick = onToggleSustain,
        tag = "sustain_toggle_button",
      )

      UtilityToggleChip(
        label = stringResource(R.string.labels_label),
        icon = null,
        active = uiState.showNoteLabels,
        activeColor = StudioEmerald,
        onClick = onToggleLabels,
        tag = "labels_toggle_button",
      )

      UtilityToggleChip(
        label = stringResource(R.string.beginner_guide_label),
        icon = Icons.Filled.School,
        active = uiState.showBeginnerGuide,
        activeColor = StudioSapphire,
        onClick = onToggleBeginnerGuide,
        tag = "beginner_guide_toggle",
      )

      UtilityToggleChip(
        label = uiState.zoomLevel.label,
        icon = Icons.Filled.ZoomIn,
        active = false,
        activeColor = ChampagneGold,
        onClick = onCycleZoom,
        tag = "zoom_cycle_button",
      )
    }

    AnimatedVisibility(
      visible = uiState.showBeginnerGuide,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioSapphire.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Chords:",
            style = MaterialTheme.typography.labelMedium,
            color = StudioSapphire,
            modifier = Modifier.padding(end = 2.dp),
          )
          PianoCatalog.beginnerChords.forEach { chord ->
            val selected = uiState.selectedChord?.name == chord.name
            Surface(
              onClick = { onSelectChord(chord) },
              shape = RoundedCornerShape(8.dp),
              color = if (selected) StudioSapphire.copy(alpha = 0.25f) else StudioSurfaceElevated,
              border = BorderStroke(1.dp, if (selected) StudioSapphire else StudioBorder),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = chord.name,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                  color = if (selected) StudioSapphire else TextPrimary,
                )
                Text(
                  text = chord.subtitle,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = TextMuted,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UtilityToggleChip(
  label: String,
  icon: ImageVector?,
  active: Boolean,
  activeColor: Color,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (active) activeColor.copy(alpha = 0.18f) else StudioSurfaceElevated,
    border = BorderStroke(1.dp, if (active) activeColor else StudioBorder),
    modifier = Modifier.defaultMinSize(minHeight = 38.dp).testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (active) activeColor else TextSecondary,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
        color = if (active) activeColor else TextSecondary,
        maxLines = 1,
      )
    }
  }
}

fun formatDuration(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val mins = totalSec / 60L
  val secs = totalSec % 60L
  return "%02d:%02d".format(mins, secs)
}
