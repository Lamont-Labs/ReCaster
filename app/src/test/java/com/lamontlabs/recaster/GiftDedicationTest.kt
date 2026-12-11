package com.lamontlabs.recaster

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Test

class GiftDedicationTest {
    private val privateNote = """{"version":1,"title":"A private note","body":"Only on this device.","signOff":"With love,"}""".toByteArray()
    private val assets = listOf("note.json" to privateNote, "hall.jpg" to byteArrayOf(1,2),
        "signature.png" to byteArrayOf(3,4), "control.png" to byteArrayOf(5,6))
    private fun pack(vararg entries: Pair<String,ByteArray>): ByteArray {
        val out=ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach {(name,data)->
                zip.putNextEntry(ZipEntry(name)); zip.write(data); zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test fun readsPrivateNoteAndStableId() {
        val a=GiftDedicationArchive.read(pack(*assets.toTypedArray()).inputStream())
        val b=GiftDedicationArchive.read(pack(*assets.reversed().toTypedArray()).inputStream())
        assertEquals("A private note", a.title)
        assertEquals("Only on this device.", a.body)
        assertEquals("With love,", a.signOff)
        assertArrayEquals(byteArrayOf(3,4), a.signature)
        assertEquals(a.id,b.id)
        assertNull(a.wrap)
        val c=GiftDedicationArchive.read(pack(*(assets.dropLast(1)+("control.png" to byteArrayOf(7))).toTypedArray()).inputStream())
        assertNotEquals(a.id,c.id)
    }

    @Test fun wrappingTagIsPrivateOptionalDataAndChangesTheSavedIdentity() {
        fun read(note: String)=GiftDedicationArchive.read(
            pack(*(listOf("note.json" to note.toByteArray())+assets.drop(1)).toTypedArray()).inputStream())
        val original=privateNote.decodeToString()
        val tagged=read(original.dropLast(1)+""","giftTag":{"to":"Recipient","from":"Sender ❤️"}}""")
        assertEquals(GiftWrapTag("Recipient","Sender ❤️"),tagged.wrap)
        assertNotEquals(read(original).id,tagged.id)
        assertThrows(Exception::class.java){
            read(original.dropLast(1)+""","giftTag":{"to":"Recipient","from":"Sender","extra":"ignored"}}""")
        }
        assertThrows(Exception::class.java){
            read(original.dropLast(1)+""","giftTag":{"to":"Recipient\nOther","from":"Sender"}}""")
        }
    }

    @Test fun readsDedicationsWithoutAHandwrittenSignature() {
        val note = GiftDedicationArchive.read(pack(*assets.filterNot { it.first == "signature.png" }.toTypedArray()).inputStream())
        assertNull(note.signature)
        assertEquals("A private note", note.title)
        assertArrayEquals(byteArrayOf(1,2), note.hall)
        assertArrayEquals(byteArrayOf(5,6), note.control)
    }

    @Test fun rejectsUnknownPathsAndMissingEntries() {
        val rejected=listOf(assets.dropLast(1), assets+("../signature.png" to byteArrayOf(1)),
            assets+("other.png" to byteArrayOf(1)), assets.map{if(it.first=="signature.png")it.first to byteArrayOf() else it})
        for(entries in rejected) assertThrows(Exception::class.java) {
            GiftDedicationArchive.read(pack(*entries.toTypedArray()).inputStream())
        }
    }

    @Test fun rejectsOversizedAndInvalidTextEvenWhenCompressed() {
        val invalidNotes=listOf(ByteArray(8193), """{"version":2,"title":"a","body":"b","signOff":"c"}""".toByteArray(),
            """{"version":1,"title":"a","body":"","signOff":"c"}""".toByteArray())
        for(note in invalidNotes) assertThrows(Exception::class.java) {
            GiftDedicationArchive.read(pack(*(("note.json" to note).let{listOf(it)+assets.drop(1)}).toTypedArray()).inputStream())
        }
    }

    @Test fun onlyAnUnreadDedicationPrecedesRegularOpening() {
        assertFalse(shouldOpenDedication(true,null,emptySet()))
        assertFalse(shouldOpenDedication(false,"one",emptySet()))
        assertTrue(shouldOpenDedication(true,"one",emptySet()))
        assertFalse(shouldOpenDedication(true,"one",setOf("one")))
        assertTrue(shouldOpenDedication(true,"two",setOf("one")))
    }
}
