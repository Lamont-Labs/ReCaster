package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class TrainingTest {
 private val store=object:ProgressStore {
  val data=mutableMapOf<Pair<String,PracticeSource>,PracticeStats>()
  override fun read(spell:String,source:PracticeSource)=data[spell to source]?:PracticeStats()
  override fun write(spell:String,source:PracticeSource,stats:PracticeStats){data[spell to source]=stats}
 }
 private val training=Training(store)
 @Test fun success(){assertEquals(PracticeStats(1,1),training.record("Lumos",SpellMatch("Lumos",1.0,true),PracticeSource.SIMULATED))}
 @Test fun wrongAndMissing(){training.record("Lumos",SpellMatch("Nox",1.0,true),PracticeSource.SIMULATED);assertEquals(PracticeStats(2,0),training.record("Lumos",null,PracticeSource.SIMULATED))}
 @Test fun separateSources(){training.record("Lumos",SpellMatch("Lumos",1.0,true),PracticeSource.SIMULATED);assertEquals(PracticeStats(),training.stats("Lumos",PracticeSource.PHYSICAL))}
 @Test fun mastery(){assertEquals(listOf(0,1,2,3,4),listOf(0,1,5,20,50).map{PracticeStats(it,it).mastery})}
 @Test fun reload(){training.record("Lumos",null,PracticeSource.PHYSICAL);assertEquals(PracticeStats(1,0),Training(store).stats("lumos",PracticeSource.PHYSICAL))}
 @Test(expected=IllegalArgumentException::class) fun unknown(){training.record("unknown",null,PracticeSource.SIMULATED)}
}
