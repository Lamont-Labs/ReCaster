package com.lamontlabs.recaster.spell
import android.content.Context
class LocalSettings(context:Context){
 private val prefs=context.getSharedPreferences("recaster_settings_v1",Context.MODE_PRIVATE)
 var autoVideo:Boolean
  get()=prefs.getBoolean("auto_video",false)
  set(value){prefs.edit().putBoolean("auto_video",value).apply()}
 fun reset(){prefs.edit().clear().apply()}
}
