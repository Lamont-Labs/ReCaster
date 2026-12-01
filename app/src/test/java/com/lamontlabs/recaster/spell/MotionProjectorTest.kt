package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.Sample
import org.junit.Assert.*
import org.junit.Test
class MotionProjectorTest {
 private fun rest()=List(100){Sample(0,0,0,0,0,2048)}
 @Test fun requiresCalibration(){assertFalse(MotionProjector().begin())}
 @Test fun stationary(){val p=MotionProjector();assertTrue(p.calibrate(rest()));assertTrue(p.begin());rest().forEach(p::accept);assertNull(p.finish())}
 @Test fun moving(){val p=MotionProjector();assertTrue(p.calibrate(rest()));assertTrue(p.begin());repeat(100){p.accept(Sample(0,0,1600,0,0,2048))};val path=p.finish();assertNotNull(path);assertTrue(kotlin.math.abs(path!!.last().x)>15)}
 @Test fun unstable(){assertFalse(MotionProjector().calibrate(List(100){Sample(10000,0,0,0,0,2048)}))}
 @Test fun clipped(){val p=MotionProjector();p.calibrate(rest());p.begin();p.accept(Sample(32767,0,0,0,0,2048));assertNull(p.finish())}
 @Test fun cancel(){val p=MotionProjector();p.calibrate(rest());p.begin();p.cancel();assertNull(p.finish());assertFalse(p.begin())}
 @Test fun qualityWaiting(){assertEquals(CalibrationQuality.WAITING,MotionProjector().quality(emptyList()))}
 @Test fun qualityReady(){assertEquals(CalibrationQuality.READY,MotionProjector().quality(List(44){Sample(0,0,0,0,0,2048)}))}
 @Test fun qualityMoving(){assertEquals(CalibrationQuality.MOVING,MotionProjector().quality(List(44){Sample(1000,0,0,0,0,2048)}))}
 @Test fun qualityAcceleration(){assertEquals(CalibrationQuality.ACCELERATION,MotionProjector().quality(List(44){Sample(0,0,0,0,0,0)}))}
 @Test fun qualityOrientation(){assertEquals(CalibrationQuality.ORIENTATION,MotionProjector().quality(List(44){Sample(0,0,0,0,2048,0)}))}
}
