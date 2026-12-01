package com.lamontlabs.recaster.spell

enum class PracticeSource { SIMULATED, PHYSICAL }
data class PracticeStats(val attempts:Int=0,val successes:Int=0) {
 init { require(attempts>=0 && successes in 0..attempts) }
 val mastered:Boolean get()=successes>=10
 val mastery:Int get()=when { mastered -> 4; successes>=7 -> 3; successes>=4 -> 2; successes>=1 -> 1; else -> 0 }
}
interface ProgressStore {
 fun read(spell:String,source:PracticeSource):PracticeStats
 fun write(spell:String,source:PracticeSource,stats:PracticeStats)
}
class Training(private val store:ProgressStore) {
 fun record(target:String,match:SpellMatch?,source:PracticeSource):PracticeStats {
  val entry=requireNotNull(SpellCatalog.find(target))
  val old=store.read(entry.name,source)
  check(old.attempts<Int.MAX_VALUE)
  val next=PracticeStats(old.attempts+1,old.successes+if(match?.name.equals(entry.name,true)) 1 else 0)
  store.write(entry.name,source,next)
  return next
 }
 fun stats(target:String,source:PracticeSource)=store.read(requireNotNull(SpellCatalog.find(target)).name,source)
}
