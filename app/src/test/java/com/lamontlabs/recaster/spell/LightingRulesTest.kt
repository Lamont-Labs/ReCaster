package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class LightingRulesTest{
 @Test fun disabled(){assertNull(LightingRules.defaults().action("Lumos"))}
 @Test fun on(){assertTrue(LightingRules.defaults(true).action("lumos")!!.on)}
 @Test fun off(){assertFalse(LightingRules.defaults(true).action("Nox")!!.on)}
 @Test fun unknown(){assertNull(LightingRules.defaults(true).action("Protego"))}
 @Test(expected=IllegalArgumentException::class) fun invalid(){LightingRule("Lumos",true,101)}
 @Test(expected=IllegalArgumentException::class) fun duplicate(){LightingRules(true,listOf(LightingRule("Lumos",true),LightingRule("lumos",false)))}
}
