package com.lamontlabs.recaster

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Optional data for the privately delivered ReCaster gift edition. Android ignores
 * extension pairs in the APK signing block. That data is not authenticated by the
 * APK certificate, so only a payload matching the digest in the signed app is used.
 */
internal object BundledGiftPayload {
    private const val ID = 0x52434746
    private const val MAX_BLOCK = 9L * 1024 * 1024
    private val magic = "APK Sig Block 42".encodeToByteArray()

    fun read(apk: File, expectedDigest: ByteArray): ByteArray? = runCatching {
        require(expectedDigest.size == 32)
        RandomAccessFile(apk, "r").use { file -> readValidated(file, expectedDigest) }
    }.getOrNull()

    private fun readValidated(file: RandomAccessFile, expectedDigest: ByteArray): ByteArray? {
        val endLength = minOf(file.length(), 65_557L).toInt()
        if (endLength < 22) return null
        val tailOffset = file.length() - endLength
        val end = file.readAt(tailOffset, endLength)
        val pos = (endLength - 22 downTo 0).firstOrNull {
            end.getInt(it) == 0x06054b50 && (end.getShort(it + 20).toInt() and 0xffff) == endLength - it - 22
        } ?: return null
        if (end.getInt(pos + 4) != 0) return null
        val directoryBytes = end.getInt(pos + 12).toLong() and 0xffffffffL
        val directory = end.getInt(pos + 16).toLong() and 0xffffffffL
        if (directory < 32 || directory + directoryBytes != tailOffset + pos) return null
        val footer = file.readAt(directory - 24, 24)
        val size = footer.long
        if (size !in 24..MAX_BLOCK || size + 8 > directory) return null
        val marker = ByteArray(16).also { footer.get(it) }
        if (!magic.contentEquals(marker)) return null
        val start = directory - size - 8
        if (file.readAt(start, 8).long != size) return null
        val terminal = directory - 24
        var next = start + 8
        var gift: ByteArray? = null
        var pairs = 0
        while (next < terminal) {
            if (terminal - next < 12 || ++pairs > 128) return null
            val header = file.readAt(next, 12)
            val length = header.long
            if (length < 4 || length > terminal - next - 8) return null
            if (header.int == ID) {
                val dataSize = length - 4
                if (gift != null || dataSize !in 1..GiftDedicationArchive.MAX_PACK_BYTES.toLong()) return null
                gift = ByteArray(dataSize.toInt())
                file.seek(next + 12)
                file.readFully(gift)
            }
            next += 8 + length
        }
        return gift?.takeIf { MessageDigest.isEqual(expectedDigest, MessageDigest.getInstance("SHA-256").digest(it)) }
    }

    private fun RandomAccessFile.readAt(offset: Long, size: Int): ByteBuffer {
        seek(offset)
        return ByteBuffer.wrap(ByteArray(size).also { readFully(it) }).order(ByteOrder.LITTLE_ENDIAN)
    }
}
