package com.lamontlabs.recaster.spell
object PatronusMedia {
 fun key(name:String):String=name.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
 fun guardian(filename:String):String? {
  val match=Regex("^sfx_patronus_([a-z0-9_-]{1,60})\\.mp4$",RegexOption.IGNORE_CASE).matchEntire(filename)?:return null
  return match.groupValues[1].replace('_',' ').replace('-',' ').trim().takeIf{key(it).isNotEmpty()}
 }
 fun select(preference:String,available:List<String>):String? {
  val target=key(preference)
  return available.sorted().firstOrNull{target.isNotEmpty()&&key(it)==target}
 }
}
