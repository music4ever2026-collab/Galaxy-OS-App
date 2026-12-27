package de.galaxyos.decoder

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
internal fun LiveAudioWaterfall(history:LiveWaterfallHistory?,status:String){
    var showCurve by rememberSaveable{mutableStateOf(false)}
    Text(status,color=if(history!=null)Cyan else Muted,style=MaterialTheme.typography.bodySmall)
    if(history==null||history.rows.isEmpty()){
        EmptySignalPlot("Keine frischen FFT-Daten",260)
        return
    }
    val latest=history.rows.lastOrNull()?:return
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
    val image=remember(history){
        val width=256
        val height=LiveWaterfallHistory.capacity
        val pixels=IntArray(width*height){palette[0]}
        history.rows.asReversed().forEachIndexed{r,values->
            for(b in 0 until width)pixels[r*width+b]=if(values==null)0xFF202C40.toInt() else palette[values[b].toInt() and 255]
        }
        Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    val gaps=history.rows.count{it==null}
    val received=history.rows.size-gaps
    Image(image,contentDescription="Audio-Wasserfall aus $received echten Messzeilen, $gaps fehlende Zeilen, neueste oben",
        modifier=Modifier.fillMaxWidth().height(310.dp).border(1.dp,ScreenBlue),contentScale=ContentScale.FillBounds)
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
