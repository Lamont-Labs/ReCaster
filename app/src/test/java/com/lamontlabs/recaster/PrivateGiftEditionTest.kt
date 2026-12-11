package com.lamontlabs.recaster

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Test

class PrivateGiftEditionTest {
    private val images=listOf("shop","sorting_hall","moonlit_lake","hat","wand_defiant","wand_heroic",
        "wand_honourable","wand_loyal").map{"ceremony_"+it+".webp"}
    private val sizeGuard=byteArrayOf(90,91,92)
    private fun archive(files:List<String>):ByteArray {
        val out=ByteArrayOutputStream()
        ZipOutputStream(out).use { zip -> files.forEach {
            zip.putNextEntry(ZipEntry(it));zip.write(sizeGuard);zip.closeEntry()
        } }
        return out.toByteArray()
    }
    @Test fun exactPackageRequiresDedicationAndEveryCeremonyArtwork() {
        val files=listOf("dedication.pack")+images
        assertArrayEquals(sizeGuard, PrivateGiftEdition.read(archive(files)).dedication)
        files.indices.forEach { missing ->
            assertThrows(Exception::class.java) { PrivateGiftEdition.read(archive(files.filterIndexed{idx,_ -> idx!=missing})) }
        }
        assertThrows(Exception::class.java) { PrivateGiftEdition.read(archive(files+"foreign.webp")) }
        assertThrows(Exception::class.java) { PrivateGiftEdition.read(archive(files+"../foreign.webp")) }
    }
}
