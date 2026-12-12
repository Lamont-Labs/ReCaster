package com.lamontlabs.recaster.spell
import android.content.Context
import com.lamontlabs.recaster.ble.*
import org.json.JSONObject
import java.security.MessageDigest

data class MacroImportReport(val spells:Int,val variants:Int,val rejected:Int,val sha256:String)
class LocalMacroStore(context:Context){
 private val appContext=context.applicationContext
 private val prefs=context.applicationContext.getSharedPreferences("local_macros_v1",Context.MODE_PRIVATE)
 private val bundledBook by lazy {
  val json=appContext.assets.open("effects/eigger-default-effects.json").bufferedReader(Charsets.UTF_8).use{it.readText()}
  JSONObject(json)
 }
 fun importBook(json:String):MacroImportReport {
  require(json.length in 1..2097152)
  val spells=JSONObject(json).getJSONArray("spells")
  require(spells.length() in 1..256)
  val digest=MessageDigest.getInstance("SHA-256").digest(json.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)}
  val output=JSONObject()
  val metadata=JSONObject()
  val names=mutableSetOf<String>()
  var variants=0
  var rejected=0
  for(i in 0 until spells.length()){
   val spell=spells.getJSONObject(i)
   val name=SpellCatalog.find(spell.getString("spell_name"))?.name?:continue
   require(names.add(name))
   val info=JSONObject()
   for(field in listOf("description","incantation_name","pronunciation","notable_uses","spell_type","difficulty","required_level","spell_active","compatible_devices")){
    if(spell.has(field)&&!spell.isNull(field))info.put(field,spell.get(field))
   }
   metadata.put(name,info)
   for((kind,key) in listOf(DeviceKind.WAND to "config_wand",DeviceKind.BOX to "config_wandbox")){
    val macros=spell.optJSONObject(key)?.optJSONArray("macros_payoff")?:continue
    require(macros.length()<=32)
    val accepted=org.json.JSONArray()
    for(n in 0 until macros.length()){
     try{
      val raw=macros.getJSONArray(n).toString()
      val compiled=MacroJsonImport.parse(raw,kind,mapOf("house_color" to "D4AF37"))
      require(compiled.steps.any{it is EffectStep.Light})
      accepted.put(raw);variants++
     }catch(e:Exception){rejected++}
    }
    if(accepted.length()>0)output.put(name+"|"+kind.name,accepted)
   }
  }
  require(variants>0)
  check(prefs.edit().putString("book",output.toString()).putString("sha256",digest).putString("metadata",metadata.toString()).commit())
  return MacroImportReport(output.keys().asSequence().map{it.substringBefore("|")}.toSet().size,variants,rejected,digest)
 }
 fun effect(name:String,kind:DeviceKind,variables:Map<String,String> = mapOf("house_color" to "D4AF37")):List<EffectStep>? {
  val canonical=SpellCatalog.find(name)?.name?:return null
  val key=canonical+"|"+kind.name
  val customBook=JSONObject(prefs.getString("book","{}")?:"{}")
  val raw=customBook.optJSONArray(key)?.optString(0)?.takeIf{it.isNotEmpty()}
   ?:bundledBook.optJSONArray(key)?.optString(0)?.takeIf{it.isNotEmpty()}
   ?:return null
  return MacroJsonImport.parse(raw,kind,variables).steps
 }
 fun bundledEffectCount():Int=bundledBook.keys().asSequence().count{it.endsWith("|WAND")}
 fun information(name:String):Map<String,String> {
  val canonical=SpellCatalog.find(name)?.name?:return emptyMap()
  return runCatching {
   val info=JSONObject(prefs.getString("metadata","{}")?:"{}").optJSONObject(canonical)?:return emptyMap()
   info.keys().asSequence().associateWith{info.optString(it)}.filterValues{it.isNotBlank()}
  }.getOrDefault(emptyMap())
 }
 fun fingerprint():String?=prefs.getString("sha256",null)
 fun clear():Boolean=prefs.edit().clear().commit()
}
