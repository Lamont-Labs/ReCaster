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
 private val wandService = UUID.fromString("57420001-587e-48a0-974c-544d6163c577")
 private val notifyUuid = UUID.fromString("57420003-587e-48a0-974c-544d6163c577")
 private val writeUuid = UUID.fromString("57420002-587e-48a0-974c-544d6163c577")
 private val cccd = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
 private var subscribed = false
 @SuppressLint("MissingPermission")
 private fun subscribe(g: BluetoothGatt) {
  if(g !== gatt) return
  try {
   val c=g.getService(wandService)?.getCharacteristic(notifyUuid)
   val d=c?.getDescriptor(cccd)
   if(c==null || d==null || !g.setCharacteristicNotification(c,true)) { status("Live notifications unavailable"); return }
   val ok=if(Build.VERSION.SDK_INT>=33) g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)==BluetoothStatusCodes.SUCCESS
   else { d.value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(d) }
   if(!ok) status("Notification subscription could not start")
  } catch(_: SecurityException) { disconnect() }
 }
 @SuppressLint("MissingPermission")
 private fun receive(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray) {
  if(c.uuid!=notifyUuid) return
  val event=WandProtocol.decode(value)
  handler.post {
   if(g!==gatt) return@post
   if(event==WandEvent.KeepAlive) {
    try {
     val w=g.getService(wandService)?.getCharacteristic(writeUuid)
     val reply=byteArrayOf(1)
     val ok=if(w==null) false else if(Build.VERSION.SDK_INT>=33) g.writeCharacteristic(w,reply,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)==BluetoothStatusCodes.SUCCESS
     else { w.writeType=BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE; w.value=reply; g.writeCharacteristic(w) }
     if(!ok) status("Keepalive reply could not start")
    } catch(_: SecurityException) { disconnect() }
   }
   onEvent(event)
  }
 }
 private val batteryService = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
 private val batteryLevel = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
 private fun status(s: String) { handler.post { onStatus(s) } }
 fun requiredPermissions(): Array<String> = if(Build.VERSION.SDK_INT >=31) arrayOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
 fun hasPermissions() = requiredPermissions().all { app.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED }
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
 private val callback = object: BluetoothGattCallback() {
  @SuppressLint("MissingPermission")
  override fun onConnectionStateChange(g: BluetoothGatt,s: Int,newState: Int) {
   handler.post {
    if(g !== gatt) return@post
    if(s==BluetoothGatt.GATT_SUCCESS && newState==BluetoothProfile.STATE_CONNECTED) {
     status("Connected; discovering services")
     try { if(!g.discoverServices()) status("Service discovery could not start") } catch(_: SecurityException) { disconnect() }
    } else if(s!=BluetoothGatt.GATT_SUCCESS || newState==BluetoothProfile.STATE_DISCONNECTED) { disconnect(); status("Disconnected: $s") }
   }
  }
  @SuppressLint("MissingPermission")
  override fun onServicesDiscovered(g: BluetoothGatt,s: Int) {
   handler.post {
    if(g !== gatt) return@post
    if(s!=BluetoothGatt.GATT_SUCCESS) { status("Service discovery failed: $s"); return@post }
    status("Discovered ${g.services.size} services")
    val c=g.getService(batteryService)?.getCharacteristic(batteryLevel)
    if(c!=null) try { if(!g.readCharacteristic(c)) subscribe(g) } catch(_: SecurityException) { disconnect() } else subscribe(g)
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
  override fun onDescriptorWrite(g: BluetoothGatt,d: BluetoothGattDescriptor,s: Int) { handler.post { if(g===gatt && d.uuid==cccd) { subscribed=s==BluetoothGatt.GATT_SUCCESS; status(if(subscribed) "Live notifications enabled" else "Notification subscription failed: $s") } } }
  @Deprecated("Legacy Android callback")
  override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic) { if(Build.VERSION.SDK_INT<33) receive(g,c,c.value?.copyOf() ?: byteArrayOf()) }
  override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray) { receive(g,c,value) }
 }
 @SuppressLint("MissingPermission")
 fun connect(device: DiscoveredDevice) {
  if(!hasPermissions() || device.kind==DeviceKind.UNKNOWN || classifyDevice(device.name)!=device.kind) { status("Connection rejected"); return }
  stopScan(); disconnect()
  try { gatt=adapter?.getRemoteDevice(device.address)?.connectGatt(app,false,callback,BluetoothDevice.TRANSPORT_LE); status(if(gatt==null) "Connection unavailable" else "Connecting to ${device.name}") } catch(e: Exception) { status("Connection failed: ${e.javaClass.simpleName}") }
 }
 @SuppressLint("MissingPermission")
 fun disconnect() { val old=gatt; gatt=null; subscribed=false; try { old?.disconnect() } catch(_: SecurityException) {} finally { try { old?.close() } catch(_: SecurityException) {} } }
 override fun close() { stopScan(); disconnect() }
}
