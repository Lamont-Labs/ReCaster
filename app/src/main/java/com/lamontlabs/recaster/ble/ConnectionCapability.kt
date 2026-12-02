package com.lamontlabs.recaster.ble

internal object ConnectionCapability {
 const val MOTION_MTU=235
 fun supportsMotion(kind:DeviceKind,mtu:Int)=kind==DeviceKind.WAND&&mtu>=MOTION_MTU
 fun failure(writerAvailable:Boolean,writeWithoutResponse:Boolean):String? {
  if(!writerAvailable||!writeWithoutResponse)return "required command characteristic unavailable"
  return null
 }
}
