package com.lamontlabs.recaster.spell
import java.io.InputStream
import java.util.zip.ZipInputStream
object RestorationArchive{
 fun filename(path:String):String?{
  if(path.length>512||path.startsWith("/")||path.any{it=='\\'||it==':'||it.isISOControl()})return null
  val parts=path.split('/')
  if(parts.any{it.isEmpty()||it=="."||it==".."})return null
  return parts.last()
 }
 data class Report(val accepted:Int,val skipped:Int,val rejected:Int)
 internal data class Limits(val entries:Int=2048,val entryBytes:Long=64L*1024*1024,val totalBytes:Long=768L*1024*1024)
 fun read(input:InputStream,consume:(String,InputStream)->Boolean):Report=read(input,Limits(),consume)
 internal fun read(input:InputStream,limits:Limits,consume:(String,InputStream)->Boolean):Report{
  val source=java.io.PushbackInputStream(input,4)
  val signature=ByteArray(4)
  java.io.DataInputStream(source).readFully(signature)
  require(signature.contentEquals(byteArrayOf(80,75,3,4))||signature.contentEquals(byteArrayOf(80,75,5,6))){"Not a ZIP archive"}
  source.unread(signature)
  var accepted=0;var skipped=0;var rejected=0;var count=0;var total=0L
  val seen=mutableSetOf<String>()
  ZipInputStream(source).use{zip->
   while(true){
    val entry=zip.nextEntry?:break
    require(++count<=limits.entries){"Too many entries"}
    var bytes=0L
    var expansionExceeded=false
    val bounded=object:InputStream(){
     override fun read():Int{val b=ByteArray(1);return if(read(b,0,1)<0)-1 else b[0].toInt() and 255}
     override fun read(b:ByteArray,off:Int,len:Int):Int{
      val n=zip.read(b,off,len)
      if(n>0){bytes+=n;total+=n;if(bytes>limits.entryBytes||total>limits.totalBytes){expansionExceeded=true;error("Archive expansion limit")}}
      return n
     }
     override fun close(){}
    }
    val name=filename(entry.name)
    if(entry.isDirectory)skipped++
    else if(name==null||!seen.add(name.lowercase(java.util.Locale.ROOT)))rejected++
    else {
     try{if(consume(name,bounded))accepted++ else skipped++}
     catch(e:IllegalArgumentException){if(expansionExceeded)throw e;rejected++}
     catch(e:org.json.JSONException){if(expansionExceeded)throw e;rejected++}
    }
    check(!expansionExceeded){"Archive expansion limit"}
    val buffer=ByteArray(8192)
    while(bounded.read(buffer)>=0){}
    zip.closeEntry()
   }
  }
  return Report(accepted,skipped,rejected)
 }
}
