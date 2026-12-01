package com.lamontlabs.recaster.spell
data class MediaAssociation(val spell:String,val kind:SpellMediaKind)
object MediaFilename {
 private fun normalize(s:String)=s.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
 fun match(filename:String):MediaAssociation? {
  val stem=filename.substringBeforeLast('.',"")
  val ext=filename.substringAfterLast('.',"").lowercase(java.util.Locale.ROOT)
  val audio=Regex("^sfx_(.+)_cast_0[1-5]$",RegexOption.IGNORE_CASE).matchEntire(stem)
  val video=Regex("^(.+)_video_payoff$",RegexOption.IGNORE_CASE).matchEntire(stem)
  val (key,kind)=when{
   ext=="mp3"&&audio!=null->audio.groupValues[1] to SpellMediaKind.AUDIO
   ext=="mp4"&&video!=null->video.groupValues[1] to SpellMediaKind.VIDEO
   else->return null
  }
  val spell=SpellCatalog.entries.singleOrNull{normalize(it.name)==normalize(key)}?:return null
  return MediaAssociation(spell.name,kind)
 }
}
