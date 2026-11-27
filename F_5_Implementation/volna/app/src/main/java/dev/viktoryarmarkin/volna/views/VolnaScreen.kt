@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dev.viktoryarmarkin.volna.views

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viktoryarmarkin.volna.R
import dev.viktoryarmarkin.volna.controllers.AppController
import dev.viktoryarmarkin.volna.models.*

/** View observes Model flows directly and sends all changes through Controller. */
@Composable
fun VolnaScreen(controller: AppController) {
    val library by controller.library.state.collectAsStateWithLifecycle()
    val playback by controller.playback.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var folderUri by rememberSaveable { mutableStateOf<String?>(null) }
    var fullPlayer by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<MusicFolder?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) controller.addFolder(uri)
    }
    val folder = library.folders.find { it.uri == folderUri }
    val top = remember(library.tracks, library.counts) { library.top }
    BackHandler(fullPlayer || folderUri != null) { if (fullPlayer) fullPlayer = false else folderUri = null }
    VolnaTheme(library.light) {
        val labels = listOf(R.string.top100, R.string.playlists, R.string.radio, R.string.settings)
        val icons = listOf(Icons.Default.Leaderboard, Icons.AutoMirrored.Filled.QueueMusic, Icons.Default.Radio, Icons.Default.Settings)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (fullPlayer) stringResource(R.string.now_playing) else folder?.name ?: stringResource(labels[tab]), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (fullPlayer || folderUri != null) Tool(Icons.AutoMirrored.Filled.ArrowBack, R.string.back) {
                            if (fullPlayer) fullPlayer = false else folderUri = null
                        }
                    },
                    actions = {
                        when {
                            fullPlayer -> {
                                Tool(Icons.AutoMirrored.Filled.QueueMusic, R.string.queue, playback.current != null) { showQueue = true }
                                Tool(Icons.Default.StopCircle, R.string.clear_queue, playback.connected && playback.current != null) { controller.stop() }
                            }
                            folder != null -> Tool(Icons.Default.PlayArrow, R.string.play, playback.connected && !library.tracks[folder.uri].isNullOrEmpty()) {
                                controller.play(library.tracks[folder.uri].orEmpty())
                            }
                            tab == 1 -> {
                                Tool(Icons.Default.Add, R.string.add_folder, !library.busy) { picker.launch(null) }
                                Tool(Icons.Default.Refresh, R.string.refresh, !library.busy) { controller.refresh() }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!fullPlayer && folder == null) NavigationBar {
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(selected = tab == index, onClick = { tab = index; folderUri = null },
                            icon = { Icon(icons[index], null) }, label = { Text(stringResource(label), maxLines = 1) })
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                val problem = playback.problem ?: library.problem
                if (problem != null) ErrorRow(problem, { controller.clearErrors() }, { controller.reconnect() })
                if (library.busy && !fullPlayer) LinearProgressIndicator(Modifier.fillMaxWidth())
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        fullPlayer -> PlayerScreen(playback, library.language, controller)
                        folder != null -> {
                            val tracks = library.tracks[folder.uri].orEmpty()
                            Column {
                                Text(stringResource(R.string.tracks_count, tracks.size), Modifier.padding(20.dp))
                                TrackList(tracks, playback, library.language, if (tracks.isEmpty()) R.string.empty_tracks else null) { index ->
                                    controller.play(tracks, index)
                                }
                            }
                        }
                        tab == 0 -> TrackList(top, playback, library.language, R.string.empty_history, library.counts) { index ->
                            controller.play(top, index)
                        }
                        tab == 1 -> {
                            if (library.folders.isEmpty()) Column(
                                Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Folder, null, Modifier.size(64.dp), tint = Color(0xFFFFB900))
                                Spacer(Modifier.height(16.dp))
                                Text(stringResource(R.string.empty_folders))
                                Spacer(Modifier.height(24.dp))
                                Button(onClick = { picker.launch(null) }, enabled = !library.busy) {
                                    Icon(Icons.Default.CreateNewFolder, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_folder))
                                }
                            } else LazyColumn {
                                items(library.folders, key = { it.uri }) { item ->
                                    FolderRow(item, library.tracks[item.uri].orEmpty().size,
                                        onOpen = { folderUri = item.uri }, onRemove = { removing = item }, enabled = !library.busy)
                                }
                            }
                        }
                        tab == 2 -> TrackList(RadioCatalog.stations, playback, library.language) { index ->
                            controller.play(listOf(RadioCatalog.stations[index]))
                        }
                        else -> SettingsScreen(library, controller)
                    }
                }
                if (!fullPlayer && playback.current != null) MiniPlayer(playback, library.language, controller) { fullPlayer = true }
            }
        }
        if (showQueue) AlertDialog(
            onDismissRequest = { showQueue = false },
            title = { Text(stringResource(R.string.queue)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(playback.queue.size) { index ->
                        Text(title(playback.queue[index], library.language),
                            Modifier.fillMaxWidth().clickable(enabled = playback.connected) {
                                controller.selectQueue(index); showQueue = false
                            }.padding(vertical = 14.dp),
                            color = if (index == playback.index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueue = false }) { Text(stringResource(R.string.close)) } }
        )
        removing?.let { target -> AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(target.name) },
            text = { Text(stringResource(R.string.confirm_remove)) },
            confirmButton = { TextButton(onClick = { controller.removeFolder(target.uri); removing = null }) { Text(stringResource(R.string.remove)) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) } }
        ) }
    }
}

@Composable
fun Tool(icon: ImageVector, label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(icon, stringResource(label)) }
}
fun title(track: Track, language: String): String = if (language == "ru") track.russianTitle else track.title
@Composable
fun artist(track: Track, language: String): String =
    (if (language == "ru") track.russianDescription else track.artist).ifBlank { stringResource(R.string.unknown_artist) }

@Composable
private fun ErrorRow(problem: Problem, dismiss: () -> Unit, retry: () -> Unit) {
    val label = when (problem) {
        Problem.CONNECT -> R.string.error_connect
        Problem.PLAYBACK -> R.string.error_playback
        Problem.SAVE -> R.string.error_save
        else -> R.string.error_folder
    }
    Surface(color = MaterialTheme.colorScheme.errorContainer) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), Modifier.weight(1f).padding(12.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (problem == Problem.CONNECT) {
                TextButton(onClick = retry) { Text(stringResource(R.string.retry)) }
            } else {
                Tool(Icons.Default.Close, R.string.dismiss, onClick = dismiss)
            }
        }
    }
}
@Composable
private fun FolderRow(folder: MusicFolder, count: Int, onOpen: () -> Unit, onRemove: () -> Unit, enabled: Boolean) {
    var menu by remember { mutableStateOf(false) }
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(folder.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(stringResource(R.string.tracks_count, count)) },
        leadingContent = { Icon(Icons.Default.Folder, null, Modifier.size(48.dp), tint = Color(0xFFFFB900)) },
        trailingContent = {
            Box {
                Tool(Icons.Default.MoreVert, R.string.folder_menu, enabled) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.remove_folder)) }, onClick = { menu = false; onRemove() })
                }
            }
        }
    )
}
@Composable
private fun TrackList(
    tracks: List<Track>, playback: PlaybackState, language: String,
    empty: Int? = null, counts: Map<String, Int>? = null, onPlay: (Int) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text(stringResource(empty ?: R.string.empty_tracks)) }
    } else LazyColumn {
        items(tracks.size, key = { tracks[it].id }) { index ->
            val track = tracks[index]
            ListItem(
                modifier = Modifier.clickable(enabled = playback.connected) { onPlay(index) },
                headlineContent = { Text(title(track, language), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (playback.current?.id == track.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                supportingContent = { Text(artist(track, language), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Artwork(track, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp))) },
                trailingContent = counts?.let { { Text((it[track.id] ?: 0).toString(), color = MaterialTheme.colorScheme.primary) } }
            )
        }
    }
}

