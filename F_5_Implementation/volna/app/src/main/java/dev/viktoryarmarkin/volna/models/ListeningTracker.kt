package dev.viktoryarmarkin.volna.models

/** Model rule: count listening progress, never button presses or seek jumps. */
class ListeningTracker(private val qualify: (String) -> Unit) {
    private var id: String? = null
    private var previous: Long? = null
    private var wasPlaying = false
    private var listened = 0L
    private var counted = false

    fun reset() { id = null; previous = null; wasPlaying = false; listened = 0; counted = false }
    fun seek() { previous = null; wasPlaying = false }

    fun sample(trackId: String?, position: Long, duration: Long, playing: Boolean, radio: Boolean) {
        if (trackId == null || radio) { reset(); return }
        if (id != trackId) { reset(); id = trackId }
        val delta = previous?.let { position - it } ?: 0
        if (playing && wasPlaying && delta in 1..2000) listened += delta
        previous = position
        wasPlaying = playing
        val threshold = if (duration > 0) (duration / 2).coerceIn(1000, 30000) else 30000
        if (!counted && listened >= threshold) { counted = true; qualify(trackId) }
    }
}

