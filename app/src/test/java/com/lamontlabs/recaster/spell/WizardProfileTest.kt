package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class WizardProfileTest{
 @Test fun defaultColor(){assertEquals("D4AF37",WizardProfile().variables()["house_color"])}
 @Test fun houses(){assertEquals(5,WizardHouse.entries.map{it.color}.toSet().size)}
 @Test fun selectedColor(){assertEquals("2A623D",WizardProfile(house=WizardHouse.SLYTHERIN).variables()["house_color"])}
 @Test fun wandDesignsAreAvailable(){assertEquals(setOf("HEROIC","HONOURABLE","LOYAL","DEFIANT"),WandDesign.entries.map{it.name}.toSet())}
 @Test(expected=IllegalArgumentException::class) fun tooLong(){WizardProfile(name="x".repeat(61))}
 @Test(expected=IllegalArgumentException::class) fun control(){WizardProfile(wandName="a\nb")}
}
