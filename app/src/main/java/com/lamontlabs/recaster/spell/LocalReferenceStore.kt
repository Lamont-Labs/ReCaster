package com.lamontlabs.recaster.spell
import android.content.Context
import org.json.JSONObject

class LocalReferenceStore(context:Context){
 private val prefs=context.applicationContext.getSharedPreferences("gesture_references_v1",Context.MODE_PRIVATE)
 fun importSvg(name:String,svg:String,source:String):ImportedReference {
  val r=ReferenceImport.parse(name,svg,source)
  val json=JSONObject().put("path",r.path).put("source",r.source).put("sha256",r.sha256)
  check(prefs.edit().putString(r.name,json.toString()).commit())
  return r
 }
 fun records():List<ImportedReference> = prefs.all.map{(name,value)->
  val j=JSONObject(value as String)
  val path=j.getString("path")
  GestureReferenceParser.parse(name,path)
  ImportedReference(name,path,j.getString("source"),j.getString("sha256"))
 }.sortedBy{it.name}
 fun library():GestureLibrary=GestureLibrary.load(records().associate{it.name to it.path})
 fun remove(name:String):Boolean {
  val canonical=SpellCatalog.find(name)?.name?:return false
  return prefs.edit().remove(canonical).commit()
 }
}
