package com.lamontlabs.recaster.spell
import android.content.Context
import java.io.File
import java.util.UUID

class LocalTraceStore(context:Context){
 private val root=File(context.filesDir,"personal_traces_v1")
 fun files():List<File> = root.listFiles()?.filter{it.isFile&&it.extension=="csv"}?.sortedBy{it.name}.orEmpty()
 @Synchronized fun save(trace:PersonalTrace):File{
  require(files().size<100){"Recording limit reached"}
  check(root.exists()||root.mkdirs())
  val id=UUID.randomUUID().toString()
  val temp=File(root,id+".tmp")
  val dest=File(root,id+".csv")
  try{temp.writeText(trace.csv());check(temp.renameTo(dest));return dest}finally{temp.delete()}
 }
 @Synchronized fun clear(){files().forEach{check(it.delete())}}
}
