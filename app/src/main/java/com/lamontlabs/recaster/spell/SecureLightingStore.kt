package com.lamontlabs.recaster.spell
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject
data class SavedLighting(val endpoint:String,val entity:String,val token:String)
class SecureLightingStore(context:Context){
 private val prefs=context.getSharedPreferences("secure_lighting_v1",Context.MODE_PRIVATE)
 private val alias="recaster_lighting_v1"
 private fun key(create:Boolean):SecretKey{
  val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (ks.getKey(alias,null) as? SecretKey)?.let{return it}
  check(create){"Missing encryption key"}
  return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
   init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
  }.generateKey()
 }
 fun save(value:SavedLighting){
  LightingGateway(value.endpoint,value.entity)
  require(value.token.isNotBlank()&&value.token.length<=8192&&value.token.none{it.isISOControl()})
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.ENCRYPT_MODE,key(true))
  val json=JSONObject().put("endpoint",value.endpoint).put("entity",value.entity).put("token",value.token)
  val encrypted=cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
  check(prefs.edit().putString("iv",Base64.encodeToString(cipher.iv,Base64.NO_WRAP)).putString("data",Base64.encodeToString(encrypted,Base64.NO_WRAP)).commit())
 }
 fun load():SavedLighting?{
  val data=prefs.getString("data",null)?:return null
  val iv=Base64.decode(checkNotNull(prefs.getString("iv",null)),Base64.NO_WRAP)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,iv))
  val json=JSONObject(String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),Charsets.UTF_8))
  return SavedLighting(json.getString("endpoint"),json.getString("entity"),json.getString("token"))
 }
 fun clear(){
  check(prefs.edit().clear().commit())
  KeyStore.getInstance("AndroidKeyStore").apply{load(null);deleteEntry(alias)}
 }
}
