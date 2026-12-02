package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
class RestorationArchiveTest{
 private fun archive(vararg names:String):ByteArray{
  val out=ByteArrayOutputStream()
  ZipOutputStream(out).use{z->names.forEach{n->z.putNextEntry(ZipEntry(n));z.write(byteArrayOf(1,2,3));z.closeEntry()}}
  return out.toByteArray()
 }
 @Test fun nested(){val r=RestorationArchive.read(archive("spells/Lumos.svg").inputStream()){n,s->assertEquals("Lumos.svg",n);assertArrayEquals(byteArrayOf(1,2,3),s.readBytes());true};assertEquals(1,r.accepted)}
 @Test fun traversal(){val r=RestorationArchive.read(archive("../Lumos.svg","/Nox.svg","C:/Protego.svg").inputStream()){_,_->fail("Unsafe entry");true};assertEquals(3,r.rejected)}
 @Test fun duplicate(){val r=RestorationArchive.read(archive("a/Lumos.svg","b/lumos.SVG").inputStream()){_,_->true};assertEquals(1,r.accepted);assertEquals(1,r.rejected)}
 @Test fun skipped(){val r=RestorationArchive.read(archive("unknown.txt","Lumos.svg").inputStream()){n,_->n.endsWith(".svg")};assertEquals(1,r.skipped);assertEquals(1,r.accepted)}
 @Test(expected=IllegalArgumentException::class) fun nonZip(){RestorationArchive.read("not zip".byteInputStream()){_,_->true}}
 @Test(expected=IllegalStateException::class) fun entryLimit(){RestorationArchive.read(archive("a").inputStream(),RestorationArchive.Limits(entryBytes=2)){_,s->s.readBytes();true}}
 @Test(expected=IllegalStateException::class) fun totalLimit(){RestorationArchive.read(archive("a","b").inputStream(),RestorationArchive.Limits(totalBytes=5)){_,_->false}}
 @Test(expected=IllegalArgumentException::class) fun countLimit(){RestorationArchive.read(archive("a","b").inputStream(),RestorationArchive.Limits(entries=1)){_,_->false}}
 @Test fun interruption(){var count=0;try{RestorationArchive.read(archive("a","b","c").inputStream()){_,_->if(++count==2)error("Interrupted");true};fail("Expected interruption")}catch(e:IllegalStateException){assertEquals("Interrupted",e.message)};assertEquals(2,count)}
 @Test fun empty(){assertEquals(0,RestorationArchive.read(archive().inputStream()){_,_->true}.accepted)}
 @Test fun invalidResourceDoesNotAbort(){val r=RestorationArchive.read(archive("bad.svg","good.svg").inputStream()){n,s->if(n=="bad.svg"){s.read();require(false)};assertArrayEquals(byteArrayOf(1,2,3),s.readBytes());true};assertEquals(1,r.rejected);assertEquals(1,r.accepted)}
 @Test fun malformedJsonDoesNotAbort(){val r=RestorationArchive.read(archive("spellbook.json","good.svg").inputStream()){n,_->if(n=="spellbook.json")throw org.json.JSONException("Malformed");true};assertEquals(1,r.rejected);assertEquals(1,r.accepted)}
 @Test(expected=IllegalStateException::class) fun rejectedEntryStillCountsExpansion(){RestorationArchive.read(archive("bad.svg").inputStream(),RestorationArchive.Limits(entryBytes=2)){_,_->require(false);true}}
}
