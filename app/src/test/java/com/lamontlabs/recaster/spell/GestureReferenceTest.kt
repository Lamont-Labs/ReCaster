package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class GestureReferenceTest {
 @Test fun direction(){val r=GestureReferenceParser.parse("Lumos","M 0 10 L 5 0 L 10 10");assertEquals(ReferencePoint(0.0,10.0),r.points.first());assertEquals(ReferencePoint(10.0,10.0),r.points.last())}
 @Test(expected=IllegalArgumentException::class) fun curves(){GestureReferenceParser.parse("Lumos","M 0 0 C 1 2 3 4 5 6")}
 @Test(expected=IllegalArgumentException::class) fun unknown(){GestureReferenceParser.parse("unknown","M 0 0 L 1 1")}
 @Test(expected=IllegalArgumentException::class) fun stationary(){GestureReferenceParser.parse("Lumos","M 0 0 L 0 0")}
 @Test(expected=IllegalArgumentException::class) fun extra(){GestureReferenceParser.parse("Lumos","M 0 0 L 1 1 Z")}
}
