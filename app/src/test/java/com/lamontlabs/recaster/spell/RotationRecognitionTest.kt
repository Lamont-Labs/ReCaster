package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*
class RotationRecognitionTest{
 private val path="M 0 10 L 5 0 L 10 10"
 private val points=GestureReferenceParser.parse("Lumos",path).points
 private val library=GestureLibrary.load(mapOf("Lumos" to path))
 private fun rotated(deg:Int)=points.map{val a=deg*PI/180;ReferencePoint(it.x*cos(a)-it.y*sin(a),it.x*sin(a)+it.y*cos(a))}
 @Test fun compensation(){val m=DirectionalMatcher(library);for(deg in listOf(-15,15)){val r=m.rank(rotated(deg)).first();assertTrue(r.distance<DirectionalMatcher(library,maxRotation=0).rank(rotated(deg)).first().distance);assertTrue(abs(r.rotationDegrees)<=15)}}
 @Test fun exactUnrotated(){assertEquals(0,DirectionalMatcher(library).rank(points).first().rotationDegrees)}
 @Test fun reversed(){assertNull(DirectionalMatcher(library).match(points.reversed()))}
 @Test fun ambiguous(){assertEquals(RecognitionDecision.AMBIGUOUS,DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to path))).diagnose(points).decision)}
 @Test fun invalid(){assertEquals(RecognitionDecision.INVALID_OR_EMPTY,DirectionalMatcher(library).diagnose(emptyList()).decision)}
 @Test fun distant(){assertEquals(RecognitionDecision.TOO_DISTANT,DirectionalMatcher(library,threshold=0.001,maxRotation=0).diagnose(rotated(90)).decision)}
 @Test(expected=IllegalArgumentException::class) fun unbounded(){DirectionalMatcher(library,maxRotation=90)}
}
