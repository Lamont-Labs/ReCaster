package com.lamontlabs.recaster.spell

enum class DuelDifficulty(val damage:Int) { EASY(8), NORMAL(14), HARD(22) }
enum class DuelOutcome { ACTIVE, VICTORY, DEFEAT }
data class DuelState(val health:Int=100,val opponent:Int=100,val turn:Int=0) {
 val outcome get()=when { health<=0 -> DuelOutcome.DEFEAT; opponent<=0 -> DuelOutcome.VICTORY; else -> DuelOutcome.ACTIVE }
}
class Duel(private val difficulty:DuelDifficulty) {
 var state=DuelState()
  private set
 fun reset(){state=DuelState()}
 fun cast(name:String?):DuelState {
  if(state.outcome!=DuelOutcome.ACTIVE) return state
  val spell=name?.trim()?.lowercase(java.util.Locale.ROOT)
  val attack=when(spell) {"incendio"->25;"wingardium leviosa"->15;else->0}
  val enemy=(state.opponent-attack).coerceAtLeast(0)
  val incoming=if(enemy==0 || spell=="protego") 0 else difficulty.damage
  state=DuelState((state.health-incoming).coerceAtLeast(0),enemy,state.turn+1)
  return state
 }
}
