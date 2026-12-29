package dev.goldpulse

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.zip.GZIPInputStream
import org.json.JSONObject

// Keep 0..11 for the original cities and their disk caches. New domestic IDs use
// six-digit area codes. Other results use negative GeoNames IDs, never list offsets.
internal data class City(
    val name:String, val lat:Double, val lon:Double, val id:Int=0,
    val detail:String="中国", val iso:String="CN", val tz:String="Asia/Shanghai",
    val anchor:Int=id, val altitude:Int=0, val children:Int=0
) {
    val zone:ZoneId=try { ZoneId.of(tz) } catch(e:java.time.DateTimeException) {
        // Some headsets ship older tzdata. Aliases preserve local time for current forecasts.
        ZoneId.of(when(tz) {
            "Europe/Kyiv"->"Europe/Kiev"
            "America/Coyhaique"->"America/Punta_Arenas"
            "America/Ciudad_Juarez"->"America/Denver"
            else->throw e
        })
    }
    val headline:String get() {
        if(iso!="CN" || id<100000 || id==anchor || id%100==0)return name
        val parent=detail.substringAfterLast(" · ").removeSuffix("市").removeSuffix("特别行政区")
        return if(parent.length in 2..4 && name.length<=5 && !name.startsWith(parent))"$parent · $name" else name
    }
    fun localTime(ms:Long)=Instant.ofEpochMilli(ms).atZone(zone)
    fun time(ms:Long)=localTime(ms).let {two(it.hour)+":"+two(it.minute)}
    fun json()=obj("id" to id,"name" to name,"lat" to lat,"lon" to lon,"tz" to tz,
        "detail" to detail,"iso" to iso,"anchor" to anchor,"alt" to altitude,"children" to children)
    companion object {
        fun read(o:JSONObject?):City?=runCatching {
            if(o==null)return null
            City(o.getString("name"),o.getDouble("lat"),o.getDouble("lon"),o.getInt("id"),
                o.getString("detail"),o.getString("iso"),o.getString("tz"),o.getInt("anchor"),
                o.optInt("alt"),o.optInt("children")).takeIf {
                it.name.isNotBlank() && it.lat in -90.0..90.0 && it.lon in -180.0..180.0
            }
        }.getOrNull()
    }
}

// Boot without disk search, including after an upgrade from the 12-city version.
internal val cities=listOf(
    City("上海",31.23,121.47,0,anchor=310100,altitude=12),
    City("北京",39.90,116.41,1,anchor=110100,altitude=49),
    City("广州",23.13,113.26,2,"广东省",anchor=440100,altitude=15,children=11),
    City("深圳",22.54,114.06,3,"广东省",anchor=440300,altitude=4,children=9),
    City("杭州",30.27,120.15,4,"浙江省",anchor=330100,altitude=12,children=13),
    City("成都",30.57,104.07,5,"四川省",anchor=510100,altitude=499,children=20),
    City("南京",32.06,118.80,6,"江苏省",anchor=320100,altitude=22,children=12),
    City("苏州",31.30,120.59,7,"江苏省",anchor=320500,altitude=10,children=9),
    City("武汉",30.59,114.31,8,"湖北省",anchor=420100,altitude=20,children=13),
    City("香港",22.32,114.17,9,tz="Asia/Hong_Kong",anchor=810000,altitude=60),
    City("重庆",29.56,106.55,10,anchor=500100,altitude=289),
    City("西安",34.34,108.94,11,"陕西省",anchor=610100,altitude=416,children=13)
)

internal data class Region(val code:String,val name:String)
internal fun normalizedCity(s:String)=Normalizer.normalize(s.lowercase(Locale.ROOT).replace('ü','v'),Normalizer.Form.NFD)
    .filter { it.isLetterOrDigit() }

internal class PlaceIndex(private val context:Context) {
    // All access is from IO. No database is copied until the first visit to the list.
    private val db by lazy {
        val base="cities-v1.db"
        val file=File(context.noBackupFilesDir,base)
        fun open():SQLiteDatabase {
            if(!file.isFile) {
                val temp=File(file.parentFile,"$base.part")
                try {
                    context.assets.open("$base.bin").use { stream->
                        GZIPInputStream(stream,64*1024).use { input->
                            temp.outputStream().use { input.copyTo(it,64*1024) }
                        }
                    }
                    check(temp.renameTo(file))
                } finally { if(temp.exists())temp.delete() }
            }
            return SQLiteDatabase.openDatabase(file.path,null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
        }
        try {open()} catch(e:android.database.SQLException) { file.delete();open() }
    }
    private val columns="id,name,detail,iso,lat,lon,tz,anchor,alt,children"
    private fun Cursor.place()=City(getString(1),getDouble(4),getDouble(5),getInt(0),
        getString(2),getString(3),getString(6),getInt(7),getInt(8),getInt(9))
    private fun query(suffix:String,vararg args:String)=db.rawQuery("SELECT $columns FROM city $suffix",args).use { rows->
        buildList { while(rows.moveToNext())add(rows.place()) }
    }
    fun find(id:Int)=query("WHERE id=?",id.toString()).firstOrNull()
    fun regions(segment:String)=db.rawQuery(
        "SELECT code,name FROM region WHERE segment=? ORDER BY rowid",arrayOf(segment)).use { rows->
        buildList {while(rows.moveToNext())add(Region(rows.getString(0),rows.getString(1)))}
    }
    fun children(parent:String,offset:Int,limit:Int)=query(
        "WHERE parent=? ORDER BY rowid LIMIT ? OFFSET ?",parent,limit.toString(),offset.toString())
    fun subdivisions(country:String)=db.rawQuery(
        "SELECT detail FROM city WHERE parent=? GROUP BY detail ORDER BY min(rowid)",arrayOf(country)
    ).use {rows->buildList {
        while(rows.moveToNext()) {
            val detail=rows.getString(0)
            add(Region(detail,detail.substringAfter(" · ","其他")))
        }
    }}
    fun inSubdivision(country:String,detail:String,offset:Int,limit:Int)=query(
        "WHERE parent=? AND detail=? ORDER BY rowid LIMIT ? OFFSET ?",country,detail,limit.toString(),offset.toString())
    fun search(phrase:String,offset:Int=0,limit:Int=19):List<City> {
        val s=normalizedCity(phrase)
        if(s.isBlank())return emptyList()
        // Priority within each tier is curated at import time. No wildcards or SQL from user text.
        return query("""WHERE instr(keys,?) OR instr(breadcrumb,?)
            ORDER BY CASE WHEN instr(keys,?)>0 THEN 0 WHEN instr(keys,?)>0 THEN 1
            WHEN instr(keys,?)>0 THEN 2 ELSE 3 END,
                CASE WHEN id>11 AND anchor IN (110100,310100,440100,440300,330100,510100) AND id!=anchor THEN 1
                     WHEN id>11 AND id!=anchor THEN 2 ELSE 0 END, rowid LIMIT ? OFFSET ?""",
            s,s,"|$s|","|$s",s,limit.toString(),offset.toString())
    }
    fun popular(domestic:Boolean)=query("WHERE id "+(if(domestic)">=0" else "<0")+" ORDER BY rowid LIMIT 18")
    fun online(phrase:String):List<City> {
        val q=phrase.trim()
        require(q.length in 2..80)
        val url="https://geocoding-api.open-meteo.com/v1/search?name=${enc(q)}&count=50&language=zh&format=json"
        return parseOnline(JSONObject(remoteText(url,384*1024)))
    }
    internal fun parseOnline(raw:JSONObject):List<City> {
        val hits=raw.optJSONArray("results")?:return emptyList()
        return (0 until hits.length()).mapNotNull { i->
            val row=hits.optJSONObject(i)?:return@mapNotNull null
            val id=row.optInt("id")
            val code=row.optString("feature_code")
            if(id<=0 || (!code.startsWith("PPL") && !code.startsWith("ADM")) ||
                code in setOf("PPLH","PPLQ","PPLW","PPLCH"))return@mapNotNull null
            find(-id)?.let { return@mapNotNull it }
            runCatching {
                val iso=row.getString("country_code")
                val domestic=iso in setOf("CN","HK","MO","TW")
                val name=row.getString("name").trim().take(64)
                val lat=row.getDouble("latitude");val lon=row.getDouble("longitude")
                val region=row.optString("admin1").take(42)
                val district=row.optString("admin2").take(42)
                val nation=if(domestic)"中国" else Locale("",iso).getDisplayCountry(Locale.SIMPLIFIED_CHINESE)
                val detail=listOf(nation,region,district).filter {it.isNotBlank()&&it!=name}.distinct().joinToString(" · ")
                val zone=if(iso=="CN")"Asia/Shanghai" else row.getString("timezone")
                require(name.isNotBlank() && lat in -90.0..90.0 && lon in -180.0..180.0)
                val nearby=if(domestic) query("WHERE iso='CN' AND (name=? OR name=? OR name=?)",
                    name,name.removeSuffix("市"),"${name}市").firstOrNull {
                    kotlin.math.abs(it.lat-lat)<.16 && kotlin.math.abs(it.lon-lon)<.16
                } else null
                nearby?:City(name,lat,lon,-id,detail.ifBlank{nation},if(domestic)"CN" else iso,zone,-id,row.optInt("elevation"))
            }.getOrNull()
        }.distinctBy {it.id}
    }
}

// A companion follows the main weather card until explicitly pinned. Keep the
// old per-widget integer if the user had already chosen a city in version 4.0.
internal val Pad.followsWeather get()=d.s("city").isEmpty() && d.sub("place")==null
internal fun Pad.currentPlace():City=City.read(d.sub("place"))?:cities.getOrNull(d.n("city",-1))
    ?:if(store.sandbox)cities.first() else app.daily.city
internal fun Pad.pickCity() { cityPicker=true }
internal fun Pad.changePlace(place:City?) {
    d.set("city" to place?.id,"place" to place?.json())
    if(!store.sandbox && place!=null)app.daily.visit(place)
    if(id==41 || id==42){clearFeed();refreshData(true)}
    v.set("evening" to null,"star" to null,"cursor" to 0,"days" to 0)
    cityPicker=false
    wake.trySend(Unit)
}
