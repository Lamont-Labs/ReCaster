package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class GestureLibraryTest {
 private fun p(x:Double,y:Double)=ReferencePoint(x,y)
 @Test fun uniformDistance(){val a=GestureNormalization.normalize(listOf(p(0.0,0.0),p(1.0,0.0),p(10.0,0.0)),11);assertEquals(11,a.size);a.forEachIndexed{i,v->assertEquals(i/10.0-0.5,v.x,1e-9)}}
 @Test fun scaleAndTranslation(){val a=GestureNormalization.normalize(listOf(p(0.0,0.0),p(1.0,2.0)));val b=GestureNormalization.normalize(listOf(p(5.0,7.0),p(8.0,13.0)));a.zip(b).forEach{(x,y)->assertEquals(x.x,y.x,1e-9);assertEquals(x.y,y.y,1e-9)}}
 @Test fun direction(){val a=listOf(p(0.0,0.0),p(1.0,2.0));val b=GestureNormalization.normalize(a);assertEquals(b.first(),GestureNormalization.normalize(a.reversed()).last())}
 @Test fun repeatedPoints(){assertEquals(64,GestureNormalization.normalize(listOf(p(0.0,0.0),p(0.0,0.0),p(1.0,1.0))).size)}
 @Test(expected=IllegalArgumentException::class) fun stationary(){GestureNormalization.normalize(listOf(p(1.0,1.0),p(1.0,1.0)))}
 @Test fun load(){val a=GestureLibrary.load(mapOf("Nox" to "M 0 0 L 1 1","Lumos" to "M 0 0 L 2 1"));assertEquals(listOf("Lumos","Nox"),a.references.map{it.name});assertTrue(a.references.all{it.points.size==64})}
 @Test(expected=IllegalArgumentException::class) fun duplicate(){GestureLibrary.load(mapOf("Lumos" to "M 0 0 L 1 1","lumos" to "M 0 0 L 1 1"))}
}
