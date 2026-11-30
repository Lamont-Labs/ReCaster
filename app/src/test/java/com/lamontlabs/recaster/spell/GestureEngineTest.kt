package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.*
import org.junit.Assert.*
import org.junit.Test
class GestureEngineTest {
 private val points=List(20){GesturePoint(it.toDouble()+1,0.0,0.0)}
 private val template=GestureTemplate("Synthetic",points)
 @Test fun identical() { assertEquals("Synthetic",GestureEngine.match(points,listOf(template))?.name) }
 @Test fun stationaryRejected() { assertNull(GestureEngine.match(List(20){GesturePoint(0.0,0.0,0.0)},listOf(template))) }
 @Test fun ambiguousRejected() { assertNull(GestureEngine.match(points,listOf(template,template.copy(name="Other")))) }
 @Test fun oppositeRejected() { assertNull(GestureEngine.match(points.map{it.copy(x=-it.x)},listOf(template))) }
 @Test fun firmwareEvent() { val out=mutableListOf<SpellMatch>(); GestureEngine(emptyList()){out.add(it)}.accept(WandEvent.Spell("Lumos")); assertEquals(listOf(SpellMatch("Lumos",1.0,true)),out) }
 @Test fun touchCapture() { val out=mutableListOf<SpellMatch>(); val engine=GestureEngine(listOf(template)){out.add(it)}; engine.accept(WandEvent.Touch(15)); engine.accept(WandEvent.Motion(0,points.map{Sample(it.x.toInt(),0,0,0,0,0)})); engine.accept(WandEvent.Touch(0)); assertEquals("Synthetic",out.single().name) }
 @Test fun packetGapRejected() { val out=mutableListOf<SpellMatch>(); val engine=GestureEngine(listOf(template)){out.add(it)}; engine.accept(WandEvent.Touch(15)); val s=points.map{Sample(it.x.toInt(),0,0,0,0,0)}; engine.accept(WandEvent.Motion(0,s)); engine.accept(WandEvent.Motion(2,s)); engine.accept(WandEvent.Touch(0)); assertTrue(out.isEmpty()) }
}
