package com.glassmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.glassmusic.app.data.LocalStore
import com.glassmusic.app.ui.AppUiState
import com.glassmusic.app.ui.components.GlassFilterPill
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.AppleSurface
import com.glassmusic.app.ui.theme.ConnectedGreen
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary
import com.glassmusic.app.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  ui: AppUiState,
  onDismiss: () -> Unit,
  onSaveAndTestUrl: (String) -> Unit,
  onConnectHeaders: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var urlDraft by remember(ui.backendUrl) { mutableStateOf(ui.backendUrl) }
  var headersDraft by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = AppleSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Backend & Account", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }

      Text(
        text = "Backend Server URL",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = "Defaults to the hosted cloud backend (${LocalStore.DEFAULT_BASE_URL}). You can also point to your local PC (http://10.0.2.2:8000 for emulator or LAN IP).",
        style = MaterialTheme.typography.bodyMedium,
      )

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GlassFilterPill(
          label = "Cloud (Render)",
          selected = urlDraft == LocalStore.DEFAULT_BASE_URL,
          onClick = { urlDraft = LocalStore.DEFAULT_BASE_URL },
        )
        GlassFilterPill(
          label = "Emulator (10.0.2.2)",
          selected = urlDraft == "http://10.0.2.2:8000",
          onClick = { urlDraft = "http://10.0.2.2:8000" },
        )
        GlassFilterPill(
          label = "Localhost (adb reverse)",
          selected = urlDraft == "http://127.0.0.1:8000",
          onClick = { urlDraft = "http://127.0.0.1:8000" },
        )
      }

      OutlinedTextField(
        value = urlDraft,
        onValueChange = { urlDraft = it },
        singleLine = true,
        label = { Text("API Base URL") },
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = AppleCrimson,
          unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(AppleCrimson)
          .clickable(enabled = !ui.serverConnecting) { onSaveAndTestUrl(urlDraft) }
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (ui.serverConnecting) "Connecting..." else "Save & Test Server",
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }

      if (ui.serverStatusText.isNotBlank()) {
        Text(
          text = ui.serverStatusText,
          color = if (ui.serverStatusText.startsWith("Connected") || ui.serverStatusText.startsWith("Signed in")) {
            ConnectedGreen
          } else {
            TextSecondary
          },
          fontSize = 13.sp,
        )
      }

      Spacer(Modifier.height(4.dp))
      Text("YouTube Music Account", style = MaterialTheme.typography.titleMedium)

      if (ui.authStatus.authenticated) {
        LiquidGlassCard(shape = RoundedCornerShape(18.dp), fill = ConnectedGreen.copy(alpha = 0.14f)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ConnectedGreen)
            Column(modifier = Modifier.weight(1f)) {
              Text(ui.authStatus.account?.accountName ?: "Connected Account", fontWeight = FontWeight.Bold)
              Text("Mode: ${ui.authStatus.mode}", color = TextSecondary, fontSize = 12.sp)
            }
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(GlassFillElevated)
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onSignOut)
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Sign Out", color = Color(0xFFFCA5A5), fontWeight = FontWeight.SemiBold)
        }
      } else {
        Text(
          text = "Optional: paste Request Headers copied from music.youtube.com DevTools (POST browse) or browser.json to sync your personal library.",
          style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
          value = headersDraft,
          onValueChange = { headersDraft = it },
          minLines = 4,
          maxLines = 6,
          placeholder = { Text("accept: */*\ncookie: ...\nauthorization: SAPISIDHASH ...", color = TextTertiary) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppleCrimson,
            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(GlassFillElevated)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(enabled = headersDraft.isNotBlank() && !ui.serverConnecting) {
              onConnectHeaders(headersDraft)
            }
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Connect YouTube Music", color = TextPrimary, fontWeight = FontWeight.Bold)
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}
