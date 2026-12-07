package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class LearningBadgeParityTest {
 private class Store : ProgressStore {
  private val data = mutableMapOf<Pair<String,PracticeSource>, PracticeStats>()
  override fun read(spell:String,source:PracticeSource)=data[spell to source]?:PracticeStats()
  override fun write(spell:String,source:PracticeSource,stats:PracticeStats){data[spell to source]=stats}
 }
 private val store=Store()
 private val training=Training(store)
 private val practice=PhysicalPractice(training)
 private fun cast(name:String,firmware:Boolean=true)=SpellMatch(name,.99,firmware)
 private fun points(name:String,count:Int,source:PracticeSource=PracticeSource.PHYSICAL) {
  store.write(name,source,PracticeStats(count,count))
 }
 private fun targeted(name:String):Boolean {
  practice.arm(name)
  return checkNotNull(practice.finish(cast(name))).masteryAdvanced
 }
 private fun status(name:String)=checkNotNull(SpellbookJourney.from { training.stats(it, PracticeSource.PHYSICAL) }.status(name))

 @Test fun beginnerFreeCastCelebratesAtFiveAndNeverAgain() {
  points("Lumos",4)
  assertTrue(training.creditRecognized(cast("Lumos")))
  assertTrue(status("Lumos").mastered)
  repeat(6){assertFalse(training.creditRecognized(cast("Lumos")))}
  assertEquals(11,training.stats("Lumos",PracticeSource.PHYSICAL).successes)
 }
 @Test fun beginnerTargetedCastSignalsTheSameBadge() {
  points("Lumos",4)
  assertTrue(targeted("Lumos"))
  assertFalse(training.creditRecognized(cast("Lumos"), "Lumos"))
  assertEquals(5,training.stats("Lumos",PracticeSource.PHYSICAL).successes)
 }
 @Test fun intermediateNeedsTen() {
  points("Lumos Maxima",9)
  assertTrue(training.creditRecognized(cast("Lumos Maxima",false)))
  assertTrue(status("Lumos Maxima").mastered)
  assertFalse(targeted("Lumos Maxima"))
 }
 @Test fun unlockedExpertNeedsTwentyAcrossBothPaths() {
  points("Lumos",5); points("Nox",5); points("Expecto Patronum",9)
  assertTrue(status("Expecto Patronum").unlocked)
  assertFalse(training.creditRecognized(cast("Expecto Patronum")))
  points("Expecto Patronum",19)
  assertTrue(targeted("Expecto Patronum"))
  assertTrue(status("Expecto Patronum").mastered)
 }
 @Test fun lockedSpellCannotCelebrateEvenWithOldSuccesses() {
  points("Expecto Patronum",9)
  assertFalse(status("Expecto Patronum").unlocked)
  assertFalse(training.creditRecognized(cast("Expecto Patronum")))
  points("Expecto Patronum",19)
  assertFalse(targeted("Expecto Patronum"))
  assertFalse(status("Expecto Patronum").mastered)
 }
 @Test fun wrongTargetCreditsRecognizedSpellWithoutFakingTargetSuccess() {
  points("Nox",4)
  practice.arm("Lumos")
  val result=checkNotNull(practice.finish(cast("Nox")))
  assertFalse(result.success)
  assertFalse(result.masteryAdvanced)
  assertTrue(training.creditRecognized(cast("Nox"),result.takeIf{it.success}?.target))
  assertEquals(PracticeStats(1,0),training.stats("Lumos",PracticeSource.PHYSICAL))
  assertEquals(5,training.stats("Nox",PracticeSource.PHYSICAL).successes)
 }
 @Test fun simulatorAndCalibrationRemainSeparateFromLearning() {
  points("Lumos",35,PracticeSource.SIMULATED)
  assertEquals(0,status("Lumos").successfulCasts)
  assertFalse(status("Lumos").mastered)
  assertEquals(10,CalibrationSession.start("Lumos").goal)
  assertFalse(training.creditRecognized(cast("Lumos")))
 }
}
