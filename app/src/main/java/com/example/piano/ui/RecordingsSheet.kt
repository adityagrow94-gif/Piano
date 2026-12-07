package com.example.piano.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.piano.model.PianoRecording
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCrimson
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingsLibrarySheet(
  userRecordings: List<PianoRecording>,
  builtInSongs: List<PianoRecording>,
  loadedTrackId: String?,
  playbackState: PlaybackState,
  onPlayOrPauseTrack: (PianoRecording) -> Unit,
  onRenameRecording: (String, String) -> Unit,
  onDeleteRecording: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var editingTarget by remember { mutableStateOf<PianoRecording?>(null) }
  var editText by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = StudioSurface,
    contentColor = TextPrimary,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Text(
          text = stringResource(R.string.recordings_library),
          style = MaterialTheme.typography.titleMedium,
          color = ChampagneGold,
        )
        Spacer(modifier = Modifier.height(4.dp))
      }

      if (userRecordings.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = ChampagneGold.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp),
              )
              Text(
                text = stringResource(R.string.no_recordings_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = stringResource(R.string.no_recordings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }
      } else {
        items(userRecordings, key = { it.id }) { rec ->
          TrackListItem(
            track = rec,
            isActiveTrack = rec.id == loadedTrackId,
            isPlaying = rec.id == loadedTrackId && playbackState == PlaybackState.PLAYING,
            onPlayPause = { onPlayOrPauseTrack(rec) },
            onRename = {
              editingTarget = rec
              editText = rec.title
            },
            onDelete = { onDeleteRecording(rec.id) },
          )
        }
      }

      item {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Offline Practice Melodies",
          style = MaterialTheme.typography.titleMedium,
          color = TextSecondary,
        )
      }

      items(builtInSongs, key = { it.id }) { song ->
        TrackListItem(
          track = song,
          isActiveTrack = song.id == loadedTrackId,
          isPlaying = song.id == loadedTrackId && playbackState == PlaybackState.PLAYING,
          onPlayPause = { onPlayOrPauseTrack(song) },
          onRename = null,
          onDelete = null,
        )
      }
    }
  }

  val target = editingTarget
  if (target != null) {
    AlertDialog(
      onDismissRequest = { editingTarget = null },
      containerColor = StudioSurfaceElevated,
      title = { Text(stringResource(R.string.rename_recording), color = TextPrimary) },
      text = {
        OutlinedTextField(
          value = editText,
          onValueChange = { editText = it },
          singleLine = true,
          label = { Text("Title") },
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onRenameRecording(target.id, editText)
            editingTarget = null
          }
        ) {
          Text(stringResource(R.string.save_action), color = ChampagneGold)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingTarget = null }) {
          Text(stringResource(R.string.cancel_action), color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun TrackListItem(
  track: PianoRecording,
  isActiveTrack: Boolean,
  isPlaying: Boolean,
  onPlayPause: () -> Unit,
  onRename: (() -> Unit)?,
  onDelete: (() -> Unit)?,
) {
  Surface(
    onClick = onPlayPause,
    shape = RoundedCornerShape(12.dp),
    color = if (isActiveTrack) StudioSurfaceElevated else StudioSurface,
    border = BorderStroke(1.dp, if (isPlaying) StudioEmerald else if (isActiveTrack) ChampagneGold else StudioBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPlaying) StudioEmerald.copy(alpha = 0.2f) else ChampagneGold.copy(alpha = 0.14f),
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (isPlaying) "Pause" else "Play",
          tint = if (isPlaying) StudioEmerald else ChampagneGold,
          modifier = Modifier.padding(8.dp).size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = "${track.voice.displayName} · ${formatDuration(track.durationMs)}",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
        }
      }

      if (onRename != null) {
        IconButton(onClick = onRename, modifier = Modifier.size(40.dp)) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = stringResource(R.string.rename_recording),
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (onDelete != null) {
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = stringResource(R.string.delete_recording),
            tint = StudioCrimson.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
