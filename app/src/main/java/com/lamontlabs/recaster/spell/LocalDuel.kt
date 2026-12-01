package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.WandPlayer
data class LocalDuel(val spell:String,val readyAt:Long,val deadline:Long,val winner:WandPlayer?=null,val finished:Boolean=false,val eliminated:Set<WandPlayer> = emptySet()){
 fun tick(now:Long)=if(!finished&&now>=deadline)copy(finished=true)else this
 fun cast(player:WandPlayer,name:String?,now:Long):LocalDuel{
  val current=tick(now)
  if(current.finished||player in eliminated)return current
  if(now<readyAt||!spell.equals(name,true)){
   val next=eliminated+player
   return copy(eliminated=next,finished=next.size==2)
  }
  return copy(winner=player,finished=true)
 }
 companion object{
  fun start(pool:List<String>,now:Long,random:kotlin.random.Random=kotlin.random.Random.Default):LocalDuel{
   require(pool.isNotEmpty())
   val ready=now+random.nextLong(2000,5001)
   return LocalDuel(pool.random(random),ready,ready+8000)
  }
 }
}
