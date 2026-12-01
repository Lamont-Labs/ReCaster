package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class MacroCompilerTest {
 private val light=MacroCommand("changeled","FF0080",0,0.5)
 @Test fun color(){assertEquals(listOf(EffectStep.Light(0,255,0,128,500)),MacroCompiler.compile(listOf(light),DeviceKind.BOX).steps)}
 @Test fun loop(){assertEquals(3,MacroCompiler.compile(listOf(MacroCommand("setloops",loops=3),light,MacroCommand("loop")),DeviceKind.WAND).steps.size)}
 @Test fun skips(){assertEquals(2,MacroCompiler.compile(listOf(MacroCommand("buzz",duration=0.1),MacroCommand("turnonsmartlights")),DeviceKind.WAND).skipped)}
 @Test fun variable(){assertEquals(255,(MacroCompiler.compile(listOf(light.copy(color="\$house_color")),DeviceKind.WAND,mapOf("house_color" to "FF0000")).steps.single() as EffectStep.Light).red)}
 @Test(expected=IllegalArgumentException::class) fun badGroup(){MacroCompiler.compile(listOf(light.copy(group=1)),DeviceKind.BOX)}
 @Test(expected=IllegalArgumentException::class) fun unclosed(){MacroCompiler.compile(listOf(MacroCommand("setloops",loops=2),light),DeviceKind.WAND)}
 @Test(expected=IllegalArgumentException::class) fun overflow(){MacroCompiler.compile(listOf(MacroCommand("setloops",loops=16),MacroCommand("setloops",loops=16),light,light,MacroCommand("loop"),MacroCommand("loop")),DeviceKind.WAND)}
 @Test(expected=IllegalArgumentException::class) fun unknown(){MacroCompiler.compile(listOf(MacroCommand("dfu")),DeviceKind.WAND)}
 @Test fun suppressedBuzzPreservesTiming(){
  val macro=MacroCompiler.compile(listOf(light,MacroCommand("buzz",duration=0.25),light),DeviceKind.WAND)
  assertEquals(listOf(EffectStep.Light(0,255,0,128,500),EffectStep.Delay(250),EffectStep.Light(0,255,0,128,500)),macro.steps)
  assertEquals(1,macro.skipped)
 }
}
