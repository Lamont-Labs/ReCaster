package com.lamontlabs.recaster.spell
import java.security.MessageDigest

data class ImportedReference(val name:String,val path:String,val source:String,val sha256:String)
object ReferenceImport {
 fun parse(name:String,svg:String,source:String):ImportedReference {
  require(svg.length in 1..131072 && source.isNotBlank() && source.length<=512)
  // Restricted text extraction; no XML entity resolution, rendering or external resource access.
  require(!svg.contains("<!",true) || !Regex("<!\\s*(DOCTYPE|ENTITY)",RegexOption.IGNORE_CASE).containsMatchIn(svg))
  val tags=Regex("<path\\b[^>]*>",RegexOption.IGNORE_CASE).findAll(svg).toList()
  require(tags.size==1)
  val paths=Regex("""\s+d\s*=\s*["']([^"']+)["']""").findAll(tags.single().value).toList()
  require(paths.size==1)
  val path=paths.single().groupValues[1]
  val parsed=GestureReferenceParser.parse(name,path)
  GestureNormalization.normalize(parsed.points)
  val digest=MessageDigest.getInstance("SHA-256").digest(svg.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)}
  return ImportedReference(parsed.name,path,source,digest)
 }
}
