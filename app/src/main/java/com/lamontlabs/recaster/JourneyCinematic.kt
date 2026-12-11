package com.lamontlabs.recaster

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay

internal enum class JourneyCinematic(val key:String, val title:String, val cue:String) {
    SORTING_HAT("sorting_hat_v1", "The Sorting Hat", "Choose your Hogwarts House"),
    OLLIVANDERS("ollivanders_v1", "Ollivanders", "Find a wand of your own"),
    PATRONUS("patronus_v1", "A light in the dark", "Discover your Patronus")
}

internal object JourneyCinematicPolicy {
    fun forStage(onboarding:Int):JourneyCinematic? = when(onboarding) {
        1 -> JourneyCinematic.SORTING_HAT
        2 -> JourneyCinematic.OLLIVANDERS
        else -> null
    }
    fun shouldPlay(scene:JourneyCinematic?, seen:Set<String>, animationsEnabled:Boolean):Boolean =
        animationsEnabled && scene!=null && scene.key !in seen
}

@Composable
internal fun JourneyCinematicDialog(scene:JourneyCinematic, onFinished:()->Unit) {
    val context=LocalContext.current
    val lifecycle=(context as? LifecycleOwner)?.lifecycle
    val done=rememberUpdatedState(onFinished)
    var ended by remember(scene){mutableStateOf(false)}
    fun finish(){
        if(!ended){ended=true;done.value()}
    }
    val video=remember(scene){VideoView(context).apply{
        // The only controls are native Compose nodes. The footage never takes taps or focus.
        isFocusable=false
        isFocusableInTouchMode=false
        importantForAccessibility=android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }}
    val resource = when(scene) {
        JourneyCinematic.SORTING_HAT -> R.raw.journey_sorting_hat
        JourneyCinematic.OLLIVANDERS -> R.raw.journey_ollivanders
        JourneyCinematic.PATRONUS -> R.raw.journey_patronus
    }
    DisposableEffect(video,lifecycle){
        val observer=LifecycleEventObserver{_, event->
            if(event==Lifecycle.Event.ON_STOP) finish()
        }
        lifecycle?.addObserver(observer)
        onDispose{
            lifecycle?.removeObserver(observer)
            video.setOnPreparedListener(null)
            video.setOnInfoListener(null)
            video.setOnCompletionListener(null)
            video.setOnErrorListener(null)
            video.stopPlayback()
        }
    }
    LaunchedEffect(video,resource){
        video.setOnPreparedListener { player ->
            player.isLooping=false
            player.setVolume(0f,0f)
            if(!ended) video.start()
        }
        video.setOnInfoListener { _,what,_ ->
            if(what==android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START)
                android.util.Log.d("JourneyCinematic","first_frame:"+scene.key)
            false
        }
        video.setOnCompletionListener { finish() }
        video.setOnErrorListener { _,_,_ -> finish();true }
        video.setVideoURI(Uri.parse("android.resource://${context.packageName}/$resource"))
        // Failed resources or an interrupted codec never trap a user before their choice.
        delay(9_000)
        finish()
    }
    Dialog(onDismissRequest={finish()},
        properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF070F21))) {
            AndroidView(factory={video},modifier=Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color(0xAA050915),.27f to Color.Transparent,.58f to Color.Transparent,
                1f to Color(0xEE050915))))
            Button(onClick={finish()},
                modifier=Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(14.dp).heightIn(min=48.dp),
                shape=RoundedCornerShape(18.dp),
                colors=ButtonDefaults.buttonColors(containerColor=Color(0xF3162742),contentColor=Color(0xFFF0F6FF))) {
                Text("Skip scene")
            }
            Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(start=24.dp,end=24.dp,bottom=28.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Text(scene.title,Modifier.semantics{heading()},fontFamily=ArcaneDisplay,fontSize=27.sp,
                    color=Color(0xFFF4F2F1),textAlign=TextAlign.Center)
                Spacer(Modifier.height(5.dp))
                Text(scene.cue,color=Color(0xFFE1EDFE),textAlign=TextAlign.Center)
            }
        }
    }
}
