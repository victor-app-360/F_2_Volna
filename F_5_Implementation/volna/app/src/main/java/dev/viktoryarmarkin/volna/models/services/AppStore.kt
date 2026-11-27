package dev.viktoryarmarkin.volna.models.services

import android.content.Context
import dev.viktoryarmarkin.volna.models.*
import org.json.JSONArray
import org.json.JSONObject

/** Small app-private metadata only; audio files are never copied or deleted. */
class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("volna", Context.MODE_PRIVATE)
    val language: String get() = if (prefs.getString("language", "en") == "ru") "ru" else "en"
    val light: Boolean get() = prefs.getBoolean("light", false)
    fun settings(language: String, light: Boolean) {
        prefs.edit().putString("language", language).putBoolean("light", light).apply()
    }
    private fun <T> read(key: String, empty: T, decode: (String) -> T): T {
        val value = prefs.getString(key, null) ?: return empty
        return try { decode(value) } catch (_: Exception) {
            // Preserve malformed JSON for diagnosis instead of silently destroying it.
            prefs.edit().putString("${key}_corrupt_${System.currentTimeMillis()}", value).remove(key).apply()
            empty
        }
    }
    fun folders(): List<MusicFolder> = read("folders", emptyList()) { raw ->
        val array = JSONArray(raw)
        List(array.length()) { array.getJSONObject(it).let { f -> MusicFolder(f.getString("uri"), f.getString("name")) } }
    }
    fun folders(folders: List<MusicFolder>) {
        prefs.edit().putString("folders", JSONArray().apply {
            folders.forEach { put(JSONObject().put("uri", it.uri).put("name", it.name)) }
        }.toString()).apply()
    }
    fun counts(): Map<String, Int> = read("counts", emptyMap()) { raw ->
        val json = JSONObject(raw)
        json.keys().asSequence().associateWith { json.optInt(it).coerceAtLeast(0) }
    }
    fun counts(counts: Map<String, Int>) {
        prefs.edit().putString("counts", JSONObject(counts).toString()).apply()
    }
    data class Checkpoint(val tracks: List<Track> = emptyList(), val index: Int = 0, val position: Long = 0, val repeat: Int = 0, val shuffle: Boolean = false)
    fun checkpoint(): Checkpoint = read("playback", Checkpoint()) { raw ->
        val data = JSONObject(raw)
        val rows = data.getJSONArray("tracks")
        val tracks = List(rows.length()) { i ->
            val row = rows.getJSONObject(i)
            RadioCatalog.stations.find { it.id == row.getString("id") }
                ?: Track(row.getString("id"), row.getString("uri"), row.getString("title"), row.optString("artist"))
        }
        Checkpoint(tracks, data.optInt("index").coerceIn(0, (tracks.size - 1).coerceAtLeast(0)),
            data.optLong("position").coerceAtLeast(0), data.optInt("repeat").coerceIn(0, 2), data.optBoolean("shuffle"))
    }
    fun checkpoint(value: Checkpoint) {
        val tracks = JSONArray()
        value.tracks.forEach { tracks.put(JSONObject().put("id", it.id).put("uri", it.uri).put("title", it.title).put("artist", it.artist)) }
        prefs.edit().putString("playback", JSONObject().put("tracks", tracks).put("index", value.index)
            .put("position", value.position).put("repeat", value.repeat).put("shuffle", value.shuffle).toString()).apply()
    }
}

