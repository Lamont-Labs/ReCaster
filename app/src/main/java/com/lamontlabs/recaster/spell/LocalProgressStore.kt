package com.lamontlabs.recaster.spell
import android.content.Context
class LocalProgressStore(context:Context):ProgressStore {
 private val prefs=context.applicationContext.getSharedPreferences("spell_progress_v1",Context.MODE_PRIVATE)
 private fun key(spell:String,source:PracticeSource)=source.name+":"+spell
 override fun read(spell:String,source:PracticeSource):PracticeStats {
  val k=key(spell,source)
  val attempts=prefs.getInt(k+":attempts",0).coerceAtLeast(0)
  return PracticeStats(attempts,prefs.getInt(k+":successes",0).coerceIn(0,attempts))
 }
 override fun write(spell:String,source:PracticeSource,stats:PracticeStats) {
  val k=key(spell,source)
  prefs.edit().putInt(k+":attempts",stats.attempts).putInt(k+":successes",stats.successes).apply()
 }
}
