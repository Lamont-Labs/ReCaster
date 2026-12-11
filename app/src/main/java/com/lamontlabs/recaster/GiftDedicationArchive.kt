package com.lamontlabs.recaster

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import org.json.JSONObject

internal data class GiftWrapTag(val recipient:String, val sender:String)

internal data class GiftDedicationArchive(
    val id: String, val title: String, val body: String, val signOff: String,
    val hall: ByteArray, val signature: ByteArray?, val control: ByteArray, val wrap:GiftWrapTag?
) {
    companion object {
        const val MAX_PACK_BYTES = 5 * 1024 * 1024
        private val limits = linkedMapOf("note.json" to 8192, "hall.jpg" to 3_000_000,
            "signature.png" to 500_000, "control.png" to 1_000_000)

        fun read(input: InputStream): GiftDedicationArchive {
            val raw = input.readBounded(MAX_PACK_BYTES)
            require(raw.size >= 22 && raw[0] == 0x50.toByte() && raw[1] == 0x4b.toByte())
            val files = mutableMapOf<String, ByteArray>()
            ZipInputStream(raw.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val limit = limits[entry.name] ?: throw IllegalArgumentException("Unexpected gift item")
                    require(!entry.isDirectory && entry.name !in files && entry.size <= limit)
                    files[entry.name] = zip.readBounded(limit).also { require(it.isNotEmpty()) }
                    zip.closeEntry()
                }
            }
            require(files.keys == limits.keys || files.keys == limits.keys - "signature.png")
            val note = JSONObject(files.getValue("note.json").decodeToString(throwOnInvalidSequence = true))
            val fields=setOf("version", "title", "body", "signOff")
            require(note.get("version") == 1 && note.keys().asSequence().toSet().let{
                it==fields || it==fields+"giftTag"
            })
            fun text(key: String, limit: Int, lines: Int, source:JSONObject=note): String {
                val value = source.get(key) as? String ?: throw IllegalArgumentException("Expected gift text")
                require(value.isNotBlank() && value.length <= limit && value.count { it == '\n' } < lines)
                require(value.none {
                    (it.isISOControl() && it != '\n') ||
                        it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069'
                })
                return value
            }
            val wrap = if(note.has("giftTag")) note.getJSONObject("giftTag").let { tag ->
                require(tag.keys().asSequence().toSet()==setOf("to","from"))
                GiftWrapTag(text("to",40,1,tag),text("from",40,1,tag))
            } else null
            val digest = MessageDigest.getInstance("SHA-256")
            for (key in limits.keys.filter { it in files }) {
                digest.update(key.encodeToByteArray())
                digest.update(MessageDigest.getInstance("SHA-256").digest(files.getValue(key)))
            }
            return GiftDedicationArchive(
                digest.digest().joinToString("") { "%02x".format(it) },
                text("title", 90, 3), text("body", 280, 6), text("signOff", 70, 2),
                files.getValue("hall.jpg"), files["signature.png"], files.getValue("control.png"), wrap
            )
        }
    }
}

internal fun InputStream.readBounded(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = read(buffer)
        if (n < 0) break
        require(n <= limit - out.size())
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

internal fun shouldOpenDedication(opening: Boolean, id: String?, seenIds: Set<String>): Boolean =
    opening && id != null && id !in seenIds
