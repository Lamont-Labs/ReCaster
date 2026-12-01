package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.*
import org.junit.Assert.*
import org.junit.Test
class CastingSessionTest{
 private var now=0L
 private fun session(out:MutableList<SpellMatch>)=CastingSession(DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to "M 0 0 L -10 0")))){out.add(it)}.also{it.clock={now}}
 private fun cast(s:CastingSession,gap:Boolean=false){
  repeat(5){s.accept(WandEvent.Motion(it,List(19){Sample(0,0,0,0,0,2048)}))}
  s.accept(WandEvent.Touch(15))
  repeat(6){s.accept(WandEvent.Motion(it+if(gap)6 else 5,List(19){Sample(0,0,1600,0,0,2048)}))}
  now+=500;s.accept(WandEvent.Touch(0))
 }
 @Test fun projected(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.flush();assertEquals("Lumos",out.single().name);assertFalse(out.single().firmware)}
 @Test fun gap(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s,true);s.flush();assertTrue(out.isEmpty())}
 @Test fun firmwarePriority(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.accept(WandEvent.Spell("Lumos"));s.flush();assertTrue(out.single().firmware)}
 @Test fun reset(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.reset();s.flush();assertTrue(out.isEmpty())}
 @Test fun delayedFirmware(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.flush();s.accept(WandEvent.Spell("Lumos"));assertEquals(1,out.size);assertFalse(out.single().firmware)}
 @Test fun duplicateFirmware(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);repeat(3){s.accept(WandEvent.Spell("Lumos"))};s.flush();assertEquals(1,out.size)}
 @Test fun nextCycle(){val out=mutableListOf<SpellMatch>();val s=session(out);repeat(2){s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Lumos"));now+=500;s.accept(WandEvent.Touch(0));s.flush()};assertEquals(2,out.size)}
 @Test fun invalidCapture(){val out=mutableListOf<SpellMatch>();val s=session(out);var invalid=0;var misses=0;s.onInvalidCapture={invalid++};s.onUnrecognized={misses++};cast(s,true);s.flush();assertEquals(1,invalid);assertEquals(0,misses)}
 @Test fun unmatchedOnce(){val out=mutableListOf<SpellMatch>();val s=CastingSession(DirectionalMatcher(GestureLibrary.load(emptyMap()))){out.add(it)}.also{it.clock={now}};var misses=0;s.onUnrecognized={misses++};cast(s);s.flush();s.flush();s.accept(WandEvent.Spell("Lumos"));assertEquals(1,misses);assertTrue(out.isEmpty())}
 @Test fun firmwareOnly(){val out=mutableListOf<SpellMatch>();val s=session(out);s.accept(WandEvent.Spell("Lumos"));s.accept(WandEvent.Spell("Nox"));assertEquals(2,out.size)}
 @Test fun duplicateMotionDoesNotInvalidateCapture(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  repeat(5){s.accept(WandEvent.Motion(it,List(19){Sample(0,0,0,0,0,2048)}))}
  s.accept(WandEvent.Touch(15))
  repeat(6){
   val packet=WandEvent.Motion(it+5,List(19){Sample(0,0,1600,0,0,2048)})
   s.accept(packet);s.accept(packet)
  }
  now+=500;s.accept(WandEvent.Touch(0));s.flush()
  assertEquals("Lumos",out.single().name)
 }
 @Test fun repeatedTouchAndFlushResolveOnce(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  repeat(3){s.accept(WandEvent.Touch(15))}
  repeat(3){s.accept(WandEvent.Spell("Lumos"))}
  repeat(3){now+=500;s.accept(WandEvent.Touch(0));s.flush()}
  assertEquals(1,out.size)
 }
 @Test fun distinctTouchCyclesAllowSameSpell(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  repeat(3){s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Lumos"));now+=500;s.accept(WandEvent.Touch(0));s.flush()}
  assertEquals(3,out.size)
 }
 @Test fun shortTapDiscardsEarlyAndLateFirmware(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Lumos"));now=499
  s.accept(WandEvent.Touch(0));s.accept(WandEvent.Spell("Lumos"));s.flush()
  assertTrue(out.isEmpty())
 }
 @Test fun exactMinimumAcceptsFirmwareOnce(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Lumos"));now=500
  s.accept(WandEvent.Touch(0));s.accept(WandEvent.Spell("Lumos"));s.flush()
  assertEquals(1,out.size)
 }
 @Test fun timeoutRequiresRelease(){
  val out=mutableListOf<SpellMatch>();val s=session(out)
  s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Lumos"));now=8000;s.timeout()
  s.accept(WandEvent.Touch(15));s.accept(WandEvent.Spell("Nox"));s.timeout()
  assertEquals(1,out.size)
  s.accept(WandEvent.Touch(0));s.accept(WandEvent.Touch(15));now+=500
  s.accept(WandEvent.Spell("Nox"));s.accept(WandEvent.Touch(0))
  assertEquals(listOf("Lumos","Nox"),out.map{it.name})
 }
}
