package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.EffectStep

data class SpellEntry(val name:String,val description:String,val effects:List<EffectStep>,val gestureVerified:Boolean=false)
object SpellCatalog {
 private fun lights(r:Int,g:Int,b:Int,ms:Int)=List(4){EffectStep.Light(it,r,g,b,ms)}
 val entries=listOf(
  SpellEntry("Lumos","Illuminate the wand.",lights(255,240,200,400)),
  SpellEntry("Nox","Extinguish the wand light.",lights(0,0,0,300)),
  SpellEntry("Protego","Practice a protective charm.",lights(40,120,255,200)+EffectStep.Delay(500)+lights(0,0,0,300)),
  SpellEntry("Incendio","Practice a fire-themed charm.",lights(255,65,0,150)+EffectStep.Delay(400)+lights(0,0,0,300)),
  SpellEntry("Wingardium Leviosa","Practice a levitation charm.",lights(160,90,255,500)+EffectStep.Delay(500)+lights(0,0,0,500))
 )
 fun find(name:String)=entries.firstOrNull{it.name.equals(name.trim(),ignoreCase=true)}
}
