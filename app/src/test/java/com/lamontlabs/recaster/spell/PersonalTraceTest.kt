package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class PersonalTraceTest{
 private val points=List(20){ReferencePoint(it.toDouble(),0.0)}
 @Test fun csv(){val lines=PersonalTrace("Lumos",points).csv().trimEnd().lines();assertEquals(21,lines.size);assertEquals("recaster_trace_v1,Lumos,0,0.0,0.0",lines[1])}
 @Test(expected=IllegalArgumentException::class) fun unknown(){PersonalTrace("unknown",points)}
 @Test(expected=IllegalArgumentException::class) fun short(){PersonalTrace("Lumos",points.take(19))}
 @Test(expected=IllegalArgumentException::class) fun nonfinite(){PersonalTrace("Lumos",points.dropLast(1)+ReferencePoint(Double.NaN,0.0))}
 @Test(expected=IllegalArgumentException::class) fun oversized(){PersonalTrace("Lumos",List(2202){ReferencePoint(0.0,0.0)})}
}
