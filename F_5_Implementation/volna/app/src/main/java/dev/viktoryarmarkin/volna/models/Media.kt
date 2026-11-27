package dev.viktoryarmarkin.volna.models

data class Track(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String = "",
    val radio: Boolean = false,
    val artwork: Int = 0,
    val russianTitle: String = title,
    val russianDescription: String = artist
)
data class MusicFolder(val uri: String, val name: String)
enum class Problem { LIBRARY, FOLDER, SAVE, PLAYBACK, CONNECT }
data class LibraryState(
    val folders: List<MusicFolder> = emptyList(),
    val tracks: Map<String, List<Track>> = emptyMap(),
    val counts: Map<String, Int> = emptyMap(),
    val busy: Boolean = true,
    val language: String = "en",
    val light: Boolean = false,
    val problem: Problem? = null
) {
    val top: List<Track> get() = rankTracks(tracks.values.flatten(), counts)
}
fun rankTracks(tracks: List<Track>, counts: Map<String, Int>): List<Track> =
    tracks.distinctBy { it.id }.filter { !it.radio && (counts[it.id] ?: 0) > 0 }
        .sortedWith(compareByDescending<Track> { counts[it.id] ?: 0 }
            .thenBy { it.title.lowercase(java.util.Locale.ROOT) }).take(100)

data class PlaybackState(
    val connected: Boolean = false,
    val queue: List<Track> = emptyList(),
    val index: Int = 0,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val position: Long = 0,
    val duration: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
    val hasNext: Boolean = false,
    val problem: Problem? = null
) {
    val current: Track? get() = queue.getOrNull(index)
}

