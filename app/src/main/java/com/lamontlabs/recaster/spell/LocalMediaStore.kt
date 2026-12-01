package com.lamontlabs.recaster.spell
import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

enum class SpellMediaKind(val mimePrefix:String,val maxBytes:Long,val extension:String){
 AUDIO("audio/",16L*1024*1024,"audio"), VIDEO("video/",64L*1024*1024,"video")
}
class LocalMediaStore(private val context:Context){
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
  require(files(name,kind).size < if(kind==SpellMediaKind.AUDIO) 8 else 2)
  val dir=directory(name,kind).apply{mkdirs()}
  val temp=File.createTempFile("import-", ".tmp",dir)
  try{
   val existing=root.walkTopDown().filter{it.isFile&&it!=temp}.sumOf{it.length()}
   var total=0L
   resolver.openInputStream(uri)?.use{input->temp.outputStream().use{output->
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=kind.maxBytes&&existing+total<=512L*1024*1024);output.write(buffer,0,n)}
   }}?:error("Media unavailable")
   require(total>0)
   val target=File(dir,UUID.randomUUID().toString()+"."+kind.extension)
   check(temp.renameTo(target))
   return target
  }finally{temp.delete()}
 }
 fun clear(name:String,kind:SpellMediaKind):Boolean=directory(name,kind).deleteRecursively()
}
