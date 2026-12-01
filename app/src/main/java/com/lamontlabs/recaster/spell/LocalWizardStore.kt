package com.lamontlabs.recaster.spell
import android.content.Context
class LocalWizardStore(context:Context){
 private val prefs=context.applicationContext.getSharedPreferences("wizard_profile_v1",Context.MODE_PRIVATE)
 fun load():WizardProfile=runCatching{WizardProfile(prefs.getString("name","").orEmpty(),WizardHouse.valueOf(prefs.getString("house","NONE").orEmpty()),prefs.getString("patronus","").orEmpty(),prefs.getString("wand","").orEmpty())}.getOrDefault(WizardProfile())
 fun save(profile:WizardProfile):Boolean=prefs.edit().putString("name",profile.name).putString("house",profile.house.name).putString("patronus",profile.patronus).putString("wand",profile.wandName).commit()
 fun reset():Boolean=prefs.edit().clear().commit()
}
