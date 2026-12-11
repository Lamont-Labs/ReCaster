package com.lamontlabs.recaster

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.PatronusPortraits
import com.lamontlabs.recaster.spell.SpiritForm
import com.lamontlabs.recaster.spell.profilePatronusPixel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object PatronusBitmaps {
    private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun get(assets: AssetManager, path: String, sample: Int, cutout: Boolean): Bitmap? {
        val key = "$path#$sample#$cutout"
        return cache.get(key) ?: try {
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            assets.open(path, AssetManager.ACCESS_STREAMING).use { input ->
                BitmapFactory.decodeStream(input, null, options)?.let { decoded ->
                    (if (cutout) profilePatronusCutout(decoded) else decoded)?.also { cache.put(key, it) }
                }
            }
        } catch (_: java.io.IOException) {
            null
        }
    }
}

internal fun profilePatronusCutout(bitmap: Bitmap): Bitmap? {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    var left = width
    var top = height
    var right = -1
    var bottom = -1
    for (i in pixels.indices) {
        val value = profilePatronusPixel(pixels[i])
        pixels[i] = value
        if (value ushr 24 >= 12) {
            val x = i % width
            val y = i / width
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x)
            bottom = maxOf(bottom, y)
        }
    }
    if (right < left || bottom < top) return null
    // Keep a little transparent space so the animal's glow does not cut off.
    val margin = maxOf(2, minOf(width, height) / 30)
    left = (left - margin).coerceAtLeast(0)
    top = (top - margin).coerceAtLeast(0)
    right = (right + margin).coerceAtMost(width - 1)
    bottom = (bottom + margin).coerceAtMost(height - 1)
    return Bitmap.createBitmap(pixels, top * width + left, width,
        right - left + 1, bottom - top + 1, Bitmap.Config.ARGB_8888)
}

@Composable
fun SpiritFormArtwork(
    form: SpiritForm,
    modifier: Modifier = Modifier.fillMaxWidth().height(160.dp),
    animate: Boolean = true,
    cutout: Boolean = false,
    fallback: @Composable (() -> Unit)? = null
) {
    val assets = LocalContext.current.assets
    val path = PatronusPortraits.path(form)
    val sample = if (animate) 1 else 2
    var bitmap by remember(assets, path, sample, cutout) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(assets, path, sample, cutout) {
        bitmap = withContext(Dispatchers.IO) { PatronusBitmaps.get(assets, path, sample, cutout) }
    }
    val portrait = remember(bitmap) { bitmap?.asImageBitmap() }
    Box(
        if (cutout) modifier else modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF060D1C)),
        contentAlignment = Alignment.Center
    ) {
        if (portrait != null) {
            Image(
                bitmap = portrait,
                contentDescription = null,
                modifier = Modifier.matchParentSize().padding(if (cutout) 0.dp else if (animate) 4.dp else 2.dp),
                contentScale = ContentScale.Fit
            )
        }
        if (portrait == null) fallback?.invoke()
        if (animate && portrait != null) {
            val transition = rememberInfiniteTransition(label = "Patronus light")
            val phase by transition.animateFloat(
                initialValue = 0f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(4400), RepeatMode.Reverse),
                label = "Drifting spectral light"
            )
            Canvas(Modifier.matchParentSize()) {
                // Animate atmosphere, not the animal's anatomy or the card bounds.
                val point = Offset(size.width * (.32f + phase * .38f), size.height * .58f)
                val radius = size.minDimension * .48f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF68CAFF).copy(alpha = .037f + phase * .022f), Color.Transparent),
                        center = point, radius = radius
                    ),
                    radius = radius, center = point
                )
            }
        }
    }
}
