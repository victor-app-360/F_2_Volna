package dev.viktoryarmarkin.volna

import dev.viktoryarmarkin.volna.models.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class DomainTest {
    private fun feed(tracker: ListeningTracker, from: Int, to: Int, active: Boolean = true, radio: Boolean = false, duration: Long = 60000) {
        for (s in from..to) tracker.sample("song", s * 1000L, duration, active, radio)
    }
    @Test fun longTrackQualifiesAtThirtySeconds() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 29); assertEquals(0, count)
        feed(tracker, 30, 30); assertEquals(1, count)
    }
    @Test fun shortTrackQualifiesHalfway() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 9, duration = 20000); assertEquals(0, count)
        feed(tracker, 10, 10, duration = 20000); assertEquals(1, count)
    }
    @Test fun positionJumpDoesNotCount() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 1); feed(tracker, 50, 59); assertEquals(0, count)
    }
    @Test fun explicitSeekDiscardsItsDelta() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 29); tracker.seek(); feed(tracker, 60, 60); assertEquals(0, count)
        feed(tracker, 61, 61); assertEquals(1, count)
    }
    @Test fun pausedTimeDoesNotCount() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 60, active = false); assertEquals(0, count)
    }
    @Test fun bufferingThenResumeNeedsRealListening() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 30, active = false); feed(tracker, 31, 60); assertEquals(0, count)
        feed(tracker, 61, 61); assertEquals(1, count)
    }
    @Test fun radioNeverQualifies() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 120, radio = true); assertEquals(0, count)
    }
    @Test fun onePlayCountsOnlyOnce() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 120); assertEquals(1, count)
    }
    @Test fun repeatCanQualifyAgainAfterTransition() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 30); tracker.reset(); feed(tracker, 0, 30); assertEquals(2, count)
    }
    @Test fun unknownDurationUsesThirtySeconds() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 30, duration = 0); assertEquals(1, count)
    }
    @Test fun missingTrackResetsProgress() {
        var count = 0; val tracker = ListeningTracker { count++ }
        feed(tracker, 0, 29); tracker.sample(null, 0, 0, false, false)
        feed(tracker, 0, 1); assertEquals(0, count)
    }
    @Test fun rankingExcludesRadioAndUnplayedTracks() {
        val local = Track("a", "file:///a.mp3", "A")
        val radio = Track("r", "https://example.com", "R", radio = true)
        assertEquals(listOf(local), rankTracks(listOf(local, radio, Track("z", "", "Z")), mapOf("a" to 1, "r" to 100)))
    }
    @Test fun rankingDeduplicatesOverlappingFolders() {
        val track = Track("a", "", "A")
        assertEquals(1, rankTracks(listOf(track, track), mapOf("a" to 1)).size)
    }
    @Test fun rankingCapsAtOneHundred() {
        val tracks = (0..150).map { Track(it.toString(), "", "Song $it") }
        val counts = tracks.associate { it.id to it.id.toInt() }
        val result = rankTracks(tracks, counts)
        assertEquals(100, result.size); assertEquals("150", result.first().id)
    }
    @Test fun rankingBreaksTiesAlphabetically() {
        val a = Track("a", "", "Alpha"); val b = Track("b", "", "beta")
        assertEquals(listOf(a, b), rankTracks(listOf(b, a), mapOf("a" to 2, "b" to 2)))
    }
    @Test fun emptyAndInvalidQueueSelectionIsSafe() {
        assertNull(PlaybackState().current)
        assertNull(PlaybackState(queue = listOf(Track("a", "", "A")), index = -1).current)
        assertNull(PlaybackState(queue = listOf(Track("a", "", "A")), index = 10).current)
    }
    @Test fun mvcBoundariesDoNotDependOnViewsOrViewModels() {
        val root = File("src/main/java/dev/viktoryarmarkin/volna")
        assertTrue(root.isDirectory)
        listOf("models", "controllers").forEach { layer ->
            File(root, layer).walkTopDown().filter { it.extension == "kt" }.forEach { file ->
                val text = file.readText()
                assertFalse(file.path, text.contains("import dev.viktoryarmarkin.volna.views"))
                assertFalse(file.path, text.contains("import androidx.compose"))
                assertFalse(file.path, text.lineSequence().filter { it.startsWith("import ") }.any { it.contains("ViewModel") })
                if (layer == "models") assertFalse(file.path, text.contains("import dev.viktoryarmarkin.volna.controllers"))
            }
        }
    }
    @Test fun translationsHaveMatchingKeys() {
        fun keys(language: String): Set<String> {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$language/strings.xml"))
            val nodes = doc.getElementsByTagName("string")
            return (0 until nodes.length).map { nodes.item(it).attributes.getNamedItem("name").nodeValue }.toSet()
        }
        assertEquals(keys("values"), keys("values-ru"))
    }
}

