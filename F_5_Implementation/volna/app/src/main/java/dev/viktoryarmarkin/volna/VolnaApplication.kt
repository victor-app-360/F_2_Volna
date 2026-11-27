package dev.viktoryarmarkin.volna

import android.app.Application
import dev.viktoryarmarkin.volna.controllers.AppController
import dev.viktoryarmarkin.volna.models.*
import dev.viktoryarmarkin.volna.models.services.*

/** Composition root: exactly one shared library and player connection per process. */
class VolnaApplication : Application() {
    lateinit var library: LibraryModel
        private set
    lateinit var playback: PlaybackModel
        private set
    lateinit var controller: AppController
        private set
    override fun onCreate() {
        super.onCreate()
        library = LibraryModel(AppStore(this), FolderScanner(this))
        playback = PlaybackModel(this)
        controller = AppController(library, playback)
    }
}

