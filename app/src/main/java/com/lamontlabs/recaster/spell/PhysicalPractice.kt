package com.lamontlabs.recaster.spell
data class PhysicalPracticeResult(val target:String,val stats:PracticeStats,val success:Boolean,val masteryAdvanced:Boolean)
class PhysicalPractice(private val training:Training){
 var target:String?=null
  private set
 fun arm(name:String){target=requireNotNull(SpellCatalog.find(name)).name}
 fun cancel(){target=null}
 fun finish(match:SpellMatch?):PhysicalPracticeResult?{
  val name=target?:return null
  target=null
  val before=training.stats(name,PracticeSource.PHYSICAL)
  val after=training.record(name,match,PracticeSource.PHYSICAL)
  return PhysicalPracticeResult(name,after,after.successes>before.successes,training.learningBadgeJustEarned(name,before,after))
 }
}
