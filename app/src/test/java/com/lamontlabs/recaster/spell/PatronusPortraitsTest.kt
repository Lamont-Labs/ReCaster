package com.lamontlabs.recaster.spell

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatronusPortraitsTest {
    @Test fun everyCatalogEntryHasADistinctPackagedWebP() {
        val root = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .first { it.isDirectory }
        val files = SpiritFormCatalog.all.map { File(root, PatronusPortraits.path(it)) }
        assertEquals(75, files.size)
        assertEquals(files.size, files.map { it.name }.toSet().size)
        assertEquals(files.map { it.name }.toSet(),
            File(root, "patronus").listFiles().orEmpty().map { it.name }.toSet())
        val hashes = files.map { file ->
            assertTrue("Missing or tiny portrait: ${file.name}", file.length() > 2500)
            val bytes = file.readBytes()
            assertEquals("RIFF", bytes.copyOfRange(0, 4).decodeToString())
            assertEquals("WEBP", bytes.copyOfRange(8, 12).decodeToString())
            MessageDigest.getInstance("SHA-256").digest(bytes).toList()
        }
        assertEquals(files.size, hashes.toSet().size)
        assertTrue("Keep all offline artwork under 3 MiB", files.sumOf { it.length() } < 3 * 1024 * 1024)
    }
}
