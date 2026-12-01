package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.Sample
import kotlin.math.*

private data class V(val x:Double,val y:Double,val z:Double){
 operator fun plus(b:V)=V(x+b.x,y+b.y,z+b.z)
 operator fun minus(b:V)=V(x-b.x,y-b.y,z-b.z)
 operator fun times(k:Double)=V(x*k,y*k,z*k)
 fun dot(b:V)=x*b.x+y*b.y+z*b.z
 fun cross(b:V)=V(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x)
 fun norm()=sqrt(dot(this))
 fun unit()=this*(1/norm())
}
enum class CalibrationQuality { WAITING, MOVING, ACCELERATION, ORIENTATION, READY, CAPTURING }
class MotionProjector {
 private val tip=V(0.0,1.0,0.0)
 private var bias=V(0.0,0.0,0.0)
 private var up=V(0.0,0.0,1.0)
 private var calibrated=false
 private var active=false
 private var invalid=false
 private var x=0.0
 private var y=0.0
 private var distance=0.0
 private val points=mutableListOf<ReferencePoint>()
 private fun gyro(s:Sample)=V(s.gx.toDouble(),s.gy.toDouble(),s.gz.toDouble())*(PI/2880)
 fun quality(samples:List<Sample>):CalibrationQuality {
  if(active)return CalibrationQuality.CAPTURING
  if(samples.size !in 44..2200)return CalibrationQuality.WAITING
  val g=samples.map(::gyro)
  val mean=g.reduce{a,b->a+b}*(1.0/g.size)
  if(mean.norm()>0.15 || g.any{(it-mean).norm()>0.05})return CalibrationQuality.MOVING
  val a=samples.map{V(it.ax.toDouble(),it.ay.toDouble(),it.az.toDouble())*(1.0/2048)}
  val gravity=a.reduce{v,w->v+w}*(1.0/a.size)
  if(gravity.norm() !in 0.85..1.15 || a.any{(it-gravity).norm()>0.12})return CalibrationQuality.ACCELERATION
  if(tip.cross(gravity.unit()).norm()<0.2)return CalibrationQuality.ORIENTATION
  return CalibrationQuality.READY
 }
 fun calibrate(samples:List<Sample>):Boolean {
  if(active)return false
  calibrated=false
  if(quality(samples)!=CalibrationQuality.READY)return false
  bias=samples.map(::gyro).reduce{a,b->a+b}*(1.0/samples.size)
  up=samples.map{V(it.ax.toDouble(),it.ay.toDouble(),it.az.toDouble())}.reduce{a,b->a+b}.unit()
  calibrated=true;return true
 }
 fun begin():Boolean {
  if(!calibrated||active)return false
  active=true;invalid=false;x=0.0;y=0.0;distance=0.0;points.clear();points.add(ReferencePoint(0.0,0.0));return true
 }
 fun accept(s:Sample){
  if(!active||invalid)return
  if(points.size>=2201 || listOf(s.gx,s.gy,s.gz).any{abs(it.toLong())>=32760}){invalid=true;return}
  val w=gyro(s)-bias
  val dt=1.0/220
  val next=up-w.cross(up)*dt
  up=next.unit()
  val right=tip.cross(up)
  if(right.norm()<0.15){invalid=true;return}
  val velocity=w.cross(tip)
  if(velocity.norm()<0.035)return
  val dx=velocity.dot(right.unit())*dt*180/PI
  val dy=-velocity.dot(up)*dt*180/PI
  x+=dx;y+=dy;distance+=hypot(dx,dy)
  points.add(ReferencePoint(x,y))
 }
 fun snapshot():List<ReferencePoint> = if(active&&!invalid)points.toList() else emptyList()
 fun finish():List<ReferencePoint>? {
  if(!active)return null
  active=false;calibrated=false
  return if(!invalid&&points.size>=20&&distance>=15)points.toList() else null
 }
 fun cancel(){active=false;calibrated=false;points.clear()}
}
