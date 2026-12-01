package com.lamontlabs.recaster.spell
enum class QuickDrawOutcome { WIN, LOSS, FALSE_START, WRONG_SPELL }
data class QuickDrawResult(val outcome:QuickDrawOutcome,val reactionMs:Long?)
data class QuickDraw(val spell:String,val readyAt:Long,val opponentMs:Long,val result:QuickDrawResult?=null){
 init{require(spell.isNotBlank()&&opponentMs in 500..10000)}
 fun tick(now:Long):QuickDraw=if(result==null&&now-readyAt>=opponentMs)copy(result=QuickDrawResult(QuickDrawOutcome.LOSS,null))else this
 fun cast(name:String?,now:Long):QuickDraw{
  if(result!=null)return this
  val elapsed=now-readyAt
  val outcome=when{elapsed<0->QuickDrawOutcome.FALSE_START;elapsed>=opponentMs->QuickDrawOutcome.LOSS;!spell.equals(name,true)->QuickDrawOutcome.WRONG_SPELL;else->QuickDrawOutcome.WIN}
  return copy(result=QuickDrawResult(outcome,elapsed.takeIf{it>=0&&it<opponentMs}))
 }
 companion object{
  fun start(pool:List<String>,now:Long,opponentMs:Long,random:kotlin.random.Random=kotlin.random.Random.Default):QuickDraw{
   require(pool.isNotEmpty())
   return QuickDraw(pool[random.nextInt(pool.size)],now+random.nextLong(2000,5001),opponentMs)
  }
 }
}
