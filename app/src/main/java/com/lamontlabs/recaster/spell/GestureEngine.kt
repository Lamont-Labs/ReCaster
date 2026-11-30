package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.*
import kotlin.math.*

data class GesturePoint(val x: Double,val y: Double,val z: Double)
data class GestureTemplate(val name: String,val points: List<GesturePoint>)
data class SpellMatch(val name: String,val similarity: Double,val firmware: Boolean)
class GestureEngine(private val templates: List<GestureTemplate>,private val onMatch: (SpellMatch)->Unit) {
 private val capture=mutableListOf<GesturePoint>()
 private var held=false
 private var overflow=false
 private var lastSequence: Int?=null
 fun reset() { capture.clear(); held=false; overflow=false; lastSequence=null }
 fun accept(event: WandEvent) {
  when(event) {
   is WandEvent.Spell -> { reset(); onMatch(SpellMatch(event.name,1.0,true)) }
   is WandEvent.Touch -> {
    val next=event.mask==15
    if(next && !held) { capture.clear(); overflow=false; lastSequence=null }
    if(!next && held && !overflow) match(capture,templates)?.let(onMatch)
    held=next
   }
   is WandEvent.Motion -> if(held && !overflow) {
    if(lastSequence!=null && event.sequence!=((lastSequence!!+1) and 65535)) overflow=true
    lastSequence=event.sequence
    if(capture.size+event.samples.size>2200) overflow=true
    if(!overflow) event.samples.forEach { capture.add(GesturePoint(it.gx.toDouble(),it.gy.toDouble(),it.gz.toDouble())) }
   }
   else -> Unit
  }
 }
 companion object {
  private fun normalize(p: List<GesturePoint>): List<GesturePoint>? {
   if(p.size<8 || p.any { !it.x.isFinite() || !it.y.isFinite() || !it.z.isFinite() }) return null
   val energy=sqrt(p.sumOf { it.x*it.x+it.y*it.y+it.z*it.z }/p.size)
   if(energy<1e-6 || !energy.isFinite()) return null
   return List(32) { i ->
    val t=i*(p.size-1)/31.0; val a=t.toInt(); val b=min(a+1,p.lastIndex); val w=t-a
    GesturePoint((p[a].x*(1-w)+p[b].x*w)/energy,(p[a].y*(1-w)+p[b].y*w)/energy,(p[a].z*(1-w)+p[b].z*w)/energy)
   }
  }
  fun match(points: List<GesturePoint>,templates: List<GestureTemplate>): SpellMatch? {
   val a=normalize(points) ?: return null
   val ranked=templates.mapNotNull { t ->
    val b=normalize(t.points) ?: return@mapNotNull null
    val distance=sqrt(a.zip(b).sumOf { (x,y)->(x.x-y.x).pow(2)+(x.y-y.y).pow(2)+(x.z-y.z).pow(2) }/32)
    SpellMatch(t.name,(1-distance/2).coerceIn(0.0,1.0),false)
   }.sortedByDescending { it.similarity }
   val best=ranked.firstOrNull() ?: return null
   return best.takeIf { it.similarity>=0.85 && (ranked.size==1 || it.similarity-ranked[1].similarity>=0.08) }
  }
 }
}
