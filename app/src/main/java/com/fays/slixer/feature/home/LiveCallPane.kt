package com.fays.slixer.feature.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import io.livekit.android.compose.local.RoomScope
import io.livekit.android.compose.state.rememberTracks
import io.livekit.android.compose.ui.VideoTrackView

@Composable
fun LiveCallPane(video: Boolean, conversationId: String?, viewModel: CallViewModel = hiltViewModel(), onLeave: (() -> Unit)? = null) {
    val credentials by viewModel.credentials.collectAsState()
    val error by viewModel.error.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val context = LocalContext.current
    var startAfterPermission by remember { mutableStateOf(false) }
    val permissions = remember(video) { if (video) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA) else arrayOf(Manifest.permission.RECORD_AUDIO) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (permissions.all { grants[it] == true }) startAfterPermission = true
    }
    LaunchedEffect(startAfterPermission, conversationId) {
        if (startAfterPermission && conversationId != null) { startAfterPermission = false; viewModel.join(conversationId) }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (video) "Video call • Global Chat" else "Voice call • Global Chat", style = MaterialTheme.typography.headlineSmall)
        when {
            credentials != null -> {
                val joined = credentials!!
                RoomScope(url = joined.url, token = joined.token, audio = true, video = video, connect = true) {
                    val tracks by rememberTracks()
                    if (video) LazyColumn(Modifier.weight(1f)) {
                        items(tracks) { track -> VideoTrackView(trackReference = track, modifier = Modifier.fillMaxWidth().height(300.dp)) }
                    } else Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text("Connected to ${joined.room}")
                        Text("Audio is live. Other room participants will appear here.")
                    }
                }
                Button(onClick = { viewModel.leave(); onLeave?.invoke() }) { Text("Leave call") }
            }
            else -> {
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
                if (conversationId == null) Text("Preparing your secure call room…")
                Button(enabled = conversationId != null && !busy, onClick = {
                    if (permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) startAfterPermission = true
                    else permissionLauncher.launch(permissions)
                }) { Text(if (busy) "Connecting…" else if (video) "Start video call" else "Start voice call") }
            }
        }
    }
}
