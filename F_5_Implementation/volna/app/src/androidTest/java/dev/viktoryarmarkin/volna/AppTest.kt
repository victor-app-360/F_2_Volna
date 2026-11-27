package dev.viktoryarmarkin.volna

import android.content.pm.ActivityInfo
import android.net.Uri
import android.provider.DocumentsContract
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import dev.viktoryarmarkin.volna.models.*
import dev.viktoryarmarkin.volna.models.services.AppStore
import dev.viktoryarmarkin.volna.models.services.requiredTreeGrants
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

/** Real Media3 decoding and Compose navigation, without relying on live radio. */
@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val app get() = rule.activity.application as VolnaApplication
    private lateinit var sample: File

    @Before fun ready() {
        rule.waitUntil(20000) { app.playback.state.value.connected && !app.library.state.value.busy }
        rule.runOnIdle { app.controller.language("en"); app.controller.stop() }
        sample = File(rule.activity.cacheDir, "sample.wav").apply { writeBytes(wave()) }
    }
    @After fun cleanup() {
        rule.runOnIdle { app.controller.stop(); app.controller.language("en"); app.controller.light(false) }
        sample.delete()
    }
    @Test fun fourTabsAndBundledRadioAreVisible() {
        rule.onNode(hasText("Top 100") and hasClickAction()).assertExists()
        screenshot("top100")
        rule.onNodeWithText("Playlists").performClick()
        rule.onNodeWithText("No folders selected").assertIsDisplayed()
        screenshot("playlists")
        rule.onNodeWithText("Radio").performClick()
        rule.onNodeWithText("BBC World Service").assertIsDisplayed()
        rule.onNodeWithText("Comedy UK").assertExists()
        screenshot("radio")
        rule.onNodeWithText("Settings").performClick()
        rule.onNodeWithText("Appearance").assertIsDisplayed()
        rule.onNodeWithText("Language").assertExists()
        screenshot("settings")
    }
    @Test fun preferencesPersistAndTranslateTheInterface() {
        rule.onNodeWithText("Settings").performClick()
        rule.onNodeWithText("Light").performClick()
        rule.runOnIdle { assertTrue(AppStore(rule.activity).light) }
        rule.onNodeWithText("Русский").performClick()
        rule.waitUntil(10000) { app.library.state.value.language == "ru" }
        rule.onNodeWithText("Оформление").assertExists()
        rule.onNodeWithText("English").performClick()
        rule.waitUntil(10000) { app.library.state.value.language == "en" }
        rule.onNodeWithText("Appearance").assertExists()
    }
    private fun start() {
        rule.runOnIdle {
            val uri = Uri.fromFile(sample).toString()
            app.controller.play(listOf(Track("folder:test1", uri, "First sample"), Track("folder:test2", uri, "Second sample")))
        }
        rule.waitUntil(20000) { app.playback.state.value.playing && app.playback.state.value.duration > 0 }
    }
    @Test fun actualAudioQueuePauseSeekAndPlayerControls() {
        start()
        rule.onNodeWithText("First sample").performClick()
        rule.onNodeWithText("Now playing").assertIsDisplayed()
        rule.onNodeWithContentDescription("Shuffle").assertIsDisplayed()
        rule.onNodeWithContentDescription("Repeat off").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause").performClick()
        rule.waitUntil(5000) { !app.playback.state.value.playing }
        rule.runOnIdle { app.controller.seek(5000) }
        rule.waitUntil(5000) { app.playback.state.value.position >= 4900 }
        rule.onNodeWithContentDescription("Play").performClick()
        rule.waitUntil(5000) { app.playback.state.value.playing }
        rule.onNodeWithContentDescription("Next track").performClick()
        rule.waitUntil(5000) { app.playback.state.value.current?.id == "folder:test2" }
        rule.onNodeWithText("Second sample").assertIsDisplayed()
        rule.onNodeWithContentDescription("Playback queue").performClick()
        rule.onNodeWithText("First sample").performClick()
        rule.waitUntil(5000) { app.playback.state.value.current?.id == "folder:test1" }
    }
    @Test fun playerRemainsReachableInLandscape() {
        start()
        rule.onNodeWithText("First sample").performClick()
        rule.runOnIdle { rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        rule.onNodeWithContentDescription("Shuffle").assertIsDisplayed()
        rule.onNodeWithContentDescription("Repeat off").assertIsDisplayed()
        rule.runOnIdle { rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }
    @Test fun checkpointRoundTripAndOriginalAudioArePreserved() {
        val store = AppStore(rule.activity)
        val track = Track("folder:test", Uri.fromFile(sample).toString(), "Sample")
        store.checkpoint(AppStore.Checkpoint(listOf(track), 0, 1234, 2, true))
        assertEquals(1234L, store.checkpoint().position)
        assertEquals(listOf(track), store.checkpoint().tracks)
        assertTrue(store.checkpoint().shuffle)
        store.folders(listOf(MusicFolder("content://example/tree/test", "Example")))
        assertEquals("Example", store.folders().single().name)
        store.folders(emptyList())
        assertTrue(sample.exists())
    }
    @Test fun audioContinuesWhileTheActivityIsStopped() {
        start()
        val store = AppStore(rule.activity)
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Thread.sleep(6000)
        val position = store.checkpoint().position
        assertTrue("The service must advance audio without a resumed Activity", position > 3000)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(10000) { app.playback.state.value.connected && app.playback.state.value.playing }
    }
    @Test fun playbackErrorCanBeDismissedAndRecovered() {
        rule.runOnIdle {
            app.controller.play(listOf(Track("folder:missing", "file:///missing-volna-qa.wav", "Missing")))
        }
        rule.waitUntil(10000) { app.playback.state.value.problem == Problem.PLAYBACK }
        rule.runOnIdle { app.controller.clearErrors() }
        Thread.sleep(1200)
        rule.runOnIdle { assertNull(app.playback.state.value.problem) }
        start()
        rule.runOnIdle { assertNull(app.playback.state.value.problem) }
    }
    @Test fun playerCanReconnectAfterConnectionError() {
        rule.runOnIdle {
            app.playback.disconnect()
            app.controller.toggle()
            app.controller.clearErrors()
            assertEquals(Problem.CONNECT, app.playback.state.value.problem)
        }
        rule.onNodeWithContentDescription("Dismiss message").assertDoesNotExist()
        rule.onNodeWithText("Retry").assertIsDisplayed().performClick()
        rule.waitUntil(5000) { app.playback.state.value.connected && app.playback.state.value.problem == null }
    }
    @Test fun commandErrorSurvivesProgressPolling() {
        val unreadable = object : AbstractList<Track>() {
            override val size = 1
            override fun get(index: Int): Track = error("Unable to read queue")
        }
        rule.runOnIdle {
            app.controller.play(unreadable)
            assertEquals(Problem.PLAYBACK, app.playback.state.value.problem)
        }
        Thread.sleep(1200)
        rule.runOnIdle {
            assertEquals(Problem.PLAYBACK, app.playback.state.value.problem)
            app.controller.clearErrors()
        }
        rule.runOnIdle { assertNull(app.playback.state.value.problem) }
    }
    @Test fun onlyFoldersInUseNeedPersistedReadAccess() {
        val provider = "com.android.externalstorage.documents"
        val selected = DocumentsContract.buildTreeDocumentUri(provider, "primary:Music")
        val pending = DocumentsContract.buildTreeDocumentUri(provider, "primary:New")
        val removed = DocumentsContract.buildTreeDocumentUri(provider, "primary:Old")
        val queued = DocumentsContract.buildDocumentUriUsingTree(removed, "primary:Old/Nested/track.wav")
        val track = Track("folder:queued", queued.toString(), "Queued")

        assertEquals(setOf(selected, pending, removed), requiredTreeGrants(listOf(selected), pending, listOf(track)))
        assertEquals(setOf(selected), requiredTreeGrants(listOf(selected), null, listOf(
            Track("radio:example", "https://example.com/live", "Radio", radio = true)
        )))
    }
    @Test fun completedTrackCheckpointStartsAtTheBeginning() {
        sample.writeBytes(wave(2))
        rule.runOnIdle {
            app.controller.play(listOf(Track("folder:short", Uri.fromFile(sample).toString(), "Short")))
        }
        rule.waitUntil(15000) {
            val state = app.playback.state.value
            state.current?.id == "folder:short" && state.duration > 0 && !state.playing && state.position >= 1900
        }
        assertEquals(0L, AppStore(rule.activity).checkpoint().position)
    }
    private fun screenshot(name: String) {
        val directory = File(rule.activity.getExternalFilesDir(null), "qa").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use { out ->
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
    private fun wave(seconds: Int = 40): ByteArray {
        val rate = 16000; val length = rate * seconds * 2
        val buffer = ByteBuffer.allocate(44 + length).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray()).putInt(36 + length).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(length)
        repeat(rate * seconds) { buffer.putShort((sin(it * 2.0 * Math.PI * 220 / rate) * 500).toInt().toShort()) }
        return buffer.array()
    }
}

