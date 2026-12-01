package com.lamontlabs.recaster.spell

import kotlin.math.hypot

object GestureNormalization {
 fun normalize(points:List<ReferencePoint>,count:Int=64):List<ReferencePoint> {
  require(count in 8..256 && points.size in 2..4096)
  require(points.all{it.x.isFinite()&&it.y.isFinite()&&it.x in -10000.0..10000.0&&it.y in -10000.0..10000.0})
  val distances=DoubleArray(points.size)
  for(i in 1 until points.size) distances[i]=distances[i-1]+hypot(points[i].x-points[i-1].x,points[i].y-points[i-1].y)
  val total=distances.last()
  require(total>1e-8)
  var segment=1
  val sampled=List(count){i->
   val target=total*i/(count-1)
   while(segment<points.lastIndex && (distances[segment]<target || distances[segment]==distances[segment-1])) segment++
   val length=distances[segment]-distances[segment-1]
   val t=if(length>0) ((target-distances[segment-1])/length).coerceIn(0.0,1.0) else 0.0
   val a=points[segment-1];val b=points[segment]
   ReferencePoint(a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t)
  }
  val minX=sampled.minOf{it.x};val maxX=sampled.maxOf{it.x}
  val minY=sampled.minOf{it.y};val maxY=sampled.maxOf{it.y}
  val scale=maxOf(maxX-minX,maxY-minY)
  require(scale>1e-8)
  return sampled.map{ReferencePoint((it.x-(minX+maxX)/2)/scale,(it.y-(minY+maxY)/2)/scale)}
 }
}
data class NormalizedReference(val name:String,val points:List<ReferencePoint>)
class GestureLibrary private constructor(val references:List<NormalizedReference>) {
 companion object {
  fun load(paths:Map<String,String>):GestureLibrary {
   require(paths.size<=61)
   val refs=paths.map{(name,path)->
    val parsed=GestureReferenceParser.parse(name,path)
    NormalizedReference(parsed.name,GestureNormalization.normalize(parsed.points))
   }.sortedBy{it.name}
   require(refs.map{it.name}.distinct().size==refs.size)
   return GestureLibrary(refs)
  }
 }
}
