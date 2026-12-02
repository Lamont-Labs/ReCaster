package com.lamontlabs.recaster.ble

import org.junit.Test
import org.junit.Assert.*

class ConnectionCapabilityTest {
 @Test fun missingWriterRejected(){
  for(kind in listOf(DeviceKind.WAND,DeviceKind.BOX))
   assertNotNull(ConnectionCapability.failure(kind,false,false,247))
 }
 @Test fun unsupportedWriteModeRejected(){
  for(kind in listOf(DeviceKind.WAND,DeviceKind.BOX))
   assertNotNull(ConnectionCapability.failure(kind,true,false,247))
 }
 @Test fun wandMotionBoundary(){
  assertNotNull(ConnectionCapability.failure(DeviceKind.WAND,true,true,234))
  assertNull(ConnectionCapability.failure(DeviceKind.WAND,true,true,235))
  assertNull(ConnectionCapability.failure(DeviceKind.WAND,true,true,247))
 }
 @Test fun boxExemptFromMotionMtu(){
  for(mtu in listOf(23,64,234,235,247,517))
   assertNull(ConnectionCapability.failure(DeviceKind.BOX,true,true,mtu))
 }
}
