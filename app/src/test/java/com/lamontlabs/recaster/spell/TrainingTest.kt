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
 @Test fun mastery(){assertEquals(listOf(0,1,2,3,4),listOf(0,1,4,7,10).map{PracticeStats(it,it).mastery})}
 @Test fun masteryBoundary(){assertFalse(PracticeStats(20,9).mastered);assertTrue(PracticeStats(20,10).mastered);assertTrue(PracticeStats(50,50).mastered)}
 @Test fun failuresDoNotAdvance(){repeat(12){training.record("Lumos",null,PracticeSource.PHYSICAL)};assertFalse(training.stats("Lumos",PracticeSource.PHYSICAL).mastered)}
 @Test fun reload(){training.record("Lumos",null,PracticeSource.PHYSICAL);assertEquals(PracticeStats(1,0),Training(store).stats("lumos",PracticeSource.PHYSICAL))}
 @Test(expected=IllegalArgumentException::class) fun unknown(){training.record("unknown",null,PracticeSource.SIMULATED)}
 @Test fun freeCastCredit(){
  assertFalse(training.creditRecognized(SpellMatch("Lumos",1.0,true)))
  assertEquals(PracticeStats(1,1),training.stats("Lumos",PracticeSource.PHYSICAL))
 }
 @Test fun targetedSuccessNotDuplicated(){
  val practice=PhysicalPractice(training)
  practice.arm("Lumos")
  val match=SpellMatch("Lumos",1.0,true)
  val result=practice.finish(match)!!
  assertTrue(result.success)
  assertFalse(training.creditRecognized(match,result.target))
  assertEquals(PracticeStats(1,1),training.stats("Lumos",PracticeSource.PHYSICAL))
 }
 @Test fun wrongTargetCreditsRecognizedSpell(){
  val practice=PhysicalPractice(training)
  practice.arm("Lumos")
  val match=SpellMatch("Nox",1.0,true)
  val result=practice.finish(match)!!
  assertFalse(result.success)
  training.creditRecognized(match,result.takeIf{it.success}?.target)
  assertEquals(PracticeStats(1,0),training.stats("Lumos",PracticeSource.PHYSICAL))
  assertEquals(PracticeStats(1,1),training.stats("Nox",PracticeSource.PHYSICAL))
 }
 @Test fun freeMasteryCelebratesOnlyOnce(){
  val match=SpellMatch("Lumos",1.0,true)
  repeat(9){assertFalse(training.creditRecognized(match))}
  assertTrue(training.creditRecognized(match))
  assertFalse(training.creditRecognized(match))
  assertEquals(PracticeStats(11,11),Training(store).stats("Lumos",PracticeSource.PHYSICAL))
 }
 @Test fun physicalCreditDoesNotAlterSimulatedProgress(){
  training.record("Lumos",SpellMatch("Lumos",1.0,true),PracticeSource.SIMULATED)
  repeat(10){training.creditRecognized(SpellMatch("Lumos",1.0,false))}
  assertEquals(PracticeStats(1,1),training.stats("Lumos",PracticeSource.SIMULATED))
  assertTrue(training.stats("Lumos",PracticeSource.PHYSICAL).mastered)
 }
 @Test fun unknownRecognitionDoesNotCredit(){
  assertFalse(training.creditRecognized(SpellMatch("unknown",1.0,true)))
  assertTrue(store.data.isEmpty())
 }
}
