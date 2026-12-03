package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.EffectStep
import java.util.Locale

data class SpellEntry(val name:String,val description:String,val effects:List<EffectStep>,val gestureVerified:Boolean=false,val category:String="",val referenceLevel:Int=0,val gestureReferenceAvailable:Boolean=false)
object SpellNames {
 private val separators=Regex("[_-]+")
 private val whitespace=Regex("\\s+")
 fun display(raw:String)=whitespace.replace(separators.replace(raw.trim()," ")," ")
 fun key(raw:String?)=display(raw.orEmpty()).lowercase(Locale.ROOT)
}
object SpellCatalog {
 private fun lights(r:Int,g:Int,b:Int,ms:Int)=List(4){EffectStep.Light(it,r,g,b,ms)}
 private val starter=listOf(
  SpellEntry("Lumos","Illuminate the wand.",lights(255,240,200,400)),
  SpellEntry("Nox","Extinguish the wand light.",lights(0,0,0,300)),
  SpellEntry("Protego","Practice a protective charm.",lights(40,120,255,200)+EffectStep.Delay(500)+lights(0,0,0,300)),
  SpellEntry("Incendio","Practice a fire-themed charm.",lights(255,65,0,150)+EffectStep.Delay(400)+lights(0,0,0,300)),
  SpellEntry("Wingardium Leviosa","Practice a levitation charm.",lights(160,90,255,500)+EffectStep.Delay(500)+lights(0,0,0,500))
 )
 private data class Reference(val name:String,val category:String,val level:Int,val gesture:Boolean)
 // Factual inventory metadata from OpenCaster media/spellbook.json and spells/ directory.
 private val references=listOf(
  Reference("Aberto","Charm",15,true),
  Reference("Accio","Charm",32,true),
  Reference("Aguamenti","Charm",6,true),
  Reference("Alohomora","Charm",22,true),
  Reference("Appare Vestigium","Spell",31,true),
  Reference("Arania Exumai","Charm",16,true),
  Reference("Ascendio","Charm",8,true),
  Reference("Bombarda","Charm",15,true),
  Reference("Brachiabindo","Jinx",11,true),
  Reference("Cantis","Charm",24,true),
  Reference("Colloportus","Charm",10,true),
  Reference("Colloshoo","Jinx",37,true),
  Reference("Colovaria","Charm",1,true),
  Reference("Confringo","Curse",30,true),
  Reference("Confundo","Charm",29,true),
  Reference("Depulso","Charm",42,false),
  Reference("Descendo","Charm",44,false),
  Reference("Evanesco","Spell",30,true),
  Reference("Everte Statum","Jinx",43,false),
  Reference("Expecto Patronum","Charm",3,true),
  Reference("Expelliarmus","Charm",1,true),
  Reference("Expulso","Spell",21,true),
  Reference("Finestra","Spell",12,true),
  Reference("Finite","Spell",1,true),
  Reference("Flagrate","Spell",25,true),
  Reference("Flipendo","Jinx",39,true),
  Reference("Fulgari","Jinx",19,true),
  Reference("Glacius","Jinx",7,true),
  Reference("Herbivicus","Charm",23,true),
  Reference("Immobulus","Charm",4,true),
  Reference("Impedimenta","Jinx",28,true),
  Reference("Incarcerous","Jinx",13,true),
  Reference("Incendio","Spell",5,true),
  Reference("Langlock","Hex",46,false),
  Reference("Locomotor","Charm",40,false),
  Reference("Lumos","Charm",1,true),
  Reference("Lumos Maxima","Charm",1,false),
  Reference("Meteolojinx","Charm",2,true),
  Reference("Nox","Charm",1,true),
  Reference("Orchideous","Spell",20,true),
  Reference("Pestis Incendium","Curse",38,false),
  Reference("Petrificus Totalus","Curse",1,true),
  Reference("Piertotum Locomotor","Charm",35,true),
  Reference("Protego","Charm",9,true),
  Reference("Quietus","Charm",20,true),
  Reference("Reducto","Charm",17,true),
  Reference("Reparo","Charm",14,true),
  Reference("Rictusempra","Charm",40,true),
  Reference("Riddikulus","Charm",33,true),
  Reference("Salvio Hexia","Charm",26,true),
  Reference("Scourgify","Charm",36,true),
  Reference("Silencio","Charm",25,true),
  Reference("Sonorus","Charm",41,false),
  Reference("Stupefy","Spell",1,true),
  Reference("The Cheering Charm","Charm",6,true),
  Reference("The Force Spell","Spell",34,true),
  Reference("The Pepper-Breath Hex","Hex",45,false),
  Reference("The Sleeping Charm","Charm",35,true),
  Reference("Ventus","Spell",18,true),
  Reference("Verdimillious","Spell",27,true),
  Reference("Wingardium Leviosa","Charm",10,true)
 )
 val entries=references.map { r ->
  (starter.firstOrNull{it.name==r.name} ?: SpellEntry(r.name,"Documented spell; effects not yet reconstructed.",emptyList())).copy(category=r.category,referenceLevel=r.level,gestureReferenceAvailable=r.gesture)
 }
 fun find(name:String):SpellEntry? {
  val key=SpellNames.key(name)
  return entries.firstOrNull{SpellNames.key(it.name)==key}
 }
}
