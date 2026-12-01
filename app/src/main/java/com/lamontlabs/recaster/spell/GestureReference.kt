package com.lamontlabs.recaster.spell

data class ReferencePoint(val x:Double,val y:Double)
data class GestureReference(val name:String,val points:List<ReferencePoint>)
object GestureReferenceParser {
 // Accept only a single absolute M followed by absolute L segments.
 private val token=Regex("[ML]|[-+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)")
 fun parse(name:String,path:String):GestureReference {
  require(SpellCatalog.find(name)!=null && path.length in 1..65536)
  val tokens=token.findAll(path).toList()
  require(tokens.size in 6..12288)
  var end=0
  for(t in tokens){require(path.substring(end,t.range.first).all{it.isWhitespace()||it==','});end=t.range.last+1}
  require(path.substring(end).all{it.isWhitespace()||it==','})
  require(tokens.size%3==0)
  val points=tokens.chunked(3).mapIndexed{i,t->
   require(t[0].value==if(i==0)"M" else "L")
   val x=t[1].value.toDouble();val y=t[2].value.toDouble()
   require(x.isFinite()&&y.isFinite()&&x in -10000.0..10000.0&&y in -10000.0..10000.0)
   ReferencePoint(x,y)
  }
  require(points.distinct().size>=2)
  return GestureReference(requireNotNull(SpellCatalog.find(name)).name,points)
 }
}
