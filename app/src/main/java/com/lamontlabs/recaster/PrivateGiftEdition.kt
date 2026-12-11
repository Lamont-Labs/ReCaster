package com.lamontlabs.recaster

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.zip.ZipInputStream

/** Separately authenticated optional offline gift edition. Not included in the signing runner. */
internal class PrivateGiftEdition private constructor(private val entries: Map<String,ByteArray>) {
    val dedication: ByteArray get() = entries.getValue("dedication.pack")

    fun image(name:String): ImageBitmap? {
        val data=entries[name+".webp"] ?: return null
        val dimensions=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeByteArray(data,0,data.size,dimensions)
        if(dimensions.outWidth !in 64..1600 || dimensions.outHeight !in 64..2100 || dimensions.outMimeType!="image/webp") return null
        return BitmapFactory.decodeByteArray(data,0,data.size)?.asImageBitmap()
    }

    companion object {
        private const val EXPECTED = "a7d845f31ca022d8a5571b855da63d9ec4cffe425049e06aa66d523c669fd65e"
        private val allowed = setOf("dedication.pack","ceremony_shop.webp","ceremony_sorting_hall.webp",
            "ceremony_moonlit_lake.webp","ceremony_hat.webp","ceremony_wand_defiant.webp",
            "ceremony_wand_heroic.webp","ceremony_wand_honourable.webp","ceremony_wand_loyal.webp")
        fun load(apk:File):PrivateGiftEdition? {
            val hash=EXPECTED.chunked(2).map{it.toInt(16).toByte()}.toByteArray()
            val raw=BundledGiftPayload.read(apk,hash) ?: return null
            return runCatching { read(raw) }.getOrNull()
        }

        internal fun read(raw:ByteArray):PrivateGiftEdition {
            require(raw.size in 1..GiftDedicationArchive.MAX_PACK_BYTES)
            val entries=mutableMapOf<String,ByteArray>()
            var total=0
            ZipInputStream(raw.inputStream()).use { input->
                while(true){
                    val e=input.nextEntry ?: break
                    require(!e.isDirectory && e.name in allowed && e.name !in entries)
                    val max=if(e.name=="dedication.pack") 900_000 else 750_000
                    val data=input.readBounded(max)
                    require(data.isNotEmpty())
                    total+=data.size
                    require(total<=GiftDedicationArchive.MAX_PACK_BYTES)
                    entries[e.name]=data
                    input.closeEntry()
                }
            }
            require(entries.keys == allowed)
            return PrivateGiftEdition(entries)
        }
    }
}

@Composable
internal fun rememberCeremonyImage(edition:PrivateGiftEdition?,name:String) =
    remember(edition,name) { edition?.image(name) }
