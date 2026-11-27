package dev.viktoryarmarkin.volna.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viktoryarmarkin.volna.R
import dev.viktoryarmarkin.volna.controllers.AppController
import dev.viktoryarmarkin.volna.models.PlaybackState

/** Only artwork yields space; transport controls stay reachable without scrolling. */
@Composable
fun PlayerScreen(state: PlaybackState, language: String, controller: AppController) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp)) {
        val landscape = maxWidth > maxHeight
        val short = maxHeight < 300.dp
        val art: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier, Alignment.Center) {
                Artwork(state.current, Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .fillMaxSize().clip(RoundedCornerShape(8.dp)), large = true)
                if (state.buffering) CircularProgressIndicator()
            }
        }
        if (landscape) Row(verticalAlignment = Alignment.CenterVertically) {
            art(Modifier.weight(1f).fillMaxHeight())
            Spacer(Modifier.width(24.dp))
            Controls(state, language, controller, short, Modifier.weight(1.2f))
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            art(Modifier.weight(1f).fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Controls(state, language, controller, short)
        }
    }
}
@Composable
private fun Controls(state: PlaybackState, language: String, controller: AppController, compact: Boolean, modifier: Modifier = Modifier) {
    val track = state.current
    val local = track != null && !track.radio
    val repeatLabel = when (state.repeat) { 1 -> R.string.repeat_one; 2 -> R.string.repeat_all; else -> R.string.repeat_off }
    val repeatIcon = if (state.repeat == 1) Icons.Default.RepeatOne else Icons.Default.Repeat
    val shuffle: @Composable () -> Unit = {
        IconToggleButton(checked = state.shuffle, enabled = state.connected && local, onCheckedChange = { controller.shuffle() }) {
            Icon(Icons.Default.Shuffle, stringResource(R.string.shuffle))
        }
    }
    val repeat: @Composable () -> Unit = {
        IconToggleButton(checked = state.repeat != 0, enabled = state.connected && local, onCheckedChange = { controller.repeat() }) {
            Icon(repeatIcon, stringResource(repeatLabel))
        }
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(track?.let { title(it, language) } ?: stringResource(R.string.no_track),
            maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, fontSize = 22.sp, lineHeight = 26.sp)
        if (track != null) Text(artist(track, language), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (track?.radio == true) Text(stringResource(R.string.live), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary)
        else SeekBar(state, compact, controller)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            if (compact) shuffle()
            Tool(Icons.Default.SkipPrevious, R.string.previous, state.connected && local) { controller.previous() }
            FilledIconButton(onClick = { controller.toggle() }, enabled = state.connected && track != null,
                modifier = Modifier.size(if (compact) 60.dp else 80.dp)) {
                Icon(if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    stringResource(if (state.playing) R.string.pause else R.string.play), Modifier.size(42.dp))
            }
            Tool(Icons.Default.SkipNext, R.string.next, state.connected && state.hasNext) { controller.next() }
            if (compact) repeat()
        }
        if (!compact) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            shuffle(); repeat()
        }
    }
}
@Composable
private fun SeekBar(state: PlaybackState, compact: Boolean, controller: AppController) {
    var dragging by remember(state.current?.id) { mutableStateOf<Float?>(null) }
    val max = state.duration.coerceAtLeast(1).toFloat()
    val value = (dragging ?: state.position.toFloat()).coerceIn(0f, max)
    val slider: @Composable (Modifier) -> Unit = { modifier ->
        Slider(value = value, onValueChange = { dragging = it }, valueRange = 0f..max,
            onValueChangeFinished = { dragging?.let { controller.seek(it.toLong()) }; dragging = null },
            enabled = state.connected && state.current != null && state.duration > 0, modifier = modifier)
    }
    if (compact) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(time(value.toLong()), fontSize = 12.sp)
        slider(Modifier.weight(1f))
        Text(time(state.duration), fontSize = 12.sp)
    } else Column {
        slider(Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time(value.toLong()), fontSize = 13.sp); Text(time(state.duration), fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}
@Composable
fun MiniPlayer(state: PlaybackState, language: String, controller: AppController, open: () -> Unit) {
    val track = state.current ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
        Column {
            Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Artwork(track, Modifier.size(42.dp).clip(RoundedCornerShape(4.dp)))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(title(track, language), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (track.radio) stringResource(R.string.live) else artist(track, language),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                }
                Tool(Icons.Default.SkipPrevious, R.string.previous, state.connected && !track.radio) { controller.previous() }
                if (state.buffering) Box(Modifier.size(48.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                else Tool(if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    if (state.playing) R.string.pause else R.string.play, state.connected) { controller.toggle() }
                Tool(Icons.Default.SkipNext, R.string.next, state.connected && state.hasNext) { controller.next() }
            }
            if (!track.radio) LinearProgressIndicator(
                progress = { if (state.duration > 0) (state.position.toFloat() / state.duration).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().height(2.dp))
        }
    }
}
fun time(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0) / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(java.util.Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
}

