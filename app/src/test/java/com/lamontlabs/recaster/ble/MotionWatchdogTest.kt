package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class MotionWatchdogTest{
 @Test fun idle(){assertEquals(MotionRecovery.WAIT,MotionWatchdog().check(99999))}
 @Test fun bounded(){val w=MotionWatchdog();w.start(0);assertEquals(MotionRecovery.WAIT,w.check(2999));assertEquals(MotionRecovery.RESTART,w.check(3000));assertEquals(MotionRecovery.RESTART,w.check(6000));assertEquals(MotionRecovery.DISCONNECT,w.check(9000))}
 @Test fun recovered(){val w=MotionWatchdog();w.start(0);w.check(3000);w.packet(4000);assertEquals(MotionRecovery.WAIT,w.check(6999));assertEquals(MotionRecovery.RESTART,w.check(7000));assertEquals(MotionRecovery.RESTART,w.check(10000))}
 @Test fun stopped(){val w=MotionWatchdog();w.start(0);w.stop();assertEquals(MotionRecovery.WAIT,w.check(99999))}
}
