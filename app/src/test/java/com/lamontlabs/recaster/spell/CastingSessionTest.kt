package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.*
import org.junit.Assert.*
import org.junit.Test
class CastingSessionTest{
 private fun session(out:MutableList<SpellMatch>)=CastingSession(DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to "M 0 0 L -10 0")))){out.add(it)}
 private fun cast(s:CastingSession,gap:Boolean=false){
  repeat(5){s.accept(WandEvent.Motion(it,List(19){Sample(0,0,0,0,0,2048)}))}
  s.accept(WandEvent.Touch(15))
  repeat(6){s.accept(WandEvent.Motion(it+if(gap)6 else 5,List(19){Sample(0,0,1600,0,0,2048)}))}
  s.accept(WandEvent.Touch(0))
 }
 @Test fun projected(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.flush();assertEquals("Lumos",out.single().name);assertFalse(out.single().firmware)}
 @Test fun gap(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s,true);s.flush();assertTrue(out.isEmpty())}
 @Test fun firmwarePriority(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.accept(WandEvent.Spell("Lumos"));s.flush();assertTrue(out.single().firmware)}
 @Test fun reset(){val out=mutableListOf<SpellMatch>();val s=session(out);cast(s);s.reset();s.flush();assertTrue(out.isEmpty())}
}
