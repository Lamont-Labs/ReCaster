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
 fun read(input:InputStream,consume:(String,InputStream)->Boolean):Report{
  var accepted=0;var skipped=0;var rejected=0;var count=0;var total=0L
  val seen=mutableSetOf<String>()
  ZipInputStream(input).use{zip->
   while(true){
    val entry=zip.nextEntry?:break
    require(++count<=2048){"Too many entries"}
    var bytes=0L
    val bounded=object:InputStream(){
     override fun read():Int{val b=ByteArray(1);return if(read(b,0,1)<0)-1 else b[0].toInt() and 255}
     override fun read(b:ByteArray,off:Int,len:Int):Int{
      val n=zip.read(b,off,len)
      if(n>0){bytes+=n;total+=n;check(bytes<=64L*1024*1024&&total<=768L*1024*1024){"Archive expansion limit"}}
      return n
     }
     override fun close(){}
    }
    val name=filename(entry.name)
    if(entry.isDirectory)skipped++
    else if(name==null||!seen.add(name.lowercase(java.util.Locale.ROOT)))rejected++
    else if(consume(name,bounded))accepted++ else skipped++
    val buffer=ByteArray(8192)
    while(bounded.read(buffer)>=0){}
    zip.closeEntry()
   }
  }
  return Report(accepted,skipped,rejected)
 }
}
