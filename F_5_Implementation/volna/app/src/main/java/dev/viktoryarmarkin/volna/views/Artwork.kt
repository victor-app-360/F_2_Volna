package dev.viktoryarmarkin.volna.views

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.viktoryarmarkin.volna.R
import dev.viktoryarmarkin.volna.models.Track

// Share decoded thumbnails across rows instead of decoding the full cover per song.
private val artworkCache = object : LruCache<String, ImageBitmap>(12 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4 / 1024
}
@Composable
fun Artwork(track: Track?, modifier: Modifier = Modifier, large: Boolean = false) {
    val resources = LocalContext.current.resources
    val id = track?.artwork?.takeIf { it != 0 } ?: R.drawable.cover
    val pixels = if (large) 800 else 128
    val bitmap = remember(id, pixels) {
        val key = "$id:$pixels"
        artworkCache.get(key) ?: run {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, id, bounds)
            var sample = 1
            while (bounds.outWidth / sample > pixels * 2 || bounds.outHeight / sample > pixels * 2) sample *= 2
            BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = sample })
                .asImageBitmap().also { artworkCache.put(key, it) }
        }
    }
    Box(modifier.background(if (track?.radio == true) Color.White else Color.Transparent)) {
        Image(bitmap, stringResource(R.string.cover), Modifier.fillMaxSize(),
            contentScale = if (track?.radio == true) ContentScale.Fit else ContentScale.Crop)
    }
}

