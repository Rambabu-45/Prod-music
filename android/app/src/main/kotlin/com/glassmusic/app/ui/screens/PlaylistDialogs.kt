package com.glassmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.LocalPlaylist
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.AppleSurfaceHigh
import com.glassmusic.app.ui.theme.ConnectedGreen
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary

@Composable
fun CreatePlaylistDialog(
  authenticated: Boolean,
  onDismiss: () -> Unit,
  onCreate: (title: String, description: String, cloud: Boolean) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var cloud by remember { mutableStateOf(authenticated) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AppleSurfaceHigh,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = { Text("New Playlist", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          singleLine = true,
          label = { Text("Playlist name") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description (optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
        if (authenticated) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = cloud, onCheckedChange = { cloud = it })
            Text("Create on YouTube Music", color = TextPrimary, fontSize = 13.5.sp)
          }
        }
      }
    },
    confirmButton = {
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(AppleCrimson)
          .clickable(enabled = title.isNotBlank()) {
            onCreate(title, description, cloud)
            onDismiss()
          }
          .padding(horizontal = 18.dp, vertical = 8.dp),
      ) {
        Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TextSecondary)
      }
    },
  )
}

@Composable
fun AddToPlaylistDialog(
  track: MediaItem,
  localPlaylists: List<LocalPlaylist>,
  ytmPlaylists: List<MediaItem>,
  onDismiss: () -> Unit,
  onSelectLocal: (String, MediaItem) -> Unit,
  onSelectYtm: (String, MediaItem) -> Unit,
  onCreateNew: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AppleSurfaceHigh,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = { Text("Add to Playlist", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Track: ${track.title}", color = TextPrimary, fontSize = 13.5.sp)
        localPlaylists.forEach { pl ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(GlassFillElevated)
              .clickable {
                onSelectLocal(pl.id, track)
                onDismiss()
              }
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(pl.title, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text("Local", color = TextSecondary, fontSize = 12.sp)
          }
        }
        ytmPlaylists.forEach { pl ->
          val pid = pl.playlistId ?: pl.browseId?.removePrefix("VL")
          if (!pid.isNullOrBlank()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(GlassFillElevated)
                .clickable {
                  onSelectYtm(pid, track)
                  onDismiss()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(pl.title, color = TextPrimary, fontWeight = FontWeight.SemiBold)
              Text("YTM", color = ConnectedGreen, fontSize = 12.sp)
            }
          }
        }
        if (localPlaylists.isEmpty() && ytmPlaylists.isEmpty()) {
          Text("No playlists yet. Create one first.", fontSize = 13.sp)
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onDismiss()
          onCreateNew()
        },
      ) {
        Text("New Playlist", color = AppleCrimson, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = TextSecondary)
      }
    },
  )
}
