package de.galaxyos.decoder

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.*

/** Analog-style scale displayed in actual RSSI units, not an uncalibrated S-unit conversion. */
@Composable
internal fun AnalogSignalMeter(rssi: Float?, modifier: Modifier = Modifier, connected:Boolean = rssi!=null) {
    val valid = rssi?.takeIf { it.isFinite() && it >= 0f }
    // Animate the pointer only; the true measured level and accessibility label stay exact.
    // Read the animation state in Canvas's draw phase, not in composition.
    val needle = animateFloatAsState(
        targetValue = (valid ?: 0f).coerceIn(0f,100f),
        animationSpec = tween(durationMillis=240,easing=FastOutSlowInEasing),
        label = "Analog meter needle"
    )
    Canvas(modifier.fillMaxWidth().aspectRatio(2.05f).semantics {
        contentDescription = valid?.let { "Empfangspegel $it dBµV" } ?: if(connected)"Analoges Empfangsinstrument: kein gültiger Pegel" else "Analoges Empfangsinstrument: nicht verbunden"
    }) {
        val w = size.width; val h = size.height
        val corner = CornerRadius(w * .034f)
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF61758A), Color(0xFF10161E), Color(0xFF60758A))), cornerRadius = corner)
        val rim = w * .015f
        drawRoundRect(Color(0xFF111820), Offset(rim,rim), Size(w-rim*2,h-rim*2), CornerRadius(w*.024f))
        val faceInset = w * .032f
        val fw = w-faceInset*2; val fh = h-faceInset*2
        drawRoundRect(Brush.radialGradient(listOf(Color(0xFFFFFBE2),Color(0xFFE7D8AA),Color(0xFFBDAE83)),
            center=Offset(w*.48f,h*.38f),radius=w*.72f), Offset(faceInset,faceInset),Size(fw,fh),CornerRadius(w*.014f))

        val center = Offset(w*.5f,h*.86f)
        val radius = min(w*.428f,h*.80f)
        val darkInk = Color(0xFF302A1E)
        val red = Color(0xFFB62818)
        fun pos(angle: Float, r: Float): Offset {
            val a = angle * PI/180.0
            return Offset(center.x+(cos(a)*r).toFloat(),center.y+(sin(a)*r).toFloat())
        }
        val start = 205f; val sweep = 130f
        val outer = Rect(center.x-radius,center.y-radius,center.x+radius,center.y+radius)
        drawArc(darkInk,start,sweep,false,outer.topLeft,outer.size,style=Stroke(w*.0035f))
        drawArc(red,start+sweep*.8f,sweep*.2f,false,outer.topLeft,outer.size,style=Stroke(w*.011f))
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign=Paint.Align.CENTER; typeface=Typeface.create("sans-serif-condensed",Typeface.BOLD) }
        for (i in 0..50) {
            val a=start+sweep*i/50f
            val large=i%10==0
            val mid=i%5==0
            val len=radius*(if(large).15f else if(mid).10f else .05f)
            drawLine(if(i>=40)red else darkInk,pos(a,radius),pos(a,radius-len),strokeWidth=w*(if(large).004f else .0018f))
            if(large) {
                val pt=pos(a,radius*.73f)
                paint.color=if(i>=40)0xffa52519.toInt() else 0xff302a1e.toInt()
                paint.textSize=w*.041f
                drawContext.canvas.nativeCanvas.drawText((i*2).toString(),pt.x,pt.y+paint.textSize*.31f,paint)
            }
        }
        paint.color=0xff4b4133.toInt();paint.textSize=w*.044f
        drawContext.canvas.nativeCanvas.drawText("SIGNAL METER",center.x,h*.53f,paint)
        paint.typeface=Typeface.create("sans-serif-condensed",Typeface.NORMAL);paint.textSize=w*.032f
        drawContext.canvas.nativeCanvas.drawText("dBµV",center.x,h*.64f,paint)
        val angle=start+sweep*((if(valid==null)0f else needle.value).coerceIn(0f,100f)/100f)
        val tip=pos(angle,radius*.94f)
        val shadow=Offset(w*.004f,h*.009f)
        drawLine(Color.Black.copy(alpha=.28f),center+shadow,tip+shadow,strokeWidth=w*.012f,cap=StrokeCap.Round)
        drawLine(Color(0xFF2B2923),center,tip,strokeWidth=w*.006f,cap=StrokeCap.Round)
        drawLine(Color(0xFFC94323),pos(angle,radius*.73f),tip,strokeWidth=w*.004f)
        drawCircle(Color(0xFF454241),w*.039f,center)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB3B0A3),Color(0xFF333839)),center=center-Offset(w*.011f,w*.011f),radius=w*.04f),
            w*.029f,center)
        drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha=.20f),Color.Transparent,Color.Transparent)),
            Offset(faceInset,faceInset),Size(fw,fh),CornerRadius(w*.014f))
    }
    Text(valid?.let { "$it dBµV" } ?: if(connected)"LIVE · Kein gültiger Pegel" else "OFFLINE · Zeiger in Ruheposition",color=Muted,style=MaterialTheme.typography.labelMedium)
}

private val digitRows = mapOf(
    '0' to listOf("01110","10001","10011","10101","11001","10001","01110"),
    '1' to listOf("00100","01100","00100","00100","00100","00100","01110"),
    '2' to listOf("01110","10001","00001","00010","00100","01000","11111"),
    '3' to listOf("11110","00001","00001","01110","00001","00001","11110"),
    '4' to listOf("00010","00110","01010","10010","11111","00010","00010"),
    '5' to listOf("11111","10000","10000","11110","00001","00001","11110"),
    '6' to listOf("01110","10000","10000","11110","10001","10001","01110"),
    '7' to listOf("11111","00001","00010","00100","01000","01000","01000"),
    '8' to listOf("01110","10001","10001","01110","10001","10001","01110"),
    '9' to listOf("01110","10001","10001","01111","00001","00001","01110"),
    '.' to listOf("00000","00000","00000","00000","00000","00000","00100"),
    '-' to listOf("00000","00000","00000","11111","00000","00000","00000")
)
@Composable
internal fun LcdFrequency(value: String?, unit: String?, modifier: Modifier = Modifier) {
    val digits = value?.takeIf { it.length in 1..10 && it.all(digitRows::containsKey) } ?: "---.---"
    Box(modifier.fillMaxWidth().background(Deep).border(1.dp,ScreenBlue).padding(12.dp)) {
        Column {
            Canvas(Modifier.fillMaxWidth().height(80.dp).semantics {
                contentDescription = if (value == null) "Frequenz unbekannt" else "$digits ${unit.orEmpty()}"
            }) {
                val pitch = min(size.width/(digits.length*6f+1),size.height/8f)
                val width=digits.length*6*pitch-pitch
                val left=(size.width-width)/2;val top=(size.height-7*pitch)/2
                digits.forEachIndexed { i,ch ->
                    digitRows.getValue(ch).forEachIndexed { y,row ->
                        row.forEachIndexed { x,bit ->
                            val point=Offset(left+(i*6+x+.5f)*pitch,top+(y+.5f)*pitch)
                            if(bit=='1') drawCircle(Color(0xFF197CFF).copy(alpha=.31f),pitch*.50f,point)
                            drawCircle(if(bit=='1') Color(0xFF48BDFF) else Color(0xFF0B2547),pitch*.34f,point)
                        }
                    }
                }
            }
            Text(unit ?: "kHz / MHz",color=ScreenBlue,modifier=Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
        }
    }
}
