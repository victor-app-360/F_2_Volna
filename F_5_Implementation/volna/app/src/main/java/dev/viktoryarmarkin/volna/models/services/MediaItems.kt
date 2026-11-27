package dev.viktoryarmarkin.volna.models.services

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dev.viktoryarmarkin.volna.R
import dev.viktoryarmarkin.volna.models.*

fun Track.mediaItem(context: Context): MediaItem = MediaItem.Builder()
    .setMediaId(id).setUri(uri)
    .setMediaMetadata(MediaMetadata.Builder()
        .setTitle(title).setArtist(artist)
        .setIsPlayable(true).setIsBrowsable(false)
        .setArtworkUri(Uri.parse("android.resource://${context.packageName}/${artwork.takeIf { it != 0 } ?: R.drawable.cover}"))
        .setExtras(Bundle().apply { putBoolean("radio", radio); putString("uri", uri) })
        .build()).build()

fun MediaItem.track(): Track = RadioCatalog.stations.find { it.id == mediaId }
    ?: Track(mediaId, mediaMetadata.extras?.getString("uri") ?: localConfiguration?.uri?.toString().orEmpty(), mediaMetadata.title?.toString().orEmpty(), mediaMetadata.artist?.toString().orEmpty())

