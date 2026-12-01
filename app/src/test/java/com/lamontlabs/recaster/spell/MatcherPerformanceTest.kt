package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class MatcherPerformanceTest{
 private val path="M 0 10 L 5 0 L 10 10"
 private val points=GestureReferenceParser.parse("Lumos",path).points
 private val matcher=DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to "M 0 0 L 10 0")))
 @Test fun timing(){val r=matcher.diagnose(points);assertTrue(r.elapsedNanos>=0);assertEquals(RecognitionDecision.ACCEPTED,r.decision)}
 @Test fun repeatedRows(){val expected=matcher.rank(points);repeat(20){matcher.rank(points.reversed());assertEquals(expected,matcher.rank(points))}}
 @Test fun exactCost(){assertEquals(0.0,matcher.rank(points).first().distance,1e-8)}
 @Test fun concurrentCalls(){val expected=matcher.rank(points);val pool=java.util.concurrent.Executors.newFixedThreadPool(4);try{val jobs=List(12){pool.submit(java.util.concurrent.Callable{matcher.rank(points)})};jobs.forEach{assertEquals(expected,it.get())}}finally{pool.shutdownNow()}}
}
