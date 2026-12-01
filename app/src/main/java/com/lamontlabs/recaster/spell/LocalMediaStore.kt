package com.lamontlabs.recaster.spell
import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

enum class SpellMediaKind(val mimePrefix:String,val maxBytes:Long,val extension:String){
 AUDIO("audio/",16L*1024*1024,"audio"), VIDEO("video/",64L*1024*1024,"video")
}
class LocalMediaStore(private val context:Context){
 companion object { const val MEDIA_QUOTA=768L*1024*1024 }
 fun usedBytes():Long=root.walkTopDown().filter{it.isFile}.sumOf{it.length()}
 fun availableBytes():Long=minOf((MEDIA_QUOTA-usedBytes()).coerceAtLeast(0),root.usableSpace)
 private val root=File(context.filesDir,"spell_media_v1").apply{mkdirs()}
 private fun directory(name:String,kind:SpellMediaKind):File{
  val canonical=requireNotNull(SpellCatalog.find(name)).name
  val key=java.security.MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}
  return File(root,key+"/"+kind.name)
 }
 fun files(name:String,kind:SpellMediaKind):List<File> = directory(name,kind).listFiles()?.filter{it.isFile&&it.extension==kind.extension}?.sortedBy{it.name}.orEmpty()
 fun import(name:String,kind:SpellMediaKind,uri:Uri):File{
  val resolver=context.contentResolver
  require(resolver.getType(uri)?.startsWith(kind.mimePrefix)==true)
  return importStream(name,kind){resolver.openInputStream(uri)}
 }
 fun importStream(name:String,kind:SpellMediaKind,open:()->java.io.InputStream?):File{
  require(files(name,kind).size < if(kind==SpellMediaKind.AUDIO) 8 else 2)
  val dir=directory(name,kind).apply{mkdirs()}
  val temp=File.createTempFile("import-", ".tmp",dir)
  try{
   val existing=root.walkTopDown().filter{it.isFile&&it!=temp}.sumOf{it.length()}
   var total=0L
   open()?.use{input->temp.outputStream().use{output->
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=kind.maxBytes&&existing+total<=MEDIA_QUOTA);output.write(buffer,0,n)}
   }}?:error("Media unavailable")
   require(total>0)
   val target=File(dir,UUID.randomUUID().toString()+"."+kind.extension)
   check(temp.renameTo(target))
   return target
  }finally{temp.delete()}
 }
 private val guardians get()=File(root,"patronus").apply{mkdirs()}
 fun patronusNames():List<String> = guardians.listFiles()?.filter{it.isFile&&it.extension=="mp4"}?.map{it.nameWithoutExtension}?.sorted().orEmpty()
 fun patronusVideo(preference:String):File?=PatronusMedia.select(preference,patronusNames())?.let{File(guardians,it+".mp4")}
 fun importPatronus(filename:String,uri:Uri){
  val name=requireNotNull(PatronusMedia.guardian(filename))
  require(context.contentResolver.getType(uri)?.startsWith("video/")==true)
  importPatronusStream(filename){context.contentResolver.openInputStream(uri)}
 }
 fun importPatronusStream(filename:String,open:()->java.io.InputStream?){
  val name=requireNotNull(PatronusMedia.guardian(filename))
  val target=File(guardians,name+".mp4")
  require(!target.exists()&&patronusNames().size<100)
  val temp=File.createTempFile("import-",".tmp",guardians)
  try{
   val existing=root.walkTopDown().filter{it.isFile&&it!=temp}.sumOf{it.length()}
   var total=0L
   open()?.use{input->temp.outputStream().use{output->
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=SpellMediaKind.VIDEO.maxBytes&&existing+total<=MEDIA_QUOTA);output.write(buffer,0,n)}
   }}?:error("Media unavailable")
   require(total>0);check(temp.renameTo(target))
  }finally{temp.delete()}
 }
 private fun eventDir(event:MagicEvent)=File(root,"events/"+event.name).apply{mkdirs()}
 fun eventFile(event:MagicEvent):File?=eventDir(event).listFiles()?.filter{it.isFile&&it.extension==event.kind.extension}?.sortedBy{it.name}?.randomOrNull()
 fun importEvent(filename:String,uri:Uri){
  val event=requireNotNull(EventMedia.match(filename))
  require(context.contentResolver.getType(uri)?.startsWith(event.kind.mimePrefix)==true)
  importEventStream(filename){context.contentResolver.openInputStream(uri)}
 }
 fun importEventStream(filename:String,open:()->java.io.InputStream?){
  val event=requireNotNull(EventMedia.match(filename))
  val dir=eventDir(event)
  val target=File(dir,filename.lowercase(java.util.Locale.ROOT).substringBeforeLast('.')+"."+event.kind.extension)
  require(!target.exists()&&(dir.listFiles()?.size?:0)<32)
  val temp=File.createTempFile("import-",".tmp",dir)
  try{
   val existing=root.walkTopDown().filter{it.isFile&&it!=temp}.sumOf{it.length()}
   var total=0L
   open()?.use{input->temp.outputStream().use{output->
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=event.kind.maxBytes&&existing+total<=MEDIA_QUOTA);output.write(buffer,0,n)}
   }}?:error("Media unavailable")
   require(total>0);check(temp.renameTo(target))
  }finally{temp.delete()}
 }
 fun clear(name:String,kind:SpellMediaKind):Boolean=directory(name,kind).deleteRecursively()
}
