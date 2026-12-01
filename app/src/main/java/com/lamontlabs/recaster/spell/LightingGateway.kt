package com.lamontlabs.recaster.spell
import java.net.URI
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
data class LightingGateway(val endpoint:String,val entity:String){
 init{
  val u=URI(endpoint)
  require(u.scheme=="https"&&u.host!=null&&u.userInfo==null&&u.query==null&&u.fragment==null&&(u.path.isNullOrEmpty()||u.path=="/"))
  require(Regex("light\\.[a-z0-9_]+").matches(entity))
 }
 fun request(token:String,rule:LightingRule?=null):Boolean{
  require(token.isNotBlank()&&token.none{it.isISOControl()})
  val path=if(rule==null)"/api/states/$entity" else "/api/services/light/"+if(rule.on)"turn_on" else "turn_off"
  val c=URI(endpoint.trimEnd('/')+path).toURL().openConnection() as HttpsURLConnection
  try{
   c.instanceFollowRedirects=false;c.connectTimeout=5000;c.readTimeout=5000
   c.setRequestProperty("Authorization","Bearer $token")
   if(rule!=null){
    c.requestMethod="POST";c.doOutput=true;c.setRequestProperty("Content-Type","application/json")
    val body=JSONObject().put("entity_id",entity)
    if(rule.on)body.put("brightness_pct",rule.brightness)
    c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
   }
   return c.responseCode in 200..299
  }finally{c.disconnect()}
 }
}
