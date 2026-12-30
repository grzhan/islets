package dev.goldpulse

import android.content.Context
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File
import java.time.*
import kotlinx.coroutines.*
import org.json.JSONObject
import kotlin.math.*

internal val zones=listOf("本地" to ZoneId.systemDefault(),"东京" to ZoneId.of("Asia/Tokyo"),
    "伦敦" to ZoneId.of("Europe/London"),"纽约" to ZoneId.of("America/New_York"),
    "旧金山" to ZoneId.of("America/Los_Angeles"),"悉尼" to ZoneId.of("Australia/Sydney"),
    "巴黎" to ZoneId.of("Europe/Paris"),"北京" to shanghai)
internal val lengths=listOf(5,15,25,45)
internal fun weatherName(code:Int)=when(code){
    0->"晴";1->"晴间多云";2->"多云";3->"阴";45,48->"有雾"; in 51..57->"毛毛雨"
    61->"小雨";63->"中雨";65->"大雨";66,67->"冻雨";in 71..77,85,86->"降雪"
    in 80..82->"阵雨"; in 95..99->"雷雨";else->"天气未知"
}
internal data class Outlook(val date:LocalDate,val low:Int,val high:Int,val code:Int)
// Meteorological bearings describe where the wind comes FROM. The
// bottle's blue north marker points down its local -Z axis. +X is east.
internal data class SurfaceWind(val from:Float,val speed:Float){
    val bearing get()=90f-from
    val label get()=if(speed<.3f)"静风" else
        listOf("北","东北","东","东南","南","西南","西","西北")[((from+22.5f)/45f).toInt()%8]+"风"
}
internal fun surfaceWind(current:JSONObject):SurfaceWind? {
    val from=current.optDouble("wind_direction_10m",Double.NaN)
    val ms=current.optDouble("wind_speed_10m",Double.NaN)
    if(from !in 0.0..360.0 || ms !in 0.0..160.0)return null
    return SurfaceWind((from%360).toFloat(),ms.toFloat())
}
internal data class Weather(val city:Int,val at:Long,val temp:Int,val feels:Int,val code:Int,
    val day:Boolean,val humidity:Int,val days:List<Outlook>,val wind:SurfaceWind?=null) {
    val description get()=weatherName(code)
    fun stale(now:Long)=now-at>3600 || now<at-900
}
internal fun weatherData(place:City,s:String):Weather {
    val raw=JSONObject(s)
    val c=raw.getJSONObject("current")
    val d=raw.getJSONObject("daily")
    val preferred=if(raw.has("utc_offset_seconds"))ZoneOffset.ofTotalSeconds(raw.getInt("utc_offset_seconds")) else null
    val stamp=ZonedDateTime.ofLocal(LocalDateTime.parse(c.getString("time")),place.zone,preferred).toEpochSecond()
    val days=List(5){ i->
        Outlook(LocalDate.parse(d.getJSONArray("time").getString(i)),
            d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
            d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
            d.getJSONArray("weather_code").getInt(i))
    }
    return Weather(place.id,stamp,c.getDouble("temperature_2m").roundToInt(),
        c.getDouble("apparent_temperature").roundToInt(),c.getInt("weather_code"),
        c.getInt("is_day")==1,c.getInt("relative_humidity_2m"),days,surfaceWind(c))
}
internal fun downloadWeather(city:City)=remoteText(
    "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}"+
        "&current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,wind_speed_10m,wind_direction_10m&wind_speed_unit=ms"+
        "&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=${enc(city.tz)}&forecast_days=5",128*1024)

internal data class Focus(val minutes:Int=25,val remaining:Long=minutes*60000L,val until:Long=0L) {
    fun left(now:Long)=if(until==0L)remaining else (until-now).coerceIn(0,minutes*60000L)
    fun toggle(now:Long)=when {
        left(now)==0L -> Focus(minutes,until=now+minutes*60000L)
        until!=0L -> Focus(minutes,left(now))
        else -> copy(until=now+remaining)
    }
}
internal fun countdown(ms:Long):String {
    val s=((ms+999)/1000).toInt()
    return two(s/60)+":"+two(s%60)
}

internal class Daily(val app:IsletsApp) {
    private val p=app.getSharedPreferences("everyday",Context.MODE_PRIVATE)
    private val locations=Record(app.getSharedPreferences("places",Context.MODE_PRIVATE),"book")
    val index=PlaceIndex(app)
    var city by mutableStateOf(City.read(runCatching {JSONObject(p.getString("city-place","")!!)}.getOrNull())
        ?: cities.getOrNull(p.getInt("city",0)) ?: cities.first())
        private set
    var saved by mutableStateOf(if(locations.b("custom"))locations.rows("saved").mapNotNull(City::read)
        else listOf(city))
        private set
    var recent by mutableStateOf(locations.rows("recent").mapNotNull(City::read))
        private set
    var zone by mutableIntStateOf(p.getInt("zone",0).coerceIn(zones.indices))
    var dial by mutableStateOf(Dial.entries.firstOrNull{it.name==p.getString("dial",null)}?:Dial.Silver)
        private set
    var clockPlace by mutableStateOf(City.read(runCatching {JSONObject(p.getString("clock-place","")!!)}.getOrNull()))
        private set
    val clockZone get()=clockPlace?.zone?:if(zone==0)ZoneId.systemDefault() else zones[zone].second
    val clockLabel get()=clockPlace?.name?:zones[zone].first
    var focus by mutableStateOf(Focus(p.getInt("minutes",25),p.getLong("remain",1500000),p.getLong("until",0)))
    private val forecasts=mutableStateMapOf<Int,Weather>()
    val weather get()=forecasts[city.id]
    fun weatherFor(place:City)=forecasts[place.id]
    private val failures=mutableStateMapOf<Int,Boolean>()
    val failed get()=failures[city.id]==true
    private val fetch=mutableMapOf<Int,Job>()
    private val next=linkedMapOf<Int,Long>()
    private val scope=CoroutineScope(Dispatchers.Main.immediate+SupervisorJob())
    fun favorite(place:City)=saved.any {it.id==place.id}
    fun saveCity(place:City) {
        saved=if(favorite(place))saved.filterNot {it.id==place.id} else saved+place
        locations.set("custom" to true,"saved" to saved.map {it.json()})
    }
    fun visit(place:City) {
        recent=(listOf(place)+recent).distinctBy {it.id}.take(12)
        locations.set("recent" to recent.map {it.json()})
    }
    fun clearRecent() {
        recent=emptyList()
        locations.set("recent" to null)
    }
    fun cycleList():List<City> {
        val pins=if(saved.size>1)saved else saved+recent
        return (pins+city).distinctBy {it.id}
    }
    fun step(direction:Int) {
        val options=cycleList()
        if(options.size<=1)return
        val i=options.indexOfFirst {it.id==city.id}
        switchCity(options[(i+direction+options.size)%options.size],false)
    }

    // Followers, thumbnails and the main card share a single request per place.
    fun refresh(force:Boolean=false,place:City=city) {
        val i=place.id
        val now=System.currentTimeMillis()
        if(fetch[i]?.isActive==true || (!force && now<(next[i]?:0L)))return
        fetch[i]=scope.launch {
            failures[i]=false
            val file=File(app.cacheDir,"sky-$i.json")
            if(i !in forecasts) withContext(Dispatchers.IO) {
                runCatching { weatherData(place,file.readText()) }.getOrNull()
            }?.let { forecasts[i]=it }
            try {
                val raw=withContext(Dispatchers.IO) { downloadWeather(place) }
                val current=weatherData(place,raw)
                forecasts[i]=current
                val midnight=place.localTime(now).toLocalDate().plusDays(1).atStartOfDay(place.zone)
                next[i]=min(System.currentTimeMillis()+900000,midnight.toInstant().toEpochMilli())
                withContext(Dispatchers.IO) {
                    runCatching {
                        file.writeText(raw)
                        val files=app.cacheDir.listFiles { f->f.name.startsWith("sky-") && f.name.endsWith(".json") }
                        if(files!=null && files.size>80) {
                            files.sortedByDescending {it.lastModified()}.drop(64).forEach {it.delete()}
                        }
                    }
                }
            } catch(e:CancellationException){throw e}
            catch(e:Exception) {
                failures[i]=true
                next[i]=System.currentTimeMillis()+60000
                Log.w("Islets","Weather unavailable: ${e.javaClass.simpleName}")
            } finally {
                fetch.remove(i)
                if(next.size>36) {
                    val old=next.keys.filter {it!=city.id && it!=i && it !in fetch}.take(next.size-30)
                    old.forEach {next.remove(it);forecasts.remove(it);failures.remove(it)}
                }
            }
        }
    }
    fun switchCity(value:City,remember:Boolean=true) {
        val previous=city
        if(remember && value.id!=previous.id) {
            if(recent.none {it.id==previous.id})visit(previous)
            visit(value)
        }
        if(!locations.b("custom"))locations.set("custom" to true,"saved" to saved.map {it.json()})
        city=value
        p.edit().putInt("city",value.id).putString("city-place",value.json().toString()).apply()
        refresh()
    }
    fun switchZone(i:Int) {
        require(i in zones.indices)
        zone=i;clockPlace=null;p.edit().putInt("zone",zone).remove("clock-place").apply()
    }
    fun clockAt(place:City){
        clockPlace=place
        p.edit().putString("clock-place",place.json().toString()).apply()
    }
    fun wear(face:Dial){dial=face;p.edit().putString("dial",face.name).apply()}
    fun setTimer(v:Focus) {
        focus=v
        p.edit().putInt("minutes",v.minutes).putLong("remain",v.remaining).putLong("until",v.until).apply()
    }
    fun finished(now:Long) {
        if(focus.until==0L || now<focus.until) return
        val audible=now-focus.until<4000
        setTimer(Focus(focus.minutes,0))
        if(audible) scope.launch(Dispatchers.Default) {
            val sound=runCatching { ToneGenerator(AudioManager.STREAM_MUSIC,48) }.getOrNull()?:return@launch
            try { sound.startTone(ToneGenerator.TONE_PROP_ACK,400); delay(550) } finally { sound.release() }
        }
    }
}

@Composable
internal fun CanvasPanel(art:Art,modifier:Modifier,name:String,action:(String)->Unit) {
    Box(modifier.size(art.w.dp,art.h.dp)) {
        if(art.picture!=null) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize().semantics { contentDescription=name }) {
                drawIntoCanvas { canvas->
                    val nc=canvas.nativeCanvas
                    nc.save()
                    nc.scale(size.width/art.w,size.height/art.h)
                    nc.drawPicture(art.picture)
                    nc.restore()
                }
            }
        } else Image(remember(art){art.bmp.asImageBitmap()},contentDescription=name,
            modifier=Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
        val manage=LocalRailMenu.current
        // A loading/retry target may disappear during a press. Keep the remaining buttons stable.
        for(h in art.targets) key(h.key,h.x,h.y) {
            val menu=if(h.key=="hub")manage else null
            Box(Modifier.offset(h.x.dp,h.y.dp).size(h.w.dp,h.h.dp)
                .clickable(onClickLabel=if(menu!=null)"管理此组件" else h.label) {
                    if(menu!=null)menu(h) else action(h.key)
                })
        }
    }
}

@Composable
internal fun Everyday(app:IsletsApp,item:Island,modifier:Modifier) {
    val daily=app.daily
    val active=app.active(item)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var offset by remember { mutableIntStateOf(0) }
    var picker by remember { mutableStateOf(false) }
    var styling by remember{mutableStateOf(false)}
    var details by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if(!active) return@LaunchedEffect
        while(isActive) {
            now=System.currentTimeMillis()
            when(item) {
                Island.Weather->daily.refresh()
                Island.Timer->daily.finished(now)
                else->Unit
            }
            val step=if(item==Island.Weather || item==Island.Calendar)30000L else 1000L
            delay(step-now%step+5)
        }
    }
    val f=daily.focus
    val weather=daily.weather
    val fail=daily.failed
    val zone=daily.clockZone
    val clockCity=daily.clockLabel
    val dial=daily.dial
    val city=daily.city
    val colors=app.colors
    val options=if(item==Island.Weather) daily.cycleList() else emptyList()
    val saved=item==Island.Weather && daily.favorite(city)
    if(picker && item==Island.Clock) {
        ClockPlaceChooser(daily,colors,modifier,now){picker=false;now=System.currentTimeMillis()}
        return
    }
    if(picker && item==Island.Weather) {
        CityChooser(app,modifier,item.w,item.h,city,onDismiss={picker=false},onSelect={
            if(it!=null)daily.switchCity(it)
            now=System.currentTimeMillis();picker=false
        })
        return
    }
    val art=remember(colors,now,offset,picker,details,styling,f,weather,fail,zone,clockCity,dial,city,saved,options) {
        val instant=Instant.ofEpochMilli(now)
        val time=instant.atZone(zone)
        Art(item.w,item.h,colors,record=item==Island.Clock).apply {
            when(item) {
                Island.Weather->if(details)cityDetails(city,weather,now) else sky(city,weather,fail,now/1000,saved,options)
                Island.Clock->if(styling) dialGallery(time,dial) else clockPanel(time,clockCity,dial)
                Island.Calendar->calendarPanel(instant.atZone(ZoneId.systemDefault()).toLocalDate(),offset)
                Island.Timer->timerPanel(f,now)
                else->Unit
            }
            picture?.endRecording()
        }
    }
    val slideDial=item==Island.Clock && !styling
    val panel=if(options.size>1 || slideDial)modifier.pointerInput(city.id,dial,slideDial) {
        var distance=0f
        detectHorizontalDragGestures(onDragStart={distance=0f},onDragEnd={
            if(abs(distance)>size.width*.13f){
                val dir=if(distance<0)1 else -1
                if(slideDial)daily.wear(dial.step(dir)) else daily.step(dir)
            }
        }){change,dx->distance+=dx;change.consume()}
    } else modifier
    CanvasPanel(art,panel,item.title) { k->
        val ms=System.currentTimeMillis()
        when(k) {
            "hub"->app.bringHub()
            "pick"->picker=!picker
            "styles"->styling=!styling
            "back"->offset=(offset-1).coerceAtLeast(-1200)
            "next"->offset=(offset+1).coerceAtMost(1200)
            "today"->offset=0
            "details"->details=!details
            "save"->daily.saveCity(city)
            "nextCity"->daily.step(1)
            "prevCity"->daily.step(-1)
            "refresh"->daily.refresh(true)
            "toggle"->{daily.setTimer(daily.focus.toggle(ms));now=ms}
            "reset"->{daily.setTimer(Focus(daily.focus.minutes));now=ms}
            else-> if(k.startsWith("dial/")){daily.wear(Dial.entries[k.substringAfter('/').toInt()]);styling=false}
            else if(k.startsWith("option")) {
                val idx=k.removePrefix("option").toInt()
                when(item) {
                    Island.Timer->{ daily.setTimer(Focus(lengths[idx]));now=ms }
                    else->Unit
                }
                picker=false
            }
        }
    }
}
