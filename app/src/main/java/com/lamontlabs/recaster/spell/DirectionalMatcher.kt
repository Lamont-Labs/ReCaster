package com.lamontlabs.recaster.spell
import kotlin.math.*

data class DirectionalResult(val name:String,val distance:Double)
class DirectionalMatcher(private val library:GestureLibrary,private val threshold:Double=0.18,private val margin:Double=0.04){
 init {require(threshold.isFinite()&&threshold>0&&margin.isFinite()&&margin>0)}
 private fun direction(p:List<ReferencePoint>,i:Int):ReferencePoint {
  val a=p[max(0,i-1)];val b=p[min(p.lastIndex,i+1)]
  val x=b.x-a.x;val y=b.y-a.y;val n=hypot(x,y)
  return if(n>1e-9) ReferencePoint(x/n,y/n) else ReferencePoint(0.0,0.0)
 }
 private fun cost(a:List<ReferencePoint>,b:List<ReferencePoint>):Double {
  val n=a.size;val m=b.size
  val da=a.indices.map{direction(a,it)};val db=b.indices.map{direction(b,it)}
  var prev=DoubleArray(m+1){Double.POSITIVE_INFINITY};prev[0]=0.0
  for(i in 1..n){
   val curr=DoubleArray(m+1){Double.POSITIVE_INFINITY}
   for(j in max(1,i-8)..min(m,i+8)){
    val p=a[i-1];val q=b[j-1];val u=da[i-1];val v=db[j-1]
    val local=hypot(p.x-q.x,p.y-q.y)+0.15*(1-(u.x*v.x+u.y*v.y).coerceIn(-1.0,1.0))
    curr[j]=local+minOf(prev[j-1],prev[j]+0.02,curr[j-1]+0.02)
   }
   prev=curr
  }
  return prev[m]/n
 }
 fun rank(points:List<ReferencePoint>):List<DirectionalResult>{
  val normalized=try{GestureNormalization.normalize(points)}catch(_:IllegalArgumentException){return emptyList()}
  return library.references.map{DirectionalResult(it.name,cost(normalized,it.points))}.sortedWith(compareBy<DirectionalResult>{it.distance}.thenBy{it.name})
 }
 fun match(points:List<ReferencePoint>):DirectionalResult?{
  val ranked=rank(points);val best=ranked.firstOrNull()?:return null
  if(best.distance>threshold)return null
  if(ranked.size>1&&ranked[1].distance-best.distance<margin)return null
  return best
 }
}
