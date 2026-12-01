package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class DirectionalMatcherTest {
 private val path="M 0 10 L 5 0 L 10 10"
 private val points=GestureReferenceParser.parse("Lumos",path).points
 private fun matcher()=DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to "M 0 0 L 10 0")))
 @Test fun exact(){assertEquals("Lumos",matcher().match(points)?.name);assertEquals(0.0,matcher().rank(points).first().distance,1e-8)}
 @Test fun scaled(){assertEquals("Lumos",matcher().match(points.map{ReferencePoint(it.x*3+7,it.y*3-2)})?.name)}
 @Test fun reversed(){assertNull(matcher().match(points.reversed()))}
 @Test fun ambiguous(){assertNull(DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path,"Nox" to path))).match(points))}
 @Test fun stationary(){assertNull(matcher().match(List(10){ReferencePoint(1.0,1.0)}))}
 @Test fun emptyLibrary(){assertNull(DirectionalMatcher(GestureLibrary.load(emptyMap())).match(points))}
 @Test fun deterministic(){assertEquals(matcher().rank(points),matcher().rank(points))}
}
