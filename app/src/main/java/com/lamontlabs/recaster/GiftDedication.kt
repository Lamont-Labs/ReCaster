package com.lamontlabs.recaster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.InputStream

internal data class InstalledGiftDedication(
    val id: String, val title: String, val body: String, val signOff: String,
    val hall: ImageBitmap, val signature: ImageBitmap, val control: ImageBitmap, val wrap:GiftWrapTag?
)

internal class LocalGiftDedication(context: Context) {
    private val archive = AtomicFile(File(context.noBackupFilesDir, "gift-dedication.recaster-gift"))
    private val preferences = context.getSharedPreferences("gift_dedication", Context.MODE_PRIVATE)
    val seenIds: Set<String> get() = preferences.getStringSet("seen_notices", emptySet()).orEmpty().toSet()

    @Synchronized fun load(): InstalledGiftDedication? =
        runCatching { archive.openRead().use { decode(GiftDedicationArchive.read(it)) } }.getOrNull()

    /**
     * The hash of the approved archive, not its content, is part of the signed app.
     * An absent or damaged extension must not disturb a previously imported gift.
     */
    @Synchronized fun loadBundled(apk: File): InstalledGiftDedication? {
        val digest = "93d011119405984e13e55dcdb377b9c5bef9a79fc24e308bc44bbb55bb278ea4"
            .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val bytes = BundledGiftPayload.read(apk, digest) ?: return null
        return runCatching {
            val gift = decode(GiftDedicationArchive.read(bytes.inputStream()))
            require(gift.wrap != null)
            // First opening of the gift edition is independent of a previous manual preview.
            gift.copy(id = "bundled:" + gift.id)
        }.getOrNull()
    }

    @Synchronized fun install(input: InputStream): InstalledGiftDedication {
        val raw = input.readBounded(GiftDedicationArchive.MAX_PACK_BYTES)
        val result = decode(GiftDedicationArchive.read(raw.inputStream()))
        val write = archive.startWrite()
        try {
            write.write(raw)
            archive.finishWrite(write)
        } catch (e: Exception) {
            archive.failWrite(write)
            throw e
        }
        return result
    }

    @Synchronized fun markSeen(id: String) {
        preferences.edit().putStringSet("seen_notices", (seenIds.toList().takeLast(23)+id).toSet()).apply()
    }

    private fun decode(pack: GiftDedicationArchive): InstalledGiftDedication {
        fun bitmap(data: ByteArray, mime: String, maxW: Int, maxH: Int, minRatio: Float, maxRatio: Float): ImageBitmap {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
            require(bounds.outMimeType == mime && bounds.outWidth in 64..maxW && bounds.outHeight in 24..maxH)
            require(bounds.outWidth.toFloat()/bounds.outHeight in minRatio..maxRatio)
            val pixels = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            return requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size, pixels)).asImageBitmap()
        }
        return InstalledGiftDedication(pack.id, pack.title, pack.body, pack.signOff,
            bitmap(pack.hall, "image/jpeg", 1080, 2160, .48f, .52f),
            bitmap(pack.signature, "image/png", 1200, 480, 2f, 5f),
            bitmap(pack.control, "image/png", 1024, 470, 2.4f, 4.7f), pack.wrap)
    }
}

private val DedicationDisplay = FontFamily(Font(R.font.playfair_display_regular))
private val DedicationInk = Color(0xFF071124)
private val DedicationIvory = Color(0xFFF3F4FF)
private val DedicationBlue = Color(0xFFDCE9F8)

@Composable
internal fun GiftDedicationScreen(gift: InstalledGiftDedication, onContinue: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(DedicationInk)) {
        val fullHeight = maxHeight
        val fontScale = LocalDensity.current.fontScale
        val designWidth = maxWidth.coerceAtMost(540.dp)
        val tallCanvas = maxOf(fullHeight, designWidth * 1.83f)
        val airy = (fontScale <= 1.15f && maxWidth >= 330.dp && fullHeight >= 580.dp)
        Box(Modifier.widthIn(max=540.dp).fillMaxSize().align(Alignment.TopCenter)) {
            Image(gift.hall, null, Modifier.align(Alignment.TopCenter).width(designWidth).height(tallCanvas),
                contentScale=ContentScale.Crop, alignment=Alignment.TopCenter)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                .0f to DedicationInk.copy(alpha=.12f), .23f to DedicationInk.copy(alpha=.02f),
                .34f to DedicationInk.copy(alpha=.34f), .47f to DedicationInk.copy(alpha=.82f),
                .76f to DedicationInk.copy(alpha=.86f), 1f to Color(0xFA080F20))))
            DedicationSnow(airy, Modifier.matchParentSize())
            Box(Modifier.matchParentSize().safeDrawingPadding().padding(horizontal=14.dp, vertical=5.dp)
                .border(1.dp,Brush.verticalGradient(listOf(Color(0x80C2D9F5),Color(0x4F7D95B5))),RoundedCornerShape(18.dp)))
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max=540.dp).fillMaxWidth()
                    .safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal=27.dp),
                horizontalAlignment=Alignment.CenterHorizontally
            ) {
                val openingSpace = if (airy) fullHeight * .31f else minOf(154.dp, fullHeight * .19f)
                Spacer(Modifier.height(openingSpace))
                val titleSize = if (airy) 39.sp else 32.sp
                val titleLine = if (airy) 46.sp else 38.sp
                Text(gift.title, Modifier.semantics { heading() }, color=DedicationIvory,
                    style=TextStyle(fontFamily=DedicationDisplay,fontSize=titleSize,lineHeight=titleLine,letterSpacing=(-.6).sp),textAlign=TextAlign.Center)
                Spacer(Modifier.height(if (airy) 25.dp else 17.dp))
                Text(gift.body,color=DedicationBlue, textAlign=TextAlign.Center,
                    style=TextStyle(fontFamily=FontFamily.Serif,fontSize=17.sp,lineHeight=26.sp))
                Spacer(Modifier.height(if (airy) 23.dp else 15.dp))
                Text(gift.signOff,color=DedicationBlue,textAlign=TextAlign.Center,
                    style=TextStyle(fontFamily=FontFamily.Serif,fontStyle=FontStyle.Italic,fontSize=16.sp,lineHeight=22.sp))
                Spacer(Modifier.height(3.dp))
                Image(gift.signature,"Handwritten signature",Modifier.widthIn(max=248.dp).fillMaxWidth().height(68.dp),contentScale=ContentScale.Fit)
                Spacer(Modifier.height(if (airy) fullHeight *.067f else 18.dp))
                val controlHeight = maxOf(90.dp, (fontScale*51).dp)
                Box(Modifier.widthIn(max=338.dp).fillMaxWidth().height(controlHeight)
                    .clickable(role=Role.Button,onClick=onContinue),contentAlignment=Alignment.Center) {
                    Image(gift.control,null,Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
                    Text("Continue",color=DedicationIvory,textAlign=TextAlign.Center,softWrap=false,
                        style=TextStyle(fontFamily=DedicationDisplay,fontSize=22.sp,lineHeight=26.sp,
                            shadow=Shadow(Color(0xDB071020),Offset(0f,2f),3f)))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
