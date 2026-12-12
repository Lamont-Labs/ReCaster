package com.lamontlabs.recaster.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.UUID

data class DiscoveredDevice(val address: String, val name: String, val kind: DeviceKind, val rssi: Int)
class AndroidBleTransport(context: Context, private val onDevice: (DiscoveredDevice)->Unit, private val onStatus: (String)->Unit, private val onBattery: (Int)->Unit, private val onEvent: (WandEvent)->Unit = {}): AutoCloseable {
 private val app = context.applicationContext
 private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
 private val handler = Handler(Looper.getMainLooper())
 private var scanning = false
 private var gatt: BluetoothGatt? = null
 private var reconnectDevice: DiscoveredDevice? = null
 private val reconnectTask=Runnable{reconnectDevice?.let{openConnection(it)}}
 private fun recoverConnection(){
  releaseConnection()
  handler.removeCallbacks(reconnectTask)
  if(reconnectDevice!=null){status("Disconnected; reconnecting");handler.postDelayed(reconnectTask,10000)}
 }
 private val wandService = UUID.fromString("57420001-587e-48a0-974c-544d6163c577")
 private val notifyUuid = UUID.fromString("57420003-587e-48a0-974c-544d6163c577")
 private val writeUuid = UUID.fromString("57420002-587e-48a0-974c-544d6163c577")
 private val cccd = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
 private var subscribed = false
 private var mtu=23
 private var streaming=false
 private val watchdog=MotionWatchdog()
 private val connectionTimeout=Runnable{status("Connection setup timed out");recoverConnection()}
 private val motionCheck=object:Runnable{
  override fun run(){
   if(!streaming)return
   when(watchdog.check(android.os.SystemClock.elapsedRealtime())){
    MotionRecovery.WAIT->Unit
    MotionRecovery.RESTART->{status("Motion interrupted; restarting stream");if(!enqueue(listOf(byteArrayOf(0x31),byteArrayOf(0x30,0,0x80.toByte())))){recoverConnection();return}}
    MotionRecovery.DISCONNECT->{status("Motion recovery exhausted");recoverConnection();return}
   }
   if(streaming)handler.postDelayed(this,500)
  }
 }
 fun startMotion():Boolean {
  check(Looper.myLooper()==Looper.getMainLooper())
  if(!ConnectionCapability.supportsMotion(kind,mtu) || streaming) return false
  streaming=enqueue(listOf(byteArrayOf(0x31),byteArrayOf(0x30,0,0x80.toByte())))
  if(streaming){watchdog.start(android.os.SystemClock.elapsedRealtime());handler.postDelayed(motionCheck,500)}
  return streaming
 }
 fun stopMotion():Boolean {
  check(Looper.myLooper()==Looper.getMainLooper())
  if(kind!=DeviceKind.WAND || !streaming) return false
  val accepted=enqueue(listOf(byteArrayOf(0x31)))
  if(accepted){streaming=false;watchdog.stop();handler.removeCallbacks(motionCheck)}
  return accepted
 }
 private val commands=CommandQueue()
 private val effectFrames=ArrayDeque<TimedEffectFrame>()
 private var effectWait=0L
 private var effectBatch=false
 private var effectActive=false
 var ambientColor:Int=0x003060
 private var welcomeActive=false
 private var colorPreviewActive=false
 fun previewAmbientColor():Boolean {
  if(kind!=DeviceKind.WAND||castingGlow||effectActive)return false
  val accepted=playEffect(CastingLighting.colorPreview(ambientColor))
  colorPreviewActive=accepted&&effectActive
  return accepted
 }
 fun playWelcome():Boolean {
  if(kind!=DeviceKind.WAND||castingGlow)return false
  val accepted=playEffect(ConnectionLighting.steps(ambientColor))
  welcomeActive=accepted&&effectActive
  return accepted
 }
 fun interruptWelcome(){
  if(!welcomeActive&&!colorPreviewActive)return
  cancelEffect()
  glowCleanup=enqueue(EffectEncoder.packets((0..3).map{EffectStep.Light(it,0,0,0,0)},mtu))
 }
 private var castingGlow=false
 private var glowCleanup=false
 private var glowPhase=0
 private val glowTick=object:Runnable{
  override fun run(){
   if(!castingGlow||!subscribed||kind!=DeviceKind.WAND)return
   var nextDelay=20L
   if(!commands.active&&!effectActive){
    val steps=CastingLighting.breathing(ambientColor,glowPhase)
    if(enqueue(EffectEncoder.packets(steps,mtu))){
     nextDelay=CastingLighting.phaseDelay(glowPhase)
     glowPhase=CastingLighting.nextPhase(glowPhase)
    }
   }
   if(castingGlow)handler.postDelayed(this,nextDelay)
  }
 }
 fun startCastingGlow(){
  interruptWelcome()
  if(kind!=DeviceKind.WAND||!subscribed||effectActive||castingGlow)return
  castingGlow=true;glowPhase=0;handler.post(glowTick)
 }
 fun stopCastingGlow(){
  if(!castingGlow)return
  castingGlow=false;handler.removeCallbacks(glowTick)
  glowCleanup=enqueue(EffectEncoder.packets((0..3).map{EffectStep.Light(it,0,0,0,0)},mtu))
 }
 private val advanceEffect=Runnable{sendEffectFrame()}
 private fun cancelEffect(){welcomeActive=false;colorPreviewActive=false;handler.removeCallbacks(advanceEffect);effectFrames.clear();effectActive=false;effectWait=0;effectBatch=false}
 private fun sendEffectFrame(){
  if(!effectActive)return
  if(commands.active){handler.postDelayed(advanceEffect,20);return}
  val frame=effectFrames.removeFirstOrNull()
  if(frame==null){cancelEffect();return}
  effectWait=frame.waitMs;effectBatch=true
  if(!enqueue(listOf(EffectEncoder.prefix(),frame.bytes))){cancelEffect();status("Effect queue unavailable")}
 }

 private var kind=DeviceKind.UNKNOWN
 private val writeTimeout=Runnable { status("BLE write timed out"); recoverConnection() }
 @SuppressLint("MissingPermission")
 private fun pump() {
  val g=gatt ?: return
  if(!subscribed) return
  val bytes=commands.next() ?: return
  try {
   val w=g.getService(wandService)?.getCharacteristic(writeUuid)
   val ok=if(w==null) false else if(Build.VERSION.SDK_INT>=33) g.writeCharacteristic(w,bytes,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)==BluetoothStatusCodes.SUCCESS
   else { w.writeType=BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE; w.value=bytes; g.writeCharacteristic(w) }
   if(ok) handler.postDelayed(writeTimeout,3000)
   else { status("BLE command rejected"); recoverConnection() }
  } catch(_: SecurityException) { recoverConnection() }
 }
 private fun enqueue(frames:List<ByteArray>):Boolean {
  val connection=gatt ?: return false
  if(!subscribed || !commands.offer(frames)) return false
  pump()
  return gatt===connection && subscribed
 }
 fun playEffect(steps:List<EffectStep>):Boolean {
  check(Looper.myLooper()==Looper.getMainLooper())
  if(kind==DeviceKind.UNKNOWN || steps.isEmpty() || steps.any{it is EffectStep.Buzz}) return false
  if(kind==DeviceKind.BOX && !BoxEffects.supports(steps))return false
  interruptWelcome()
  if(!subscribed||gatt==null||effectActive||(commands.active&&!glowCleanup))return false
  val frames=EffectEncoder.timedFrames(steps,mtu)
  glowCleanup=false;effectFrames.addAll(frames);effectActive=true;sendEffectFrame();return effectActive&&subscribed&&gatt!=null
 }
 fun clearLights():Boolean {
  check(Looper.myLooper()==Looper.getMainLooper())
  cancelEffect()
  return kind==DeviceKind.WAND && enqueue(listOf(EffectEncoder.clear()))
 }
 @SuppressLint("MissingPermission")
 private fun subscribe(g: BluetoothGatt) {
  if(g !== gatt) return
  try {
   val c=g.getService(wandService)?.getCharacteristic(notifyUuid)
   val d=c?.getDescriptor(cccd)
   if(c==null || d==null || !g.setCharacteristicNotification(c,true)) { status("Live notifications unavailable"); recoverConnection(); return }
   val ok=if(Build.VERSION.SDK_INT>=33) g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)==BluetoothStatusCodes.SUCCESS
   else { d.value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(d) }
   if(!ok) { status("Notification subscription could not start"); recoverConnection() }
  } catch(_: SecurityException) { recoverConnection() }
 }
 @SuppressLint("MissingPermission")
 private fun receive(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray) {
  if(c.uuid!=notifyUuid) return
  val event=WandProtocol.decode(value)
  handler.post {
   if(g!==gatt) return@post
   if(event==WandEvent.KeepAlive && !enqueue(listOf(byteArrayOf(1)))) status("Keepalive reply not queued")
   if(event is WandEvent.Motion)watchdog.packet(android.os.SystemClock.elapsedRealtime())
   onEvent(event)
  }
 }
 private val batteryService = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
 private val batteryLevel = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
 private fun status(s: String) { handler.post { onStatus(s) } }
 fun requiredPermissions(): Array<String> = if(Build.VERSION.SDK_INT >=31) arrayOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
 fun hasPermissions() = requiredPermissions().all { app.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED }
 /** Passive availability check. Callers must not treat this as a successful scan or connection. */
 @SuppressLint("MissingPermission")
 fun discoveryRadioReady():Boolean {
  if(!hasPermissions())return false
  return try { adapter?.bluetoothLeScanner!=null } catch(_:SecurityException){false}
 }
 private val stopTask = Runnable { stopScan() }
 private val scanCallback = object: ScanCallback() {
  @SuppressLint("MissingPermission")
  override fun onScanResult(callbackType: Int,result: ScanResult) {
   val name = result.scanRecord?.deviceName ?: result.device.name ?: return
   val kind = classifyDevice(name)
   if(kind != DeviceKind.UNKNOWN) handler.post { if(scanning) onDevice(DiscoveredDevice(result.device.address,name,kind,result.rssi)) }
  }
  override fun onScanFailed(errorCode: Int) { handler.post { scanning=false; status("Scan failed: $errorCode") } }
 }
 @SuppressLint("MissingPermission")
 fun startScan() {
  if(!hasPermissions()) { status("Bluetooth permissions required"); return }
  if(scanning) return
  try {
   val scanner = adapter?.bluetoothLeScanner
   if(scanner==null) { status("Bluetooth unavailable or disabled"); return }
   scanning=true
   scanner.startScan(scanCallback)
   handler.postDelayed(stopTask,15000)
   status("Scanning for wand and box")
  } catch(e: Exception) { scanning=false; status("Scan unavailable: ${e.javaClass.simpleName}") }
 }
 @SuppressLint("MissingPermission")
 fun stopScan() {
  handler.removeCallbacks(stopTask)
  if(!scanning) return
  scanning=false
  try { if(hasPermissions()) adapter?.bluetoothLeScanner?.stopScan(scanCallback) } catch(_: SecurityException) {}
  status("Scan stopped")
 }
 @SuppressLint("MissingPermission")
 private fun discover(g:BluetoothGatt) {
  if(g!==gatt) return
  try { if(!g.discoverServices()) {status("Service discovery could not start");recoverConnection()} } catch(_:SecurityException){recoverConnection()}
 }
 private val callback = object: BluetoothGattCallback() {
  override fun onMtuChanged(g:BluetoothGatt,value:Int,s:Int) {
   handler.post {
    if(g!==gatt) return@post
    mtu=if(s==BluetoothGatt.GATT_SUCCESS) value.coerceIn(23,517) else 23
    discover(g)
   }
  }
  override fun onCharacteristicWrite(g:BluetoothGatt,c:BluetoothGattCharacteristic,s:Int) {
   handler.post {
    if(g!==gatt || c.uuid!=writeUuid || !commands.active) return@post
    handler.removeCallbacks(writeTimeout)
    if(s!=BluetoothGatt.GATT_SUCCESS) { status("BLE write failed: $s"); recoverConnection() }
    else { commands.complete(); pump(); if(!commands.active)glowCleanup=false; if(effectActive&&effectBatch&&!commands.active){effectBatch=false;handler.postDelayed(advanceEffect,effectWait);effectWait=0} }
   }
  }
  @SuppressLint("MissingPermission")
  override fun onConnectionStateChange(g: BluetoothGatt,s: Int,newState: Int) {
   handler.post {
    if(g !== gatt) return@post
    if(s==BluetoothGatt.GATT_SUCCESS && newState==BluetoothProfile.STATE_CONNECTED) {
     status("Connected; discovering services")
     try { if(!g.requestMtu(247)) discover(g) } catch(_: SecurityException) { recoverConnection() }
    } else if(s!=BluetoothGatt.GATT_SUCCESS || newState==BluetoothProfile.STATE_DISCONNECTED) { recoverConnection(); status("Disconnected: $s") }
   }
  }
  @SuppressLint("MissingPermission")
  override fun onServicesDiscovered(g: BluetoothGatt,s: Int) {
   handler.post {
    if(g !== gatt) return@post
    if(s!=BluetoothGatt.GATT_SUCCESS) { status("Service discovery failed: $s"); recoverConnection(); return@post }
    val writer=g.getService(wandService)?.getCharacteristic(writeUuid)
    val failure=ConnectionCapability.failure(writer!=null,writer?.let{(it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0}?:false)
    if(failure!=null){
     status("Connection failed: $failure")
     recoverConnection();return@post
    }
    status("Discovered ${g.services.size} services")
    val c=g.getService(batteryService)?.getCharacteristic(batteryLevel)
    if(c!=null) try { if(!g.readCharacteristic(c)) subscribe(g) } catch(_: SecurityException) { recoverConnection() } else subscribe(g)
   }
  }
  private fun battery(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray,s: Int) {
   if(c.uuid==batteryLevel && s==BluetoothGatt.GATT_SUCCESS && value.isNotEmpty()) {
    val level=value[0].toInt() and 255
    if(level in 0..100) handler.post { if(g===gatt) onBattery(level) }
   }
  }
  @Deprecated("Legacy Android callback")
  override fun onCharacteristicRead(g: BluetoothGatt,c: BluetoothGattCharacteristic,s: Int) { if(Build.VERSION.SDK_INT<33) { battery(g,c,c.value ?: byteArrayOf(),s); handler.post { subscribe(g) } } }
  override fun onCharacteristicRead(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray,s: Int) { battery(g,c,value,s); handler.post { subscribe(g) } }
  override fun onDescriptorWrite(g: BluetoothGatt,d: BluetoothGattDescriptor,s: Int) { handler.post { if(g===gatt && d.uuid==cccd) { subscribed=s==BluetoothGatt.GATT_SUCCESS; if(subscribed){handler.removeCallbacks(connectionTimeout);status("Live notifications enabled");if(g===gatt&&subscribed&&kind==DeviceKind.WAND&&!ConnectionCapability.supportsMotion(kind,mtu))status("Motion unavailable: negotiated MTU $mtu below required ${ConnectionCapability.MOTION_MTU}")}else{status("Notification subscription failed: $s");recoverConnection()} } } }
  @Deprecated("Legacy Android callback")
  override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic) { if(Build.VERSION.SDK_INT<33) receive(g,c,c.value?.copyOf() ?: byteArrayOf()) }
  override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray) { receive(g,c,value) }
 }
 @SuppressLint("MissingPermission")
 fun connect(device: DiscoveredDevice) {
  if(!hasPermissions() || device.kind==DeviceKind.UNKNOWN || classifyDevice(device.name)!=device.kind) { status("Connection rejected"); return }
  stopScan(); disconnect(); reconnectDevice=device; openConnection(device)
 }
 @SuppressLint("MissingPermission")
 private fun openConnection(device:DiscoveredDevice){
  if(!hasPermissions()){recoverConnection();return}
  kind=device.kind
  try { gatt=adapter?.getRemoteDevice(device.address)?.connectGatt(app,false,callback,BluetoothDevice.TRANSPORT_LE); status(if(gatt==null) "Connection unavailable" else "Connecting to ${device.name}");if(gatt!=null)handler.postDelayed(connectionTimeout,20000) else recoverConnection() } catch(e: Exception) { status("Connection failed: ${e.javaClass.simpleName}");recoverConnection() }
 }
 @SuppressLint("MissingPermission")
 fun disconnect() { reconnectDevice=null;handler.removeCallbacks(reconnectTask);releaseConnection() }
 @SuppressLint("MissingPermission")
 private fun releaseConnection() { castingGlow=false;glowCleanup=false;handler.removeCallbacks(glowTick);val old=gatt; gatt=null; handler.removeCallbacks(connectionTimeout);handler.removeCallbacks(motionCheck);watchdog.stop(); subscribed=false; mtu=23; streaming=false; kind=DeviceKind.UNKNOWN; handler.removeCallbacks(writeTimeout); commands.clear(); cancelEffect(); try { old?.disconnect() } catch(_: SecurityException) {} finally { try { old?.close() } catch(_: SecurityException) {} };if(old!=null)status("Disconnected") }
 override fun close() { stopScan(); disconnect() }
}
