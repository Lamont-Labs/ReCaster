package com.lamontlabs.recaster.ble

import org.junit.Test
import org.junit.Assert.*

class ConnectionCapabilityTest {
 @Test fun missingWriterRejected(){
  assertNotNull(ConnectionCapability.failure(false,false))
  assertNotNull(ConnectionCapability.failure(false,true))
 }
 @Test fun unsupportedWriteModeRejected(){
  assertNotNull(ConnectionCapability.failure(true,false))
 }
 @Test fun wandMotionBoundary(){
  assertFalse(ConnectionCapability.supportsMotion(DeviceKind.WAND,234))
  assertTrue(ConnectionCapability.supportsMotion(DeviceKind.WAND,235))
  assertTrue(ConnectionCapability.supportsMotion(DeviceKind.WAND,247))
 }
 @Test fun boxDoesNotRequireOrEnableMotion(){
  for(mtu in listOf(23,64,234,235,247,517)){
   assertNull(ConnectionCapability.failure(true,true))
   assertFalse(ConnectionCapability.supportsMotion(DeviceKind.BOX,mtu))
  }
 }
 @Test fun reducedMtuPreservesConnectionButNotMotion(){
  for(mtu in listOf(23,64,234)){
   assertNull(ConnectionCapability.failure(true,true))
   assertFalse(ConnectionCapability.supportsMotion(DeviceKind.WAND,mtu))
  }
 }
}
