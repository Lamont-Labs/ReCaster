package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class PhysicalPracticeTest{
 private val training=Training(object:ProgressStore{
  private val values=mutableMapOf<Pair<String,PracticeSource>,PracticeStats>()
  override fun read(spell:String,source:PracticeSource)=values[spell to source]?:PracticeStats()
  override fun write(spell:String,source:PracticeSource,stats:PracticeStats){values[spell to source]=stats}
 })
 private val practice=PhysicalPractice(training)
 @Test fun success(){practice.arm("Lumos");val r=practice.finish(SpellMatch("Lumos",1.0,true))!!;assertTrue(r.success);assertTrue(r.masteryAdvanced);assertEquals(0,training.stats("Lumos",PracticeSource.SIMULATED).attempts)}
 @Test fun masteryCelebrationBoundary(){repeat(9){practice.arm("Lumos");assertFalse(practice.finish(SpellMatch("Lumos",1.0,true))!!.stats.mastered)};practice.arm("Lumos");val tenth=practice.finish(SpellMatch("Lumos",1.0,true))!!;assertTrue(tenth.stats.mastered);assertTrue(tenth.masteryAdvanced);practice.arm("Lumos");assertFalse(practice.finish(SpellMatch("Lumos",1.0,true))!!.masteryAdvanced)}
 @Test fun miss(){practice.arm("Lumos");assertFalse(practice.finish(null)!!.success)}
 @Test fun wrong(){practice.arm("Lumos");assertFalse(practice.finish(SpellMatch("Nox",1.0,true))!!.success)}
 @Test fun once(){practice.arm("Lumos");practice.finish(null);assertNull(practice.finish(null))}
 @Test fun cancel(){practice.arm("Lumos");practice.cancel();assertNull(practice.finish(null))}
}
