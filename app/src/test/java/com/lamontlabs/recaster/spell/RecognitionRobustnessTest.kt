package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*
import kotlin.random.Random

class RecognitionRobustnessTest {
 private val path="M 0 10 L 5 0 L 10 10"
 private val points=GestureReferenceParser.parse("Lumos",path).points
 private val matcher=DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to "M 0 0 L 10 0")))
 private fun dense():List<ReferencePoint> = points.zipWithNext().flatMap{(a,b)->List(32){i->val t=i/32.0;ReferencePoint(a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t)}}+points.last()
 @Test fun scaleTranslationGrid(){for(scale in listOf(0.2,0.5,1.0,2.0,10.0))for(offset in listOf(-100.0,0.0,100.0))assertEquals("Lumos",matcher.match(points.map{ReferencePoint(it.x*scale+offset,it.y*scale-offset)})?.name)}
 @Test fun samplingDensity(){assertEquals("Lumos",matcher.match(dense())?.name)}
 @Test fun unevenSpeed(){val p=dense().flatMapIndexed{i,v->List(if(i%3==0)5 else 1){v}};assertEquals("Lumos",matcher.match(p)?.name)}
 @Test fun smallRotation(){for(deg in listOf(-5.0,5.0)){val a=deg*PI/180;assertEquals("Lumos",matcher.match(points.map{ReferencePoint(it.x*cos(a)-it.y*sin(a),it.x*sin(a)+it.y*cos(a))})?.name)}}
 @Test fun seededNoise(){repeat(10){seed->val r=Random(seed);val p=dense().map{ReferencePoint(it.x+r.nextDouble(-0.02,0.02),it.y+r.nextDouble(-0.02,0.02))};assertEquals("Lumos",matcher.match(p)?.name)}}
 @Test fun reverseDense(){assertNull(matcher.match(dense().reversed()))}
 @Test fun partialNotOriginal(){assertNotEquals("Lumos",matcher.match(points.take(2))?.name)}
 @Test fun identicalTemplatesRejected(){assertNull(DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to path))).match(dense()))}
 @Test fun nonFiniteRejected(){assertTrue(matcher.rank(listOf(ReferencePoint(0.0,0.0),ReferencePoint(Double.NaN,1.0))).isEmpty())}
 @Test fun stationaryRejected(){assertNull(matcher.match(List(100){ReferencePoint(2.0,2.0)}))}
 @Test fun rankDeterministic(){val p=dense();val first=matcher.rank(p);repeat(10){assertEquals(first,matcher.rank(p))};assertTrue(first.zipWithNext().all{(a,b)->a.distance<=b.distance})}
}
