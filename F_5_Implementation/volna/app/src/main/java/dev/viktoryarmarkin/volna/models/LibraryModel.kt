package dev.viktoryarmarkin.volna.models

import android.net.Uri
import androidx.core.net.toUri
import dev.viktoryarmarkin.volna.models.services.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Observable domain state. No View, Controller or lifecycle ViewModel dependency. */
class LibraryModel(val store: AppStore, private val scanner: FolderScanner) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutable = MutableStateFlow(LibraryState(
        folders = store.folders(), counts = store.counts(), language = store.language, light = store.light))
    val state: StateFlow<LibraryState> = mutable.asStateFlow()
    private var pendingFolder: Uri? = null
    init {
        scope.launch {
            releaseUnusedFolderAccess()
            refreshInternal()
        }
    }

    private suspend fun refreshInternal(cached: Map<String, List<Track>> = emptyMap()) {
        val old = mutable.value
        val found = linkedMapOf<String, List<Track>>()
        var failed = false
        for (folder in old.folders) {
            try { found[folder.uri] = cached[folder.uri] ?: scanner.scan(folder) }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { failed = true; found[folder.uri] = old.tracks[folder.uri].orEmpty() }
        }
        mutable.update { it.copy(tracks = found, busy = false, problem = if (failed) Problem.FOLDER else null) }
    }
    fun refresh() {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, problem = null) }
        scope.launch { refreshInternal() }
    }
    fun add(uri: Uri) {
        if (state.value.busy) return
        pendingFolder = uri
        mutable.update { it.copy(busy = true, problem = null) }
        scope.launch {
            try {
                val folder = withContext(Dispatchers.IO) { scanner.retain(uri) }
                val tracks = scanner.scan(folder)
                val folders = state.value.folders.filterNot { it.uri == folder.uri } + folder
                store.folders(folders)
                mutable.update { it.copy(folders = folders) }
                refreshInternal(mapOf(folder.uri to tracks))
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { mutable.update { it.copy(busy = false, problem = Problem.FOLDER) } }
            finally {
                pendingFolder = null
                releaseUnusedFolderAccess()
            }
        }
    }
    fun remove(uri: String) {
        if (state.value.busy) return
        val folders = state.value.folders.filterNot { it.uri == uri }
        store.folders(folders)
        mutable.update { it.copy(folders = folders, tracks = it.tracks - uri) }
        releaseUnusedFolderAccess()
    }
    internal fun releaseUnusedFolderAccess(queuedTracks: List<Track> = store.checkpoint().tracks) {
        val folders = state.value.folders.map { it.uri.toUri() }
        scanner.releaseUnusedGrants(folders, pendingFolder, queuedTracks)
    }
    fun recordPlay(id: String) {
        if (!id.startsWith("folder:")) return
        val counts = state.value.counts.toMutableMap()
        counts[id] = ((counts[id] ?: 0).toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        store.counts(counts)
        mutable.update { it.copy(counts = counts) }
    }
    fun settings(language: String = state.value.language, light: Boolean = state.value.light) {
        if (language !in setOf("en", "ru")) return
        store.settings(language, light)
        mutable.update { it.copy(language = language, light = light) }
    }
    fun clearError() { mutable.update { it.copy(problem = null) } }
}

