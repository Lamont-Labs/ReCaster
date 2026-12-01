package com.lamontlabs.recaster.ble

data class MacroCommand(val command:String,val color:String="",val group:Int=-1,val duration:Double=0.0,val loops:Int=0)
data class CompiledMacro(val steps:List<EffectStep>,val skipped:Int)
object MacroCompiler {
 fun compile(input:List<MacroCommand>,kind:DeviceKind,variables:Map<String,String> = emptyMap()):CompiledMacro {
  require(kind!=DeviceKind.UNKNOWN && input.size<=256)
  val stack=ArrayDeque<Pair<Int,MutableList<EffectStep>>>()
  var steps=mutableListOf<EffectStep>()
  var skipped=0
  fun append(items:List<EffectStep>){require(steps.size+items.size<=256);steps.addAll(items)}
  fun ms(d:Double):Int {require(d.isFinite()&&d in 0.0..32.767);return kotlin.math.round(d*1000).toInt()}
  val groups=if(kind==DeviceKind.BOX) 0..0 else 0..3
  for(c in input){
   when(c.command){
    "setloops"->{require(c.loops in 1..16&&stack.size<4);stack.addLast(c.loops to steps);steps=mutableListOf()}
    "loop"->{require(stack.isNotEmpty());val body=steps;val (count,parent)=stack.removeLast();steps=parent;require(body.size*count+steps.size<=256);repeat(count){append(body)}}
    "changeled"->{
     require(c.group in groups)
     val color=if(c.color.startsWith("$"))requireNotNull(variables[c.color.drop(1)]) else c.color
     require(color.matches(Regex("#?[0-9a-fA-F]{6}")))
     val rgb=color.removePrefix("#").toInt(16)
     append(listOf(EffectStep.Light(c.group,rgb shr 16,(rgb shr 8) and 255,rgb and 255,ms(c.duration))))
    }
    "delay"->append(listOf(EffectStep.Delay(ms(c.duration))))
    "clearleds"->append(groups.map{EffectStep.Light(it,0,0,0,0)})
    "buzz"->{val duration=ms(c.duration);if(duration>0)append(listOf(EffectStep.Delay(duration)));skipped++}
    "turnonsmartlights"->skipped++
    else->throw IllegalArgumentException("Unsupported macro command")
   }
  }
  require(stack.isEmpty())
  require(steps.sumOf{when(it){is EffectStep.Light->it.milliseconds.toLong();is EffectStep.Delay->it.milliseconds.toLong();is EffectStep.Buzz->it.milliseconds.toLong()}}<=120000)
  return CompiledMacro(steps.toList(),skipped)
 }
}
