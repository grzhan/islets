package dev.goldpulse

import android.util.Log
import java.time.*
import kotlinx.coroutines.*
import org.json.JSONObject
import kotlin.system.measureTimeMillis

private val posters=listOf(
    0,1,2,3,4,5,6,7,8,9,10,11,
    120100,540100,230100,620100,530100,532901,530700,450300,370200,210200,350200,710100,
    820000,460100,460200,650100,640100,630100,150100,360100,430100,410100,140100,210100,
    220100,130100,340100,350100,450100,520100,440400,320200,330200,320400,441900,330600,
    -1850147,-5128581,-2643743,-3133895,-2988507,-2147714,-1880252,-6173331,
    110105,310115,440305,320508,330106,440600,370100,500101,350582,220104,330782,460400,
    532900,410300,321000,330400,330500,330300,330900,370600,371000,320600,
    350500,430600,430800,341000,440500,442000,530800,532800,710200,710400,
)
private fun sample(c:City,ms:Long,code:Int=2,day:Boolean=true,temp:Int=21):Weather {
    val date=c.localTime(ms).toLocalDate()
    return Weather(c.id,ms/1000,temp,temp-1,code,day,67,
        List(5){i->Outlook(date.plusDays(i.toLong()),temp-4+i,temp+1+i,listOf(0,1,3,61,95)[i])})
}
private fun checkTargets(a:Art) {
    for((i,t) in a.targets.withIndex()){
        check(t.x>=0 && t.y>=0 && t.w>0 && t.h>0 && t.x+t.w<=a.w && t.y+t.h<=a.h){"bounds $t"}
        for(b in a.targets.take(i))check(t.x>=b.x+b.w || b.x>=t.x+t.w || t.y>=b.y+b.h || b.y>=t.y+t.h){"overlap $t $b"}
    }
}
internal suspend fun weatherChecks(app:IsletsApp,mode:String,start:Int,end:Int,colors:Palette,write:(String,Art)->Unit) {
    val daily=app.daily
    val book=daily.index
    val time=Instant.parse("2026-07-02T02:21:00Z").toEpochMilli()
    val keyCities=withContext(Dispatchers.IO){
        listOf(0,1,-1850147,-5128581,-2988507,-2643743,-2147714,4,-3133895,110105,440305).map{checkNotNull(book.find(it)){"missing $it"}}
    }
    if(mode=="weather") {
        for(i in start..minOf(end,posters.size)) {
            val city=withContext(Dispatchers.IO){checkNotNull(book.find(posters[i-1])){"missing city $i"}}
            val local=LocalDateTime.of(2026,6,16,if(colors.dark)22 else 12,30).atZone(city.zone).toInstant().toEpochMilli()
            val q=sample(city,local,if(colors.dark)61 else 1,!colors.dark)
            val frame=Art(500,370,colors).apply {
                sky(city,q,false,local/1000,true,(keyCities+city).distinctBy{it.id})
            }
            checkTargets(frame)
            write("wx$i",frame)
            yield()
        }
        return
    }
    if(mode=="wxlive") {
        checkLive(keyCities,daily,colors,write)
        return
    }
    checkPlaces(keyCities,daily,colors,time,write)
}
private suspend fun checkLive(cities:List<City>,daily:Daily,palette:Palette,write:(String,Art)->Unit) {
    val now=System.currentTimeMillis()
    val citiesToTry=listOf(cities[0],cities[3],cities[5],cities[9],cities[6],cities[2])
    for(pair in citiesToTry.chunked(2)) {
        val batch=withContext(Dispatchers.IO) {
            pair.map{city->async {city to runCatching {weatherData(city,downloadWeather(city))}}}.awaitAll()
        }
        batch.forEach { (city,response)->
            val q=response.getOrThrow()
            checkNotNull(q.wind){"missing wind for "+city.name}
            check(q.city==city.id && !q.stale(now/1000) && q.days.size==5){"stale $city $q $now"}
            check(q.days.first().date==city.localTime(now).toLocalDate())
            check(q.days.all{it.low<=it.high})
            Log.i("WidgetCheck","Live ${city.name} ${city.tz} ${city.time(q.at*1000)} ${q.description} ${q.temp}°")
            write("live${cities.indexOf(city)}",Art(500,370,palette).apply{sky(city,q,false,now/1000,true,cities)})
        }
    }
    val web=withContext(Dispatchers.IO){daily.index.online("Yosemite Valley")}
    check(web.any{it.iso=="US" && it.tz=="America/Los_Angeles"})
    Log.i("WidgetCheck","Online places ${web.size} verified.")
}
private suspend fun checkPlaces(cities:List<City>,daily:Daily,palette:Palette,time:Long,write:(String,Art)->Unit) {
    val book=daily.index
    val pins=cities.take(4)
    val ms=measureTimeMillis {
        withContext(Dispatchers.IO) {
            check(book.regions("CN").size==34)
            val ca=book.subdivisions("US").first{it.name=="加州"}
            check(book.inSubdivision("US",ca.code,0,6).first().id== -5368361)
            check(book.children("33",0,20).any{it.id==4})
            check(book.children("330100",0,20).any{it.id==330106})
            check(book.regions("亚洲").any{it.code=="JP"})
            check(book.children("JP",0,10).first().id== -1850147)
            for((name,id)in mapOf("上海" to 0,"深圳" to 3,"shanghai" to 0,"New York" to -5128581,"纽约" to -5128581,
                "Hong Kong" to 9,"Xi'an" to 11,"臺北" to 710100,"Zürich" to -2657896,"西雅图" to -5809844,
                "北京朝阳" to 110105,"大连" to 210200,"深圳南山" to 440305,"东京" to -1850147,"伦敦" to -2643743)) {
                val hits=book.search(name)
                check(hits.firstOrNull()?.id==id){"$name top ${hits.firstOrNull()}"}
            }
            check(book.search("朝阳区").map{it.id}.containsAll(listOf(110105,220104)))
        }
    }
    Log.i("WidgetCheck","15 local searches and regions in $ms ms")
    val myWeather=mapOf(cities[0].id to sample(cities.first(),time),cities[1].id to sample(cities[1],time,63,true,18),
        cities[3].id to sample(cities[3],time,0,false,9))
    val first=CityResults(cities=listOf(cities[0],cities[1],cities[3]),more=true)
    for((i,r)in listOf(CityRoute(),CityRoute(tab=2),CityRoute(tab=3),CityRoute(tab=4),
        CityRoute(tab=3,kind="branch",key="33",title="浙江"),
        CityRoute(tab=4,kind="countries",key="欧洲",title="欧洲"),
        CityRoute(kind="local",key="朝阳区"),CityRoute(kind="local",key="London"),
        CityRoute(),CityRoute(tab=4,kind="branch",key="US",title="美国"),
        CityRoute(tab=4,kind="regions",key="US",title="美国 · 地区"),
        CityRoute(tab=4,kind="area",key="US",title="美国 · 加州",area="美国 · 加州")).withIndex()) {
        val data=if(i==0)first else withContext(Dispatchers.IO){cityPage(daily,cities[0],r)}
        val f=Art(500,370,palette).apply {
            citySheet(cities[0],r,data,pins,time,myWeather,null,r.searching)
            if(r.searching)text(r.key,57f,42f,18f,palette.primaryText)
        }
        checkTargets(f);write("list$i",f)
    }
    val city=cities.first()
    val details=Art(500,370,palette).apply{cityDetails(cities[3],myWeather[cities[3].id],time)}
    checkTargets(details);write("details",details)
    for((j,code)in listOf(0,1,2,3,45,61,71,95,0,2,61,71,0).withIndex()) {
        val hour=when(j){in 0..7->12;8->5;9->19;else->22}
        val ms=LocalDateTime.of(2026,6,4,hour,10).atZone(city.zone).toInstant().toEpochMilli()
        val q=sample(city,ms,code,j<=8,if(code==71)-17 else 22)
        val art=Art(500,370,palette).apply{sky(city,q,false,ms/1000,true,cities)}
        checkTargets(art);write("sky$j",art)
    }
}

internal suspend fun catalogAudit(app:IsletsApp,report:java.io.File) {
    val daily=app.daily
    val index=daily.index
    val notes=StringBuilder()
    val places=withContext(Dispatchers.IO) {
        val result=posters.map {id->checkNotNull(index.find(id)){"Missing poster $id"}}
        val file=java.io.File(app.noBackupFilesDir,"cities-v1.db")
        android.database.sqlite.SQLiteDatabase.openDatabase(file.path,null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY or
            android.database.sqlite.SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { db->
            fun count(sql:String)=db.rawQuery(sql,null).use {check(it.moveToFirst());it.getInt(0)}
            check(count("SELECT count(*) FROM city")==70254)
            check(count("SELECT count(*) FROM city WHERE iso='CN'")==3241)
            check(count("SELECT count(*) FROM city WHERE lat NOT BETWEEN -90 AND 90 OR lon NOT BETWEEN -180 AND 180 OR keys='' OR name='' OR tz=''")==0)
            check(count("SELECT count(*) FROM city WHERE parent NOT IN (SELECT code FROM region) AND parent NOT IN (SELECT anchor FROM city WHERE children>0)")==0)
            val zones=mutableListOf<String>()
            db.rawQuery("SELECT DISTINCT tz FROM city",null).use {cursor->
                while(cursor.moveToNext())zones.add(cursor.getString(0))
            }
            val bad=zones.filter{runCatching {City("测试",0.0,0.0,tz=it).zone}.isFailure}
            check(bad.isEmpty()){"timezone support $bad"}
            notes.appendLine("70254 locations, 3241 domestic, 34 provinces, ${zones.size} zones verified")
            for(i in cities.indices){
                val p=result[i];val legacy=cities[i]
                check(legacy.id==i && p.name==legacy.name && p.anchor==legacy.anchor && p.tz==legacy.tz &&
                    p.lat==legacy.lat && p.lon==legacy.lon){"legacy $i"}
            }
            val pre=mapOf("西安" to 11,"武汉" to 8,"WUHAN" to 8,"cq" to 10,"纽约" to -5128581,"纽约市" to -5128581,
                "臺北" to 710100,"乌鲁木齐" to 650100,"朝阳区" to 110105,"大连" to 210200,"香港" to 9,"西雅图" to -5809844,
                "浦东" to 310115,"北京朝阳区" to 110105,"pudong" to 310115,"東京" to -1850147,"shanghai" to 0,
                "london" to -2643743,"São Paulo" to -3448439,"nyc" to -5128581,"阿姆斯特丹" to -2759794,
                "深圳市" to 3,"台北" to 710100,"澳门" to 820000,"杭州市西湖区" to 330106)
            for((text,id)in pre){
                val hits=index.search(text)
                if(hits.firstOrNull()?.id!=id)notes.appendLine("Wrong top $text, expected $id got ${hits.firstOrNull()?.name} ${hits.firstOrNull()?.id}")
            }
            notes.appendLine("Search set ${pre.size} completed")
            check(index.search("%_").isEmpty())
            check(index.search("111111111111").isEmpty())
            check(index.search("西湖区").map{it.id}.containsAll(listOf(330106,360103)))
            val invalid=JSONObject("""{"results":[{"id":99999999,"latitude":98,"longitude":5,"timezone":"bad","name":"xyz","country_code":"UK","feature_code":"PPL"},{"name":"invalid"}]}""")
            check(index.parseOnline(invalid).isEmpty())
        }
        result
    }
    report.writeText(notes.toString())
    check("Wrong top" !in notes){notes.toString()}
    val first=daily.city
    val stamp=Instant.parse("2026-12-25T00:21:00Z").toEpochMilli()
    val oslo=places.first{it.id== -3133895}
    val ny=places.first{it.id== -5128581}
    val other=places.first{it.id== -1850147}
    val sample=sample(ny,stamp)
    verifyClockChanges(ny)
    check(ny.localTime(stamp).dayOfMonth==24 && other.localTime(stamp).dayOfMonth==25)
    for(city in places) {
        check(City.read(city.json())==city)
        check(city.sunAngle(stamp).isFinite())
    }
    val polar=Face(Pad(Workshop(app,true),spec(35)),stamp,Palette.Dark)
    polar.pad.changePlace(oslo)
    polar.render()
    check(oslo.sunAngle(stamp)<0)
    val summer=Instant.parse("2026-06-21T00:15:00Z").toEpochMilli()
    check(oslo.sunAngle(summer)>0)
    Face(polar.pad,summer,Palette.Light).render()
    polar.pad.close()
    val place=places.first{it.id==110105}
    check(place.headline.contains("北京"))
    val book=Record()
    book.set("place" to place.json())
    check(City.read(book.sub("place"))==place)
    val test=Workshop(app,true)
    for(id in listOf(35,37,41,42,73)) {
        val pad=Pad(test,spec(id))
        check(pad.followsWeather)
        pad.changePlace(ny)
        check(!pad.followsWeather && pad.currentPlace()==ny)
        if(id==41 || id==42)check(pad.request()?.key?.endsWith(ny.id.toString())==true)
        val face=Face(pad,stamp,Palette.Light).render()
        val t=face.targets.firstOrNull{it.label=="城市"||it.label==ny.name}?:error("Missing select $id")
        face.tap(t.key);check(pad.cityPicker)
        pad.changePlace(null);check(pad.followsWeather && !pad.cityPicker)
        pad.d.set("city" to 7);check(pad.currentPlace().name=="苏州")
        pad.close()
    }
    val q=Art(500,370,Palette.Light).apply { sky(ny,sample,false,stamp/1000) }
    checkTargets(q)
    check(daily.city==first)
    report.appendText("${places.size} scene IDs, city snapshots, polar night, legacy settings, 5 follower widgets verified\n")
}

private fun verifyClockChanges(city:City) {
    // The local clock repeats 01:30 in November. The service reports the offset too.
    fun sample(offset:Int):Weather {
        val date=LocalDate.of(2026,11,1)
        val times=org.json.JSONArray(List(5){date.plusDays(it.toLong()).toString()})
        val values=org.json.JSONArray(listOf(1,2,3,4,5))
        val raw=obj("utc_offset_seconds" to offset,
            "current" to obj("time" to "2026-11-01T01:30","temperature_2m" to 9,
                "apparent_temperature" to 6,"weather_code" to 3,"is_day" to 0,"relative_humidity_2m" to 76),
            "daily" to obj("time" to times,"temperature_2m_max" to values,"temperature_2m_min" to values,"weather_code" to values))
        return weatherData(city,raw.toString())
    }
    val first=sample(-4*3600)
    val second=sample(-5*3600)
    check(second.at-first.at==3600L)
    check(city.time(first.at*1000)=="01:30" && city.time(second.at*1000)=="01:30")
    check(city.time(Instant.parse("2026-03-08T07:01:00Z").toEpochMilli())=="03:01")
}
