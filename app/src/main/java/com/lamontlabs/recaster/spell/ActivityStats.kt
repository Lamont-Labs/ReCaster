package com.lamontlabs.recaster.spell
import android.content.Context
data class ActivityStats(val challenges:Int=0,val correct:Int=0,val attempted:Int=0,val bestScore:Int=0,val bestStreak:Int=0,val duels:Int=0,val wins:Int=0,val bestMs:Long?=null){
 fun challenge(c:CastingChallenge)=copy(challenges=challenges+1,correct=correct+c.correct,attempted=attempted+c.index,bestScore=maxOf(bestScore,c.correct),bestStreak=maxOf(bestStreak,c.bestStreak))
 fun duel(r:QuickDrawResult)=copy(duels=duels+1,wins=wins+if(r.outcome==QuickDrawOutcome.WIN)1 else 0,bestMs=if(r.outcome==QuickDrawOutcome.WIN&&r.reactionMs!=null)minOf(bestMs?:Long.MAX_VALUE,r.reactionMs) else bestMs)
}
class LocalActivityStats(context:Context){
 private val prefs=context.getSharedPreferences("activity_stats_v1",Context.MODE_PRIVATE)
 private fun prefix(physical:Boolean)=if(physical)"physical_" else "simulated_"
 fun load(physical:Boolean):ActivityStats{
  val p=prefix(physical)
  fun n(k:String)=prefs.getInt(p+k,0)
  return ActivityStats(n("challenges"),n("correct"),n("attempted"),n("bestScore"),n("bestStreak"),n("duels"),n("wins"),prefs.getLong(p+"bestMs",-1).takeIf{it>=0})
 }
 fun save(physical:Boolean,s:ActivityStats){
  val p=prefix(physical)
  prefs.edit().putInt(p+"challenges",s.challenges).putInt(p+"correct",s.correct).putInt(p+"attempted",s.attempted).putInt(p+"bestScore",s.bestScore).putInt(p+"bestStreak",s.bestStreak).putInt(p+"duels",s.duels).putInt(p+"wins",s.wins).putLong(p+"bestMs",s.bestMs?:-1).apply()
 }
}
