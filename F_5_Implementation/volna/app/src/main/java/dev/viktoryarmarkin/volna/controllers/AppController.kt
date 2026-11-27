package dev.viktoryarmarkin.volna.controllers

import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dev.viktoryarmarkin.volna.models.*

/** MVC Controller: user commands, no Compose widgets or observable UI state. */
class AppController(val library: LibraryModel, val playback: PlaybackModel) {
    fun addFolder(uri: Uri) = library.add(uri)
    fun refresh() = library.refresh()
    fun reconnect() = playback.connect()
    fun removeFolder(uri: String) = library.remove(uri)
    fun play(tracks: List<Track>, index: Int = 0) = playback.play(tracks, index)
    fun toggle() = playback.toggle()
    fun seek(position: Long) = playback.seek(position)
    fun next() = playback.next()
    fun previous() = playback.previous()
    fun selectQueue(index: Int) = playback.select(index)
    fun stop() = playback.stop()
    fun shuffle() = playback.shuffle()
    fun repeat() = playback.repeat()
    fun clearErrors() { library.clearError(); playback.clearError() }
    fun language(code: String) {
        if (code !in setOf("en", "ru")) return
        library.settings(language = code)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
    }
    fun light(enabled: Boolean) = library.settings(light = enabled)
}

