package com.lamontlabs.recaster

import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import android.content.Intent
import android.media.AudioTrack
import android.media.AudioAttributes
import android.media.AudioFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.lamontlabs.recaster.ble.*
import com.lamontlabs.recaster.duel.WifiDuelController
import com.lamontlabs.recaster.duel.WifiPhase
import com.lamontlabs.recaster.spell.*
import com.lamontlabs.recaster.room.*
import com.lamontlabs.recaster.tv.TvReceiver

private val ArcaneGold=Color(0xFFE9C77B)
private val ArcaneInk=Color(0xFF100D19)

@Composable
private fun ArcaneSigil(modifier:Modifier=Modifier){
 Canvas(modifier){
  val r=size.minDimension*0.43f
  val c=center
  drawCircle(Brush.radialGradient(listOf(Color(0x665D3899),Color.Transparent),center=c,radius=r*1.2f),radius=r*1.2f)
  for(f in listOf(1f,0.86f,0.61f))drawCircle(ArcaneGold.copy(alpha=if(f==1f)0.65f else 0.25f),radius=r*f,style=Stroke(width=1.dp.toPx()))
  for(i in 0 until 48){
   val a=i*Math.PI/24
   fun point(scale:Float)=Offset(c.x+(kotlin.math.cos(a)*r*scale).toFloat(),c.y+(kotlin.math.sin(a)*r*scale).toFloat())
   drawLine(ArcaneGold.copy(alpha=if(i%4==0)0.8f else 0.25f),point(if(i%4==0)0.89f else 0.95f),point(1f),strokeWidth=1.dp.toPx())
  }
  val vertices=(0 until 8).map{i->val a=i*Math.PI/4-Math.PI/2;Offset(c.x+(kotlin.math.cos(a)*r*0.61).toFloat(),c.y+(kotlin.math.sin(a)*r*0.61).toFloat())}
  for(i in vertices.indices)drawLine(ArcaneGold.copy(alpha=0.55f),vertices[i],vertices[(i+3)%8],strokeWidth=1.dp.toPx())
  drawCircle(ArcaneGold,radius=3.dp.toPx())
 }
}

@Composable
private fun ArcaneBackdrop(){
 Canvas(Modifier.fillMaxSize()){
  drawRect(Brush.verticalGradient(0f to Color(0xFF131F3C), .50f to NightInk, 1f to Color(0xFF080C19)))
  val light=Offset(size.width*.26f,size.height*.20f)
  drawCircle(Brush.radialGradient(listOf(Color(0x324B84C9),Color.Transparent),
   center=light,radius=size.width.coerceAtLeast(1f)),radius=size.width,center=light)
 }
}

class MainActivity : ComponentActivity() {
 private var showLauncherOpening by mutableStateOf(true)
 private val localDedication by lazy { LocalGiftDedication(this) }
 private var dedication by mutableStateOf<InstalledGiftDedication?>(null)
 private var packagedDedication=false
 private var privateGiftEdition:PrivateGiftEdition?=null
 private var dedicationSeen by mutableStateOf(emptySet<String>())
 private var dedicationBusy by mutableStateOf(false)
 private var dedicationStatus by mutableStateOf("")
 private val dedicationPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null&&!dedicationBusy){
   dedicationBusy=true;dedicationStatus="Importing dedication"
   mediaWorker.execute {
    val result=runCatching {
     requireNotNull(contentResolver.openInputStream(uri)).use { localDedication.install(it) }
    }
    runOnUiThread { if(!isDestroyed){
     dedicationBusy=false
     result.onSuccess {
      dedication=it
      dedicationStatus=if(it.id in dedicationSeen) "Dedication saved on this phone."
       else "Ready to show the next time you open ReCaster."
     }.onFailure { dedicationStatus="Couldn’t import that file. Choose a ReCaster dedication pack." }
    } }
   }
  }
 }
 private var discoveryRecovery=DiscoveryRecovery()

 override fun onNewIntent(intent: Intent) {
  super.onNewIntent(intent)
  if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
   showLauncherOpening = true
  }
 }

 override fun onSaveInstanceState(outState: Bundle) {
  super.onSaveInstanceState(outState)
  outState.putBoolean("launcher_opening_visible", showLauncherOpening)
  outState.putBoolean("discovery_explicit_scan_required",discoveryRecovery.explicitScanRequired)
  outState.putBoolean("discovery_bluetooth_waiting",discoveryBluetoothWaiting)
 }
 private lateinit var secureLighting:SecureLightingStore
 private var wandColor by mutableStateOf(0x003060)
 private lateinit var settings:LocalSettings
 private var colorRevision by mutableStateOf(0)
 private val wandColors=listOf("Blue" to 0x003060,"Red" to 0x600000,"Green" to 0x006000,"Gold" to 0x604800,"Purple" to 0x480060,"White" to 0x606060)
 private fun changeWandColor(rgb:Int){
  val beforeOne=transport.ambientColor
  val beforeTwo=secondTransport.ambientColor
  applyWandColor(rgb)
  if(hardwareEffects){
   if(beforeOne!=transport.ambientColor)transport.previewAmbientColor()
   if(beforeTwo!=secondTransport.ambientColor)secondTransport.previewAmbientColor()
  }
 }
 private fun applyWandColor(rgb:Int){
  wandColor=rgb
  transport.ambientColor=playerWands.address(WandPlayer.ONE)?.let{settings.individualColor(it)}?:rgb
  secondTransport.ambientColor=playerWands.address(WandPlayer.TWO)?.let{settings.individualColor(it)}?:rgb
  colorRevision++
 }
 private var savedLightingStatus by mutableStateOf("")
 private fun saveLighting(){
  savedLightingStatus=if(runCatching{secureLighting.save(SavedLighting(gatewayEndpoint,gatewayEntity,gatewayToken))}.isSuccess)"Encrypted configuration saved" else "Could not save configuration"
 }
 private fun clearLighting(){
  invalidateGateway();gatewayEndpoint="";gatewayEntity="";gatewayToken=""
  savedLightingStatus=if(runCatching{secureLighting.clear()}.isSuccess)"Saved configuration removed" else "Could not remove saved configuration"
 }
 private var gatewayEndpoint by mutableStateOf("")
 private var gatewayEntity by mutableStateOf("")
 private var gatewayToken by mutableStateOf("")
 private var gatewayEnabled by mutableStateOf(false)
 private var gatewayBusy by mutableStateOf(false)
 private var gatewayVerified by mutableStateOf(false)
 private val gatewayWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private fun gatewayRequest(rule:LightingRule?=null, done:(EffectSignal)->Unit={}){
  if(gatewayBusy)return done(EffectSignal.BUSY)
  if(rule!=null&&(!gatewayEnabled||!gatewayVerified))return done(EffectSignal.UNCONFIRMED)
  val gateway=runCatching{LightingGateway(gatewayEndpoint,gatewayEntity)}.getOrNull()
  val token=gatewayToken
  if(gateway==null||token.isBlank()){lightingStatus="Enter valid HTTPS endpoint, light entity and token";return done(EffectSignal.UNCONFIRMED)}
  gatewayBusy=true
  gatewayWorker.execute{
   val ok=runCatching{gateway.request(token,rule)}.getOrDefault(false)
   handler.post{gatewayBusy=false;if(rule==null)gatewayVerified=ok;if(!ok){gatewayEnabled=false;gatewayVerified=false};lightingStatus=if(ok){if(rule==null)"Gateway connection verified" else "Lighting command accepted"}else "Gateway request failed";done(if(ok) EffectSignal.ACCEPTED else EffectSignal.UNCONFIRMED)}
  }
 }
 private var roomLights by mutableStateOf("")
 private var roomPlugs by mutableStateOf("")
 private var roomPlugsEnabled by mutableStateOf(false)
 private var roomEnabled by mutableStateOf(false)
 private val roomGeneration = java.util.concurrent.atomic.AtomicLong()
 private fun stopRoom(){roomGeneration.incrementAndGet();roomEnabled=false;roomPlugsEnabled=false}
 private fun invalidateGateway(){stopRoom();gatewayEnabled=false;gatewayVerified=false}
 private fun roomCast(name:String, done:(EffectSignal)->Unit={}){
  if(gatewayBusy)return done(EffectSignal.BUSY)
  if(!roomEnabled||!gatewayEnabled||!gatewayVerified)return done(EffectSignal.UNCONFIRMED)
  val targets=runCatching{RoomTargets(
   listOf(gatewayEntity)+roomLights.split(',').map(String::trim).filter(String::isNotEmpty),
   roomPlugs.split(',').map(String::trim).filter(String::isNotEmpty),roomPlugsEnabled
  )}.getOrElse{lightingStatus="Check your explicit light and plug entity IDs";return done(EffectSignal.UNCONFIRMED)}
  val scene=RoomScenes.plan(displaySpellName(name),targets)
  if(scene.isEmpty())return done(EffectSignal.NOT_MAPPED)
  val bridge=runCatching{HomeAssistantRoomBridge(gatewayEndpoint)}.getOrElse{
   lightingStatus="Enter a valid Home Assistant HTTPS origin";return done(EffectSignal.UNCONFIRMED)
  }
  val token=gatewayToken
  val generation=roomGeneration.get()
  gatewayBusy=true
  gatewayWorker.execute {
   val result=runCatching{bridge.play(token,scene){roomGeneration.get()==generation}}
    .getOrDefault(RoomPlayback.GATEWAY_REJECTED)
   handler.post {
    gatewayBusy=false
    done(if(roomGeneration.get()==generation&&result==RoomPlayback.SENT) EffectSignal.ACCEPTED else EffectSignal.UNCONFIRMED)
    if(roomGeneration.get()==generation){
     if(result==RoomPlayback.GATEWAY_REJECTED)invalidateGateway()
     lightingStatus=if(result==RoomPlayback.SENT)"Gateway accepted the room scene" else "Room scene not completed"
    }
   }
  }
 }
 private val lifxWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private val lifxGeneration=java.util.concurrent.atomic.AtomicLong()
 private var lifxAdapter:LifxLan?=null
 private var lifxWifi:LocalWifi?=null
 private var lifxBulbs by mutableStateOf(emptyList<LifxBulb>())
 private var lifxChosen by mutableStateOf(emptySet<String>())
 private var lifxBusy by mutableStateOf(false)
 private var lifxEnabled by mutableStateOf(false)
 private var lifxStatus by mutableStateOf("")
 private fun stopLifx(clear:Boolean=false){
  lifxGeneration.incrementAndGet();lifxEnabled=false
  if(clear){lifxAdapter=null;lifxWifi=null;lifxBulbs=emptyList();lifxChosen=emptySet()}
 }
 private fun scanLifx(){
  if(lifxBusy)return
  val wifi=runCatching{localWifi(this)}.getOrNull()
  if(wifi==null){lifxStatus="Connect to private Wi-Fi first";return}
  stopLifx(true)
  val device=runCatching{LifxLan(LifxSubnet(wifi.ip,wifi.prefix),bindNetwork={socket->wifi.network.bindSocket(socket)})}
   .getOrElse{lifxStatus="This Wi-Fi subnet is not supported";return}
  lifxStatus="Looking for compatible color bulbs…";lifxBusy=true
  val generation=lifxGeneration.get()
  lifxWorker.execute{
   val result=runCatching{device.scan{lifxGeneration.get()==generation&&localWifi(this)==wifi}}
   handler.post{
    lifxBusy=false
    if(lifxGeneration.get()==generation){
     val bulbs=result.getOrDefault(emptyList())
     lifxBulbs=bulbs
     if(bulbs.isNotEmpty()){lifxAdapter=device;lifxWifi=wifi}
     lifxStatus=when {
      result.isFailure -> "LIFX search could not be completed"
      bulbs.isEmpty() -> "No supported LIFX color bulbs found"
      else -> "Choose the bulbs ReCaster is allowed to control"
     }
    }
   }
  }
 }
 private fun castLifx(name:String, done:(EffectSignal)->Unit={}){
  if(lifxBusy)return done(EffectSignal.BUSY)
  if(!lifxEnabled||lifxChosen.isEmpty())return done(EffectSignal.UNCONFIRMED)
  val spell=displaySpellName(name)
  val supported=setOf("Lumos","Lumos Maxima","Nox","Colovaria","Orchideous","Scourgify","Ventus")
  if(spell !in supported)return done(EffectSignal.NOT_MAPPED)
  val adapter=lifxAdapter?:return done(EffectSignal.UNCONFIRMED)
  val wifi=lifxWifi?:return done(EffectSignal.UNCONFIRMED)
  if(runCatching{localWifi(this)}.getOrNull()!=wifi){stopLifx(true);lifxStatus="Wi-Fi changed. Scan again.";return done(EffectSignal.UNCONFIRMED)}
  val selected=lifxChosen.toSet()
  val generation=lifxGeneration.get()
  lifxBusy=true
  lifxWorker.execute {
   val result=runCatching{adapter.play(spell,selected,{
    lifxGeneration.get()==generation&&localWifi(this)==wifi
   })}
   handler.post {
    lifxBusy=false
    val reply=result.getOrNull()
    done(when {
     lifxGeneration.get()!=generation || reply==null || reply.cancelled || reply.acknowledged.isEmpty() -> EffectSignal.UNCONFIRMED
     reply.notAcknowledged.isNotEmpty() -> EffectSignal.PARTIAL
     else -> EffectSignal.ACCEPTED
    })
    if(lifxGeneration.get()==generation)lifxStatus=result.fold(
     onSuccess={when{
      it.cancelled -> "Scene stopped"
      it.acknowledged.isEmpty() -> "No bulb confirmed the command. Scan again if needed."
      it.notAcknowledged.isNotEmpty() -> "${it.acknowledged.size} confirmed · ${it.notAcknowledged.size} did not reply"
      else -> "${it.acknowledged.size} bulbs confirmed $spell"
     }},
     onFailure={ "Scene unavailable. Check Wi-Fi and scan again." }
    )
   }
  }
 }
 private val hueWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private val hueGeneration=java.util.concurrent.atomic.AtomicLong()
 private lateinit var hueStore:HueStore
 private var hueSaved:HueCredential?=null
 private var hueBridge:HueBridge?=null
 private var hueBridgeId:String?=null
 private var hueWifi:LocalWifi?=null
 private var hueHost by mutableStateOf("")
 private var hueLights by mutableStateOf(emptyList<HueLight>())
 private var hueChosen by mutableStateOf(emptySet<String>())
 private var hueBusy by mutableStateOf(false)
 private var hueEnabled by mutableStateOf(false)
 private var hueReadyToPair by mutableStateOf(false)
 private var hueHasPairing by mutableStateOf(false)
 private var hueStatus by mutableStateOf("")
 private fun stopHue(clear:Boolean=false){
  hueGeneration.incrementAndGet();hueEnabled=false
  if(clear){
   hueBridge=null;hueBridgeId=null;hueWifi=null;hueReadyToPair=false
   hueLights=emptyList();hueChosen=emptySet()
  }
 }
 private fun forgetHue(){
  stopHue(true);hueSaved=null;hueHasPairing=false;hueHost=""
  hueStatus=if(runCatching{hueStore.clear()}.isSuccess)"Hue pairing removed from this phone"
   else "Could not completely remove the saved pairing"
 }
 private fun connectHue(pair:Boolean=false){
  if(hueBusy)return
  if(hueHasPairing&&hueSaved==null){hueStatus="Forget the unavailable Hue pairing before pairing again";return}
  val wifi=runCatching{localWifi(this)}.getOrNull()
  if(wifi==null){hueStatus="Connect to private Wi-Fi first";return}
  val address=runCatching{hueAddress(hueHost,wifi.ip,wifi.prefix)}.getOrElse{
   hueStatus="Enter the Bridge’s local IPv4 address on this Wi-Fi network";return
  }
  val ip=address.hostAddress?:return
  val saved=hueSaved
  val expectedPair=hueBridgeId
  if(pair&&(!hueReadyToPair||expectedPair==null||hueWifi!=wifi||saved!=null))return
  stopHue(true)
  hueBusy=true;hueStatus=if(pair)"Waiting for your Hue Bridge…" else "Checking the Hue Bridge…"
  val generation=hueGeneration.get()
  hueWorker.execute {
   val result=runCatching {
    fun active()=hueGeneration.get()==generation&&localWifi(this)==wifi
    check(active())
    val ssl=hueRoots(resources.openRawResource(R.raw.hue_bridge_roots))
    val bridge=HueBridge(HueHttpsTransport(address,ssl){url->
     check(active())
     wifi.network.openConnection(url,java.net.Proxy.NO_PROXY) as javax.net.ssl.HttpsURLConnection
    })
    val id=bridge.identify()
    if(pair)check(id==expectedPair)
    if(saved!=null)check(id==saved.bridgeId)
    val auth=when {
     pair -> bridge.pair(id,ip)
     saved!=null -> HueCredential(id,ip,saved.key)
     else -> null
    }
    val lights=auth?.let{bridge.lights(it)}.orEmpty()
    Triple(bridge,id,auth to lights)
   }
   handler.post {
    hueBusy=false
    if(hueGeneration.get()==generation){
     result.fold(onSuccess={ (bridge,id,connection)->
      val (auth,lights)=connection
      hueBridge=bridge;hueBridgeId=id;hueWifi=wifi;hueReadyToPair=auth==null
      hueLights=lights
      val savedOk=auth==null || saved?.address==ip || runCatching{hueStore.save(auth)}.isSuccess
      if(auth!=null){hueSaved=auth;hueHasPairing=true}
      hueStatus=when {
       !savedOk -> "Connected for now, but this phone could not save the pairing"
       auth==null -> "Bridge verified. Press the button on your Hue Bridge, then tap Pair."
       lights.isEmpty() -> "Bridge connected. Add lights in the Philips Hue app first."
       else -> "Choose which lights ReCaster can control"
      }
     },onFailure={ error->
      if(error is HueLinkButtonRequired){hueBridgeId=expectedPair;hueWifi=wifi;hueReadyToPair=true}
      hueStatus=when(error){
       is HueLinkButtonRequired -> "Press your Hue Bridge’s link button, then tap Pair again."
       is HueAuthorizationRejected -> "The Bridge rejected access. Forget this pairing and pair again."
       else -> "Couldn’t verify the Hue Bridge. Check its IP, firmware and Wi-Fi."
      }
     })
    }
   }
  }
 }
 private fun castHue(name:String, done:(EffectSignal)->Unit={}){
  if(hueBusy)return done(EffectSignal.BUSY)
  if(!hueEnabled||hueChosen.isEmpty())return done(EffectSignal.UNCONFIRMED)
  val spell=displaySpellName(name)
  if(RoomScenes.plan(spell,RoomTargets(listOf("light.hue"))).isEmpty())return done(EffectSignal.NOT_MAPPED)
  val bridge=hueBridge?:return done(EffectSignal.UNCONFIRMED)
  val auth=hueSaved?:return done(EffectSignal.UNCONFIRMED)
  val wifi=hueWifi?:return done(EffectSignal.UNCONFIRMED)
  if(runCatching{localWifi(this)}.getOrNull()!=wifi){
   stopHue(true);hueStatus="Wi-Fi changed. Reconnect to your Hue Bridge.";return done(EffectSignal.UNCONFIRMED)
  }
  val selected=hueLights.filter{it.id in hueChosen}
  val generation=hueGeneration.get()
  hueBusy=true
  hueWorker.execute {
   val result=runCatching{bridge.play(auth,spell,selected){
    hueGeneration.get()==generation&&localWifi(this)==wifi
   }}
   handler.post {
    hueBusy=false
    done(if(hueGeneration.get()==generation&&result.getOrDefault(false)) EffectSignal.ACCEPTED else EffectSignal.UNCONFIRMED)
    if(hueGeneration.get()==generation){
     if(result.getOrDefault(false))hueStatus="Hue Bridge accepted $spell"
     else { stopHue();hueStatus=if(result.exceptionOrNull() is HueAuthorizationRejected)
      "Hue pairing was rejected. Forget it and pair again."
      else "Hue scene stopped. Check the Bridge and reconnect if needed." }
    }
   }
  }
 }
 private var tvReceiver:TvReceiver?=null
 private var tvWifi:LocalWifi?=null
 private var tvLink by mutableStateOf("")
 private var tvStatus by mutableStateOf("")
 private val tvCheck=object:Runnable {
  override fun run(){
   val current=tvReceiver?:return
   if(!current.active||tvWifi!=localWifi(this@MainActivity)){
    stopTV("TV session ended or Wi-Fi changed")
   }else handler.postDelayed(this,1000)
  }
 }
 private fun startTV(){
  if(tvReceiver!=null)return
  val wifi=localWifi(this)?:run{tvStatus="Connect to a private Wi-Fi network to start";return}
  val receiver=runCatching{TvReceiver.start(wifi.ip,wifi.prefix)}
   .getOrElse{tvStatus="Could not open a local TV session";return}
  tvReceiver=receiver
  tvWifi=wifi
  tvLink=receiver.link
  tvStatus="TV session ready"
  window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  handler.post(tvCheck)
 }
 private fun stopTV(message:String="TV session closed"){
  if(tvReceiver==null)return
  handler.removeCallbacks(tvCheck)
  tvReceiver?.close();tvReceiver=null;tvWifi=null;tvLink="";tvStatus=message
  window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
 }
 private fun castTV(name:String){
  val current=tvReceiver?:return
  if(tvWifi!=localWifi(this)||!current.active){stopTV("TV session ended or Wi-Fi changed");return}
  current.cast(displaySpellName(name),wizard.patronus)
 }
 private fun copyTVLink(){
  if(tvLink.isBlank())return
  val clipboard=getSystemService(android.content.ClipboardManager::class.java)?:return
  val clip=android.content.ClipData.newPlainText("Private ReCaster TV link",tvLink)
  if(android.os.Build.VERSION.SDK_INT>=33)clip.description.extras=android.os.PersistableBundle().apply {
   putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE,true)
  }
  clipboard.setPrimaryClip(clip)
  tvStatus="Private link copied"
 }
 private fun openSpeakerSettings(){
  runCatching{startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))}
   .onFailure{status="Open Android Settings to pair a Bluetooth speaker"}
 }
 private var lightingEnabled by mutableStateOf(false)
 private var lightingStatus by mutableStateOf("Preview only; no device connected")
 private var lightingPreview by mutableStateOf(false)
 private fun previewLighting(name:String){
  val action=LightingRules.defaults(lightingEnabled).action(name)?:return
  lightingPreview=action.on
  lightingStatus="Preview: "+action.spell+" → "+(if(action.on)"Lights on" else "Lights off")
 }
 private lateinit var transport: AndroidBleTransport
 private val wifiDuel by lazy { WifiDuelController() }
 private val closeBackgroundDuel = Runnable { wifiDuel.close("The Wi-Fi lobby closed while ReCaster was in the background.") }
 private var localDuel by mutableStateOf<LocalDuel?>(null)
 private var localPhysical by mutableStateOf(false)
  private var duelingClubMatch by mutableStateOf(DuelingClubMatch())
  private val localMatchFinished get()=duelingClubMatch.finished
 private fun localCast(player:WandPlayer,name:String?){
  val before=localDuel?:return
  val after=before.cast(player,name,challengeNow())
   if(!before.finished&&after.finished)duelingClubMatch=duelingClubMatch.recordRound(after.winner)
  localDuel=after
 }
 private lateinit var secondTransport:AndroidBleTransport
 private var secondStatus by mutableStateOf("Second wand not connected")
 private var secondBattery by mutableStateOf<Int?>(null)
 private var secondSpell by mutableStateOf("None")
 private lateinit var secondGesture:CastingSession
 private val secondSequence=MotionSequenceGate()
 private var secondPackets by mutableStateOf(0L)
 private var secondMotion by mutableStateOf(false)
 private var primaryMotion by mutableStateOf(false)
 private val secondTimeout=Runnable{if(::secondTransport.isInitialized)secondTransport.stopCastingGlow();if(::secondGesture.isInitialized)secondGesture.timeout()}
 private var secondHeld=false
 private val secondFlush=Runnable{if(::secondGesture.isInitialized)secondGesture.flush()}
 private fun resetSecond(){if(::secondTransport.isInitialized)secondTransport.stopCastingGlow();handler.removeCallbacks(secondTimeout);secondHeld=false;handler.removeCallbacks(secondFlush);if(::secondGesture.isInitialized)secondGesture.reset();secondSequence.reset();secondPackets=0}
 private fun receiveSecond(event:WandEvent){
  if(rehearsalVisible)return
  if(event is WandEvent.Motion){
   if(secondSequence.accept(event.sequence)==null)return
   secondPackets++
  }
  secondGesture.accept(event)
  if(event is WandEvent.Touch){if(event.mask==15&&!secondHeld){secondTransport.interruptWelcome();secondHeld=true;if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))secondTransport.startCastingGlow();handler.postDelayed(secondTimeout,8000)}else if(event.mask!=15){secondHeld=false;secondTransport.stopCastingGlow();handler.removeCallbacks(secondTimeout)};handler.removeCallbacks(secondFlush);if(event.mask!=15)handler.postDelayed(secondFlush,350)}
 }
 private val playerWands=PlayerWands{player,event->
  if(player==WandPlayer.ONE)receiveEvent(event)
  else receiveSecond(event)
 }
 private lateinit var boxTransport: AndroidBleTransport
 private var boxStatus by mutableStateOf("Box not connected")
 private var boxBattery by mutableStateOf<Int?>(null)
 private lateinit var training: Training
 private lateinit var physicalPractice:PhysicalPractice
 private lateinit var activityStats:LocalActivityStats
 private var statsRevision by mutableStateOf(0)
 private fun recordQuick(before:QuickDraw?,after:QuickDraw?){
  if(before!=null&&before.result==null&&after?.result!=null){activityStats.save(quickPhysical,activityStats.load(quickPhysical).duel(after.result));statsRevision++}
 }
 private fun updateQuick(after:QuickDraw?){recordQuick(quickDraw,after);quickDraw=after}
 private var challengeRecorded=false
 private fun recordChallenge(now:Long){
  val c=challenge?:return
  if(!challengeRecorded&&c.finished(now)){challengeRecorded=true;activityStats.save(challengePhysical,activityStats.load(challengePhysical).challenge(c));statsRevision++}
 }
 private var quickDraw by mutableStateOf<QuickDraw?>(null)
 private var quickPhysical by mutableStateOf(false)
 private fun quickCast(name:String?){updateQuick(quickDraw?.cast(name,challengeNow()))}
 private var challenge by mutableStateOf<CastingChallenge?>(null)
 private var challengePhysical by mutableStateOf(false)
 private fun challengeNow()=android.os.SystemClock.elapsedRealtime()
 private fun submitChallenge(name:String?){challenge=challenge?.submit(name,challengeNow());recordChallenge(challengeNow())}
 private var practiceTarget by mutableStateOf<String?>(null)
 private var practiceStatus by mutableStateOf("")
 private var guidedCalibration by mutableStateOf<CalibrationSession?>(null)
 private val calibrationHistory by lazy { CalibrationHistory(getSharedPreferences("calibration_history", MODE_PRIVATE)) }
 private var calibrationHistoryStatus by mutableStateOf("")
 private val calibrationSaveRecovery by lazy { CalibrationCheckpoint(getSharedPreferences("calibration_checkpoint", MODE_PRIVATE), calibrationHistory) }
 private var calibrationSavePending by mutableStateOf(false)
 private val activeCalibrationCheckpoint by lazy { ActiveCalibrationCheckpoint(getSharedPreferences("calibration_active", MODE_PRIVATE)) }
 private var interruptedCalibration by mutableStateOf(false)
 private var activeCheckpointBlocked by mutableStateOf(false)
 private fun resumeInterruptedCalibration(){
  val session=guidedCalibration ?: return
  if(!interruptedCalibration || activeCheckpointBlocked || calibrationSavePending || session.state!=CalibrationSessionState.ACTIVE) return
  if(!activeCalibrationCheckpoint.save(session)){calibrationHistoryStatus="Checkpoint save failed; retry resume";return}
  physicalPractice.arm(session.target);practiceTarget=session.target
  capturedTrace=emptyList();capturedTarget=null
  interruptedCalibration=false;progressRevision++
 }
 private fun retryCalibrationSave(){
  val saved=calibrationSaveRecovery.retry()
  calibrationSavePending=calibrationSaveRecovery.hasPending
  calibrationHistoryStatus=if(saved) "Calibration saved locally" else "Calibration history save failed; retry available"
  progressRevision++
 }
 private var calibrationExportStatus by mutableStateOf("")
 private val calibrationExporter=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
  if(uri!=null) calibrationExportStatus=runCatching{
   val integrity=calibrationHistory.integrityStatus()
   check(integrity=="valid"){"Storage integrity: "+integrity}
   val report=CalibrationEvidence.seal(CalibrationEvidence.encode(calibrationHistory.read(),System.currentTimeMillis()))
   check(CalibrationEvidenceValidator.validate(report)){"Evidence validation failed"}
   contentResolver.openOutputStream(uri,"wt")?.use{it.write(report.toByteArray(Charsets.UTF_8))}?:error("Export unavailable")
   "Calibration evidence exported"
  }.getOrElse{"Calibration export failed: "+(it.message?:"unknown error")}
  else calibrationExportStatus="Calibration export cancelled"
 }
 private fun cancelCalibrationPractice(explicitDiscard:Boolean=false){
  if(!CalibrationLifecyclePolicy.mayDiscard(explicitDiscard,activeCheckpointBlocked,interruptedCalibration,calibrationSavePending)){
   physicalPractice.cancel();practiceTarget=null;progressRevision++;return
  }
  guidedCalibration?.cancel()
  interruptedCalibration=false
  activeCheckpointBlocked=!activeCalibrationCheckpoint.clear()
  if(activeCheckpointBlocked) calibrationHistoryStatus="Active checkpoint cleanup failed"
  physicalPractice.cancel();practiceTarget=null;progressRevision++
 }
 private fun startGuidedCalibration(name:String){
  if(calibrationSavePending || activeCheckpointBlocked || interruptedCalibration) return
  cancelCalibrationPractice()
  if(activeCheckpointBlocked) return
  guidedCalibration=CalibrationSession.start(name)
  if(!activeCalibrationCheckpoint.save(requireNotNull(guidedCalibration))){
   interruptedCalibration=true;calibrationHistoryStatus="Active checkpoint save failed; retry resume";return
  }
  physicalPractice.arm(name);practiceTarget=name
  capturedTrace=emptyList();capturedTarget=null
  recognitionDetail="Awaiting cast";practiceStatus="Guided calibration started"
 }
 private var progressRevision by mutableStateOf(0)
 private fun spellJourney() = SpellbookJourney.from { training.stats(it,PracticeSource.PHYSICAL) }
 private fun finishPractice(match:SpellMatch?){
  val result=physicalPractice.finish(match)
  val newlyMastered=match?.let{training.creditRecognized(it,result?.takeIf{r->r.success}?.target)}?:false
  if(match!=null||result!=null)progressRevision++
  if(result==null){if(newlyMastered)queueCelebration();return}
  practiceTarget=null
  val mastery=spellJourney().status(result.target)
  val progress=if(mastery?.unlocked==true) " • Learning mastery ${mastery.masteryCasts}/${mastery.goal}" else ""
  practiceStatus=result.target+": "+(if(result.success)"Recognized" else "Not recognized as target")+progress
  guidedCalibration?.let{session->
   if(session.record(result)){
    if(session.state==CalibrationSessionState.ACTIVE){
     if(!activeCalibrationCheckpoint.save(session)){
      interruptedCalibration=true;calibrationHistoryStatus="Active checkpoint save failed; retry resume";return
     }
     physicalPractice.arm(session.target);practiceTarget=session.target
    } else if(session.state==CalibrationSessionState.COMPLETED){
     val saved=calibrationSaveRecovery.submit(session,System.currentTimeMillis())
     if(saved && !activeCalibrationCheckpoint.clear()){activeCheckpointBlocked=true}
     calibrationSavePending=calibrationSaveRecovery.hasPending
     calibrationHistoryStatus=if(saved) "Calibration saved locally" else "Calibration history save failed; retry available"
    }
   }
  }
  if(newlyMastered||result.masteryAdvanced)queueCelebration()
  else if(match==null)playEvent(MagicEvent.MISHAP)
 }
 private lateinit var wizardStore:LocalWizardStore
 private var wizard by mutableStateOf(WizardProfile())
 private var wizardStatus by mutableStateOf("")
 private var ceremonyStage by mutableStateOf(CeremonyStage.SHOP)
 private var lessonResult by mutableStateOf(LessonResult.WAITING)
 private var lessonActive = false
 private var audio: AudioTrack?=null
 private lateinit var mediaStore:LocalMediaStore
 private var mediaPlayer:android.media.MediaPlayer?=null
 private var mediaTarget:String?=null
 private var mediaKind=SpellMediaKind.AUDIO
 private var mediaStatus by mutableStateOf("")
 private var playbackRevision by mutableStateOf(0L)
 private var videoFile by mutableStateOf<String?>(null)
  private var roomPayoff by mutableStateOf<RoomPayoff?>(null)
  private var builtInPayoffEvent by mutableStateOf<MagicEvent?>(null)
  private val builtInPayoffTimeout=Runnable{builtInPayoffEvent=null}
  private fun showPayoff(file:String?){handler.removeCallbacks(builtInPayoffTimeout);builtInPayoffEvent=null;playbackRevision++;videoFile=file}
  private fun showBuiltInPayoff(event:MagicEvent){
   if(!autoVideo)return
   handler.removeCallbacks(builtInPayoffTimeout)
   playbackRevision++;videoFile=null;builtInPayoffEvent=event
   handler.postDelayed(builtInPayoffTimeout,2400)
  }
 private val pendingPayoffs=ArrayDeque<String>()
  private fun closePayoff(){roomPayoff=null;handler.removeCallbacks(builtInPayoffTimeout);builtInPayoffEvent=null;pendingPayoffs.clear();showPayoff(null)}
 private fun advancePayoff(){showPayoff(pendingPayoffs.removeFirstOrNull())}
 private fun queueCelebration(){
  if(!autoVideo)return
   val file=mediaStore.eventFile(MagicEvent.CELEBRATION)?.absolutePath
   if(file==null){showBuiltInPayoff(MagicEvent.CELEBRATION);return}
  if(videoFile==null)showPayoff(file)
  else if(videoFile!=file&&file !in pendingPayoffs)pendingPayoffs.addLast(file)
 }
 private var autoVideo by mutableStateOf(false)
 private var mediaBusy by mutableStateOf(false)
 private val mediaWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private val mediaPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  val name=mediaTarget
  val kind=mediaKind
  if(uri!=null&&name!=null&&!mediaBusy){
   mediaBusy=true;mediaStatus="Importing media"
   mediaWorker.execute{
    val result=try{mediaStore.import(name,kind,uri);"Imported "+name+" "+kind.name}catch(e:Exception){"Media import rejected"}
    runOnUiThread{if(!isDestroyed){mediaBusy=false;mediaStatus=result}}
   }
  }
 }
 private val bulkMediaPicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  if(uris.isNotEmpty()&&!mediaBusy){
   mediaBusy=true;mediaStatus="Importing media pack"
   mediaWorker.execute{
    var accepted=0;var unmatched=0;var rejected=0
    for(uri in uris.take(512)){
     try{
      val filename=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{cursor->if(cursor.moveToFirst())cursor.getString(0) else null}
      if(filename!=null&&EventMedia.match(filename)!=null){mediaStore.importEvent(filename,uri);accepted++;continue}
      if(filename!=null&&PatronusMedia.guardian(filename)!=null){mediaStore.importPatronus(filename,uri);accepted++;continue}
      val match=filename?.let{MediaFilename.match(it)}
      if(match==null){unmatched++;continue}
      mediaStore.import(match.spell,match.kind,uri);accepted++
     }catch(e:Exception){rejected++}
    }
    runOnUiThread{if(!isDestroyed){mediaBusy=false;mediaStatus="Imported "+accepted+"; unmatched "+unmatched+"; rejected "+rejected+"; beyond limit "+(uris.size-512).coerceAtLeast(0)}}
   }
  }
 }
 private var movementPlayer:android.media.MediaPlayer?=null
  private var movementAudio:AudioTrack?=null
 private var castingTouch=false
 private var wandReady by mutableStateOf(false)
 private var secondReady by mutableStateOf(false)
  private fun stopMovement(){if(::transport.isInitialized)transport.stopCastingGlow();movementPlayer?.release();movementPlayer=null;movementAudio?.release();movementAudio=null;castingTouch=false}
  private fun startMovementSynth(){
   val samples=SpellFeedback.pcm(FeedbackCue(0xFF8DB9D8,92.0,110.0,1200))
   try{
    val track=AudioTrack.Builder()
     .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
     .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
     .setBufferSizeInBytes(samples.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
    movementAudio=track
    if(track.write(samples,0,samples.size)==samples.size&&track.setLoopPoints(0,samples.size-1,-1)==AudioTrack.SUCCESS)track.play()
    else{track.release();movementAudio=null}
   }catch(e:RuntimeException){movementAudio?.release();movementAudio=null}
  }
 private fun startMovement(){
  if(castingTouch||!wandReady||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return
  closePayoff()
  castingTouch=true
  if(hardwareEffects)transport.startCastingGlow()
   val file=mediaStore.eventFile(MagicEvent.WAND_MOVEMENT)
   if(file==null){startMovementSynth();return}
  try{
   val player=android.media.MediaPlayer();movementPlayer=player
   player.setDataSource(file.absolutePath);player.isLooping=true
   player.setOnPreparedListener{if(movementPlayer===it&&castingTouch)it.start()}
   player.setOnErrorListener{p,_,_->if(movementPlayer===p){p.release();movementPlayer=null};true}
   player.prepareAsync()
   }catch(e:Exception){movementPlayer?.release();movementPlayer=null;startMovementSynth()}
 }
 private fun wandStatus(value:String){
  if(DiscoveryPresentation.isDiscoveryEvent(value)){
   discoveryStatus=value
   return
  }
  status=value
  if(value=="Live notifications enabled"&&!wandReady){
   wandReady=true
   if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))transport.playWelcome()
   if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))playEvent(MagicEvent.WAND_AWAKE)
   primaryMotion=transport.startMotion()
  }
  if(value.startsWith("Motion interrupted"))resetMotion()
  if(value.startsWith("Disconnected")||value.startsWith("BLE write")||value=="BLE command rejected"||value.startsWith("Connection failed")||value=="Connection unavailable"||value=="Connection rejected"){
   wandReady=false;primaryMotion=false;battery=null;resetMotion()
  }
 }
 private fun playEvent(event:MagicEvent){
   val file=mediaStore.eventFile(event)
   if(file==null){
    if(event.kind==SpellMediaKind.VIDEO)showBuiltInPayoff(event) else playSynth(event.name)
    return
   }
  if(event.kind==SpellMediaKind.VIDEO){if(autoVideo){closePayoff();showPayoff(file.absolutePath)};return}
  mediaPlayer?.release();mediaPlayer=null;audio?.release();audio=null
  try{
   val player=android.media.MediaPlayer();mediaPlayer=player
   player.setDataSource(file.absolutePath)
   player.setOnPreparedListener{if(mediaPlayer===it)it.start()}
   player.setOnCompletionListener{if(mediaPlayer===it){it.release();mediaPlayer=null}}
   player.setOnErrorListener{p,_,_->if(mediaPlayer===p){p.release();mediaPlayer=null};true}
   player.prepareAsync()
  }catch(e:Exception){mediaPlayer?.release();mediaPlayer=null}
 }
 private fun playCue(name:String) {
  mediaPlayer?.release();mediaPlayer=null
  val local=mediaStore.files(name,SpellMediaKind.AUDIO).randomOrNull()
  if(local!=null)try{
   audio?.release();audio=null
   val player=android.media.MediaPlayer()
   mediaPlayer=player
   player.setDataSource(local.absolutePath)
   player.setOnPreparedListener{if(mediaPlayer===it)it.start()}
   player.setOnErrorListener{p,_,_->if(mediaPlayer===p){p.release();mediaPlayer=null;playSynth(name)};true}
   player.setOnCompletionListener{p->if(mediaPlayer===p){p.release();mediaPlayer=null}}
   player.prepareAsync()
   return
  }catch(e:Exception){mediaPlayer?.release();mediaPlayer=null}

  playSynth(name)
 }
 private fun playSynth(name:String){
   mediaPlayer?.release();mediaPlayer=null;audio?.release(); audio=null
  val samples=SpellFeedback.pcm(SpellFeedback.cue(name))
  try {
   val track=AudioTrack.Builder()
    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
    .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
    .setBufferSizeInBytes(samples.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
   audio=track
   if(track.write(samples,0,samples.size)==samples.size) track.play() else {track.release();audio=null}
  } catch(e:RuntimeException) {audio?.release();audio=null}
 }
 private val devices = mutableStateListOf<DiscoveredDevice>()
 private var status by mutableStateOf("Ready to scan")
 private var discoveryStatus by mutableStateOf("")
 private var discoveryPermissionDenied by mutableStateOf(false)
 private var discoveryBluetoothWaiting by mutableStateOf(false)
 private var discoveryBluetoothReady by mutableStateOf(false)
 private var battery by mutableStateOf<Int?>(null)
 private var motionPackets by mutableStateOf(0L)
 private var motionSamples by mutableStateOf(0L)
 private var missingPackets by mutableStateOf(0L)
 private val lastSequence=MotionSequenceGate()
 private var lastSpell by mutableStateOf("None")
 private var castVisualResult by mutableStateOf<CastVisualResult?>(null)
 private var castVisualPending by mutableStateOf(false)
 private var castEffect by mutableStateOf<CastEffectReceipt?>(null)
 private var rehearsalVisible=false
 private fun routeCastLighting(name:String, paused:Boolean){
  val revision=castVisualResult?.revision?:return
  val gatewayReady=gatewayEnabled&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
  val provider=when {
   hueEnabled -> "Hue Bridge"
   lifxEnabled -> "LIFX"
   gatewayReady -> "Home Assistant"
   else -> null
  }
  castEffect=CastEffectReceipt(revision,provider,when {
   paused -> EffectSignal.PAUSED
   provider==null -> EffectSignal.NOT_ARMED
   else -> EffectSignal.WAITING
  })
  if(paused||provider==null)return
  val done:(EffectSignal)->Unit={result->castEffect=castEffect?.resolve(revision,result)}
  when(provider){
   "LIFX" -> castLifx(name,done)
   "Hue Bridge" -> castHue(name,done)
   else -> if(roomEnabled)roomCast(name,done) else {
    val rule=LightingRules.defaults(true).action(name)
    if(rule==null)done(EffectSignal.NOT_MAPPED) else gatewayRequest(rule,done)
   }
  }
 }
 private var castVisualRevision = 0L
 private fun showCastResult(outcome: CastVisualOutcome, name: String? = null) {
  castVisualPending=false
  castEffect=null
  badgeGrip=badgeGrip.finish()
  castVisualResult=CastVisualResult(outcome, ++castVisualRevision, name)
 }
 private var calibrationQuality by mutableStateOf(CalibrationQuality.WAITING)
 private var calibrationSamples by mutableStateOf(0)
 private var liveTrace by mutableStateOf<List<ReferencePoint>>(emptyList())
 private var touchMask by mutableStateOf(0)
 private var badgeGrip by mutableStateOf(PrimaryGripBadge.IDLE)
 private lateinit var traceStore:LocalTraceStore
 private var traceLabel by mutableStateOf("Lumos")
 private var traceArmed by mutableStateOf(false)
 private var traceStatus by mutableStateOf("Recording off")
 private var traceCount by mutableStateOf(0)
 private var exportTrace:java.io.File?=null
 private val traceExporter=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
  val file=exportTrace;exportTrace=null
  if(uri!=null&&file!=null)traceStatus=runCatching{contentResolver.openOutputStream(uri)?.use{out->file.inputStream().use{it.copyTo(out)}}?:error("Export unavailable");"Trace exported"}.getOrElse{"Export failed"}
 }
 private var capturedTrace by mutableStateOf<List<ReferencePoint>>(emptyList())
 private var capturedTarget by mutableStateOf<String?>(null)
 private var recognitionReport by mutableStateOf<RecognitionReport?>(null)
 private var recognitionDetail by mutableStateOf("Awaiting cast")
 private lateinit var references:LocalReferenceStore
 private lateinit var gesture:CastingSession
 private val handler=android.os.Handler(android.os.Looper.getMainLooper())
 private val castTimeout=Runnable{if(::gesture.isInitialized){badgeGrip=badgeGrip.finish();stopMovement();gesture.timeout()}}
 private var primaryHeld=false
 private val flushCast=Runnable{gesture.flush();castVisualPending=false}
 private lateinit var macroStore:LocalMacroStore
 private var macroFingerprint by mutableStateOf<String?>(null)
 private var macroStatus by mutableStateOf("")
 private val macroPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)try{
   val bytes=contentResolver.openInputStream(uri)?.use{input->
    val output=java.io.ByteArrayOutputStream()
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=2097152);output.write(buffer,0,n)}
    output.toByteArray()
   }?:error("Cannot read file")
   val report=macroStore.importBook(bytes.toString(Charsets.UTF_8))
   macroFingerprint=report.sha256
   macroStatus="Imported "+report.spells+" spells, "+report.variants+" variants; rejected "+report.rejected
  }catch(e:Exception){macroStatus="Import failed; previous library retained"}
 }
 private var boxEffects by mutableStateOf(false)
 private var hardwareEffects by mutableStateOf(false)
 private var effectStatus by mutableStateOf("Hardware playback disabled")
 private fun playSpellPayoff(name:String){
   if(autoVideo){
    val payoff=mediaStore.files(name,SpellMediaKind.VIDEO).firstOrNull()?.absolutePath
    val patronus=if(name.equals("Expecto Patronum",true))mediaStore.patronusVideo(wizard.patronus)?.absolutePath else null
    closePayoff()
    if(payoff!=null&&patronus!=null&&patronus!=payoff)pendingPayoffs.addLast(patronus)
    if(payoff!=null||patronus!=null)showPayoff(payoff?:patronus)
    else roomPayoff=RoomPayoff.forSpell(displaySpellName(name))
   }
 }
 private fun failedCastLight(target:AndroidBleTransport){
  if(!hardwareEffects)return
  target.playEffect(com.lamontlabs.recaster.ble.CastingLighting.failure())
 }

 private fun playHardware(name:String,target:AndroidBleTransport=transport){
  val steps=macroStore.effect(name,DeviceKind.WAND,wizard.variables())?.takeIf{it.isNotEmpty()}
   ?:SpellCatalog.find(name)?.let{entry->entry.effects.ifEmpty{com.lamontlabs.recaster.ble.CastingLighting.success()}}.orEmpty()
  effectStatus=if(steps.isEmpty()) "No reconstructed effect" else if(target.playEffect(steps)) "Lighting commands queued: "+name else "Wand unavailable or queue busy"
  if(boxEffects)effectStatus+=" • Box: "+playBoxEffect(name)
 }
 private fun playBoxEffect(name:String):String{
  val variables=wizard.variables()
  val box=macroStore.effect(name,DeviceKind.BOX,variables)?:BoxEffects.fromWand(macroStore.effect(name,DeviceKind.WAND,variables)?:SpellCatalog.find(name)?.effects.orEmpty())
  return if(BoxEffects.supports(box)&&boxTransport.playEffect(box))"queued" else "unavailable"
 }
 private var importedNames by mutableStateOf(setOf<String>())
  private lateinit var firmwareSpellStore:LocalFirmwareSpellStore
  private lateinit var secondFirmwareSpellStore:LocalFirmwareSpellStore
  private var observedFirmwareSpellNames by mutableStateOf(emptyList<String>())
  private var observedSecondFirmwareSpellNames by mutableStateOf(emptyList<String>())
 private var importStatus by mutableStateOf("")
 private var importTarget:String?=null
  private fun recordFirmwareSpell(name:String,player:WandPlayer=WandPlayer.ONE){
   val store=if(player==WandPlayer.ONE)firmwareSpellStore else secondFirmwareSpellStore
   if(store.observe(name)){
    if(player==WandPlayer.ONE)observedFirmwareSpellNames=store.names()
    else observedSecondFirmwareSpellNames=store.names()
   }
  }
  private fun physicalSpellPool():List<String> =
   PhysicalSpellPool.available(observedFirmwareSpellNames)
  private fun displaySpellName(name:String):String=SpellCatalog.find(name)?.name?:SpellNames.display(name)
  private fun localDuelSpellPool():List<String> {
   return PhysicalSpellPool.shared(observedFirmwareSpellNames,observedSecondFirmwareSpellNames)
  }
 private fun reloadReferences(){
  badgeGrip=badgeGrip.finish()
  handler.removeCallbacks(flushCast)
  if(::gesture.isInitialized)gesture.reset()
  resetSecond()
  val records=references.records()
  importedNames=records.map{it.name}.toSet()
  val library=GestureLibrary.load(records.associate{it.name to it.path})
  secondGesture=CastingSession(DirectionalMatcher(library)){match->
   if(rehearsalVisible)return@CastingSession
    if(match.firmware)recordFirmwareSpell(match.name,WandPlayer.TWO)
   secondTransport.stopCastingGlow()
    secondSpell=displaySpellName(match.name)+" ("+(if(match.firmware)"firmware" else "motion")+")"
   playCue(match.name)
   playSpellPayoff(match.name)
   if(hardwareEffects&&!match.firmware)playHardware(match.name,secondTransport)
   else if(boxEffects)effectStatus="Box: "+playBoxEffect(match.name)
   val newlyMastered=training.creditRecognized(match);progressRevision++
   if(newlyMastered)queueCelebration()
   if(localPhysical&&(match.firmware||primaryMotion&&secondMotion))localCast(WandPlayer.TWO,match.name)
  }
  secondGesture.onUnrecognized=onUnrecognized@{if(rehearsalVisible)return@onUnrecognized;secondTransport.stopCastingGlow();failedCastLight(secondTransport);playEvent(MagicEvent.MISHAP);if(localPhysical&&primaryMotion&&secondMotion)localCast(WandPlayer.TWO,null)}
  gesture=CastingSession(DirectionalMatcher(library)){match->
   if(rehearsalVisible)return@CastingSession
    if(match.firmware)recordFirmwareSpell(match.name)
   recognitionDetail=if(match.firmware)"Firmware recognition" else "Motion similarity: "+(match.similarity*100).toInt()+" / 100 (not probability)"
   if(lessonActive && ceremonyStage == CeremonyStage.LUMOS) lessonResult=lessonResult.onCast(displaySpellName(match.name))
    lastSpell=displaySpellName(match.name)+" ("+(if(match.firmware)"firmware" else "motion")+")"
   showCastResult(CastVisualOutcome.MATCHED, displaySpellName(match.name))
   stopMovement()
   playCue(match.name)
   previewLighting(match.name)
   val wasWifiRound = wifiDuel.underway
   routeCastLighting(match.name,wasWifiRound)
   val duelCredit = match.firmware && wifiDuel.castFromWand(match.name)
   if(!wasWifiRound){castTV(match.name);playSpellPayoff(match.name)}
   if(hardwareEffects&&!match.firmware)playHardware(match.name)
   else if(boxEffects)effectStatus="Box: "+playBoxEffect(match.name)
   if(quickPhysical)quickCast(match.name)
   if(challengePhysical)submitChallenge(match.name)
   if(localPhysical&&(match.firmware||primaryMotion&&secondMotion))localCast(WandPlayer.ONE,match.name)
   if(!wasWifiRound||duelCredit)finishPractice(match)
  }
  gesture.onCalibration={quality,count->calibrationQuality=quality;calibrationSamples=count}
  gesture.onRecognitionReport={recognitionReport=it}
  gesture.onLiveTrace={liveTrace=it}
  gesture.onTrace={points->if(traceArmed){traceArmed=false;traceStatus=runCatching{traceStore.save(PersonalTrace(traceLabel,points.toList()));traceCount=traceStore.files().size;"Recorded "+traceLabel}.getOrElse{"Recording failed or limit reached"}};capturedTrace=runCatching{GestureNormalization.normalize(points)}.getOrDefault(emptyList());capturedTarget=practiceTarget}
  gesture.onInvalidCapture={showCastResult(CastVisualOutcome.INCOMPLETE);if(traceArmed){traceArmed=false;traceStatus="Invalid capture; arm again"};recognitionDetail="Insufficient or interrupted motion; no penalty"}
  gesture.onUnrecognized=onUnrecognized@{
   if(rehearsalVisible)return@onUnrecognized
   if(lessonActive && ceremonyStage == CeremonyStage.LUMOS) lessonResult=lessonResult.onCast(null)
   recognitionDetail="Valid motion; no matching spell"
   showCastResult(CastVisualOutcome.UNMATCHED)
   if(wandReady)failedCastLight(transport)
   if(localPhysical&&primaryMotion&&secondMotion)localCast(WandPlayer.ONE,null)
   if(quickPhysical)quickCast(null)
   if(challengePhysical)submitChallenge(null)
    if(practiceTarget!=null){finishPractice(null);playEvent(MagicEvent.MISHAP)}
    else {practiceStatus="No matching spell event";playEvent(MagicEvent.MISHAP)}
  }
 }
 private var archiveStatus by mutableStateOf("")
 private val archivePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null&&!mediaBusy&&!referenceBusy){
   mediaBusy=true;referenceBusy=true;archiveStatus="Restoring local archive"
   mediaWorker.execute{
    val result=runCatching{
     contentResolver.openInputStream(uri)?.use{input->RestorationArchive.read(input){name,stream->
      fun textFile(limit:Int):String{
       val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
       while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=limit);out.write(buffer,0,n)}
       return out.toString("UTF-8")
      }
      val spell=GestureFilename.match(name)
      val media=MediaFilename.match(name)
      when{
       spell!=null->{references.importSvg(spell,textFile(131072),"Local archive: "+name);true}
       name.equals("spellbook.json",true)->{macroStore.importBook(textFile(2097152));true}
       EventMedia.match(name)!=null->{mediaStore.importEventStream(name){stream};true}
       PatronusMedia.guardian(name)!=null->{mediaStore.importPatronusStream(name){stream};true}
       media!=null->{mediaStore.importStream(media.spell,media.kind){stream};true}
       else->false
      }
     }}?:error("Archive unavailable")
    }
    handler.post{if(!isDestroyed){
     mediaBusy=false;referenceBusy=false;reloadReferences();macroFingerprint=macroStore.fingerprint()
     archiveStatus=result.fold({r->"Imported ${r.accepted}; skipped ${r.skipped}; rejected ${r.rejected}"},{"Import stopped; earlier successful entries retained"})
     mediaStatus=archiveStatus
    }}
   }
  }
 }
 private var referenceBusy by mutableStateOf(false)
 private val bulkReferencePicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  if(uris.isNotEmpty()&&!referenceBusy){
   referenceBusy=true
   mediaWorker.execute{
    var accepted=0;var rejected=0;var unmatched=0
    val seen=mutableSetOf<String>()
    for(uri in uris.take(128)){
     try{
      val filename=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}
      val name=filename?.let{GestureFilename.match(it)}
      if(name==null){unmatched++;continue}
      require(seen.add(name))
      val bytes=contentResolver.openInputStream(uri)?.use{input->
       val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
       while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=131072);out.write(buffer,0,n)}
       out.toByteArray()
      }?:error("Unreadable reference")
      references.importSvg(name,bytes.toString(Charsets.UTF_8),"Local file: "+filename)
      accepted++
     }catch(e:Exception){rejected++}
    }
    handler.post{
     if(!isDestroyed){reloadReferences();referenceBusy=false;importStatus="Imported $accepted • unmatched $unmatched • rejected $rejected • beyond limit "+(uris.size-128).coerceAtLeast(0)}
    }
   }
  }
 }
 private val referencePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  val target=importTarget
  importTarget=null
  if(uri!=null&&target!=null){
   try{
    val bytes=contentResolver.openInputStream(uri)?.use{input->
     val output=java.io.ByteArrayOutputStream()
     val buffer=ByteArray(4096)
     while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=131072);output.write(buffer,0,n)}
     output.toByteArray()
    }?:error("Cannot read file")
    references.importSvg(target,bytes.toString(Charsets.UTF_8),"User-selected local SVG")
    reloadReferences();importStatus="Imported "+target
   }catch(e:Exception){importStatus="Import failed: invalid or unreadable reference"}
  }
 }
 private fun resetMotion(){handler.removeCallbacks(castTimeout);primaryHeld=false;castVisualPending=false;castVisualResult=null;recognitionReport=null;traceArmed=false;touchMask=0;badgeGrip=PrimaryGripBadge.IDLE;liveTrace=emptyList();if(localPhysical){localDuel=null;localPhysical=false};if(quickPhysical){quickDraw=null;quickPhysical=false};if(challengePhysical){challenge=null;challengePhysical=false};cancelCalibrationPractice();stopMovement();motionPackets=0;motionSamples=0;missingPackets=0;lastSequence.reset();handler.removeCallbacks(flushCast);gesture.reset()}
 private fun receiveEvent(event:WandEvent){
  if(rehearsalVisible)return
  val started=event is WandEvent.Touch && event.mask==15 && !primaryHeld
  val released=event is WandEvent.Touch && event.mask!=15 && primaryHeld
  if(event is WandEvent.Touch){touchMask=event.mask;badgeGrip=badgeGrip.onTouch(wandReady,event.mask);if(event.mask==15&&!primaryHeld){primaryHeld=true;startMovement();handler.postDelayed(castTimeout,8000)}else if(event.mask!=15){primaryHeld=false;handler.removeCallbacks(castTimeout);stopMovement()}}
  if(event is WandEvent.Motion){
   val missing=lastSequence.accept(event.sequence)?:return
   missingPackets+=missing.toLong()
   motionPackets++
   motionSamples+=event.samples.size.toLong()
  }
  if(released && castVisualResult == null && liveTrace.isNotEmpty()) castVisualPending=true
  gesture.accept(event)
  if(started){castVisualResult=null;castVisualPending=false}
  if(event is WandEvent.Touch){handler.removeCallbacks(flushCast);if(event.mask!=15)handler.postDelayed(flushCast,350)}
 }
 private val rememberedConnections by lazy { getSharedPreferences("remembered_connections",MODE_PRIVATE) }
 private fun rememberConnection(slot:String,device:DiscoveredDevice){
  rememberedConnections.edit().putString(slot+"_address",device.address).putString(slot+"_name",device.name).apply()
   if(slot=="primary"&&::firmwareSpellStore.isInitialized&&firmwareSpellStore.bindTo(device.address))observedFirmwareSpellNames=firmwareSpellStore.names()
   if(slot=="secondary"&&::secondFirmwareSpellStore.isInitialized&&secondFirmwareSpellStore.bindTo(device.address))observedSecondFirmwareSpellNames=secondFirmwareSpellStore.names()
 }
 private fun forgetConnection(slot:String){
  rememberedConnections.edit().remove(slot+"_address").remove(slot+"_name").apply()
 }
 private var autoDiscoverPrimary=true
 private var autoDiscoverBox=true
 private val discoveryTick=object:Runnable{
  override fun run(){
   if(!::transport.isInitialized||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return
   if(rehearsalVisible){handler.postDelayed(this,10000);return}
   val allowed=transport.hasPermissions()
   val radio=allowed&&transport.discoveryRadioReady()
   if(allowed&&!radio){markDiscoveryBluetoothBlocked();return}
   if(!discoveryRecovery.canAutoDiscover(allowed,radio))return
   if((autoDiscoverPrimary&&playerWands.address(WandPlayer.ONE)==null)||(autoDiscoverBox&&rememberedConnections.getString("box_address",null)==null)){
    transport.startScan()
    handler.postDelayed(this,10000)
   }
  }
 }
 private fun resumeDiscovery(){handler.removeCallbacks(discoveryTick);handler.post(discoveryTick)}
 private fun restoreConnections(){
  if(!discoveryRecovery.claimRestore(transport.hasPermissions(),transport.discoveryRadioReady()))return
  fun read(slot:String,kind:DeviceKind):DiscoveredDevice?{
   val address=rememberedConnections.getString(slot+"_address",null)
   val name=rememberedConnections.getString(slot+"_name",null)
   if(address==null&&name==null)return null
   if(address==null||name==null||!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(address)||classifyDevice(name)!=kind){
    forgetConnection(slot)
    return null
   }
   return DiscoveredDevice(address,name,kind,0)
  }
  read("primary",DeviceKind.WAND)?.let{if(playerWands.assign(WandPlayer.ONE,it)){applyWandColor(wandColor);transport.connect(it)}}
  read("secondary",DeviceKind.WAND)?.let{if(playerWands.assign(WandPlayer.TWO,it)){applyWandColor(wandColor);secondTransport.connect(it)}}
  read("box",DeviceKind.BOX)?.let{autoDiscoverBox=false;boxTransport.connect(it)}
 }
 private fun markDiscoveryBluetoothBlocked(){
  discoveryRecovery.requireExplicitScan()
  discoveryBluetoothWaiting=true
  discoveryBluetoothReady=false
 }
 private fun requestWandScan(){
  devices.clear()
  if(transport.hasPermissions()) startUserDiscovery()
  else {
   discoveryRecovery.requireExplicitScan()
   permissionRequest.launch(transport.requiredPermissions())
  }
 }
 private fun startUserDiscovery(){
  val radio=transport.discoveryRadioReady()
  if(!discoveryRecovery.beginExplicitScan(transport.hasPermissions(),radio)){
   if(transport.hasPermissions()){discoveryPermissionDenied=false;markDiscoveryBluetoothBlocked()}
   return
  }
  discoveryPermissionDenied=false
  discoveryBluetoothWaiting=false
  discoveryBluetoothReady=true
  discoveryStatus="Scanning for wand and box"
  restoreConnections()
  transport.startScan()
  // The tick consults the existing Stop and per-slot filters before doing any work.
  resumeDiscovery()
 }
 private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
  if(transport.hasPermissions()) startUserDiscovery()
  else {
   discoveryRecovery.requireExplicitScan()
   discoveryPermissionDenied=true
   discoveryStatus=""
  }
 }
 private fun openDiscoveryPermissionSettings(){
  val details=Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
   android.net.Uri.fromParts("package",packageName,null))
  runCatching{startActivity(details)}.onFailure{
   discoveryStatus="Open Android Settings, then Apps → ReCaster → Permissions."
  }
 }
 private fun openDiscoveryBluetoothSettings(){
  runCatching{startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))}.onFailure{
   discoveryStatus="Use Android Settings or Quick Settings to turn on Bluetooth."
  }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  showLauncherOpening = savedInstanceState?.getBoolean("launcher_opening_visible", true) ?: true
  privateGiftEdition=PrivateGiftEdition.load(java.io.File(applicationInfo.sourceDir))
  val packagedGift=localDedication.loadBundled(privateGiftEdition?.dedication)
  packagedDedication=packagedGift!=null
  dedication=packagedGift ?: localDedication.load()
  dedicationSeen=localDedication.seenIds
  discoveryRecovery=DiscoveryRecovery(savedInstanceState?.getBoolean("discovery_explicit_scan_required") ?: false)
  discoveryBluetoothWaiting=savedInstanceState?.getBoolean("discovery_bluetooth_waiting") ?: false
  discoveryPermissionDenied=discoveryRecovery.explicitScanRequired&&!discoveryBluetoothWaiting
  calibrationSavePending=calibrationSaveRecovery.hasPending
  if(calibrationSavePending) retryCalibrationSave()
  if(!calibrationSavePending){
   val restored=activeCalibrationCheckpoint.restore()
   when(CalibrationLifecyclePolicy.recovery(activeCalibrationCheckpoint.exists,restored?.id,
    calibrationHistory.integrityStatus()=="valid",calibrationHistory.read().map{it.id}.toSet(),calibrationSavePending)){
    ActiveRecoveryDecision.NONE -> Unit
    ActiveRecoveryDecision.BLOCK -> activeCheckpointBlocked=true
    ActiveRecoveryDecision.CLEAR_STALE -> activeCheckpointBlocked=!activeCalibrationCheckpoint.clear()
    ActiveRecoveryDecision.RESTORE -> {guidedCalibration=restored;interruptedCalibration=true}
   }
   if(activeCheckpointBlocked) calibrationHistoryStatus="Active checkpoint unavailable; explicit discard required"
  }
  settings=LocalSettings(this);autoVideo=settings.autoVideo;wandColor=settings.wandColor
  hueStore=HueStore(this)
  runCatching{hueStore.load()}.onSuccess{saved->
   if(saved!=null){hueSaved=saved;hueHasPairing=true;hueHost=saved.address}
  }.onFailure{hueHasPairing=true;hueStatus="Saved Hue pairing unavailable. Forget it to pair again."}
  secureLighting=SecureLightingStore(this)
  runCatching{secureLighting.load()}.onSuccess{saved->if(saved!=null){gatewayEndpoint=saved.endpoint;gatewayEntity=saved.entity;gatewayToken=saved.token;savedLightingStatus="Encrypted configuration loaded; verification required"}}.onFailure{savedLightingStatus="Saved configuration unavailable; clear and re-enter credentials"}
  traceStore=LocalTraceStore(this);traceCount=traceStore.files().size
  training=Training(LocalProgressStore(this))
  physicalPractice=PhysicalPractice(training)
  activityStats=LocalActivityStats(this);wizardStore=LocalWizardStore(this);wizard=wizardStore.load()
  macroStore=LocalMacroStore(this)
  firmwareSpellStore=LocalFirmwareSpellStore(this)
  observedFirmwareSpellNames=firmwareSpellStore.names()
  secondFirmwareSpellStore=LocalFirmwareSpellStore(this,"firmware_spell_book_second_v1")
  observedSecondFirmwareSpellNames=secondFirmwareSpellStore.names()
  mediaStore=LocalMediaStore(this)
  macroFingerprint=macroStore.fingerprint()
  references=LocalReferenceStore(this)
  reloadReferences()
  transport=AndroidBleTransport(this,{ device ->
   val index=devices.indexOfFirst { it.address==device.address }
   if(index<0) devices.add(device) else devices[index]=device
   if(rehearsalVisible)return@AndroidBleTransport
   if(autoDiscoverPrimary&&device.kind==DeviceKind.WAND&&playerWands.address(WandPlayer.ONE)==null&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)&&playerWands.assign(WandPlayer.ONE,device)){
    autoDiscoverPrimary=false;wandReady=false;battery=null;resetMotion();rememberConnection("primary",device);applyWandColor(wandColor);transport.connect(device);resumeDiscovery()
   }else if(autoDiscoverBox&&device.kind==DeviceKind.BOX&&rememberedConnections.getString("box_address",null)==null&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)){
    autoDiscoverBox=false;boxBattery=null;rememberConnection("box",device);boxTransport.connect(device)
   }
  },{ wandStatus(it) },{ battery=it },{playerWands.route(WandPlayer.ONE,it)})
  boxTransport=AndroidBleTransport(this,{}, {boxStatus=it;if(it.startsWith("Disconnected"))boxBattery=null},{boxBattery=it})
  secondTransport=AndroidBleTransport(this,{}, {secondStatus=it;if(it=="Live notifications enabled"&&!secondReady){secondReady=true;if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))secondTransport.playWelcome();secondMotion=secondTransport.startMotion()};if(it.startsWith("Motion interrupted")){resetSecond();if(localPhysical){localDuel=null;localPhysical=false}};if(it.startsWith("Disconnected")||it.startsWith("BLE write")||it=="BLE command rejected"||it.startsWith("Connection failed")||it=="Connection unavailable"||it=="Connection rejected"){secondReady=false;if(localPhysical){localDuel=null;localPhysical=false};secondMotion=false;resetSecond();secondBattery=null}},{secondBattery=it},{playerWands.route(WandPlayer.TWO,it)})
  applyWandColor(wandColor)
  restoreConnections()
  enableEdgeToEdge(
   statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
   navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
  )
  setContent {
   ReCasterVisualTheme {
    Surface(Modifier.fillMaxSize()) {
     val welcomePrefs=remember{getSharedPreferences("welcome_v1",MODE_PRIVATE)}
     var onboarding by rememberSaveable{mutableStateOf(when {
      packagedDedication&&welcomePrefs.getBoolean("gift_ceremonies_pending",false) -> 1
      welcomePrefs.getBoolean("complete",false) -> -1
      else -> 0
     })}
     var page by rememberSaveable { mutableStateOf("Spells") }
     val finishOnboarding: (String)->Unit = { destination ->
      welcomePrefs.edit().putBoolean("complete",true).remove("gift_ceremonies_pending").apply()
      onboarding=-1
      page=destination
     }
     // Keep saveable screen state while the opening temporarily replaces its composition.
     // Remembered effects (e.g. exercise timers) still stop when the screen leaves.
     val routeStates = rememberSaveableStateHolder()
     var replayDedication by rememberSaveable { mutableStateOf(false) }
     var replayWrapping by rememberSaveable { mutableStateOf(false) }
     val activeDedication=dedication
     val pendingDedication=shouldOpenDedication(showLauncherOpening,activeDedication?.id,dedicationSeen)
     var unwrappedDedication by rememberSaveable { mutableStateOf("") }
     if(activeDedication!=null && (replayDedication || replayWrapping || pendingDedication)) {
      BackHandler {
       when {
        replayWrapping -> replayWrapping=false
        replayDedication -> replayDedication=false
        else -> finish()
       }
      }
      val tag=activeDedication.wrap
      if(tag!=null && (replayWrapping || (!replayDedication && unwrappedDedication!=activeDedication.id)))
       GiftWrappingScreen(tag) {
        if(replayWrapping) {
         replayWrapping=false
         replayDedication=true
        } else unwrappedDedication=activeDedication.id
       }
      else GiftDedicationScreen(activeDedication,onContinue={
       if(replayDedication) replayDedication=false else {
        localDedication.markSeen(activeDedication.id)
        dedicationSeen=dedicationSeen+activeDedication.id
        if(packagedDedication) {
         welcomePrefs.edit().putBoolean("gift_ceremonies_pending",true).apply()
         onboarding=1
        }
       }
      })
     } else if(showLauncherOpening || onboarding==0) GrimoireOpening(onEnter={
      showLauncherOpening=false
      if(onboarding==0) onboarding=1
     })
     else routeStates.SaveableStateProvider(if(onboarding>=0) "welcome" else "app") {
     Box(Modifier.fillMaxSize()){
     when(onboarding){
      1 -> SortingHallBackdrop(Modifier.matchParentSize())
      2 -> CeremonyBackdrop(rememberCeremonyImage(privateGiftEdition,"ceremony_shop"),PaintedScene.SHOP.asset, Modifier.matchParentSize())
      3 -> CeremonyBackdrop(rememberCeremonyImage(privateGiftEdition,"ceremony_moonlit_lake"),PaintedScene.PATRONUS.asset, Modifier.matchParentSize(),quiet=true)
      else -> ArcaneBackdrop()
     }
     Column(Modifier.align(Alignment.TopCenter).widthIn(max=620.dp).fillMaxWidth().fillMaxHeight().safeDrawingPadding().padding(horizontal=16.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
      if(onboarding>=0){
       val welcomeList = key(onboarding) { rememberLazyListState() }
       val inCeremony=onboarding in 1..3
       val ceremonyConfiguration=androidx.compose.ui.platform.LocalConfiguration.current
       val screenHeight=ceremonyConfiguration.screenHeightDp
       val pinCeremonyHeader=inCeremony && screenHeight>=465
       val metrics=ceremonyStageMetrics(screenHeight)
       val chapterName=when(onboarding){
        1 -> "The Sorting Ceremony"
        2 -> "Ollivanders"
        else -> "Choose your Patronus"
       }
       val subtitle=when(onboarding){
        1 -> "Choose your Hogwarts House"
        2 -> "Choose your Magic Caster Wand"
        else -> null
       }
       val advanceWelcome:()->Unit={
        if(inCeremony&&!wizardStore.save(wizard)) wizardStatus="Could not save profile"
        else if(onboarding<4){wizardStatus="";onboarding++}
        else finishOnboarding("Devices")
       }
       if(pinCeremonyHeader) CeremonyHeader(onboarding,chapterName,subtitle)
       LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=welcomeList,
        verticalArrangement=Arrangement.spacedBy(if(inCeremony) 6.dp else 16.dp),
        horizontalAlignment=Alignment.CenterHorizontally){
        if(inCeremony&&!pinCeremonyHeader) item{ CeremonyHeader(onboarding,chapterName,subtitle) }
        if(!inCeremony) item{
         if(onboarding==0) PaintedTitle(PaintedScene.WELCOME,"CHAPTER 1","ReCaster",height=185.dp)
         else PaintedTitle(PaintedScene.DEVICES,"FINAL STEP","Bring It to Life",height=185.dp)
        }
        item{
          Surface(Modifier.fillMaxWidth(), color=if(onboarding in 1..3) Color.Transparent else NightInk.copy(alpha=.72f),
           shape=if(onboarding in 1..3) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(10.dp)){
           Column(Modifier.fillMaxWidth().padding(horizontal=if(onboarding in 1..3) 10.dp else 16.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(!inCeremony) Text(if(onboarding==0) "Enter the wand shop" else "Ready when you are",
             Modifier.fillMaxWidth(),style=MaterialTheme.typography.headlineSmall,
             fontFamily=ArcaneDisplay,color=ArcaneGold,textAlign=TextAlign.Center)
            when(onboarding) {
             0 -> Text("A wand, a spellbook, and a little magic await.",Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
             1 -> {
              val houses=WizardHouse.entries.filter{it!=WizardHouse.NONE}
              val sortingMetrics=sortingStageMetrics(ceremonyConfiguration.screenWidthDp,screenHeight)
              val crest=sortingMetrics.crestSize.dp
              val window=LocalView.current
              val sortingDensity=LocalDensity.current
              var measuredStageHeight by remember(ceremonyConfiguration.screenWidthDp,screenHeight,ceremonyConfiguration.fontScale) {
               mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
              }
              val positionStage=Modifier.onGloballyPositioned { layout ->
               if(welcomeList.firstVisibleItemIndex==0 && welcomeList.firstVisibleItemScrollOffset==0 &&
                  window.width>0 && window.height>0) with(sortingDensity) {
                measuredStageHeight=sortingStageHeightInAisle(window.width.toDp().value,window.height.toDp().value,
                 layout.positionInRoot().y.toDp().value,sortingMetrics.crestSize).dp
               }
              }
              CeremonyCarousel(houses.map{CeremonyOption(it.name,ceremonyTitle(it.name))},wizard.house.name,
               "Choose this house",stageHeight=measuredStageHeight?:sortingMetrics.stageHeight.dp,compactNavigation=true,
               stageModifier=positionStage,onChoose={wizard=wizard.copy(house=WizardHouse.valueOf(it))}){
               val house=WizardHouse.valueOf(it.id)
               // The lower aisle clears the hat's brim and puts the shield, house name,
               // and Continue on the same centerline.
               Box(Modifier.fillMaxSize(),contentAlignment=Alignment.BottomCenter){
                Box(Modifier.semantics { contentDescription=ceremonyTitle(house.name)+" house emblem" }) {
                 HouseShield(house,crest)
                }
               }
              }
              OutlinedTextField(value=wizard.name,onValueChange={wizard=wizard.copy(name=it.take(40))},
               label={Text("Wizard name")},singleLine=true,modifier=Modifier.fillMaxWidth(),colors=ceremonyFieldColors())
             }
             2 -> {
              CeremonyCarousel(WandDesign.entries.map{
               CeremonyOption(it.name,ceremonyTitle(it.name),if(it==WandDesign.HEROIC) "Limited edition" else it.description)
              },wizard.wandDesign?.name,"Choose this wand",stageHeight=metrics.wandHeight.dp,onChoose={wizard=wizard.copy(wandDesign=WandDesign.valueOf(it))}){
               val design=WandDesign.valueOf(it.id)
               val artifact=rememberCeremonyImage(privateGiftEdition,onboardingWandKey(design))
               if(artifact!=null) FloatingCeremonyWand(artifact,design,it.label+" upright Magic Caster Wand")
               else Text(it.label,color=ArcaneGold,style=MaterialTheme.typography.headlineLarge,fontFamily=ArcaneDisplay)

              }
             }
             3 -> {
              val highlighted=listOf("Deer","Otter","Hare","Wolf","House Cat","Owl","Horse","Swan","Fox")
              val forms=remember{highlighted.mapNotNull(SpiritFormCatalog::find)+SpiritFormCatalog.all.filter{it.name !in highlighted}}
              var query by rememberSaveable{mutableStateOf("")}
              var showAnimalSearch by rememberSaveable{mutableStateOf(false)}
              val matching=forms.filter{it.name.contains(query.trim(),ignoreCase=true)}
              if(matching.isEmpty())Text("No matching forms.",Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
              else key(query.trim().lowercase()){
               CeremonyCarousel(matching.map{CeremonyOption(it.name,it.name)},wizard.patronus,"Choose this Patronus",
                stageHeight=metrics.spiritHeight.dp,onChoose={wizard=wizard.copy(patronus=it)}){
                SpiritFormCatalog.find(it.id)?.let{candidate->
                 SpiritFormArtwork(candidate,Modifier.fillMaxSize().padding(9.dp),animate=false,cutout=true)
                }
               }
              }
              Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
               TextButton(onClick={showAnimalSearch=!showAnimalSearch;if(!showAnimalSearch)query=""},colors=ceremonyTextButtonColors(),
                modifier=Modifier.weight(1f).heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=6.dp,vertical=8.dp)){
                Text(if(showAnimalSearch) "Hide search" else "Find an animal",textAlign=TextAlign.Center)
               }
               TextButton(onClick={wizard=wizard.copy(patronus="Random")},colors=ceremonyTextButtonColors(),
                modifier=Modifier.weight(1f).heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=6.dp,vertical=8.dp)){
                Text(if(wizard.patronus=="Random") "Random selected" else "Random Patronus",textAlign=TextAlign.Center)
               }
              }
              if(showAnimalSearch) OutlinedTextField(value=query,onValueChange={query=it.take(40)},label={Text("Search animals")},
               singleLine=true,modifier=Modifier.fillMaxWidth(),colors=ceremonyFieldColors())
             }
             4 -> Text("Connect your Magic Caster Wand when you’re ready, or begin exploring the spellbook now.",Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
            }
            if(!inCeremony) Button(modifier=Modifier.fillMaxWidth(),onClick=advanceWelcome){
             Text(if(onboarding==0) "Enter" else "Connect my wand")
            }
            if(onboarding==4)OutlinedButton(modifier=Modifier.fillMaxWidth(),onClick={finishOnboarding("Spells")}){Text("Explore without a wand")}
          if(wizardStatus.isNotEmpty())Text(wizardStatus,Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
          if(onboarding>0&&!inCeremony)TextButton(onClick={onboarding--}){Text("Back")}
         }
          }
        }
       }
       if(inCeremony) CeremonyFooter(onBack={onboarding--},onContinue=advanceWelcome)
      }else{
      val wandBadgeState = WandBadgeState.from(wandReady, status, badgeGrip)
      var lessonOriginSpell by rememberSaveable { mutableStateOf("") }
      var devicesFromLesson by rememberSaveable { mutableStateOf(false) }
      fun leaveLessonNavigation() { lessonOriginSpell=""; devicesFromLesson=false }
      if(page!="Spells" && page!="Profile") BrassMasthead(wandBadgeState,onHome={leaveLessonNavigation();page="Home"},onProfile={leaveLessonNavigation();page="Profile"})
      else Box(Modifier.fillMaxWidth().padding(top=3.dp, bottom=2.dp),contentAlignment=Alignment.CenterEnd) {
       WandStatusBadge(wandBadgeState)
       ReCasterBrandMark(Modifier.align(Alignment.CenterStart).size(24.dp))
      }
      var difficulty by remember { mutableStateOf(DuelDifficulty.NORMAL) }
      val duel=remember(difficulty){Duel(difficulty)}
      var duelState by remember(difficulty){mutableStateOf(duel.state)}
      videoFile?.let{file->
       val revision=playbackRevision
       androidx.compose.ui.window.Dialog(onDismissRequest={closePayoff()}){
        val context=androidx.compose.ui.platform.LocalContext.current
        val view=remember(file,revision){android.widget.VideoView(context).apply{
         setVideoPath(file);setOnPreparedListener{if(playbackRevision==revision){it.setVolume(0f,0f);start()}}
         setOnCompletionListener{if(playbackRevision==revision&&videoFile==file)advancePayoff()}
         setOnErrorListener{_,_,_->if(playbackRevision==revision){mediaStatus="Video playback failed";closePayoff()};true}
        }}
        DisposableEffect(view){onDispose{view.stopPlayback()}}
        Column{
         key(file,revision){androidx.compose.ui.viewinterop.AndroidView(factory={view},modifier=Modifier.fillMaxWidth().height(240.dp))}
         TextButton(onClick={closePayoff()}){Text("Close video")}
        }
       }
      }
      roomPayoff?.let { scene -> key(playbackRevision) { SpellSceneDialog(scene,wizard.patronus,onClose={roomPayoff=null}) } }
      builtInPayoffEvent?.let{event->
       androidx.compose.ui.window.Dialog(onDismissRequest={closePayoff()}){
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color(0xF11C1428))){
         Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
          Text(when(event){MagicEvent.MISHAP->"Cast feedback";MagicEvent.CELEBRATION->"Practice milestone";MagicEvent.DUEL_INTRO->"Duel begins";else->"Wand effect"},style=MaterialTheme.typography.headlineSmall,fontFamily=ArcaneDisplay,color=ArcaneGold)
          SpellIllustration(event.name,Modifier.fillMaxWidth().height(188.dp))
          Text(when(event){MagicEvent.MISHAP->"That movement was not recognized. Try again when ready.";MagicEvent.CELEBRATION->"A ReCaster practice milestone. Original level and badge rules remain unverified.";MagicEvent.DUEL_INTRO->"Prepare for a three-round ReCaster duel.";else->"An original ReCaster visual effect."})
          Text("Original ReCaster animation • no copied or licensed clip",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.secondary)
          Button(onClick={closePayoff()}){Text("Continue")}
         }
        }
       }
      }
       var atlasDeviceTab by rememberSaveable { mutableStateOf(AtlasDeviceTab.WAND) }
       var duelJoinFirst by rememberSaveable { mutableStateOf(false) }
       var selectedSpell by rememberSaveable{mutableStateOf("")}
       var showProgress by rememberSaveable { mutableStateOf(false) }
       var spellToResumeFromDevices by rememberSaveable { mutableStateOf("") }
       var resumeAtMovement by rememberSaveable { mutableStateOf(false) }
       fun returnToSpellMovement() {
        val origin = spellToResumeFromDevices
        spellToResumeFromDevices = ""
        if (SpellCatalog.find(origin) != null) {
         selectedSpell = origin
         resumeAtMovement = true
         page = "Spells"
        }
       }
       val activeSpell = if (page == "Spells") SpellCatalog.find(selectedSpell) else null
       fun returnToLessonSpell() {
        val origin=lessonOriginSpell
        leaveLessonNavigation()
        selectedSpell=origin
        page="Spells"
       }
       fun returnFromLessonDevices() { devicesFromLesson=false; page="Tutorial" }
       val up=polishUpDestination(page)
       BackHandler(enabled=activeSpell==null&&up!=null) { up?.let{page=it} }
       BackHandler(enabled=activeSpell!=null) { selectedSpell="" }
       BackHandler(enabled=page=="Spells" && activeSpell==null && showProgress) { showProgress=false }
       BackHandler(enabled=page=="Tutorial" && lessonOriginSpell.isNotBlank()) { returnToLessonSpell() }
       BackHandler(enabled=page=="Devices" && devicesFromLesson) { returnFromLessonDevices() }
       BackHandler(enabled=page=="Devices" && spellToResumeFromDevices.isNotBlank()) { returnToSpellMovement() }
       DisposableEffect(page) {
        lessonActive = page == "Tutorial"
        onDispose { lessonActive = false }
       }
       BackHandler(enabled=page=="First Cast Demo") { page="First Cast" }
       DisposableEffect(page=="First Cast Demo"){
        rehearsalVisible=page=="First Cast Demo"
        onDispose { rehearsalVisible=false }
       }
       fun openFirstCast(){
        leaveLessonNavigation()
        castVisualResult=null;castEffect=null;castVisualPending=false
        page="First Cast"
       }
       if(page=="Home") {
       var showMoreHome by rememberSaveable{mutableStateOf(false)}
        val homeProgression=remember(progressRevision){spellJourney()}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
         RitualAction("First Cast","Find your wand and cast Lumos, or try the no-wand rehearsal.",onClick={openFirstCast()})
        }
        item {
          val featuredSpell=SpellCatalog.find(lastSpell.substringBefore(" ("))?.name?: "Lumos"
          HomeStudySpread(
           spell = featuredSpell,
           firstLesson = lastSpell == "None",
           ready = wandReady,
           profileLabel = wizard.name.ifBlank { "Wizard profile" } + " · Level ${homeProgression.level}",
           onStudy = {
            if(lastSpell=="None"){ceremonyStage=CeremonyStage.SHOP;lessonResult=LessonResult.WAITING;page="Tutorial"}
            else{page="Spells";selectedSpell=featuredSpell}
           },
           onWand = { page = if(wandReady) "Casting" else "Devices" },
           onProfile = { page = "Profile" }
          )
        }
        item {
         Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          Text("Choose your chapter", Modifier.semantics { heading() },
           style = MaterialTheme.typography.titleLarge, color = Ivory)
          HomeChapterStrip { destination -> page = destination }
         }
        }
        item{
         TextButton(onClick={showMoreHome=!showMoreHome},modifier=Modifier.fillMaxWidth()){
          Text(if(showMoreHome)"Hide more tools" else "More tools")
         }
        }
         if(showMoreHome)items(listOf("Tutorial" to "Set up your profile and learn a first spell","Casting" to "Cast spells with your connected wand","Restore" to "Optional local templates, effects and media","Challenge" to "Timed spell casting trials","Quick Draw" to "Reaction duel against a virtual rival","Achievements" to "Review personal casting records","Practice Duel" to "ReCaster single-player duel mode","Lighting" to "Environmental spell effects","Settings" to "Playback and privacy preferences")) { (destination,description) ->
         RitualAction(if(destination=="Restore")"Optional resources" else destination,description,onClick={page=destination})
        }
        item {
          Text("Your House is your home. Your wand is ready when you are.",modifier=Modifier.fillMaxWidth().padding(vertical=12.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.secondary)
        }
       }
       } else if(page=="First Cast"){
        val permission=transport.hasPermissions()
        val discovery=FirstCastConnection.from(permission,permission&&discoveryBluetoothReady,wandBadgeState,discoveryStatus,status)
        FirstCastExperience(
         Modifier.weight(1f),discovery,wandBadgeState==WandBadgeState.GRIP,castVisualPending,
         castVisualResult,castEffect,discoveryPermissionDenied,onScan={autoDiscoverPrimary=true;requestWandScan()},
         onBluetooth={openDiscoveryBluetoothSettings()},onPermissions={openDiscoveryPermissionSettings()},
         onRehearse={page="First Cast Demo"},onReset={castVisualResult=null;castEffect=null;castVisualPending=false},
         onSpellbook={leaveLessonNavigation();selectedSpell="Lumos";page="Spells"}
        )
       } else if(page=="First Cast Demo"){
        FirstCastRehearsal(Modifier.weight(1f),onExit={page="First Cast"})
       } else if(page=="Tutorial") {
        FirstCastLesson(
         modifier=Modifier.weight(1f), stage=ceremonyStage, wandReady=wandReady,
         boxReady=boxStatus=="Live notifications enabled", liveMotion=wandReady&&primaryMotion,
         gripReady=wandBadgeState==WandBadgeState.GRIP, trace=liveTrace, result=lessonResult,
         originSpell=lessonOriginSpell,
         onReturnToSpell={returnToLessonSpell()},
         onConnect={devicesFromLesson=true;atlasDeviceTab=AtlasDeviceTab.WAND;page="Devices"},
         onNext={
          when(ceremonyStage){
           CeremonyStage.SHOP->ceremonyStage=CeremonyStage.WAVE
           CeremonyStage.WAVE->ceremonyStage=CeremonyStage.WIGGLE
           CeremonyStage.WIGGLE->{liveTrace=emptyList();lessonResult=LessonResult.WAITING;ceremonyStage=CeremonyStage.LUMOS}
           CeremonyStage.LUMOS->Unit
          }
         },
         onBack={
          when(ceremonyStage){
           CeremonyStage.SHOP->if(lessonOriginSpell.isNotBlank()) returnToLessonSpell() else page="Home"
           CeremonyStage.WAVE->ceremonyStage=CeremonyStage.SHOP
           CeremonyStage.WIGGLE->ceremonyStage=CeremonyStage.WAVE
           CeremonyStage.LUMOS->ceremonyStage=CeremonyStage.WIGGLE
          }
         },
         onStudy={leaveLessonNavigation();selectedSpell="Lumos";page="Spells"},
         onReplay={ceremonyStage=CeremonyStage.SHOP;lessonResult=LessonResult.WAITING}
        )
       } else if(page=="Casting") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         var castingTools by rememberSaveable{mutableStateOf(false)}
         CastingStage(
          liveTrace, wandReady, primaryMotion, wandBadgeState==WandBadgeState.GRIP,
          calibrationQuality==CalibrationQuality.READY, touchMask, castVisualPending,
          castVisualResult, lastSpell
         )
         if(wandReady)CastEffectPanel(castVisualResult,castEffect)
         if(!wandReady)Button(onClick={page="Devices"},modifier=Modifier.fillMaxWidth()){Text("Connect my wand")}
         TextButton(onClick={castingTools=!castingTools}){Text(if(castingTools)"Hide casting diagnostics" else "Casting diagnostics")}
         if(castingTools||traceArmed){
         Text(recognitionDetail)
         Text("Stationary samples: $calibrationSamples")
         recognitionReport?.let{report->
          Text("Motion decision: "+report.decision.name.replace('_',' '))
          Text("Recognition computation: "+String.format(java.util.Locale.US,"%.2f",report.elapsedNanos/1000000.0)+" ms • "+report.candidates.size+" references")
          report.candidates.take(3).forEach{candidate->Text(candidate.name+" • distance "+String.format(java.util.Locale.US,"%.3f",candidate.distance)+" • correction "+candidate.rotationDegrees+"°")}
          Text("Lower distance is better; these scores are not probabilities.")
         }
         Text("Live trail uses projected motion, not absolute wand position.")
         Text("Personal gesture diagnostics",style=MaterialTheme.typography.titleLarge)
         Text("Record one valid projected gesture with a self-selected label. Does not change recognition templates.")
         var labelMenu by remember{mutableStateOf(false)}
         Box{
          OutlinedButton(enabled=!traceArmed,onClick={labelMenu=true}){Text(traceLabel)}
          DropdownMenu(expanded=labelMenu,onDismissRequest={labelMenu=false}){
           SpellCatalog.entries.forEach{entry->DropdownMenuItem(text={Text(entry.name)},onClick={traceLabel=entry.name;labelMenu=false})}
          }
         }
         Button(enabled=wandReady&&primaryMotion&&touchMask==0&&!traceArmed&&traceCount<100,onClick={traceArmed=true;traceStatus="Armed: cast "+traceLabel}){Text("Record next gesture")}
         if(traceArmed)TextButton(onClick={traceArmed=false;traceStatus="Recording cancelled"}){Text("Cancel recording")}
         Text("$traceCount / 100 private recordings • $traceStatus")
         traceStore.files().forEachIndexed{i,file->
          TextButton(onClick={exportTrace=file;traceExporter.launch("recaster-trace-"+(i+1)+".csv")}){Text("Export recording "+(i+1))}
         }
         var confirmClear by remember{mutableStateOf(false)}
         TextButton(enabled=traceCount>0,onClick={confirmClear=true}){Text("Delete recordings")}
         if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text("Delete all personal recordings?")},confirmButton={TextButton(onClick={confirmClear=false;traceArmed=false;traceStatus=runCatching{traceStore.clear();"Recordings deleted"}.getOrElse{"Deletion incomplete"};traceCount=traceStore.files().size}){Text("Delete")}},dismissButton={TextButton(onClick={confirmClear=false}){Text("Cancel")}})
         }
         Button(onClick={page="Devices"}){Text("Connection and motion controls")}
        }
       }
      } else if(page=="Restore") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.SHOP,"OPTIONAL RESOURCES","Your magic library",height=176.dp)
          Text("All 61 movement guides and community wand-light patterns are bundled. Wand-native spell events need no imports.")
          Text("Local motion templates, personal media and custom effect libraries are optional. Only restore files you are authorized to use; everything stays on this phone.")
          Text("Already have an optional local library ZIP? Select it below.",style=MaterialTheme.typography.bodyMedium)
         Button(enabled=!mediaBusy&&!referenceBusy,onClick={archivePicker.launch(arrayOf("application/zip","application/x-zip-compressed","application/octet-stream"))}){Text("Restore magic library")}
         Text(archiveStatus)
         Text("Imports incrementally; earlier entries remain if an archive fails.")
        }
         item{
          OutlinedCard(Modifier.fillMaxWidth()){
           Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("Movement guides",style=MaterialTheme.typography.titleLarge)
            Text("Visual guides available for all 61 spells")
            Text("53 licensed diagrams • 8 original, unverified suggestions")
            MovementGuideLicenseDetails()
             BundledEffectLicenseDetails()
           }
          }
         }
         item{ Text("Individual files (optional)",style=MaterialTheme.typography.titleMedium) }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
             Text("Optional: local motion templates",style=MaterialTheme.typography.titleLarge)
             Text("${importedNames.size} local matching templates installed")
             Text("Templates enable ReCaster's local motion matching. They are separate from firmware spell events, which are handled without imports.")
           Text("Media stored: ${mediaStore.usedBytes()/1048576} MiB • available: ${mediaStore.availableBytes()/1048576} MiB")
           LinearProgressIndicator(progress={importedNames.size/61f},modifier=Modifier.fillMaxWidth())
           Button(enabled=!referenceBusy&&!mediaBusy,onClick={bulkReferencePicker.launch(arrayOf("image/svg+xml","text/xml","application/xml","application/octet-stream"))}){Text("Select gesture SVG files")}
           Text(importStatus)
          }
         }
        }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
           Text("2. Wand and box effects",style=MaterialTheme.typography.titleLarge)
            Text("${macroStore.bundledEffectCount()} community wand-light patterns included; haptic commands are not sent.")
            Text(if(macroFingerprint==null)"Custom effect library not imported" else "Custom library fingerprint: "+macroFingerprint!!.take(12))
           Button(enabled=!referenceBusy&&!mediaBusy,onClick={macroPicker.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Select spellbook JSON")}
           Text(macroStatus)
          }
         }
        }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
           Text("3. Magical audio and video",style=MaterialTheme.typography.titleLarge)
           val audioCount=remember(mediaStatus,mediaBusy){SpellCatalog.entries.count{mediaStore.files(it.name,SpellMediaKind.AUDIO).isNotEmpty()}}
           val videoCount=remember(mediaStatus,mediaBusy){SpellCatalog.entries.count{mediaStore.files(it.name,SpellMediaKind.VIDEO).isNotEmpty()}}
           val guardians=remember(mediaStatus,mediaBusy){mediaStore.patronusNames().size}
           Text("Spells with audio: $audioCount / 61")
           Text("Spells with payoff video: $videoCount / 61")
           Text("Patronus guardians: $guardians")
           Button(enabled=!mediaBusy&&!referenceBusy,onClick={bulkMediaPicker.launch(arrayOf("audio/*","video/*"))}){Text("Select media files")}
           Text(mediaStatus)
          }
         }
        }
        item{
         Text("4. Personalize and connect",style=MaterialTheme.typography.titleLarge)
         Text("Set your wizard profile, then connect your wand and box when available. Imported content does not establish hardware compatibility.")
         OutlinedButton(onClick={page="Profile"}){Text("Wizard profile")}
         OutlinedButton(onClick={page="Devices"}){Text("Connect your wand")}
         OutlinedButton(onClick={page="Home"}){Text("Return home")}
        }
       }
      } else if(page=="Profile") {
        var showProgressDetails by rememberSaveable{mutableStateOf(false)}
        var confirmProfileReset by rememberSaveable{mutableStateOf(false)}
        var showHousePicker by rememberSaveable{mutableStateOf(false)}
        var animalPickerOpen by rememberSaveable{mutableStateOf(false)}
        var animalSearch by rememberSaveable{mutableStateOf("")}
        var patronusCandidate by rememberSaveable{mutableStateOf("")}
        fun setHouse(house:WizardHouse){
         wizard=wizard.copy(house=house)
         MagicEvent.entries.firstOrNull{it.name=="HOUSE_"+house.name}?.let{playEvent(it)}
        }
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         val totals=remember(progressRevision){SpellCatalog.entries.map{training.stats(it.name,PracticeSource.PHYSICAL)}}
         val progression=remember(progressRevision){spellJourney()}
         val patronusArt = remember(wizard.patronus, mediaStatus, playbackRevision) {
          WizardPatronusArtwork.select(wizard.patronus,mediaStore.patronusNames())
         }
         val patronusVideo = remember(patronusArt, playbackRevision) {
          (patronusArt as? WizardPatronusArtwork.Imported)?.let { mediaStore.patronusVideo(it.name) }
         }
         WizardPortrait(
          name=wizard.name, house=wizard.house, patronus=wizard.patronus,
          wand=wizard.wandName.ifBlank{wizard.wandDesign?.name?.lowercase()?.replaceFirstChar{it.uppercase()} ?: "Your Wand"},
          level=progression.level, points=progression.learningXp, pointsInLevel=progression.learningXp % SpellbookJourney.ESTIMATED_XP_PER_LEVEL,
          levelSize=SpellbookJourney.ESTIMATED_XP_PER_LEVEL, badges=progression.masteryCount,
          onSettings={page="Settings"}, onHome={leaveLessonNavigation();page="Home"},
          onHouse={showHousePicker=true}, onPatronus={animalPickerOpen=true},
          patronusThumbnail={WizardPatronusThumbnail(patronusArt, patronusVideo, it)}
         )
         Column(Modifier.padding(top=12.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
         Text("CASTING RECORD",color=EmberGold,style=MaterialTheme.typography.labelMedium)
         Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(15.dp)){
          JournalMetric("Successful casts",totals.sumOf{it.successes.toLong()}.toString(),Modifier.weight(1f))
          JournalMetric("Mastered","${progression.masteryCount} / ${totals.size}",Modifier.weight(1f))
         }
         TextButton(onClick={showProgressDetails=true}){Text("How progress works")}
         OutlinedButton(onClick={selectedSpell="";showProgress=true;page="Spells"},modifier=Modifier.fillMaxWidth()){
          Text("Review spell mastery")
         }
         AtlasPrimary("Explore my spellbook",onClick={selectedSpell="";showProgress=false;page="Spells"},modifier=Modifier.fillMaxWidth())
         }
        }
        item {
         Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
          HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
          RitualHeading("YOUR PROFILE","Customize your identity","Your name and choices are saved only on this phone.")
          OutlinedTextField(value=wizard.name,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(name=v)},
           label={Text("Wizard name")},singleLine=true,modifier=Modifier.fillMaxWidth())
          Text("Choose your House",style=MaterialTheme.typography.titleMedium)
         }
        }
        item {
         HouseChoices(wizard.house) { house -> setHouse(house) }
        }
        item{
         Text("Wand design",style=MaterialTheme.typography.titleLarge,fontFamily=ArcaneDisplay)
         if(wandReady) rememberedConnections.getString("primary_name",null)?.takeIf{it.isNotBlank()}?.let{
          Text("Connected wand: $it")
         }
         Text("The selected design is a profile preference, not a hardware setting.")
         WandDesign.entries.forEach{design->
          Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
           RadioButton(selected=wizard.wandDesign==design,onClick={wizard=wizard.copy(wandDesign=design)})
           Column{
            Text(design.name.lowercase().replaceFirstChar{it.uppercase()})
            Text(design.description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.secondary)
           }
          }
         }
        }
        item{
         PaintedTitle(PaintedScene.PATRONUS,"CHOOSE YOUR GUARDIAN","Your Patronus",height=214.dp)
         var previewSpirit by rememberSaveable{mutableStateOf(false)}
          var showSpiritDetails by rememberSaveable{mutableStateOf(false)}
         val selectedSpirit=SpiritFormCatalog.find(wizard.patronus)
          TextButton(onClick={animalPickerOpen=true}){Text("Choose your Patronus")}
         OutlinedTextField(value=wizard.patronus,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(patronus=v)},label={Text("Patronus preference")},singleLine=true)
          Text(if(mediaStore.patronusNames().isEmpty())"Choose an animal form, or add a personal video later." else "Choose an animal form or preview a personal video.")
         selectedSpirit?.let{form->
          SpiritFormArtwork(form)
           Text(form.name,style=MaterialTheme.typography.titleMedium,color=ArcaneGold)
          TextButton(onClick={previewSpirit=true}){Text("Preview spirit form")}
         }
          TextButton(onClick={showSpiritDetails=true}){Text("About spirit forms")}
         Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=wizard.patronus.isBlank()||PatronusMedia.key(wizard.patronus)=="random",onClick={wizard=wizard.copy(patronus="Random")});Text("Random")}
         mediaStore.patronusNames().forEach{guardian->
          Row(verticalAlignment=Alignment.CenterVertically){
           RadioButton(selected=PatronusMedia.key(wizard.patronus)==PatronusMedia.key(guardian),onClick={wizard=wizard.copy(patronus=guardian)})
           Text(guardian.replaceFirstChar{it.uppercase()},Modifier.weight(1f))
           TextButton(onClick={closePayoff();showPayoff(mediaStore.patronusVideo(guardian)?.absolutePath)}){Text("Preview")}
          }
         }
          if(showSpiritDetails)AlertDialog(
           onDismissRequest={showSpiritDetails=false},
           title={Text("About spirit forms")},
           text={Text("ReCaster includes 75 original animal illustrations as a personal-use alternative. They are not the original app’s Patronus catalog or videos; personal media can be added from your magic library.")},
           confirmButton={TextButton(onClick={showSpiritDetails=false}){Text("Got it")}}
          )
         if(previewSpirit&&selectedSpirit!=null)androidx.compose.ui.window.Dialog(onDismissRequest={previewSpirit=false}){
          Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF1C1428))){
           Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(selectedSpirit.name,style=MaterialTheme.typography.headlineSmall,fontFamily=ArcaneDisplay,color=ArcaneGold)
            SpiritFormArtwork(selectedSpirit,Modifier.fillMaxWidth().height(230.dp))
             Text("An original ReCaster illustration.")
            Button(onClick={previewSpirit=false}){Text("Close")}
           }
          }
         }
         TextButton(onClick={page="Restore"}){Text("Manage magic library")}
         OutlinedTextField(value=wizard.wandName,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(wandName=v)},label={Text("Wand nickname")},singleLine=true)
         Button(modifier=Modifier.fillMaxWidth(),onClick={wizardStatus=if(wizardStore.save(wizard))"Profile saved" else "Save failed"}){Text("Save profile")}
         TextButton(onClick={confirmProfileReset=true}){Text("Reset profile")}
         Text(wizardStatus)
        }
       }
        if(showHousePicker)AlertDialog(
         onDismissRequest={showHousePicker=false},
         title={Text("Choose your Hogwarts House",fontFamily=ArcaneDisplay)},
         text={HouseChoices(wizard.house){house->
          setHouse(house);wizardStatus=if(wizardStore.save(wizard))"House saved" else "Could not save House"
          showHousePicker=false
         }},
         confirmButton={TextButton(onClick={showHousePicker=false}){Text("Close")}}
        )
        if(animalPickerOpen){
         AtlasPatronusPicker(
          search=animalSearch,onQuery={animalSearch=it.take(60)},candidate=SpiritFormCatalog.find(patronusCandidate),
          onPick={patronusCandidate=it.name},onBack={patronusCandidate=""},
          onDismiss={animalPickerOpen=false;patronusCandidate=""},
          onConfirm={form->
           wizard=wizard.copy(patronus=form.name)
           wizardStatus=if(wizardStore.save(wizard))"Patronus saved" else "Could not save Patronus"
           animalPickerOpen=false;patronusCandidate=""
          }
         )
        }
        if(confirmProfileReset) AlertDialog(
         onDismissRequest={confirmProfileReset=false},
         title={Text("Reset your wizard profile?")},
         text={Text("This clears your name, House, wand nickname and Patronus on this phone. Spell progress and imported media stay.")},
         confirmButton={TextButton(onClick={
          confirmProfileReset=false
          if(wizardStore.reset()){wizard=WizardProfile();wizardStatus="Profile reset"}
          else wizardStatus="Could not reset your profile"
         }){Text("Reset profile",color=MaterialTheme.colorScheme.error)}},
         dismissButton={TextButton(onClick={confirmProfileReset=false}){Text("Keep profile")}}
        )
        if(showProgressDetails)AlertDialog(
         onDismissRequest={showProgressDetails=false},
         title={Text("Your practice progress")},
         text={Text("Earn 10 XP per successful learning cast, up to each spell’s 5, 10, or 20 cast mastery goal. The eight starter spells and spell tiers use a community reference. Level thresholds are estimated and unverified mastery bonuses are not included. Existing practice is preserved.")},
         confirmButton={TextButton(onClick={showProgressDetails=false}){Text("Got it")}}
        )
      } else if(page=="Settings") {
       var confirmPreferencesReset by rememberSaveable{mutableStateOf(false)}
       val appVersion=remember {
        runCatching{packageManager.getPackageInfo(packageName,0).versionName}.getOrNull()
       }
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(15.dp)){
        item(key="preferences-title") {
         Text("Settings", Modifier.semantics { heading() },
          color=Ivory,style=MaterialTheme.typography.headlineLarge)
        }
        item(key="preferences-effects") {
         ReferencePreferencesGroup("Spell effects", "Choose what happens after you cast.") {
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
          Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
           Text("Automatic payoff videos",style=MaterialTheme.typography.titleMedium)
           Text("Play a built-in or imported scene after a matching spell.",style=MaterialTheme.typography.bodySmall,color=LilacMist)
          }
          Switch(checked=autoVideo,onCheckedChange={autoVideo=it;settings.autoVideo=it},modifier=Modifier.semantics{
           contentDescription="Play spell scenes automatically"
          })
         }
         Text("Wand and room effects need to be enabled each session.",style=MaterialTheme.typography.bodySmall,color=LilacMist)
         RitualAction("Manage lighting configuration","Manage encrypted Home Assistant credentials or test a room scene.",onClick={page="Lighting"})
         Text(savedLightingStatus,style=MaterialTheme.typography.bodySmall,color=LilacMist)
         }
        }
        item(key="preferences-wand") {
         ReferencePreferencesGroup("Wand appearance", "Default wand color") {
         wandColors.forEach{(name,rgb)->
          Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=wandColor==rgb,onClick={settings.wandColor=rgb;changeWandColor(rgb)});Box(Modifier.size(24.dp).background(Color(0xFF000000.toInt() or rgb),CircleShape));Text(name,Modifier.padding(start=8.dp))}
         }
         WandPlayer.entries.forEach{player->
          val address=remember(colorRevision,player){playerWands.address(player)}
          if(address!=null){
           val selected=remember(colorRevision,address){settings.individualColor(address)}
           Text("Player "+(if(player==WandPlayer.ONE)"1" else "2")+" wand color")
           Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=selected==null,onClick={settings.setIndividualColor(address,null);changeWandColor(wandColor)});Text("Use default")}
           wandColors.forEach{(name,rgb)->
            Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=selected==rgb,onClick={settings.setIndividualColor(address,rgb);changeWandColor(wandColor)});Text(name)}
           }
          }
         }
         }
        }
        item(key="preferences-library") {
         ReferencePreferencesGroup("Journey & magic library") {
          if(dedication!=null) RitualAction("View dedication","Read the dedication again.",onClick={replayDedication=true})
          if(dedication?.wrap!=null) RitualAction("Replay gift wrapping","Open the Christmas gift again without resetting your journey.",onClick={replayWrapping=true})
          if(!packagedDedication) RitualAction(if(dedication==null) "Import dedication" else "Replace dedication",
           "Choose a private dedication pack from this phone.",onClick={
            if(!dedicationBusy) runCatching{dedicationPicker.launch(arrayOf("*/*"))}
             .onFailure{dedicationStatus="Couldn’t open this phone’s file picker."}
           })
          if(dedicationStatus.isNotBlank()) Text(dedicationStatus,style=MaterialTheme.typography.bodySmall,color=LilacMist)
          RitualAction("Replay welcome journey","Open the grimoire and replay the wand shop introduction.",onClick={onboarding=0})
          RitualAction("Manage magic library","Open optional sounds, scenes, and gesture references.",onClick={page="Restore"})
         }
        }
        item(key="preferences-about") {
         ReferencePreferencesGroup("About ReCaster",appVersion?.let { "Version " + it }) {
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
          ReCasterBrandMark(Modifier.size(48.dp))
          Text("An unofficial companion for the Magic Caster Wand. Wizard profiles and spell progress stay on this phone.",modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=LilacMist)
         }
         OutlinedButton(enabled=!gatewayBusy&&!hueBusy,onClick={confirmPreferencesReset=true}){Text("Reset preferences and gateway")}
         }
        }
       }
       if(confirmPreferencesReset)AlertDialog(
        onDismissRequest={confirmPreferencesReset=false},
        title={Text("Reset app preferences?")},
        text={Text("This restores default wand colors and playback, turns off hardware effects, and removes saved lighting credentials. It keeps your wizard profile, spell progress, and imported media.")},
        confirmButton={TextButton(enabled=!gatewayBusy&&!hueBusy,onClick={
         confirmPreferencesReset=false
         settings.reset();applyWandColor(settings.wandColor);transport.stopCastingGlow();secondTransport.stopCastingGlow()
         transport.interruptWelcome();secondTransport.interruptWelcome();autoVideo=false;hardwareEffects=false
         boxEffects=false;lightingEnabled=false;clearLighting();if(hueHasPairing)forgetHue() else stopHue(true)
        }){Text("Reset preferences",color=MaterialTheme.colorScheme.error)}},
        dismissButton={TextButton(onClick={confirmPreferencesReset=false}){Text("Keep preferences")}}
       )
      } else if(page=="Hue") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         AtlasHeading("Philips Hue","MUGGLE DEVICES / LIGHTS")
         Text("Set up your lights on a Hue Bridge. Put the phone and Bridge on the same home network.",color=LilacMist)
         Text("Find the Bridge IP in Hue settings or your router. Bluetooth-only setup isn’t supported.",style=MaterialTheme.typography.bodySmall,color=LilacMist)
         OutlinedTextField(value=hueHost,onValueChange={value->
          if(value.length<=15&&value.all{it in '0'..'9'||it=='.'}){
           stopHue(true);hueHost=value;hueStatus=""
          }
         },enabled=!hueBusy,label={Text("Bridge IP address")},singleLine=true,modifier=Modifier.fillMaxWidth())
         if(!hueReadyToPair){
          AtlasPrimary(if(hueHasPairing)"Reconnect to Hue Bridge" else "Verify Hue Bridge",
           onClick={connectHue()},enabled=hueHost.isNotBlank()&&!hueBusy,modifier=Modifier.fillMaxWidth())
         }
         if(hueReadyToPair)AlertDialog(
          onDismissRequest={stopHue(true)},
          title={Text("Connect Hue Devices",fontFamily=ArcaneDisplay)},
          text={Column{
           Text("Press the center button on your Hue Bridge, then choose Connect.")
           AtlasBridgeGlyph()
           if(hueStatus.isNotBlank())Text(hueStatus,color=LilacMist)
          }},
          confirmButton={AtlasPrimary("Connect",onClick={connectHue(pair=true)},enabled=!hueBusy)},
          dismissButton={OutlinedButton(onClick={stopHue(true);hueStatus=""}){Text("Cancel")}}
         )
         if(hueStatus.isNotEmpty())Text(hueStatus)
        }
        items(hueLights,key={it.id}){light->
         val checked=light.id in hueChosen
         Row(verticalAlignment=Alignment.CenterVertically){
          Text(light.name + if(light.color) "" else " · White only",Modifier.weight(1f))
          Switch(checked=checked,enabled=!hueBusy&&(checked||hueChosen.size<6),onCheckedChange={
           stopHue()
           hueChosen=if(it)hueChosen+light.id else hueChosen-light.id
          },modifier=Modifier.semantics{contentDescription="Use ${light.name} for spells"})
         }
        }
        item{
         if(hueLights.isNotEmpty()){
          Row(verticalAlignment=Alignment.CenterVertically){
           Switch(checked=hueEnabled,enabled=hueChosen.isNotEmpty()&&(!hueBusy||hueEnabled),onCheckedChange={
            if(it){invalidateGateway();stopLifx();hueEnabled=true}else stopHue()
           })
           Text("Enable selected lights for this session")
          }
          OutlinedButton(enabled=hueEnabled&&!hueBusy,onClick={castHue("Lumos")}){Text("Test Hue with Lumos")}
         }
         if(hueHasPairing)TextButton(enabled=!hueBusy,onClick={forgetHue()}){Text("Forget Hue pairing")}
         TextButton(onClick={page="Devices"}){Text("Back to Devices")}
        }
       }
      } else if(page=="LIFX") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         AtlasHeading("LIFX color bulbs","MUGGLE DEVICES / LIGHTS")
         Text("Use a private home network you trust. ReCaster only sends light effects to bulbs you select. Bulbs and selections are cleared when you leave the app.")
         Text("LIFX LAN does not require an account here. Supported color models only; this does not include LIFX switches or multi-zone fixtures.")
         Button(enabled=!lifxBusy,onClick={scanLifx()}){Text("Find LIFX bulbs")}
         if(lifxStatus.isNotEmpty())Text(lifxStatus)
        }
        items(lifxBulbs,key={it.id}){bulb->
         val checked=bulb.id in lifxChosen
         Row(verticalAlignment=Alignment.CenterVertically){
          val label=bulb.label.ifBlank{"LIFX "+bulb.id.takeLast(4)}
          Text(label,Modifier.weight(1f))
          Switch(checked=checked,enabled=!lifxBusy&&(checked||lifxChosen.size<6),onCheckedChange={
           stopLifx()
           lifxChosen=if(it)lifxChosen+bulb.id else lifxChosen-bulb.id
          },modifier=Modifier.semantics{contentDescription="Use $label for spells"})
         }
        }
        item{
         Row(verticalAlignment=Alignment.CenterVertically){
          Switch(checked=lifxEnabled,enabled=lifxChosen.isNotEmpty()&&!lifxBusy,onCheckedChange={
           if(it){invalidateGateway();stopHue();lifxEnabled=true}else stopLifx()
          })
          Text("Enable selected lights for this session")
         }
         OutlinedButton(enabled=lifxEnabled&&!lifxBusy,onClick={castLifx("Lumos")}){Text("Test LIFX with Lumos")}
         TextButton(onClick={page="Devices"}){Text("Back to Devices")}
        }
       }
      } else if(page=="TV") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.DEVICES,"THE BIG SCREEN","ReCaster TV",height=182.dp)
         Text("Cast Incendio, Meteolojinx, or Expecto Patronum to play an original scene on your TV.")
         Text("Use a TV or streaming device with a web browser on the same trusted private Wi-Fi. The private link opens the receiver; it is not an internet link.")
         if(tvLink.isBlank()) Button(onClick={startTV()}){Text("Start TV session")}
         else {
          androidx.compose.foundation.text.selection.SelectionContainer { Text(tvLink,color=ArcaneGold) }
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
           OutlinedButton(onClick={copyTVLink()}){Text("Copy private link")}
           OutlinedButton(onClick={stopTV()}){Text("End TV session")}
          }
          Text("Leave ReCaster open to keep the session running. The link expires after one hour.",style=MaterialTheme.typography.bodySmall)
         }
         if(tvStatus.isNotBlank())Text(tvStatus)
         TextButton(onClick={page="Devices"}){Text("Back to Devices")}
        }
       }
      } else if(page=="Lighting") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.DEVICES,"MAGIC DEVICES","Environmental lighting",height=166.dp)
         Text("Preview and optional Home Assistant HTTPS gateway.")
         Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=lightingEnabled,onCheckedChange={lightingEnabled=it;if(!it){lightingPreview=false;lightingStatus="Preview disabled"}});Text("Enable spell lighting preview")}
         Box(Modifier.fillMaxWidth().height(120.dp).background(if(lightingPreview)Color(0xFFE9C77B) else Color(0xFF191622),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Text(if(lightingPreview)"LIGHTS ON" else "LIGHTS OFF",color=if(lightingPreview)Color.Black else Color.White)}
         Text(lightingStatus)
         OutlinedTextField(value=gatewayEndpoint,onValueChange={gatewayEndpoint=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("HTTPS Home Assistant origin")},singleLine=true)
         OutlinedTextField(value=gatewayEntity,onValueChange={gatewayEntity=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("Light entity ID")},singleLine=true)
         OutlinedTextField(value=gatewayToken,onValueChange={gatewayToken=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("Access token")},visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation(),singleLine=true)
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          OutlinedButton(enabled=!gatewayBusy,onClick={saveLighting()}){Text("Save encrypted")}
          OutlinedButton(enabled=!gatewayBusy,onClick={clearLighting()}){Text("Forget gateway")}
         }
         Text(savedLightingStatus)
         Button(enabled=!gatewayBusy,onClick={gatewayRequest()}){Text("Test gateway")}
         Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=gatewayEnabled,enabled=gatewayVerified&&!gatewayBusy,onCheckedChange={gatewayEnabled=it;if(it){stopLifx();stopHue()} else stopRoom()});Text("Enable physical lighting")}
         if(gatewayBusy)CircularProgressIndicator()
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          OutlinedButton(enabled=gatewayEnabled&&!gatewayBusy,onClick={gatewayRequest(LightingRule("Lumos",true))}){Text("Physical on")}
          OutlinedButton(enabled=gatewayEnabled&&!gatewayBusy,onClick={gatewayRequest(LightingRule("Nox",false))}){Text("Physical off")}
         }
         Text("Lumos → Lights on")
         Text("Nox → Lights off")
         HorizontalDivider(Modifier.padding(vertical=8.dp))
         Text("Room spells via Home Assistant",style=MaterialTheme.typography.titleLarge)
         Text("Add explicit color-capable lights or light groups. Changes apply when this session is enabled. No vendor discovery.")
         OutlinedTextField(roomLights,{if(it.length<=1300){roomLights=it;stopRoom()}},
          label={Text("Additional light IDs, separated by commas")},singleLine=true,modifier=Modifier.fillMaxWidth())
         OutlinedTextField(roomPlugs,{if(it.length<=1300){roomPlugs=it;stopRoom()}},
          label={Text("Optional lamp plug IDs, separated by commas")},singleLine=true,modifier=Modifier.fillMaxWidth())
         Row(verticalAlignment=Alignment.CenterVertically){
          Switch(checked=roomEnabled,enabled=gatewayEnabled&&gatewayVerified&&!gatewayBusy,
           onCheckedChange={if(it)roomEnabled=true else stopRoom()})
          Text("Enable room spell scenes for this session")
         }
         Row(verticalAlignment=Alignment.CenterVertically){
          Switch(checked=roomPlugsEnabled,enabled=roomEnabled&&!gatewayBusy,onCheckedChange={roomPlugsEnabled=it})
          Text("Enable plugs for lamps only")
         }
         Text("Lumos, Maxima and Nox change the lights. Colovaria, Orchideous, Scourgify and Ventus use color. Lamp plugs respond to Locomotor and Finite only when enabled.")
         OutlinedButton(enabled=roomEnabled&&!gatewayBusy,onClick={roomCast("Lumos")}){Text("Test room with Lumos")}
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          Button(enabled=lightingEnabled,onClick={previewLighting("Lumos")}){Text("Test Lumos")}
          Button(enabled=lightingEnabled,onClick={previewLighting("Nox")}){Text("Test Nox")}
         }
        }
       }
      } else if(page=="Achievements") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{PaintedTitle(PaintedScene.WAND,"WIZARD ACHIEVEMENTS","Your Records",height=168.dp);Text("Completed challenges and Quick Draw rounds")}
        items(listOf(false,true)){physical->
         val s=remember(physical,statsRevision){activityStats.load(physical)}
         Card(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
           Text(if(physical)"Physical wand" else "Simulation",style=MaterialTheme.typography.titleLarge)
           Text("Challenges: ${s.challenges} • Correct: ${s.correct} / ${s.attempted}")
           Text("Best score: ${s.bestScore} • Best streak: ${s.bestStreak}")
           Text("Quick Draw: ${s.wins} wins • ${s.duels-s.wins} losses")
           Text("Best winning recognition: "+(s.bestMs?.let{"$it ms"}?:"Not recorded"))
          }
         }
        }
       }
      } else if(page=="Wi-Fi Duel") {
       WifiDuelScreen(
        wifiDuel, wandReady, observedFirmwareSpellNames.toSet(),
        onDevices={atlasDeviceTab=AtlasDeviceTab.WAND;page="Devices"}, onBack={page="Local Duel"}, modifier=Modifier.weight(1f),
        startJoining=duelJoinFirst,
        hostSpellbook=remember(progressRevision){spellJourney().spells.filter{it.unlocked}.map{it.name}.toSet()}
       )
      } else if(page=="Local Duel") {
       var showOfflineDuel by rememberSaveable{mutableStateOf(false)}
       var showDuelRules by rememberSaveable{mutableStateOf(false)}
       var now by remember{mutableStateOf(challengeNow())}
       LaunchedEffect(Unit){while(true){now=challengeNow();val before=localDuel;val after=before?.tick(now);if(before?.finished==false&&after?.finished==true)duelingClubMatch=duelingClubMatch.recordRound(after.winner);localDuel=after;delay(50)}}
       DisposableEffect(Unit){onDispose{localDuel=null;localPhysical=false;duelingClubMatch=DuelingClubMatch()}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         if(localDuel?.finished!=false) {
          AtlasDuelHero()
          Column(Modifier.fillMaxWidth().padding(horizontal=3.dp,vertical=17.dp),
           verticalArrangement=Arrangement.spacedBy(10.dp)) {
           Text("TWO PHONES  /  SAME WI-FI",color=EmberGold,style=MaterialTheme.typography.labelMedium)
           Text("Challenge a friend to a duel.",color=Ivory,style=MaterialTheme.typography.bodyLarge)
           Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),
            verticalAlignment=Alignment.CenterVertically) {
            AtlasPrimary("Host Duel",onClick={duelJoinFirst=false;page="Wi-Fi Duel"},modifier=Modifier.weight(1f))
            OutlinedButton(onClick={duelJoinFirst=true;page="Wi-Fi Duel"},modifier=Modifier.weight(1f).heightIn(min=48.dp),
             shape=RoundedCornerShape(8.dp)){Text("Join Duel",textAlign=androidx.compose.ui.text.style.TextAlign.Center)}
           }
           HorizontalDivider(Modifier.padding(top=7.dp),color=MaterialTheme.colorScheme.outlineVariant)
           DuelLobbyAction("Play on this phone","Local duel",showOfflineDuel){showOfflineDuel=!showOfflineDuel}
           DuelLobbyAction("How to play","Rules and controls"){showDuelRules=true}
          }
         }
         if(showOfflineDuel||localDuel?.finished==false){
         EditionDivider("PLAY ON THIS PHONE")
         Text("Win the most of three rounds to claim the trophy.",style=MaterialTheme.typography.bodyMedium,color=LilacMist)
         DuoScoreboard(duelingClubMatch.playerOneWins, duelingClubMatch.playerTwoWins,
          duelingClubMatch.roundsPlayed, DuelingClubMatch.ROUNDS)
         if(localMatchFinished)Text(when(duelingClubMatch.trophyWinner){WandPlayer.ONE->"Player 1 wins the Duelling Club trophy";WandPlayer.TWO->"Player 2 wins the Duelling Club trophy";null->"Three rounds complete • Match drawn"})
         val round=localDuel
         if(round==null||round.finished){
          if(round!=null&&!localMatchFinished)Text(when(round.winner){WandPlayer.ONE->"Player 1 wins this round";WandPlayer.TWO->"Player 2 wins this round";null->"Round ended without a winner"})
          val physicalPool=localDuelSpellPool()
          Button(enabled=!localMatchFinished,onClick={localPhysical=false;localDuel=LocalDuel.start(listOf("Lumos","Nox"),challengeNow())}){Text("Simulated round")}
          Button(enabled=!localMatchFinished&&wandReady&&secondReady&&physicalPool.isNotEmpty(),onClick={cancelCalibrationPractice();localPhysical=true;localDuel=LocalDuel.start(physicalPool,challengeNow())}){Text("Two-wand round")}
          if(wandReady&&secondReady&&physicalPool.isEmpty())Text("Cast at least one wand-native spell with each wand to start a no-import round.")
          Text("Targets are limited to spell names observed from both wand firmwares.")
          TextButton(onClick={duelingClubMatch=DuelingClubMatch();localDuel=null;localPhysical=false}){Text("New match / rematch")}
         }else{
          Text(if(now<round.readyAt)"WAIT" else "CAST!",style=MaterialTheme.typography.displayMedium,color=EmberGold)
          SpellIllustration(round.spell,Modifier.fillMaxWidth().height(124.dp),animate=false)
          Text(round.spell,style=MaterialTheme.typography.headlineMedium)
          Text("Incorrect casts may be retried. First correct cast wins.")
          if(now>=round.readyAt)Text("Seconds remaining: "+((round.deadline-now).coerceAtLeast(0)+999)/1000)
          if(!localPhysical){
           Button(enabled=WandPlayer.ONE !in round.eliminated,onClick={localCast(WandPlayer.ONE,round.spell)}){Text("Player 1 cast")}
           Button(enabled=WandPlayer.TWO !in round.eliminated,onClick={localCast(WandPlayer.TWO,round.spell)}){Text("Player 2 cast")}
          }
          TextButton(onClick={localDuel=round.copy(finished=true);duelingClubMatch=duelingClubMatch.recordRound(null)}){Text("Skip spell / void round")}
         }
         }
        }
       }
       if(showDuelRules)AlertDialog(onDismissRequest={showDuelRules=false},
        title={Text("How to play",fontFamily=ArcaneDisplay)},
        text={Text("Connect both phones to the same home Wi-Fi, then pair a wand on each phone. One player hosts and the other joins. The first correct cast wins the round; three wins take the duel, with up to five rounds.")},
        confirmButton={TextButton(onClick={showDuelRules=false}){Text("Got it")}})
      } else if(page=="Quick Draw") {
       var now by remember{mutableStateOf(challengeNow())}
       var difficulty by remember{mutableStateOf(4000L)}
       LaunchedEffect(quickDraw?.readyAt){while(true){now=challengeNow();updateQuick(quickDraw?.tick(now));delay(50)}}
       DisposableEffect(Unit){onDispose{quickDraw=null;quickPhysical=false}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.DUEL,"DUELLING CLUB","Quick Draw",height=184.dp)
         Text("Wait for CAST, then complete the requested spell before your rival.")
         val round=quickDraw
         if(round==null||round.result!=null){
          round?.result?.let{r->Text(r.outcome.name.replace('_',' '),style=MaterialTheme.typography.headlineLarge);r.reactionMs?.let{Text("Recognition time: $it ms")}}
          Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
           listOf("Easy" to 6000L,"Normal" to 4000L,"Hard" to 2500L).forEach{(label,ms)->FilterChip(selected=difficulty==ms,onClick={difficulty=ms},label={Text(label)})}
          }
          val wandPool=physicalSpellPool()
          if(wandReady&&wandPool.isEmpty())Text("Cast one wand-native spell to discover this wand's target list. No template import is needed.")
          Button(onClick={quickPhysical=false;quickDraw=QuickDraw.start(SpellCatalog.entries.map{it.name},challengeNow(),difficulty)}){Text("Simulated duel")}
          Button(enabled=wandReady&&wandPool.isNotEmpty(),onClick={cancelCalibrationPractice();quickPhysical=true;quickDraw=QuickDraw.start(wandPool,challengeNow(),difficulty)}){Text("Wand duel")}
         }else{
          Text(round.spell,style=MaterialTheme.typography.headlineLarge)
          Text(if(now<round.readyAt)"WAIT" else "CAST!",style=MaterialTheme.typography.displayMedium,color=if(now<round.readyAt)Color(0xFFD96577) else Color(0xFF72B8A4))
          if(now>=round.readyAt)LinearProgressIndicator(progress={(1f-(now-round.readyAt).toFloat()/round.opponentMs).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
          if(!quickPhysical)Button(onClick={quickCast(round.spell)}){Text("Cast spell")}
          TextButton(onClick={quickDraw=null;quickPhysical=false}){Text("Cancel duel")}
         }
        }
       }
      } else if(page=="Challenge") {
       var now by remember{mutableStateOf(challengeNow())}
       LaunchedEffect(challenge?.startedMs){while(true){now=challengeNow();recordChallenge(now);delay(200)}}
       DisposableEffect(Unit){onDispose{challenge=null;challengePhysical=false}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.DUEL,"SPELL TRIALS","Casting challenge",height=156.dp)
         Text("Ten targets • 60 seconds • session scores only")
         val current=challenge
         if(current==null||current.finished(now)){
          if(current!=null){Text("Result: ${current.correct} / ${current.targets.size}");Text("Attempted: ${current.index} • Best streak: ${current.bestStreak}")}
          val wandPool=physicalSpellPool()
          if(wandReady&&wandPool.isEmpty())Text("Cast one wand-native spell to discover this wand's target list. No template import is needed.")
          Button(onClick={challengePhysical=false;challengeRecorded=false;challenge=CastingChallenge.start(SpellCatalog.entries.map{it.name},challengeNow())}){Text("Start simulated challenge")}
          Button(enabled=wandReady&&wandPool.isNotEmpty(),onClick={cancelCalibrationPractice();challengePhysical=true;challengeRecorded=false;challenge=CastingChallenge.start(wandPool,challengeNow())}){Text("Start wand challenge")}
         }else{
          Text(if(challengePhysical)"Physical wand" else "Simulation")
          Text("Time remaining: "+((current.remaining(now)+999)/1000)+" s")
          LinearProgressIndicator(progress={current.remaining(now)/current.durationMs.toFloat()},modifier=Modifier.fillMaxWidth())
          Text("Target ${current.index+1}: ${current.target(now)}",style=MaterialTheme.typography.headlineSmall)
          Text("Correct: ${current.correct} • Streak: ${current.streak} • Best: ${current.bestStreak}")
          if(!challengePhysical)Button(onClick={submitChallenge(current.target(challengeNow()))}){Text("Simulate correct cast")}
          OutlinedButton(onClick={submitChallenge(null)}){Text("Skip / miss")}
          TextButton(onClick={challenge=null;challengePhysical=false}){Text("End challenge")}
         }
        }
       }
      } else if(page=="Practice Duel") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         PaintedTitle(PaintedScene.DUEL,"THE DUELLING CLUB","Practice duel",height=157.dp)
         Text("Simulated opponent • turn-based",color=MaterialTheme.colorScheme.secondary)
         Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
          DuelDifficulty.entries.forEach{d->FilterChip(selected=d==difficulty,onClick={difficulty=d},label={Text(d.name.lowercase().replaceFirstChar{it.uppercase()})})}
         }
         Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF35243F),ArcaneInk)),RoundedCornerShape(24.dp)).border(1.dp,ArcaneGold.copy(alpha=0.5f),RoundedCornerShape(24.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
           Text("YOU",color=ArcaneGold);Text("OPPONENT",color=Color(0xFFD96577))
          }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
           Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            Text(duelState.health.toString(),style=MaterialTheme.typography.headlineMedium,color=ArcaneGold)
            LinearProgressIndicator(progress={duelState.health.coerceIn(0,100)/100f},modifier=Modifier.fillMaxWidth(),color=ArcaneGold)
           }
           Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            Text(duelState.opponent.toString(),style=MaterialTheme.typography.headlineMedium,color=Color(0xFFD96577))
            LinearProgressIndicator(progress={duelState.opponent.coerceIn(0,100)/100f},modifier=Modifier.fillMaxWidth(),color=Color(0xFFD96577))
           }
          }
          Box(Modifier.fillMaxWidth().height(160.dp),contentAlignment=Alignment.Center){
           ArcaneSigil(Modifier.size(160.dp))
           Text(if(duelState.outcome==DuelOutcome.ACTIVE)"VS" else if(duelState.opponent<=0)"VICTORY" else "DUEL ENDED",fontFamily=ArcaneDisplay,color=ArcaneGold,style=MaterialTheme.typography.titleLarge)
          }
          Text("Turn ${duelState.turn} • ${duelState.outcome}",modifier=Modifier.align(Alignment.CenterHorizontally))
         }
         Text("Choose your spell",style=MaterialTheme.typography.titleLarge,fontFamily=ArcaneDisplay)
        }
        items(listOf("Incendio","Wingardium Leviosa","Protego")){name->
         OutlinedCard(onClick={duelState=duel.cast(name);if(duelState.opponent<=0)playEvent(MagicEvent.CELEBRATION)},enabled=duelState.outcome==DuelOutcome.ACTIVE,modifier=Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=Color(0xFF211B2D))){
          Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
           Text("✧",color=ArcaneGold,style=MaterialTheme.typography.headlineMedium)
           Spacer(Modifier.width(12.dp))
           Text(name,fontFamily=ArcaneDisplay,style=MaterialTheme.typography.titleLarge,color=ArcaneGold)
          }
         }
        }
        item{
         OutlinedButton(onClick={duelState=duel.cast(null);playEvent(MagicEvent.MISHAP)},enabled=duelState.outcome==DuelOutcome.ACTIVE,modifier=Modifier.fillMaxWidth()){Text("Miss cast")}
         Button(onClick={duel.reset();duelState=duel.state;playEvent(MagicEvent.DUEL_INTRO)},modifier=Modifier.fillMaxWidth()){Text("New duel")}
        }
       }
      } else if(page=="Spells") {
       var spellSearch by rememberSaveable { mutableStateOf("") }
       var showSearch by rememberSaveable { mutableStateOf(false) }
       var spellOrder by rememberSaveable { mutableStateOf("Level") }
       var advanced by rememberSaveable { mutableStateOf(false) }
       val galleryState = rememberLazyListState()
       val sortScope = rememberCoroutineScope()
       val masteryListState = rememberLazyListState()
       val progression = remember(progressRevision) { spellJourney() }
       val practiceControls: @Composable () -> Unit = {
        practiceTarget?.let { target ->
         Text(practiceStatus.ifBlank { "Practice with your wand" })
         Text("Physical target: $target")
         Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(onClick = { finishPractice(null) }) { Text("Record miss") }
          TextButton(onClick = { cancelCalibrationPractice() }) { Text("Cancel practice") }
         }
        }
       }
       if (activeSpell == null) {
        val orderedSpells = when(spellOrder){
         "A–Z" -> SpellCatalog.entries.sortedBy{it.name}
         "Z–A" -> SpellCatalog.entries.sortedByDescending{it.name}
         else -> progression.spells.mapNotNull{SpellCatalog.find(it.name)}
        }
        val visibleSpells = orderedSpells.filter {
         val query = spellSearch.trim()
         query.isEmpty() || it.name.contains(query, ignoreCase = true) ||
          it.category.contains(query, ignoreCase = true)
        }
        val columns = if (LocalDensity.current.fontScale >= 1.55f) 1 else 2
        LazyColumn(
         modifier = Modifier.weight(1f).fillMaxWidth(),
         state = if (showProgress) masteryListState else galleryState,
         verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
         item(key = "gallery-heading") {
          Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
           SpellbookMasthead(
            level = progression.level,
            showProgress = showProgress,
            showSearch = showSearch,
            onHome = { page = "Home" },
            onSearch = { showSearch = !showSearch; if (!showSearch) spellSearch = "" },
            onProgress = { showProgress = !showProgress }
           )
           if (showSearch && !showProgress) {
            OutlinedTextField(spellSearch, { spellSearch = it }, label = { Text("Find a spell") },
             singleLine = true, modifier = Modifier.fillMaxWidth())
           }
           if (showProgress) {
            EditionSurface {
             Row(Modifier.fillMaxWidth()){
              EditionStat("UNLOCKED",progression.unlockedCount.toString(),EmberGold,Modifier.weight(1f))
              EditionStat("MASTERED",progression.masteryCount.toString(),EmberGold,Modifier.weight(1f))
              EditionStat("LEVEL*",progression.level.toString(),LilacMist,Modifier.weight(1f))
             }
             Text("*Estimated level · ${progression.learningXp} XP",style=MaterialTheme.typography.bodySmall,color=LilacMist)
             progression.nextUnlocks.takeIf{it.isNotEmpty()}?.let {
              Text("Next reference unlock: "+it.joinToString{entry->entry.name},style=MaterialTheme.typography.bodySmall,color=LilacMist)
             }
             Text(progression.xpToNextLevel?.let { "$it XP to the next estimated level" }
              ?: "Local level cap reached",style=MaterialTheme.typography.bodySmall,color=LilacMist)
            }
           }
          }
         }
         if (practiceTarget != null) item(key = "active-practice") { Column { practiceControls() } }
         if (showProgress) {
          item(key="mastery-heading") {
           RitualHeading("SPELL MASTERY","Available to master","Counts use successful wand casts and the reference difficulty tiers.")
          }
          val pending = progression.pendingMastery
          if(pending.isEmpty()) item(key="mastery-empty") { Text("No unfinished unlocked spells.") }
          items(pending,key={"mastery:${it.name}"}) { task ->
           OutlinedCard(onClick={selectedSpell=task.name},modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=12.dp),
                horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
             Text(task.name,modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
             Text("${task.masteryCasts}/${task.goal}",style=MaterialTheme.typography.labelLarge,color=ArcaneGold,
              modifier=Modifier.semantics { contentDescription="${task.masteryCasts} of ${task.goal} successful casts" })
            }
           }
          }
         } else {
         if (visibleSpells.isEmpty()) item(key = "no-results") {
          Column(Modifier.padding(vertical=12.dp)){
           RitualHeading("SPELLBOOK","No spells match","Try a shorter name or clear your search.")
           OutlinedButton(onClick={spellSearch=""}){Text("Clear search")}
          }
         }
         items(visibleSpells.chunked(columns), key = { "row:${it.first().name}" }) { row ->
          BoxWithConstraints(Modifier.fillMaxWidth()) {
           val gap = 8.dp
           val cardWidth = (maxWidth - gap * (columns - 1)) / columns
           val footer = measureSpellGalleryFooter(row.map { it.name }, cardWidth)
           Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { spell ->
             val journey = progression.status(spell.name)
             SpellGalleryTile(spell.name, modifier=Modifier.weight(1f), onOpen={selectedSpell=spell.name},
              footer=footer, journey=journey)
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
           }
          }
         }
         item(key = "practice-tools") {
          Column {
           if (practiceTarget == null && practiceStatus.isNotBlank()) Text(practiceStatus)
           TextButton(onClick = { page = "Restore" }) { Text("More practice tools") }
           TextButton(onClick = { advanced = !advanced }) { Text(if (advanced) "Hide practice tools" else "Practice tools") }
          }
         }
         if (advanced || activeCheckpointBlocked || interruptedCalibration || calibrationSavePending) item(key = "checkpoint-tools") {
          Column {
       if(activeCheckpointBlocked){
        Text("Active checkpoint blocked")
        TextButton(onClick={cancelCalibrationPractice(true)}){Text("Discard blocked checkpoint")}
       }
       if(interruptedCalibration){
        Text("Interrupted calibration: "+(guidedCalibration?.target?:""))
        TextButton(enabled=wandReady,onClick={resumeInterruptedCalibration()}){Text("Resume calibration")}
        TextButton(onClick={cancelCalibrationPractice(true)}){Text("Discard interrupted calibration")}
       }
       if(calibrationHistoryStatus.isNotEmpty()) Text(calibrationHistoryStatus)
       if(calibrationSavePending){
        Text("Completed calibration awaiting save")
        TextButton(onClick={retryCalibrationSave()}){Text("Retry calibration save")}
       }
       OutlinedButton(onClick={calibrationExporter.launch("recaster-calibration.json")}){Text("Export calibration evidence")}
       if(calibrationExportStatus.isNotEmpty()) Text(calibrationExportStatus)

          }
         }
         }
        }
        if(!showProgress) {
         Row(Modifier.fillMaxWidth().padding(top=2.dp),horizontalArrangement=Arrangement.Center,
          verticalAlignment=Alignment.CenterVertically) {
          Text("Sort by",color=LilacMist,style=MaterialTheme.typography.labelSmall)
          listOf("A–Z","Z–A","Level").forEach{order->
           TextButton(onClick={spellOrder=order;sortScope.launch{galleryState.scrollToItem(0)}}) {
            Text(order,color=if(order==spellOrder)AtlasBlue else LilacMist,
             style=MaterialTheme.typography.labelSmall)
           }
          }
         }
        }
       } else {
        val entry = activeSpell
        val originalInfo = remember(entry.name, macroFingerprint) { macroStore.information(entry.name) }
        val journey = requireNotNull(progression.status(entry.name))
        val notes=remember(entry.name){SpellFieldNotes.find(entry.name)}
        key(entry.name) {
         val detailList = rememberLazyListState()
         var seenCast by remember { mutableLongStateOf(castVisualRevision) }
         val scope = rememberCoroutineScope()
         val movementIndex = SpellStudyChapter.MOVEMENT.ordinal
         LaunchedEffect(entry.name, resumeAtMovement) {
          if (resumeAtMovement) {
           detailList.scrollToItem(movementIndex)
           resumeAtMovement = false
          }
         }
         LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          state = detailList,
          verticalArrangement = Arrangement.spacedBy(12.dp)
         ) {
          item(key = "spell-hero") {
           SpellDetailHero(entry.name, originalInfo["pronunciation"]?.takeIf { it.isNotBlank() } ?: notes?.pronunciation,
            journey = journey, onBack = { selectedSpell = "" })
          }
          item(key = "spell-mastery") {
           SpellMastery(journey, onStudyMovement = {
            scope.launch {
             if (android.animation.ValueAnimator.areAnimatorsEnabled()) detailList.animateScrollToItem(movementIndex)
             else detailList.scrollToItem(movementIndex)
            }
           })
          }
          item(key = "spell-guide") {
           Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Movement study", style = MaterialTheme.typography.titleLarge, fontFamily = ArcaneDisplay, color = ArcaneGold)
            MovementGuidePanel(entry.name)
            SpellStudyCasting(
             unlocked = journey.unlocked,
             connected = wandReady,
             gripReady = badgeGrip == PrimaryGripBadge.HELD,
             awaitingResult = castVisualPending,
             armed = practiceTarget == entry.name,
             onConnect = {
              leaveLessonNavigation()
              spellToResumeFromDevices = entry.name
              atlasDeviceTab = AtlasDeviceTab.WAND
              page = "Devices"
             },
             onPractice = {
              cancelCalibrationPractice()
              capturedTrace = emptyList()
              capturedTarget = null
              recognitionDetail = "Awaiting cast"
              physicalPractice.arm(entry.name)
              practiceTarget = entry.name
              practiceStatus = "Cast the selected spell with your wand"
             }
            )
            practiceControls()
            if (practiceTarget == null && practiceStatus.isNotBlank()) Text(practiceStatus)
            if(wandReady) LiveLessonTrace(liveTrace, primaryMotion)
            Text("Overview", style = MaterialTheme.typography.titleLarge, fontFamily = ArcaneDisplay, color = ArcaneGold)
            Text(originalInfo["description"] ?: notes?.overview ?: entry.description)
            (originalInfo["notable_uses"] ?: notes?.notableUse)?.let { note ->
             Text("Notable uses",style=MaterialTheme.typography.titleMedium,color=ArcaneGold)
             Text(note)
            }
            notes?.originalDeviceUse?.let { detail ->
             Text("In the original Magic Caster Wand app",style=MaterialTheme.typography.titleMedium,color=ArcaneGold)
             Text(detail)
            }
            if(SpellFieldNotes.isCommunityDuelTagged(entry.name))
             Text("Marked for duelling in the community reference",style=MaterialTheme.typography.bodySmall)
           }
          }
          item(key = "spell-casting-help") {
           EditionSurface {
            RitualHeading("CASTING HELP", "Having trouble casting spells?",
             "Replay the first-cast lesson and learn Lumos. You can study the motion without a wand.")
            OutlinedButton(
             modifier=Modifier.fillMaxWidth(),
             onClick={
              leaveLessonNavigation()
              lessonOriginSpell=entry.name
              ceremonyStage=CeremonyStage.SHOP
              lessonResult=LessonResult.WAITING
              page="Tutorial"
             }
            ) { Text("Replay wand tutorial") }
           }
          }
          if (journey.unlocked) item(key = "spell-practice") {
           Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var spellTools by rememberSaveable { mutableStateOf(false) }
             TextButton(onClick={spellTools=!spellTools}){Text(if(spellTools)"Hide spell notes" else "Spell notes & source details")}
            if(spellTools){
             Text("Category: ${originalInfo["spell_type"]?:entry.category} • Reference level: ${originalInfo["required_level"]?:entry.referenceLevel}")
             originalInfo["incantation_name"]?.let{Text(it)}
             originalInfo["difficulty"]?.let{Text("Difficulty: "+it)}
             originalInfo["spell_active"]?.let{Text("Manifest availability: "+if(it=="true")"Active" else "Inactive")}
             originalInfo["compatible_devices"]?.takeIf{it!="[]"}?.let{Text("Documented devices: "+it)}
            }
           if(entry.name.equals("Colovaria",true)){
            Text("Choose your house")
            WizardHouse.entries.forEach{house->
             Row(verticalAlignment=Alignment.CenterVertically){
              RadioButton(selected=wizard.house==house,onClick={
               val updated=wizard.copy(house=house)
               if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved";MagicEvent.entries.firstOrNull{it.name=="HOUSE_"+house.name}?.let{playEvent(it)}}else wizardStatus="Save failed"
              })
              Text(house.name.lowercase().replaceFirstChar{it.uppercase()})
             }
            }
            Text(wizardStatus)
           }
           if(entry.name.equals("Expecto Patronum",true)){
            Text("Choose your Patronus")
            Row(verticalAlignment=Alignment.CenterVertically){
             RadioButton(selected=wizard.patronus.isBlank()||PatronusMedia.key(wizard.patronus)=="random",onClick={val updated=wizard.copy(patronus="Random");if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved"}else wizardStatus="Save failed"})
             Text("Random")
            }
            mediaStore.patronusNames().forEach{guardian->
             Row(verticalAlignment=Alignment.CenterVertically){
              RadioButton(selected=PatronusMedia.key(wizard.patronus)==PatronusMedia.key(guardian),onClick={
               val updated=wizard.copy(patronus=guardian)
               if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved"}else wizardStatus="Save failed"
              })
              Text(guardian.replaceFirstChar{it.uppercase()},Modifier.weight(1f))
              TextButton(onClick={closePayoff();showPayoff(mediaStore.patronusVideo(guardian)?.absolutePath)}){Text("Preview")}
             }
            }
            if(mediaStore.patronusNames().isEmpty())Text("No guardian videos imported")
            Text(wizardStatus)
           }
             Text(
              if(entry.name in importedNames)"Optional local motion matching is available for this spell."
              else "Wand-native spell recognition works without importing a template.",
              style=MaterialTheme.typography.bodySmall,
              color=MaterialTheme.colorScheme.secondary
             )
           val trace=remember(entry.name,importedNames,importStatus){references.records().firstOrNull{it.name==entry.name}?.let{GestureNormalization.normalize(GestureReferenceParser.parse(it.name,it.path).points)}}
           if(trace!=null){
             Text("Local matching template",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary)
            var demoSpeed by remember(entry.name){mutableStateOf(1f)}
            var demoRun by remember(entry.name){mutableStateOf(0)}
            var demoPlaying by remember(entry.name){mutableStateOf(false)}
            val demoProgress=remember(entry.name){androidx.compose.animation.core.Animatable(0f)}
            LaunchedEffect(trace,demoRun,demoPlaying,demoSpeed){
             if(demoPlaying){
              demoProgress.snapTo(0f)
              demoProgress.animateTo(1f,androidx.compose.animation.core.tween(durationMillis=(2400/demoSpeed).toInt(),easing=androidx.compose.animation.core.LinearEasing))
              demoPlaying=false
             }
            }
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(160.dp).background(Color(0xFF100D19))){
             val scale=minOf(size.width,size.height)*0.78f
             fun point(p:ReferencePoint)=androidx.compose.ui.geometry.Offset(size.width/2+p.x.toFloat()*scale,size.height/2+p.y.toFloat()*scale)
             trace.zipWithNext().forEach{(a,b)->drawLine(Color(0xFFE9C77B),point(a),point(b),strokeWidth=4.dp.toPx())}
             drawCircle(Color(0xFF72B8A4),radius=6.dp.toPx(),center=point(trace.first()))
             drawCircle(Color(0xFFD96577),radius=5.dp.toPx(),center=point(trace.last()))
             if(demoPlaying){
              val position=demoProgress.value*(trace.size-1)
              val index=position.toInt().coerceIn(0,trace.size-2)
              val fraction=(position-index).coerceIn(0f,1f)
              val a=point(trace[index]);val b=point(trace[index+1])
              val tip=a+(b-a)*fraction
              for(i in 0 until index)drawLine(Color(0xFFFFF0B0),point(trace[i]),point(trace[i+1]),strokeWidth=5.dp.toPx())
              drawLine(Color(0xFFFFF0B0),a,tip,strokeWidth=5.dp.toPx())
              drawCircle(Color(0xFFE9C77B).copy(alpha=0.25f),radius=13.dp.toPx(),center=tip)
              drawCircle(Color.White,radius=5.dp.toPx(),center=tip)
             }
             if(capturedTarget==entry.name)capturedTrace.zipWithNext().forEach{(a,b)->drawLine(Color(0xFF83CFFF),point(a),point(b),strokeWidth=2.dp.toPx())}
            }
            Text("Green: start • Red: finish • Blue: last captured gesture")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
             listOf(0.5f,1f,1.5f).forEach{speed->
              FilterChip(selected=demoSpeed==speed,onClick={demoSpeed=speed},label={Text("${speed}x")})
             }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
             Button(onClick={demoRun++;demoPlaying=true}){Text(if(demoPlaying)"Replay" else "Demonstrate")}
             if(demoPlaying)TextButton(onClick={demoPlaying=false}){Text("Stop")}
            }
            if(capturedTarget==entry.name)Text(recognitionDetail)
           }
           TextButton(onClick={spellTools=!spellTools}){Text(if(spellTools)"Hide optional tools" else "Optional tools")}
           if(spellTools){
           OutlinedButton(enabled=!referenceBusy,onClick={importTarget=entry.name;referencePicker.launch(arrayOf("image/svg+xml","text/xml","application/xml","application/octet-stream"))}){Text("Import gesture SVG")}
           if(entry.name in importedNames)TextButton(enabled=!referenceBusy,onClick={if(references.remove(entry.name)){reloadReferences();importStatus="Removed "+entry.name}}){Text("Remove local reference")}
           }
           val hasWandLightPattern=entry.effects.isNotEmpty()||macroStore.effect(entry.name,DeviceKind.WAND)!=null
           Text(if(hasWandLightPattern)"Light pattern available • hardware response unverified; haptics are not sent." else "No spell-specific light pattern is bundled.")
           OutlinedButton(enabled=hardwareEffects&&(hasWandLightPattern||(boxEffects&&macroStore.effect(entry.name,DeviceKind.BOX)!=null)),onClick={playHardware(entry.name);playCue(entry.name)}){Text("Play light pattern on wand")}
           var preview by remember { mutableStateOf(0) }
           var glowing by remember { mutableStateOf(false) }
           if(spellTools){
           OutlinedButton(enabled=!mediaBusy,onClick={mediaTarget=entry.name;mediaKind=SpellMediaKind.AUDIO;mediaPicker.launch(arrayOf("audio/*"))}){Text("Import spell audio")}
           OutlinedButton(enabled=!mediaBusy,onClick={mediaTarget=entry.name;mediaKind=SpellMediaKind.VIDEO;mediaPicker.launch(arrayOf("video/*"))}){Text("Import payoff video")}
           }
           if(spellTools){
            TextButton(onClick={if(mediaStore.files(entry.name,SpellMediaKind.AUDIO).isNotEmpty())playCue(entry.name) else mediaStatus="No local spell sound imported"}){Text("Play imported sound")}
            TextButton(onClick={closePayoff();showPayoff(mediaStore.files(entry.name,SpellMediaKind.VIDEO).firstOrNull()?.absolutePath);if(videoFile==null)mediaStatus="No local video"}){Text("Play imported video")}
           }
           if(spellTools)TextButton(enabled=!mediaBusy,onClick={mediaStore.clear(entry.name,SpellMediaKind.AUDIO);mediaStore.clear(entry.name,SpellMediaKind.VIDEO);mediaStatus="Local media removed"}){Text("Remove local media")}
           if(mediaStatus.isNotEmpty())Text(mediaStatus)
           val cue=SpellFeedback.cue(entry.name)
           val glow by animateFloatAsState(if(glowing) 1f else 0.15f,label="spell glow")
           LaunchedEffect(preview) {
            if(preview>0) { glowing=true; delay(cue.durationMs.toLong()); glowing=false }
           }
           Box(Modifier.size(44.dp).alpha(glow).background(Color(cue.color),CircleShape))
           OutlinedButton(onClick={playCue(entry.name);preview++}) { Text("Preview spell cue") }
           var stats by remember { mutableStateOf(training.stats(entry.name,PracticeSource.SIMULATED)) }
           val physical=remember(progressRevision,entry.name){training.stats(entry.name,PracticeSource.PHYSICAL)}
           Text("Wand practice: ${physical.successes} successes in ${physical.attempts} scored attempts")
           val calibration=remember(progressRevision,entry.name){PhysicalCalibrationSummary.read(training,entry.name)}
           val observedRate=calibration.observedSuccessRate
           Text(if(observedRate==null) "Physical success rate: no scored attempts" else "Physical success rate: ${kotlin.math.round(observedRate*100).toInt()}% • ${calibration.misses} misses")
            Text(when {
             entry.name !in importedNames -> "Local motion matching: optional template not installed. Any spell event sent by the wand is handled independently."
            !calibration.hasMinimumSamples() -> "Recognition readiness: preliminary evidence • ${calibration.attempts}/10 scored physical attempts"
            else -> "Recognition readiness: practice sample target reached • not an accuracy guarantee"
           })
           Text(when {
             entry.name !in importedNames -> "Next step: none required for wand-native casting. Add a local template only if you want ReCaster to match this motion."
            !calibration.hasMinimumSamples() -> "Next step: complete ${10-calibration.attempts} more scored wand attempts."
            calibration.misses > 0 -> "Next step: review missed casts and compare your trace with the reference before adjusting your technique."
            else -> "Next step: repeat practice at varied casting speeds to check consistency."
           })
           val history=remember(progressRevision,entry.name){calibrationHistory.read().filter{it.target==entry.name}}
           if(history.isNotEmpty()){
            Text("Completed calibration sessions: ${history.size}")
            val analytics=remember(history){CalibrationAnalytics(history.map{it.summary})}
            val weighted=analytics.total.observedSuccessRate
            val best=analytics.bestRate
            val delta=analytics.latestDelta
            Text("Historical scored attempts: ${analytics.total.attempts}")
            if(weighted!=null) Text("Historical success rate: ${kotlin.math.round(weighted*100).toInt()}%")
            if(best!=null) Text("Personal best session: ${kotlin.math.round(best*100).toInt()}%")
            if(delta!=null){
             val change=kotlin.math.round(delta*100).toInt()
             Text("Latest session change: ${if(change>0) "+" else ""}$change percentage points")
            }
            Text("Based on retained completed sessions; not a recognition accuracy guarantee.")
            val latest=history.last().summary
            Text("Latest saved session: ${latest.successes}/${latest.attempts} successful")
            if(history.size>=2){
             val previous=history[history.lastIndex-1].summary
             Text("Previous saved session: ${previous.successes}/${previous.attempts} successful")
            }
           }
           guidedCalibration?.takeIf{it.target==entry.name}?.let{session->
            if(session.state==CalibrationSessionState.COMPLETED) Text(calibrationHistoryStatus)
            val revision=progressRevision
            val summary=remember(session,revision){session.summary}
            Text("Guided calibration: ${summary.attempts}/${session.goal} • ${session.state.name.lowercase()}")
            Text("Successful: ${summary.successes} • Missed: ${summary.misses}")
            val rate=summary.observedSuccessRate
            Text(if(rate==null) "Session success rate: no scored attempts" else "Session success rate: ${kotlin.math.round(rate*100).toInt()}%")
            Text(session.recommendation)
            Text("Observed practice outcomes, not guaranteed recognition accuracy.")
            if(session.state==CalibrationSessionState.ACTIVE) TextButton(onClick={cancelCalibrationPractice()}){Text("Cancel calibration")}
           }
            if(entry.name in importedNames)OutlinedButton(enabled=!activeCheckpointBlocked&&!interruptedCalibration&&!calibrationSavePending&&wandReady&&!localPhysical&&!quickPhysical&&!challengePhysical,onClick={startGuidedCalibration(entry.name)}){Text("Calibrate local motion matching")}
            else Text("Optional local motion calibration needs a template; wand-native casting and practice do not.")
           Text("Simulator: ${stats.successes} successes in ${stats.attempts} attempts • no learning credit")
           Button(onClick={
            val simulator=VirtualWand({ event ->
             if(event is WandEvent.Spell) stats=training.record(entry.name,SpellMatch(event.name,1.0,true),PracticeSource.SIMULATED)
            },{}, {})
            simulator.connect(); simulator.cast(entry.name); simulator.disconnect()
           }) { Text("Simulate successful cast") }
           OutlinedButton(onClick={stats=training.record(entry.name,null,PracticeSource.SIMULATED);playEvent(MagicEvent.MISHAP)}) { Text("Simulate missed cast") }

           }
          }
         }
         castVisualResult?.takeIf{
          it.revision>seenCast&&it.outcome==CastVisualOutcome.MATCHED&&it.spell==entry.name&&
           !wifiDuel.underway&&videoFile==null&&roomPayoff==null&&builtInPayoffEvent==null
         }?.let{result->
          AtlasCard {
           Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
             Text("Excellent Cast!",fontFamily=ArcaneDisplay,style=MaterialTheme.typography.titleLarge,color=Ivory)
             Text("${entry.name} recognized",color=LilacMist,style=MaterialTheme.typography.labelMedium)
             castEffect?.takeIf{it.revision==result.revision}?.let{Text(it.label(),color=LilacMist,style=MaterialTheme.typography.bodySmall)}
            }
            TextButton(onClick={seenCast=result.revision}){Text("Dismiss")}
           }
          }
         }
        }
       }
      } else {
      var showDiagnostics by rememberSaveable { mutableStateOf(false) }
      val deviceScroll=rememberLazyListState()
      LaunchedEffect(atlasDeviceTab){deviceScroll.scrollToItem(0)}
      Column(Modifier.weight(1f)) {
       AtlasHeading("Muggle Devices","ABOUT COMPATIBLE DEVICES & SPELLS")
       AtlasDeviceTabs(atlasDeviceTab){atlasDeviceTab=it}
       LazyColumn(Modifier.weight(1f),state=deviceScroll,verticalArrangement=Arrangement.spacedBy(10.dp),
        contentPadding=PaddingValues(top=10.dp,bottom=4.dp)) {
       if(spellToResumeFromDevices.isNotBlank()) item(key="return-to-spell-movement") {
        OutlinedButton(onClick={returnToSpellMovement()},modifier=Modifier.fillMaxWidth()) {
         Text("Back to ${spellToResumeFromDevices} movement")
        }
       }
       if(devicesFromLesson) item(key="return-to-wand-lesson") {
        OutlinedButton(onClick={returnFromLessonDevices()},modifier=Modifier.fillMaxWidth()) { Text("Back to wand tutorial") }
       }
       when(atlasDeviceTab) {
        AtlasDeviceTab.LIGHTS -> item(key="lights") {
         Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
          AtlasProvider("Connect Philips Hue",
           if(hueHasPairing)"Bridge saved · choose or reconnect lights" else "Pair a Hue Bridge",
           hueLights.size) { page="Hue" }
          AtlasProvider("Find LIFX color bulbs","Discover and choose lights on your home Wi-Fi.",lifxBulbs.size) { page="LIFX" }
          AtlasCard {
           Text("Choose the lights that react to spells.",color=Ivory,style=MaterialTheme.typography.titleMedium)
           Text("Hue and LIFX can both be set up. Only one lighting system is armed at a time.",color=LilacMist)
          }
          RitualAction("Connect room lights","Optional Home Assistant setup.",onClick={page="Lighting"})
         }
        }
        AtlasDeviceTab.SPEAKERS -> item(key="speakers") {
         AtlasCard {
          Text("Bluetooth speakers",fontFamily=ArcaneDisplay,style=MaterialTheme.typography.titleLarge,color=Ivory)
          Text("Use your phone’s selected Bluetooth speaker for wand and spell audio.",color=LilacMist)
          AtlasPrimary("Connect Bluetooth speaker",onClick={openSpeakerSettings()},modifier=Modifier.fillMaxWidth())
         }
        }
        AtlasDeviceTab.TV -> item(key="tv") {
         AtlasCard {
          Text("TV casting",fontFamily=ArcaneDisplay,style=MaterialTheme.typography.titleLarge,color=Ivory)
          Text("Play Patronus, fire and storm scenes on a TV browser on the same home network.",color=LilacMist)
          AtlasPrimary("Open TV companion",onClick={page="TV"},modifier=Modifier.fillMaxWidth())
          TextButton(onClick={
           runCatching{startActivity(android.content.Intent(android.provider.Settings.ACTION_CAST_SETTINGS))}
            .onFailure{status="Open your phone’s screen mirroring settings, if supported"}
          }){Text("Open screen mirroring settings")}
         }
        }
        AtlasDeviceTab.WAND -> {
       item(key="wand") {
      WandSetupPanel {
       RitualHeading("WAND & PRESENTATION BOX",if(wandReady)"Your wand is connected" else "Add a Wand",
        if(wandReady)"Manage your wand and box below." else "Wake your wand and open the box before scanning.")
       Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        AtlasPrimary("Scan",onClick={requestWandScan()},modifier=Modifier.weight(1f))
        OutlinedButton(onClick={autoDiscoverPrimary=false;autoDiscoverBox=false;handler.removeCallbacks(discoveryTick);transport.stopScan()},
         modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(8.dp)) { Text("Stop") }
       }
       DiscoveryPresentation.permissionHelp(discoveryPermissionDenied,android.os.Build.VERSION.SDK_INT)?.let { help ->
        Text(help)
        TextButton(onClick={openDiscoveryPermissionSettings()}){Text("Open app permissions")}
       }
       if(discoveryBluetoothWaiting&&!discoveryPermissionDenied){
        if(discoveryBluetoothReady) Text("Bluetooth is on. Tap Scan to find your wand and box.")
        else{
         Text("Bluetooth is off or unavailable. Turn it on, then tap Scan.")
         TextButton(onClick={openDiscoveryBluetoothSettings()}){Text("Open Bluetooth settings")}
        }
       }else if(discoveryStatus.isNotBlank()) Text(discoveryStatus)
      }
      RitualAction("First Cast","Get to Lumos with live connection guidance.",onClick={openFirstCast()})
      EditionDivider("YOUR EQUIPMENT")
      Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
       DeviceSummary("Primary wand", wandReady, battery, status)
       DeviceSummary("Presentation box", boxStatus=="Live notifications enabled", boxBattery, boxStatus)
      }
      Spacer(Modifier.height(9.dp))
      RitualAction("Open the wand ceremony","Replay Ollivanders and cast your first Lumos.",onClick={page="Tutorial"})
      RitualHeading("DEVICE CONTROLS","Wand, box & diagnostics")
      if(showDiagnostics){
       Text("Wand notifications: "+if(wandReady)"enabled" else "not enabled")
       Text("Box notifications: "+if(boxStatus=="Live notifications enabled")"enabled" else "not enabled")
       Text("Native spells observed from primary wand: "+observedFirmwareSpellNames.joinToString().ifEmpty{"none"})
      }
      OutlinedButton(onClick={autoDiscoverPrimary=false;forgetConnection("primary");transport.disconnect();playerWands.remove(WandPlayer.ONE);applyWandColor(wandColor);wandStatus("Disconnected")},modifier=Modifier.fillMaxWidth()) { Text("Disconnect") }
      Row(verticalAlignment=Alignment.CenterVertically){
       Switch(checked=hardwareEffects,onCheckedChange={hardwareEffects=it;if(!it){transport.stopCastingGlow();secondTransport.stopCastingGlow();transport.interruptWelcome();secondTransport.interruptWelcome()}})
       Text("Enable experimental wand lighting")
      }
      Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=boxEffects,onCheckedChange={boxEffects=it});Text("Include experimental box lighting")}
      Text(effectStatus)
      OutlinedButton(onClick={effectStatus=if(transport.clearLights())"Clear lights queued" else "Wand unavailable"}){Text("Clear wand lights")}
      OutlinedButton(onClick={autoDiscoverBox=false;forgetConnection("box");boxTransport.disconnect();boxBattery=null;boxStatus="Box disconnected"},modifier=Modifier.fillMaxWidth()){Text("Disconnect box")}
      Text("Player 2: $secondStatus • Notifications: "+(if(secondReady)"enabled" else "not enabled")+" • Battery: "+(secondBattery?.let{"$it%"}?:"not available"))
      Text("Native spells observed from player 2: "+(observedSecondFirmwareSpellNames.joinToString().ifEmpty{"none"}))
      OutlinedButton(onClick={showDiagnostics=!showDiagnostics}){Text(if(showDiagnostics)"Hide diagnostics" else "Show diagnostics")}
      if(showDiagnostics){
      Text("Player 2 last spell: $secondSpell • Motion packets: $secondPackets")
      Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
       OutlinedButton(enabled=secondReady&&!secondMotion,onClick={if(secondTransport.startMotion()){resetSecond();secondMotion=true}}){Text("Start P2 motion")}
       OutlinedButton(onClick={if(secondTransport.stopMotion()){secondMotion=false;resetSecond()}}){Text("Stop P2 motion")}
      }
      }
      OutlinedButton(onClick={forgetConnection("secondary");secondReady=false;secondTransport.disconnect();secondMotion=false;resetSecond();playerWands.remove(WandPlayer.TWO);applyWandColor(wandColor);secondBattery=null;secondSpell="None";secondStatus="Disconnected"}){Text("Disconnect player 2")}
      if(showDiagnostics){
      Text("Motion diagnostics",style=MaterialTheme.typography.titleMedium)
      Text("Packets: $motionPackets • Samples: $motionSamples • Missing: $missingPackets")
      Text("Last recognized spell: $lastSpell")
      Text(recognitionDetail)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
       OutlinedButton(enabled=wandReady&&!primaryMotion,onClick={if(transport.startMotion()){resetMotion();primaryMotion=true;status="Motion start queued"}else status="Motion start unavailable"}){Text("Start motion")}
       OutlinedButton(onClick={if(transport.stopMotion()){resetMotion();primaryMotion=false;status="Motion stop queued"} else status="Motion stop unavailable"}){Text("Stop motion")}
      }
      }
      Text("Nearby Magic Caster devices",style=MaterialTheme.typography.titleMedium)
      if(devices.isEmpty()) Text("No matching devices discovered. Wake your wand or box and scan again.",
       style=MaterialTheme.typography.bodyMedium,color=LilacMist)
       }
       items(devices,key={it.address}) { device ->
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
         Text(device.name,style=MaterialTheme.typography.titleMedium)
         Text("${device.kind} • ${device.rssi} dBm")
         Button(onClick={if(device.kind==DeviceKind.BOX){autoDiscoverBox=false;transport.stopScan();boxBattery=null;rememberConnection("box",device);boxTransport.connect(device)}else if(playerWands.assign(WandPlayer.ONE,device)){autoDiscoverPrimary=false;wandReady=false;battery=null;resetMotion();rememberConnection("primary",device);applyWandColor(wandColor);transport.connect(device)}else status="Wand assigned to player 2"}) { Text(if(device.kind==DeviceKind.WAND)"Connect player 1" else "Connect box") }
         if(device.kind==DeviceKind.WAND)OutlinedButton(onClick={if(playerWands.assign(WandPlayer.TWO,device)){transport.stopScan();secondReady=false;secondMotion=false;resetSecond();secondBattery=null;secondSpell="None";rememberConnection("secondary",device);applyWandColor(wandColor);secondTransport.connect(device)}else secondStatus="Wand assigned to player 1"}){Text("Connect player 2")}
        } }
       }
       item { Text("No firmware changes.",style=MaterialTheme.typography.bodySmall) }
        }
       }
      }
      }
      }
      if(activeSpell == null) ArcaneDock(page) { destination ->
       leaveLessonNavigation()
       spellToResumeFromDevices = ""
       resumeAtMovement = false
       selectedSpell = ""
       page = destination
      }
      }
     }
     }
     }
    }
   }
  }
 }
 override fun onStart(){super.onStart();handler.removeCallbacks(closeBackgroundDuel);resumeDiscovery()}
 override fun onResume(){
  super.onResume()
  if(::transport.isInitialized && transport.hasPermissions()){
   if(discoveryPermissionDenied){
    discoveryPermissionDenied=false
    discoveryStatus="Permission granted. Tap Scan to find your wand and box."
   }
   discoveryBluetoothReady=transport.discoveryRadioReady()
   if(!discoveryBluetoothReady)markDiscoveryBluetoothBlocked()
  }else if(discoveryBluetoothWaiting){
   discoveryBluetoothReady=false
  }
 }
 override fun onStop(){
  stopTV("TV session closed when ReCaster left the foreground")
  stopLifx(true)
  if(hueEnabled||hueLights.isNotEmpty()||hueBusy||hueReadyToPair)hueStatus="Hue session ended. Reconnect when ready."
  stopHue(true)
  handler.removeCallbacks(closeBackgroundDuel)
  if(wifiDuel.view.phase==WifiPhase.WAITING && wifiDuel.view.invite.isNotBlank())
   handler.postDelayed(closeBackgroundDuel,45_000)
  else wifiDuel.close()
  handler.removeCallbacks(discoveryTick);if(::transport.isInitialized)transport.stopScan();handler.removeCallbacks(castTimeout);handler.removeCallbacks(secondTimeout);resetMotion();resetSecond();stopRoom();gatewayEnabled=false;stopMovement();closePayoff();mediaPlayer?.release();mediaPlayer=null;audio?.release();audio=null;super.onStop()}
 override fun onDestroy() { stopTV();stopHue(true);hueWorker.shutdownNow();stopLifx(true);lifxWorker.shutdownNow();handler.removeCallbacks(closeBackgroundDuel); wifiDuel.close(); handler.removeCallbacks(discoveryTick);handler.removeCallbacks(castTimeout); gatewayEnabled=false;gatewayToken="";gatewayWorker.shutdownNow();resetSecond();stopMovement();mediaWorker.shutdown(); mediaPlayer?.release();mediaPlayer=null; handler.removeCallbacks(flushCast); audio?.release(); audio=null; if(::transport.isInitialized) transport.close(); if(::boxTransport.isInitialized)boxTransport.close(); if(::secondTransport.isInitialized)secondTransport.close(); super.onDestroy() }
}
