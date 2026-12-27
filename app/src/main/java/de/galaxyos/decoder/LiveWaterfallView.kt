package de.galaxyos.decoder

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun LiveAudioWaterfall(history:LiveWaterfallHistory?,status:String,foreground:Boolean=true){
    // One bitmap per received network batch, not per animation frame.
    // The animation state is read inside the Canvas draw phase only.
    val previous=remember{arrayOfNulls<LiveWaterfallHistory>(1)}
    val shown=history
    SideEffect{previous[0]=history}
    var showCurve by rememberSaveable{mutableStateOf(false)}
    Text(status,color=if(history!=null)Cyan else Muted,style=MaterialTheme.typography.bodySmall)
    if(shown==null||shown.rows.isEmpty()){
        EmptySignalPlot("Keine frischen FFT-Daten",260)
        return
    }
    val latest=shown.rows.lastOrNull()?:return
    OutlinedButton(onClick={showCurve=!showCurve},modifier=Modifier.fillMaxWidth()){
        Text(if(showCurve)"Spektrumkurve ausblenden" else "Spektrumkurve anzeigen")
    }
    if(showCurve)Canvas(Modifier.fillMaxWidth().height(100.dp).background(Deep).border(1.dp,ScreenBlue)){
        for(i in 1..3){
            val y=i*size.height/4f
            drawLine(GridBlue,Offset(0f,y),Offset(size.width,y),strokeWidth=1f)
        }
        for(i in 1..3){
            val x=i*size.width/4f
            drawLine(GridBlue,Offset(x,0f),Offset(x,size.height),strokeWidth=1f)
        }
        fun point(i:Int)=Offset((i+.5f)*size.width/256f,
            size.height-(latest[i].toInt() and 255)*size.height/255f)
        for(i in 1 until latest.size)drawLine(Cyan,point(i-1),point(i),strokeWidth=1.5f)
    }
    val palette=remember{IntArray(256){waterfallColor(it)}}
    data class Frame(val image:ImageBitmap,val delta:Int)
    val frame=remember(shown){
        val width=256
        val capacity=LiveWaterfallHistory.capacity
        val old=previous[0]
        val gap=if(old!=null&&old.epoch==shown.epoch&&old.hz==shown.hz&&old.mode==shown.mode)
            shown.generation-old.generation else 0L
        val delta=if(gap in 1L..32L&&gap<=shown.rows.size)gap.toInt() else 0
        val height=capacity+delta
        val pixels=IntArray(width*height){palette[0]}
        val rows=if(delta>0&&old!=null)shown.rows.takeLast(delta).asReversed()+old.rows.asReversed()
            else shown.rows.asReversed()
        rows.take(height).forEachIndexed{r,values->
            for(b in 0 until width)pixels[r*width+b]=if(values==null)0xFF202C40.toInt() else palette[values[b].toInt() and 255]
        }
        Frame(Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888).asImageBitmap(),delta)
    }
    val scroll=remember { Animatable(0f) }
    LaunchedEffect(frame,foreground){
        if(!foreground||frame.delta==0)scroll.snapTo(0f)
        else{
            scroll.snapTo(frame.delta.toFloat())
            scroll.animateTo(0f,tween(durationMillis=300,easing=LinearEasing))
        }
    }
    val gaps=shown.rows.count{it==null}
    val received=shown.rows.size-gaps
    Canvas(Modifier.fillMaxWidth().height(310.dp).border(1.dp,ScreenBlue).semantics{
        contentDescription="Audio-Wasserfall aus $received echten Messzeilen, $gaps fehlende Zeilen"
    }){
        if(size.width>0f&&size.height>0f){
            val y=scroll.value.toInt().coerceIn(0,frame.delta)
            drawImage(frame.image,srcOffset=IntOffset(0,y),srcSize=IntSize(256,LiveWaterfallHistory.capacity),
                dstSize=IntSize(size.width.toInt().coerceAtLeast(1),size.height.toInt().coerceAtLeast(1)),
                filterQuality=FilterQuality.None)
        }
    }
    Text("$received echte Zeilen"+(if(gaps>0)" · $gaps Übertragungslücken (dunkelgrau)" else ""),color=Muted,style=MaterialTheme.typography.labelSmall)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        listOf("0","500","1000","1500","2000 Hz").forEach{Text(it,color=Muted,style=MaterialTheme.typography.labelSmall)}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Text("Schwach",color=ScreenBlue,style=MaterialTheme.typography.labelSmall)
        Text("Stärker",color=Color(0xFFFFE647),style=MaterialTheme.typography.labelSmall)
        Text("Stark",color=Color.White,style=MaterialTheme.typography.labelSmall)
    }
}
