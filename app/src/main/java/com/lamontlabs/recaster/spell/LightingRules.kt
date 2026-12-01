package com.lamontlabs.recaster.spell
data class LightingRule(val spell:String,val on:Boolean,val brightness:Int=100){
 init{require(spell.isNotBlank()&&spell.length<=100&&brightness in 1..100)}
}
class LightingRules(val enabled:Boolean=false,val rules:List<LightingRule> = emptyList()){
 init{require(rules.size<=61&&rules.map{it.spell.lowercase(java.util.Locale.ROOT)}.distinct().size==rules.size)}
 fun action(spell:String):LightingRule?=if(enabled)rules.firstOrNull{it.spell.equals(spell,true)}else null
 companion object{
  fun defaults(enabled:Boolean=false)=LightingRules(enabled,listOf(LightingRule("Lumos",true),LightingRule("Nox",false)))
 }
}
