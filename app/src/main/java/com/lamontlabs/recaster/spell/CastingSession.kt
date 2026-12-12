package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.*

class CastingSession(private val matcher:DirectionalMatcher,private val onMatch:(SpellMatch)->Unit){
 var clock:()->Long={System.nanoTime()/1_000_000L}
 private var opened=0L
 private var expired=false
 private var earlyFirmware:WandEvent.Spell?=null
 // A timer is not a thumb lift. Cancel local inference and tracing, but
 // keep an explicit firmware result that already arrived during this hold.
 fun timeout(){
  if(!held||expired)return
  val firmware=earlyFirmware?.takeIf{!resolved&&!firmwareSeen&&clock()-opened>=500}
  val incomplete=!resolved&&!firmwareSeen&&firmware==null
  earlyFirmware=null;expired=true;resolved=true;touchCycle=true
  capturing=false;pending=null;validUnmatched=false
  projector.cancel();idle.clear()
  onLiveTrace(emptyList());onCalibration(CalibrationQuality.WAITING,0)
  if(firmware!=null)onMatch(SpellMatch(firmware.name,1.0,true))
  else if(incomplete)onInvalidCapture()
 }
 var onUnrecognized:()->Unit={}
 var onRecognitionReport:(RecognitionReport)->Unit={}
 var onCalibration:(CalibrationQuality,Int)->Unit={_,_->}
 var onLiveTrace:(List<ReferencePoint>)->Unit={}
 var onTrace:(List<ReferencePoint>)->Unit={}
 var onInvalidCapture:()->Unit={}
 private var validUnmatched=false
 private val projector=MotionProjector()
 private val idle=ArrayDeque<Sample>()
 private var held=false
 private var capturing=false
 private val sequence=MotionSequenceGate()
 private var firmwareSeen=false
 private var resolved=false
 private var touchCycle=false
 private var pending:DirectionalResult?=null
 // Call flush after the firmware notification grace period, or before the next cast.
 fun flush(){
  val result=pending;pending=null
  val miss=validUnmatched;validUnmatched=false
  if(result!=null&&!resolved){resolved=true;onMatch(SpellMatch(result.name,(1-result.distance).coerceIn(0.0,1.0),false))}
  else if(miss&&!resolved){resolved=true;onUnrecognized()}
 }
 fun reset(){onCalibration(CalibrationQuality.WAITING,0);onLiveTrace(emptyList());projector.cancel();idle.clear();held=false;expired=false;earlyFirmware=null;capturing=false;sequence.reset();firmwareSeen=false;resolved=false;touchCycle=false;pending=null;validUnmatched=false}
 fun accept(event:WandEvent){
  when(event){
   is WandEvent.Touch->{
    val next=event.mask==15
    if(expired){if(!next){expired=false;held=false};return}
    if(next&&!held){
     opened=clock();earlyFirmware=null
     flush();firmwareSeen=false;resolved=false;touchCycle=true
     val quality=projector.quality(idle.toList())
     capturing=projector.calibrate(idle.toList())&&projector.begin()
     onCalibration(if(capturing)CalibrationQuality.CAPTURING else quality,idle.size)
     idle.clear();onLiveTrace(emptyList())
    }
    if(!next&&held){
     if(clock()-opened<500){projector.cancel();capturing=false;held=false;resolved=true;earlyFirmware=null;idle.clear();onCalibration(CalibrationQuality.WAITING,0);return}
     earlyFirmware?.let{earlyFirmware=null;accept(it)}
     if(capturing&&!firmwareSeen){val trace=projector.finish();if(trace!=null)onTrace(trace.toList()) else onInvalidCapture();pending=trace?.let{val report=matcher.diagnose(it);onRecognitionReport(report);if(report.decision==RecognitionDecision.ACCEPTED)report.candidates.first() else null};validUnmatched=trace!=null&&pending==null}else {projector.cancel();if(!firmwareSeen)onInvalidCapture()}
     capturing=false;idle.clear();onCalibration(CalibrationQuality.WAITING,0)
    }
    held=next
   }
   is WandEvent.Motion->{
    val missing=sequence.accept(event.sequence)?:return
    if(missing>0){
     projector.cancel();capturing=false;idle.clear()
    }
    if(held){if(capturing){event.samples.forEach(projector::accept);onLiveTrace(projector.snapshot())}else onLiveTrace(emptyList())}
    else {event.samples.forEach{if(idle.size==100)idle.removeFirst();idle.addLast(it)};onCalibration(projector.quality(idle.toList()),idle.size)}
   }
   is WandEvent.Spell->{
    if(expired)return
    if(held&&clock()-opened<500){earlyFirmware=event;return}
    pending=null;validUnmatched=false
    if(!touchCycle||!resolved){
     resolved=true
     onMatch(SpellMatch(event.name,1.0,true))
    }
    firmwareSeen=true;projector.cancel();capturing=false
   }
   else->Unit
  }
 }
}
