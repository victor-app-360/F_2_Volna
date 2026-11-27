package dev.viktoryarmarkin.volna.models.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract as Docs
import androidx.core.net.toUri
import dev.viktoryarmarkin.volna.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

class FolderScanner(private val context: Context) {
    internal fun releaseUnusedGrants(folders: List<Uri>, pending: Uri?, queuedTracks: List<Track>) {
        val resolver = context.contentResolver
        val needed = requiredTreeGrants(folders, pending, queuedTracks)
        for (grant in resolver.persistedUriPermissions) {
            val tree = grant.uri.treeRoot() ?: continue
            if (grant.isReadPermission && tree !in needed) {
                try {
                    resolver.releasePersistableUriPermission(grant.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // The provider can revoke a grant before we release it.
                }
            }
        }
    }

    fun retain(uri: Uri): MusicFolder {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val id = Docs.getTreeDocumentId(uri)
        val document = Docs.buildDocumentUriUsingTree(uri, id)
        val name = context.contentResolver.query(document, arrayOf(Docs.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: id.substringAfterLast(':').substringAfterLast('/')
        return MusicFolder(uri.toString(), name)
    }
    suspend fun scan(folder: MusicFolder): List<Track> = withContext(Dispatchers.IO) {
        val tree = Uri.parse(folder.uri)
        val remaining = java.util.ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        val result = linkedMapOf<String, Track>()
        remaining.add(Docs.getTreeDocumentId(tree))
        val columns = arrayOf(Docs.Document.COLUMN_DOCUMENT_ID, Docs.Document.COLUMN_DISPLAY_NAME, Docs.Document.COLUMN_MIME_TYPE)
        while (remaining.isNotEmpty()) {
            coroutineContext.ensureActive()
            val parent = remaining.removeFirst()
            if (!visited.add(parent)) continue
            val children = Docs.buildChildDocumentsUriUsingTree(tree, parent)
            val cursor = context.contentResolver.query(children, columns, null, null, null)
                ?: error("Folder is unavailable")
            cursor.use {
                while (it.moveToNext()) {
                    val id = it.getString(0)
                    val name = it.getString(1) ?: "Audio"
                    val mime = it.getString(2) ?: ""
                    if (mime == Docs.Document.MIME_TYPE_DIR) remaining.add(id)
                    else if (mime.startsWith("audio/") || name.substringAfterLast('.', "").lowercase() in setOf("mp3", "m4a", "aac", "flac", "ogg", "wav", "opus")) {
                        val key = "folder:${tree.authority}:$id"
                        result[key] = Track(key, Docs.buildDocumentUriUsingTree(tree, id).toString(), name.substringBeforeLast('.', name))
                    }
                }
            }
        }
        result.values.sortedBy { it.title.lowercase(java.util.Locale.ROOT) }
    }
}

internal fun requiredTreeGrants(folders: List<Uri>, pending: Uri?, queuedTracks: List<Track>): Set<Uri> =
    ((folders + listOfNotNull(pending)).asSequence() +
        queuedTracks.asSequence().filterNot { it.radio }.map { it.uri.toUri() })
        .mapNotNull { it.treeRoot() }.toSet()

private fun Uri.treeRoot(): Uri? {
    val provider = authority ?: return null
    if (scheme != "content" || !Docs.isTreeUri(this)) return null
    return Docs.buildTreeDocumentUri(provider, Docs.getTreeDocumentId(this))
}

