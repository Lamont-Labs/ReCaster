package com.lamontlabs.recaster.spell

data class PersonalTrace(val label:String,val points:List<ReferencePoint>){
 init{
  require(SpellCatalog.find(label)?.name==label)
  require(points.size in 20..2201)
  require(points.all{it.x.isFinite()&&it.y.isFinite()&&kotlin.math.abs(it.x)<=100000&&kotlin.math.abs(it.y)<=100000})
 }
 fun csv():String=buildString{
  append("schema,label,index,x_projected_deg,y_projected_deg\n")
  points.forEachIndexed{i,p->append("recaster_trace_v1,").append(label).append(',').append(i).append(',').append(p.x).append(',').append(p.y).append('\n')}
 }
}
