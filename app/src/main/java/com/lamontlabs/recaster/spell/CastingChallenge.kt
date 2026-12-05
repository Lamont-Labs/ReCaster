package com.lamontlabs.recaster.spell
data class CastingChallenge(val targets:List<String>,val startedMs:Long,val durationMs:Long=60000,val index:Int=0,val correct:Int=0,val streak:Int=0,val bestStreak:Int=0){
 init{require(targets.isNotEmpty()&&targets.size<=30&&durationMs in 1000..300000)}
 fun finished(now:Long)=index>=targets.size||now-startedMs>=durationMs
 fun target(now:Long)=if(finished(now))null else targets[index]
 fun remaining(now:Long)=(durationMs-(now-startedMs).coerceAtLeast(0)).coerceAtLeast(0)
 fun submit(name:String?,now:Long):CastingChallenge{
  val target=target(now)?:return this
  val hit=SpellNames.key(name)==SpellNames.key(target)
  val next=if(hit)streak+1 else 0
  return copy(index=index+1,correct=correct+if(hit)1 else 0,streak=next,bestStreak=maxOf(bestStreak,next))
 }
 companion object{
  fun start(pool:List<String>,now:Long,random:kotlin.random.Random=kotlin.random.Random.Default):CastingChallenge{
   require(pool.isNotEmpty())
   return CastingChallenge(List(10){pool[random.nextInt(pool.size)]},now)
  }
 }
}
