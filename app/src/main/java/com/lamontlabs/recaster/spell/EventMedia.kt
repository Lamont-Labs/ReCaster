package com.lamontlabs.recaster.spell
enum class MagicEvent(val kind:SpellMediaKind){
 MISHAP(SpellMediaKind.VIDEO), CELEBRATION(SpellMediaKind.VIDEO), DUEL_INTRO(SpellMediaKind.VIDEO), WAND_AWAKE(SpellMediaKind.AUDIO), WAND_MOVEMENT(SpellMediaKind.AUDIO), HOUSE_GRYFFINDOR(SpellMediaKind.AUDIO), HOUSE_HUFFLEPUFF(SpellMediaKind.AUDIO), HOUSE_RAVENCLAW(SpellMediaKind.AUDIO), HOUSE_SLYTHERIN(SpellMediaKind.AUDIO)
}
object EventMedia {
 fun match(filename:String):MagicEvent? {
  val s=filename.lowercase(java.util.Locale.ROOT)
  return when{
   Regex("spellcasting_mishap_[0-9]{1,3}\\.mp4").matches(s)->MagicEvent.MISHAP
   s=="payoff_maxlevel.mp4"->MagicEvent.CELEBRATION
   s=="tutorial_end_transition.mp4"->MagicEvent.DUEL_INTRO
   s=="sfx_wandawake_long.mp3"->MagicEvent.WAND_AWAKE
   s=="sfx_wandmovement_generalloop.mp3"->MagicEvent.WAND_MOVEMENT
   else->MagicEvent.entries.firstOrNull{it.name.startsWith("HOUSE_")&&s=="ui_choose_"+it.name.lowercase(java.util.Locale.ROOT)+".mp3"}
  }
 }
}
