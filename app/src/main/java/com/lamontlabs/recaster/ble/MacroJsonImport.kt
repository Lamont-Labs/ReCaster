package com.lamontlabs.recaster.ble
import org.json.JSONArray
object MacroJsonImport {
 fun parse(json:String,kind:DeviceKind,variables:Map<String,String> = emptyMap()):CompiledMacro {
  require(json.length in 1..131072)
  val array=JSONArray(json)
  require(array.length()<=256)
  val commands=List(array.length()){i->
   val c=array.getJSONObject(i)
   MacroCommand(c.getString("command"),c.optString("color",""),c.optInt("group",-1),c.optDouble("duration",0.0),c.optInt("loops",0))
  }
  return MacroCompiler.compile(commands,kind,variables)
 }
}
