package com.lamontlabs.recaster.spell
import kotlin.math.*

data class DirectionalResult(val name:String,val distance:Double,val rotationDegrees:Int=0)
enum class RecognitionDecision { ACCEPTED, INVALID_OR_EMPTY, TOO_DISTANT, AMBIGUOUS }
data class RecognitionReport(val decision:RecognitionDecision,val candidates:List<DirectionalResult>)
class DirectionalMatcher(private val library:GestureLibrary,private val threshold:Double=0.18,private val margin:Double=0.04,private val maxRotation:Int=15){
 init {require(threshold.isFinite()&&threshold>0&&margin.isFinite()&&margin>0&&maxRotation in 0..20&&maxRotation%5==0)}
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
  val variants=(-maxRotation..maxRotation step 5).map{deg->
   val a=deg*PI/180
   val rotated=if(deg==0)normalized else GestureNormalization.normalize(normalized.map{ReferencePoint(it.x*cos(a)-it.y*sin(a),it.x*sin(a)+it.y*cos(a))})
   deg to rotated
  }
  return library.references.map{ref->
   variants.map{(deg,trace)->DirectionalResult(ref.name,cost(trace,ref.points)+abs(deg)*0.001,deg)}
    .minWithOrNull(compareBy<DirectionalResult>{it.distance}.thenBy{abs(it.rotationDegrees)}.thenBy{it.rotationDegrees})!!
  }.sortedWith(compareBy<DirectionalResult>{it.distance}.thenBy{it.name})
 }
 fun diagnose(points:List<ReferencePoint>):RecognitionReport{
  val ranked=rank(points)
  val best=ranked.firstOrNull()
  val decision=when{
   best==null->RecognitionDecision.INVALID_OR_EMPTY
   best.distance>threshold->RecognitionDecision.TOO_DISTANT
   ranked.size>1&&ranked[1].distance-best.distance<margin->RecognitionDecision.AMBIGUOUS
   else->RecognitionDecision.ACCEPTED
  }
  return RecognitionReport(decision,ranked)
 }
 fun match(points:List<ReferencePoint>):DirectionalResult?{
  val report=diagnose(points)
  return if(report.decision==RecognitionDecision.ACCEPTED)report.candidates.first() else null
 }
}
