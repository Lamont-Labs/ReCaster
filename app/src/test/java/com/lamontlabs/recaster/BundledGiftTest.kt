package com.lamontlabs.recaster

import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class BundledGiftTest {
    private fun base(): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip -> zip.putNextEntry(ZipEntry("classes.dex")); zip.write(byteArrayOf(97)); zip.closeEntry() }
        return out.toByteArray()
    }
    private fun frame(vararg pairs: Pair<Int, ByteArray>): ByteArray {
        val zip = base()
        val view = ByteBuffer.wrap(zip).order(ByteOrder.LITTLE_ENDIAN)
        val end = zip.size - 22
        val cd = view.getInt(end + 16)
        val block = ByteBuffer.allocate(pairs.sumOf { 12 + it.second.size } + 32).order(ByteOrder.LITTLE_ENDIAN)
        block.putLong(block.capacity().toLong() - 8)
        for ((id, data) in pairs) block.putLong(data.size.toLong() + 4).putInt(id).put(data)
        block.putLong(block.capacity().toLong() - 8).put("APK Sig Block 42".encodeToByteArray())
        view.putInt(end + 16, cd + block.capacity())
        return zip.copyOfRange(0, cd) + block.array() + zip.copyOfRange(cd, zip.size)
    }
    private fun resolve(bytes: ByteArray, expected: ByteArray): ByteArray? =
        java.io.File.createTempFile("gift-apk-test", ".apk").let { f ->
            try {
                f.writeBytes(bytes)
                BundledGiftPayload.read(f, MessageDigest.getInstance("SHA-256").digest(expected))
            } finally { f.delete() }
        }
    @Test fun noGiftInStandardApkOrUnknownField() {
        val data = byteArrayOf(10, 23, 45)
        assertNull(resolve(base(), data))
        assertNull(resolve(frame(100 to data), data))
    }
    @Test fun acceptsOnlyPinnedGiftData() {
        val data = byteArrayOf(1, 2, 3, 4)
        val pair = 0x52434746 to data
        assertArrayEquals(data, resolve(frame(0x7109871a to byteArrayOf(1), pair), data))
        assertNull(resolve(frame(pair), byteArrayOf(6)))
        assertNull(resolve(frame(pair, pair), data))
        assertNull(resolve(frame(pair).copyOfRange(0, frame(pair).size - 5), data))
    }
}
