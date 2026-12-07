package com.example.piano.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary

@Composable
fun PianoStudioScreen(
  viewModel: PianoViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var showLibrarySheet by remember { mutableStateOf(false) }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        viewModel.onAppPaused()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val guideNotes = remember(uiState.selectedChord) {
    uiState.selectedChord?.midiNotes?.toSet() ?: emptySet()
  }

  Scaffold(
    containerColor = StudioBackground,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(StudioSurface, StudioBackground, ColorBlackStudio)
            )
          )
          .padding(innerPadding)
    ) {
      val isCompactHeight = maxHeight < 520.dp

      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 4.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp),
      ) {
        StudioTopHeader(
          lastNoteReadout = uiState.lastNoteReadout,
          recordingsCount = uiState.userRecordings.size,
          isCompactHeight = isCompactHeight,
          onOpenLibrary = { showLibrarySheet = true },
        )

        VoiceSelectorBar(
          selectedVoice = uiState.selectedVoice,
          onSelectVoice = viewModel::selectVoice,
          modifier = Modifier.fillMaxWidth(),
        )

        TransportAndStudioRack(
          uiState = uiState,
          onToggleRecord = viewModel::toggleRecording,
          onTogglePlayPause = viewModel::togglePlayPause,
          onStopPlayback = viewModel::stopPlayback,
          onOpenLibrary = { showLibrarySheet = true },
          onVolumeChange = viewModel::setVolume,
          onToggleMute = viewModel::toggleMute,
          onToggleMetronome = viewModel::toggleMetronome,
          onBpmChange = viewModel::setMetronomeBpm,
        )

        KeyboardUtilityStrip(
          uiState = uiState,
          onShiftOctave = viewModel::shiftOctave,
          onJumpMiddleC = viewModel::jumpToMiddleC,
          onToggleSustain = viewModel::toggleSustain,
          onToggleLabels = viewModel::toggleNoteLabels,
          onToggleBeginnerGuide = viewModel::toggleBeginnerGuide,
          onCycleZoom = viewModel::cycleZoomLevel,
          onSelectChord = viewModel::selectAndPreviewChord,
        )

        KeyboardMinimapStrip(
          scrollWhiteKeyOffset = uiState.scrollWhiteKeyOffset,
          visibleWhiteKeys = uiState.zoomLevel.visibleWhiteKeys,
          activeUserNotes = uiState.activeUserNotes,
          activePlaybackNotes = uiState.activePlaybackNotes,
          guideNotes = guideNotes,
          onScrollOffsetChange = viewModel::setScrollOffset,
        )

        // Hero Piano Keyboard fills remaining height generously
        MultiTouchPianoKeyboard(
          scrollWhiteKeyOffset = uiState.scrollWhiteKeyOffset,
          visibleWhiteKeys = uiState.zoomLevel.visibleWhiteKeys,
          activeUserNotes = uiState.activeUserNotes,
          activePlaybackNotes = uiState.activePlaybackNotes,
          guideNotes = guideNotes,
          showLabels = uiState.showNoteLabels,
          onKeyPressed = viewModel::onKeyPressed,
          onKeyReleased = viewModel::onKeyReleased,
          modifier = Modifier.fillMaxWidth().weight(1f),
        )
      }

      // Floating status toast
      AnimatedVisibility(
        visible = uiState.statusToast != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
      ) {
        uiState.statusToast?.let { msg ->
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, ChampagneGold),
            shadowElevation = 8.dp,
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }

  if (showLibrarySheet) {
    RecordingsLibrarySheet(
      userRecordings = uiState.userRecordings,
      builtInSongs = uiState.builtInSongs,
      loadedTrackId = uiState.loadedTrack?.id,
      playbackState = uiState.playbackState,
      onPlayOrPauseTrack = { track ->
        if (uiState.loadedTrack?.id == track.id && uiState.playbackState == PlaybackState.PLAYING) {
          viewModel.pausePlayback()
        } else {
          viewModel.playTrack(track)
        }
      },
      onRenameRecording = viewModel::renameRecording,
      onDeleteRecording = viewModel::deleteRecording,
      onDismiss = { showLibrarySheet = false },
    )
  }
}

private val ColorBlackStudio = androidx.compose.ui.graphics.Color(0xFF06070B)
