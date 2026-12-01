package com.lamontlabs.recaster.spell
enum class WizardHouse(val color:String){
 NONE("D4AF37"), GRYFFINDOR("AE0001"), HUFFLEPUFF("ECB939"), RAVENCLAW("0E4C92"), SLYTHERIN("2A623D")
}
data class WizardProfile(val name:String="",val house:WizardHouse=WizardHouse.NONE,val patronus:String="",val wandName:String=""){
 init {require(listOf(name,patronus,wandName).all{it.length<=60&&it.none{c->c.isISOControl()}})}
 fun variables()=mapOf("house_color" to house.color)
}
