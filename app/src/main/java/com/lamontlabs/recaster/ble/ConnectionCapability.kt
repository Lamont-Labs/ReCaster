package com.lamontlabs.recaster.ble

internal object ConnectionCapability {
 const val MOTION_MTU=235
 fun failure(kind:DeviceKind,writerAvailable:Boolean,writeWithoutResponse:Boolean,mtu:Int):String? {
  if(!writerAvailable||!writeWithoutResponse)return "required command characteristic unavailable"
  if(kind==DeviceKind.WAND&&mtu<MOTION_MTU)return "motion MTU $mtu below required $MOTION_MTU"
  return null
 }
}
