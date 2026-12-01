package com.lamontlabs.recaster.spell
object GestureFilename {
 private fun key(s:String)=s.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
 fun match(filename:String):String?{
  if(filename.length>180||filename.any{it=='/'||it=='\\'||it.isISOControl()}||!filename.endsWith(".svg",true))return null
  val stem=key(filename.dropLast(4))
  return SpellCatalog.entries.singleOrNull{key(it.name)==stem}?.name
 }
}
