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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.URL
import java.time.*
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import org.json.JSONObject
import kotlin.math.*

internal data class City(val name:String,val lat:Double,val lon:Double)
internal val cities=listOf(City("上海",31.23,121.47),City("北京",39.90,116.41),City("广州",23.13,113.26),
    City("深圳",22.54,114.06),City("杭州",30.27,120.15),City("成都",30.57,104.07),City("南京",32.06,118.80),
    City("苏州",31.30,120.59),City("武汉",30.59,114.31),City("香港",22.32,114.17),City("重庆",29.56,106.55),City("西安",34.34,108.94))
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
internal data class Weather(val city:Int,val at:Long,val temp:Int,val feels:Int,val code:Int,
    val day:Boolean,val humidity:Int,val days:List<Outlook>) {
    val description get()=weatherName(code)
    fun stale(now:Long)=now-at>3600 || now<at-900
}
private fun weatherData(index:Int,s:String):Weather {
    val raw=JSONObject(s)
    val c=raw.getJSONObject("current")
    val d=raw.getJSONObject("daily")
    val stamp=LocalDateTime.parse(c.getString("time")).atZone(shanghai).toEpochSecond()
    val days=List(5){ i->
        Outlook(LocalDate.parse(d.getJSONArray("time").getString(i)),
            d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
            d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
            d.getJSONArray("weather_code").getInt(i))
    }
    return Weather(index,stamp,c.getDouble("temperature_2m").roundToInt(),
        c.getDouble("apparent_temperature").roundToInt(),c.getInt("weather_code"),
        c.getInt("is_day")==1,c.getInt("relative_humidity_2m"),days)
}
private fun downloadWeather(i:Int):String {
    val city=cities[i]
    val c=URL("https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}"+
        "&current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m"+
        "&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=Asia%2FShanghai&forecast_days=5")
        .openConnection() as HttpsURLConnection
    return try {
        c.connectTimeout=5500;c.readTimeout=8500
        c.setRequestProperty("User-Agent","Islets/4.0")
        check(c.responseCode==200)
        c.inputStream.bufferedReader().use { it.readText() }
    } finally { c.disconnect() }
}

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
    var city by mutableIntStateOf(p.getInt("city",0).coerceIn(cities.indices))
    var zone by mutableIntStateOf(p.getInt("zone",0).coerceIn(zones.indices))
    var focus by mutableStateOf(Focus(p.getInt("minutes",25),p.getLong("remain",1500000),p.getLong("until",0)))
    private val forecasts=mutableStateMapOf<Int,Weather>()
    val weather get()=forecasts[city]
    val shanghaiWeather get()=forecasts[0]
    private val failures=mutableStateMapOf<Int,Boolean>()
    val failed get()=failures[city]==true
    private val fetch=mutableMapOf<Int,Job>()
    private val next=LongArray(cities.size)
    private val scope=CoroutineScope(Dispatchers.Main.immediate+SupervisorJob())
    // The Shanghai window and weather card share cached observations even if the user changes city.
    fun refresh(force:Boolean=false,i:Int=city) {
        if(!force && (System.currentTimeMillis()<next[i] || fetch[i]?.isActive==true)) return
        fetch[i]?.cancel()
        fetch[i]=scope.launch {
            failures[i]=false
            val file=File(app.cacheDir,"sky-$i.json")
            if(i !in forecasts) withContext(Dispatchers.IO) {
                runCatching { weatherData(i,file.readText()) }.getOrNull()
            }?.let { forecasts[i]=it }
            try {
                val raw=withContext(Dispatchers.IO){ downloadWeather(i) }
                val current=weatherData(i,raw)
                forecasts[i]=current
                next[i]=System.currentTimeMillis()+900000
                Log.i("Islets","Weather ${cities[i].name} t=${current.at} forecast=${current.days.size}")
                withContext(Dispatchers.IO) { runCatching { file.writeText(raw) } }
            } catch(e:CancellationException){throw e}
            catch(e:Exception) { failures[i]=true; next[i]=System.currentTimeMillis()+60000;Log.w("Islets","Weather: ${e.message}") }
        }
    }
    fun switchCity(i:Int) {
        city=i
        p.edit().putInt("city",i).apply()
        refresh(true)
    }
    fun switchZone(i:Int) { zone=i; p.edit().putInt("zone",zone).apply() }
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
internal fun CanvasPanel(art:Art,m:Modifier,name:String,action:(String)->Unit) {
    Box(m.size(art.w.dp,art.h.dp)) {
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
        for(h in art.targets) Box(Modifier.offset(h.x.dp,h.y.dp).size(h.w.dp,h.h.dp)
            .clickable(onClickLabel=h.label) { action(h.key) })
    }
}

@Composable
internal fun Everyday(app:IsletsApp,item:Island,m:Modifier) {
    val daily=app.daily
    val active=app.active(item)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var offset by remember { mutableIntStateOf(0) }
    var picker by remember { mutableStateOf(false) }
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
    val zone=daily.zone
    val city=daily.city
    val colors=app.colors
    val art=remember(colors,now,offset,picker,f,weather,fail,zone,city) {
        val instant=Instant.ofEpochMilli(now)
        val time=instant.atZone(zones[zone].second)
        Art(item.w,item.h,colors).apply {
            when(item) {
                Island.Weather->if(picker) choices("选择城市",cities.map { it.name },city,3)
                    else sky(city,weather,fail,now/1000)
                Island.Clock->if(picker) choices("选择时区",zones.map { it.first },zone,2)
                    else clockPanel(time,zones[zone].first)
                Island.Calendar->calendarPanel(instant.atZone(ZoneId.systemDefault()).toLocalDate(),offset)
                Island.Timer->timerPanel(f,now)
                else->Unit
            }
        }
    }
    CanvasPanel(art,m,item.title) { k->
        val ms=System.currentTimeMillis()
        when(k) {
            "hub"->app.bringHub()
            "pick"->picker=!picker
            "back"->offset=(offset-1).coerceAtLeast(-1200)
            "next"->offset=(offset+1).coerceAtMost(1200)
            "today"->offset=0
            "refresh"->daily.refresh(true)
            "toggle"->{daily.setTimer(daily.focus.toggle(ms));now=ms}
            "reset"->{daily.setTimer(Focus(daily.focus.minutes));now=ms}
            else-> if(k.startsWith("option")) {
                val idx=k.removePrefix("option").toInt()
                when(item) {
                    Island.Clock->daily.switchZone(idx)
                    Island.Weather->daily.switchCity(idx)
                    Island.Timer->{ daily.setTimer(Focus(lengths[idx]));now=ms }
                    else->Unit
                }
                picker=false
            }
        }
    }
}
