# Architecture

[Русская версия](D_1_Architecture.ru.md) | [Project overview](README.md)

## Model, View and Controller

Volna uses **reactive MVC**. Compose views observe Model state directly through `StateFlow` and send user actions to `AppController`. The controller calls Model operations; it does not own observable UI state. There is no ViewModel layer.

For example: tap a track → `VolnaScreen` calls `AppController.play` → `PlaybackModel` sends a Media3 command → `PlaybackService` plays the track → the updated Model state is displayed in Compose.

Services are part of Model, not a fourth MVC block. `VolnaApplication` and `MainActivity` are Android entry points that create and connect the app's parts.

## File Guide

Kotlin paths below are relative to `F_5_Implementation/volna/app/src/main/java/dev/viktoryarmarkin/volna`.

| File | Responsibility |
| --- | --- |
| `VolnaApplication.kt` | Creates the shared models and controller. |
| `MainActivity.kt` | Hosts Compose, applies locale and system bar settings, and connects or disconnects the player client with the activity lifecycle. |
| `controllers/AppController.kt` | Forwards library, playback and settings actions. |
| `models/Media.kt` | Defines tracks, folders, library/player state and Top 100 ranking. |
| `models/LibraryModel.kt` | Manages the selected folders, scan results, play counts and preferences. |
| `models/PlaybackModel.kt` | Manages the Media3 client, commands, progress and playback errors. |
| `models/ListeningTracker.kt` | Counts actual listening, excluding seeks, pauses, buffering and radio. |
| `models/RadioCatalog.kt` | Stores station metadata, stream URLs and logo references. |
| `models/services/AppStore.kt` | Saves preferences, folder references, statistics and playback snapshots. |
| `models/services/FolderScanner.kt` | Reads Android document trees and manages persistent folder read permissions. |
| `models/services/PlaybackService.kt` | Owns ExoPlayer and the media session independently of the activity, and saves playback checkpoints. |
| `models/services/MediaItems.kt` | Converts between app tracks and Media3 items. |
| `views/VolnaScreen.kt` | Renders tabs, folder/track lists, queue dialog and error messages. |
| `views/PlayerScreen.kt` | Renders the full and mini player and the seek controls. |
| `views/SettingsScreen.kt` | Renders theme, language and contact settings. |
| `views/Artwork.kt` | Displays the local default cover or a station logo. |
| `views/Theme.kt` | Defines Dark and Light palettes. |

## Android Resources and Data

- `app/src/main/res/values/strings.xml` and `values-ru/strings.xml` contain English and Russian UI text. Images are in Android drawable resources.
- Music files remain in their original folders. `SharedPreferences` stores app-private metadata, with structured values encoded as JSON.
- The app keeps read access for selected folders, a folder being added, and folders still referenced by the playback queue. It releases unused grants without deleting any audio files.
- The service restores the last queue and position without starting playback. It can continue playing when the activity is not visible and provides system media controls without a separate notification permission prompt.


