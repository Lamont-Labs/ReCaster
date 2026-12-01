package com.lamontlabs.recaster.spell
import android.content.Context
class LocalSettings(context:Context){
 private val prefs=context.getSharedPreferences("recaster_settings_v1",Context.MODE_PRIVATE)
 var autoVideo:Boolean
  get()=prefs.getBoolean("auto_video",false)
  set(value){prefs.edit().putBoolean("auto_video",value).apply()}
 var wandColor:Int
  get()=prefs.getInt("wand_color",0x003060) and 0xFFFFFF
  set(value){prefs.edit().putInt("wand_color",value and 0xFFFFFF).apply()}
 private fun colorKey(address:String)="wand_color_"+address.uppercase(java.util.Locale.ROOT)
 fun individualColor(address:String):Int?=colorKey(address).let{if(prefs.contains(it))prefs.getInt(it,wandColor) and 0xFFFFFF else null}
 fun setIndividualColor(address:String,rgb:Int?){val edit=prefs.edit();if(rgb==null)edit.remove(colorKey(address))else edit.putInt(colorKey(address),rgb and 0xFFFFFF);edit.apply()}
 fun reset(){prefs.edit().clear().apply()}
}
