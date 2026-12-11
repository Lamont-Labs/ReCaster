package com.lamontlabs.recaster

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.WizardPatronusArtwork
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun WizardPatronusThumbnail(artwork: WizardPatronusArtwork?, video: File?) {
    val size = Modifier.size(49.dp)
    when (artwork) {
        is WizardPatronusArtwork.Portrait -> {
            SpiritFormArtwork(artwork.form, modifier = size, animate = false) {
                RelicIcon(RelicArtwork.PATRONUS, size)
            }
        }
        is WizardPatronusArtwork.Imported -> {
            var bitmap by remember(artwork, video) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(artwork, video) {
                bitmap = video?.let { withContext(Dispatchers.IO) { guardianThumbnail(it) } }
            }
            val portrait = remember(bitmap) { bitmap?.asImageBitmap() }
            if (portrait == null) RelicIcon(RelicArtwork.PATRONUS, size)
            else Image(portrait, contentDescription = null, modifier = size.clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit)
        }
        null -> RelicIcon(RelicArtwork.PATRONUS, size)
    }
}

@Suppress("DEPRECATION") // API 26 does not implement scaled frame extraction.
private fun guardianThumbnail(video: File): Bitmap? = try {
    if (Build.VERSION.SDK_INT < 27) {
        ThumbnailUtils.createVideoThumbnail(video.absolutePath, MediaStore.Video.Thumbnails.MINI_KIND)
    } else {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(video.absolutePath)
            reader.getScaledFrameAtTime(-1L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 192, 192)
        } finally {
            reader.release()
        }
    }
} catch (_: RuntimeException) {
    null
} catch (_: java.io.IOException) {
    null
}
