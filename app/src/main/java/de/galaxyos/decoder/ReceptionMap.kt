package de.galaxyos.decoder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.math.*

data class GeoPoint(val latitude:Double,val longitude:Double) {
    init { require(latitude.isFinite()&&longitude.isFinite()&&latitude in -90.0..90.0&&longitude in -180.0..180.0) }
}
data class HeardStation(val identifier:String,val location:GeoPoint?,val locationSource:String?) {
    // A callsign alone is not a verified transmitter position.
    val located get() = location?.takeIf{!locationSource.isNullOrBlank()}
}
internal fun distanceKm(a:GeoPoint,b:GeoPoint):Double{
    val lat1=Math.toRadians(a.latitude);val lat2=Math.toRadians(b.latitude)
    val dLat=lat2-lat1;val dLon=Math.toRadians(b.longitude-a.longitude)
    val hav=sin(dLat/2).pow(2)+cos(lat1)*cos(lat2)*sin(dLon/2).pow(2)
    return 6371.0088*2*asin(sqrt(hav.coerceIn(0.0,1.0)))
}
private fun vector(p:GeoPoint):DoubleArray {
    val lat=Math.toRadians(p.latitude);val lon=Math.toRadians(p.longitude)
    return doubleArrayOf(cos(lat)*cos(lon),cos(lat)*sin(lon),sin(lat))
}
/** Great-circle points; never join across the antimeridian. */
internal fun greatCircle(a:GeoPoint,b:GeoPoint):List<List<GeoPoint>> {
    val u=vector(a);val v=vector(b)
    val angle=acos((u[0]*v[0]+u[1]*v[1]+u[2]*v[2]).coerceIn(-1.0,1.0))
    val denom=sin(angle)
    if(abs(denom)<1e-10)return emptyList()
    val points=(0..64).map{i->
        if(i==0)a else if(i==64)b else {
            val t=i/64.0;val m=sin((1-t)*angle)/denom;val n=sin(t*angle)/denom
            val x=m*u[0]+n*v[0];val y=m*u[1]+n*v[1];val z=m*u[2]+n*v[2]
            GeoPoint(Math.toDegrees(atan2(z,hypot(x,y))),Math.toDegrees(atan2(y,x)))
        }
    }
    val result=mutableListOf<List<GeoPoint>>()
    var current=mutableListOf(points.first())
    for((p,q) in points.zipWithNext()){
        if(abs(q.longitude-p.longitude)>180.0){
            val edge=if(p.longitude>q.longitude)180.0 else -180.0
            val adjusted=q.longitude+if(edge>0)360.0 else -360.0
            val delta=adjusted-p.longitude
            val ratio=if(abs(delta)<1e-12)0.0 else ((edge-p.longitude)/delta).coerceIn(0.0,1.0)
            val lat=p.latitude+(q.latitude-p.latitude)*ratio
            current.add(GeoPoint(lat,edge));result.add(current)
            current=mutableListOf(GeoPoint(lat,-edge),q)
        }else current.add(q)
    }
    result.add(current)
    return result
}

private data class Viewport(val west:Double,val east:Double,val south:Double,val north:Double){
    fun contains(p:GeoPoint)=p.latitude in south..north&&p.longitude in west..east
    fun project(p:GeoPoint)=((p.longitude-west)/(east-west)).toFloat() to ((north-p.latitude)/(north-south)).toFloat()
}

@Composable
internal fun MapPanel(europe:Boolean,onEurope:(Boolean)->Unit,own:GeoPoint?=null,stations:List<HeardStation> = emptyList(),qth:String="",onQth:()->Unit={}){
    val context=LocalContext.current
    var land by remember{mutableStateOf<List<List<GeoPoint>>>(emptyList())}
    var mapError by remember{mutableStateOf(false)}
    LaunchedEffect(Unit){
        try {
            land=withContext(Dispatchers.IO){
                val json=JSONArray(context.assets.open("natural_earth_land_tenths.json").bufferedReader().use{it.readText()})
                List(json.length()){i->
                    val ring=json.getJSONArray(i)
                    List(ring.length()){j->val pt=ring.getJSONArray(j);GeoPoint(pt.getDouble(1)/10,pt.getDouble(0)/10)}
                }
            }
        }catch(e:CancellationException){throw e}
        catch(_:Exception){mapError=true}
    }
    val viewport=if(europe)Viewport(-35.0,65.0,25.0,75.0) else Viewport(-180.0,180.0,-90.0,90.0)
    val boundedStations=stations.take(250)
    val paths=remember(own,boundedStations){
        if(own==null)emptyList() else boundedStations.mapNotNull{it.located}.flatMap{greatCircle(own,it)}
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item {
            CockpitCard("Empfangskarte") {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilterChip(selected=!europe,onClick={onEurope(false)},label={Text("Welt")})
                    FilterChip(selected=europe,onClick={onEurope(true)},label={Text("Europa")})
                }
                OutlinedButton(onClick=onQth,modifier=Modifier.fillMaxWidth()){Text("QTH "+qth.ifBlank{"setzen"})}
                Canvas(Modifier.fillMaxWidth().aspectRatio(1.7f).border(1.dp,ScreenBlue)){
                    drawRect(Deep)
                    fun point(p:GeoPoint):Offset{val(x,y)=viewport.project(p);return Offset(x*size.width,y*size.height)}
                    clipRect {
                        land.forEach{ring->
                            if(ring.size>=4){
                                val path=Path();val first=point(ring.first());path.moveTo(first.x,first.y)
                                ring.drop(1).forEach{val q=point(it);path.lineTo(q.x,q.y)}
                                path.close();drawPath(path,Color(0xFF243E58));drawPath(path,Color(0xFF557C9A),style=Stroke(.7f))
                            }
                        }
                        for(i in 1..4){
                            val x=size.width*i/5;val y=size.height*i/5
                            drawLine(GridBlue.copy(alpha=.45f),Offset(x,0f),Offset(x,size.height))
                            drawLine(GridBlue.copy(alpha=.45f),Offset(0f,y),Offset(size.width,y))
                        }
                        paths.forEach{line->line.zipWithNext().forEach{(a,b)->drawLine(Color(0xFFF9CF65),point(a),point(b),2.dp.toPx())}}
                        boundedStations.mapNotNull{it.located}.filter{viewport.contains(it)}.forEach{
                            drawCircle(ScreenBlue,4.dp.toPx(),point(it))
                        }
                        if(own!=null&&viewport.contains(own))drawCircle(Color(0xFF49DB94),5.dp.toPx(),point(own))
                    }
                }
                Text("Made with Natural Earth · Offline-Küstenkarte",color=Muted,style=MaterialTheme.typography.labelSmall)
                if(mapError)Text("Kartenasset konnte nicht geladen werden.",color=Muted)
                Text("Grün: eigener QTH · Blau: empfangene Station · Gelb: Luftlinienweg",color=Muted)
                if(own==null)Text("QTH noch nicht gesetzt. Keine Entfernung berechnet.",color=Muted)
            }
        }
        item {
            CockpitCard("Gehörte / dekodierte Stationen · ${stations.size}") {
                if(stations.isEmpty())Text("Noch keine bestätigten Empfänge.",color=Muted)
                boundedStations.forEach{station->
                    val site=station.located
                    Text(station.identifier,color=Cyan)
                    Text(if(own!=null&&site!=null)"Luftlinie ≈ ${distanceKm(own,site).roundToInt()} km"
                    else "Standort / Entfernung unbekannt",color=Muted)
                    if(site!=null)Text(station.locationSource.orEmpty(),style=MaterialTheme.typography.labelSmall,color=Muted)
                    HorizontalDivider(color=GridBlue)
                }
                if(stations.size>250)Text("Anzeige auf 250 Stationen begrenzt",color=Muted)
            }
        }
    }
}
