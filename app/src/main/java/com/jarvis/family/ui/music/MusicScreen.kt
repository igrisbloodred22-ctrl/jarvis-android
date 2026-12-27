package com.jarvis.family.ui.music

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.MusicTrack
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.settings.SettingsTopBar
import com.jarvis.family.ui.theme.LocalJarvisPalette

@Composable
fun MusicScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val prefs = remember { AppContainer.get(context).prefs }
    val library by viewModel.library.collectAsState(emptyList())
    val current by viewModel.currentTrack.collectAsState(null)
    val status by viewModel.status.collectAsState("")
    val shuffle by prefs.musicShuffle.collectAsState(false)
    val repeat by prefs.musicRepeat.collectAsState(false)
    var search by remember { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.addImported(it) }
    }

    LaunchedEffect(Unit) { viewModel.refresh() }
    val visible = library.filter {
        search.isBlank() || it.title.contains(search, true) || it.artist.contains(search, true)
    }

    Column(Modifier.fillMaxWidth()) {
        SettingsTopBar("E. Music", onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                HolographicCard {
                    SectionTitle("Local music library", accent = palette.accent)
                    if (!viewModel.hasAudioPermission()) {
                        Text("Grant audio permission to browse music stored on this phone.", color = palette.textSecondary, fontSize = 12.sp)
                        Button(onClick = { onRequestPermissions(AppPermissions.mediaAudio()); viewModel.refresh() }) {
                            Text("Grant audio access")
                        }
                    } else {
                        Text(status, color = palette.textSecondary, fontSize = 11.sp)
                    }
                    OutlinedTextField(value = search, onValueChange = { search = it },
                        label = { Text("Search songs or artists") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row {
                        Button(onClick = { viewModel.refresh() }) { Text("Refresh") }
                        TextButton(onClick = { importLauncher.launch(arrayOf("audio/*")) }) { Text("Import audio file") }
                    }
                }
            }
            item {
                HolographicCard(accent = palette.fridayAccent) {
                    SectionTitle("Now playing", accent = palette.fridayAccent)
                    Text(current?.title ?: "Nothing playing", color = palette.textPrimary, fontSize = 15.sp)
                    Text(current?.artist ?: "Use voice: \"Play music\" or tap a song below", color = palette.textSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.previous() }) { Text("⏮ Prev") }
                        TextButton(onClick = { viewModel.play(visible, 0) }) { Text("▶ Play") }
                        TextButton(onClick = { viewModel.pause() }) { Text("⏸ Pause") }
                        TextButton(onClick = { viewModel.resume() }) { Text("▶ Resume") }
                        TextButton(onClick = { viewModel.next() }) { Text("Next ⏭") }
                        TextButton(onClick = { viewModel.stop() }) { Text("⏹ Stop") }
                    }
                }
            }
            item {
                HolographicCard {
                    SectionTitle("Playback preferences", accent = palette.accent)
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    SettingToggle("Shuffle", "Shuffle local tracks during voice playback", shuffle,
                        onCheckedChange = { value ->
                            scope.launch { prefs.setMusicShuffle(value); viewModel.container.musicController.setShuffle(value) }
                        })
                    SettingToggle("Repeat all", "Loop through the playback queue", repeat,
                        onCheckedChange = { value ->
                            scope.launch { prefs.setMusicRepeat(value); viewModel.container.musicController.setRepeat(value) }
                        })
                }
            }
            itemsIndexed(visible) { index, track ->
                TrackRow(track, isCurrent = current?.id == track.id,
                    onPlay = { viewModel.play(visible, index) },
                    onRemove = if (track.isLocalImport) ({ viewModel.removeImported(track.uri) }) else null)
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TrackRow(track: MusicTrack, isCurrent: Boolean, onPlay: () -> Unit, onRemove: (() -> Unit)?) {
    val palette = LocalJarvisPalette.current
    HolographicCard(accent = if (isCurrent) palette.accent else palette.border) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onPlay), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.title, color = if (isCurrent) palette.accent else palette.textPrimary, fontSize = 14.sp)
                Text("${track.artist} · ${track.album}", color = palette.textSecondary, fontSize = 11.sp)
                if (track.durationMs > 0) {
                    val mins = track.durationMs / 60_000
                    val secs = (track.durationMs / 1000) % 60
                    Text("$mins:${secs.toString().padStart(2, '0')}", color = palette.textSecondary, fontSize = 10.sp)
                }
            }
            Text("▶", color = palette.accent, fontSize = 18.sp)
        }
        if (onRemove != null) {
            TextButton(onClick = onRemove) { Text("Remove imported file") }
        }
    }
}
