package dev.goldpulse

import android.content.*
import android.graphics.*
import android.util.Log
import kotlinx.coroutines.*
import java.io.File

// Test runner for our disposable QA app. The production manifest has no instrumentation.
class WidgetCheck:android.app.Instrumentation() {
    private lateinit var args:android.os.Bundle
    override fun onCreate(arguments:android.os.Bundle) {super.onCreate(arguments);args=arguments;start()}
    override fun onStart() {
        val context=targetContext
        check(context.packageName.endsWith(".qa"))
        val app=context.applicationContext as IsletsApp
        app.miniatures.audio.master=0f
        val start=args.getString("start")?.toInt()?:1
        val end=args.getString("end")?.toInt()?:10
        val dark=args.getString("dark")=="true"
        val demo=args.getString("example")!="false"
        val mode=args.getString("mode")?:"render"
        val palette=if(dark)Palette.Dark else Palette.Light
        val now=System.currentTimeMillis()
        val folder=File(context.filesDir,"qa").apply{mkdirs()}
        fun write(name:String,a:Art) {
            val out=if(a.picture!=null) Bitmap.createBitmap(a.w*2,a.h*2,Bitmap.Config.ARGB_8888).also {
                Canvas(it).apply {scale(2f,2f);drawPicture(a.picture)}
            } else a.bmp
            File(folder,"$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG,100,it) }
            out.recycle()
        }
        app.scope.launch {
            var last="starting"
            try {
                val s=Workshop(app,true)
                check(widgets.size==121 && widgetsByKey.size==widgets.size)
                check(widgets.map{it.id}==(1..125).filterNot{it in setOf(17,95,97,100)})
                widgets.forEach { w->check(spec(w.id)==w && w.matches(w.title)) }
                check(spec(2).matches("Todo"))
                check(widgets.count{it.requirement=="电脑配合"}==4)
                if(mode in listOf("internet","hosts","pc","tapelive","marketbackup","overview"))delay(1400)
                when(mode) {
                    "tasks"->{
                        val p=Pad(s,spec(121))
                        check(p.item.matches("Codex") && p.item.matches("Antigravity"))
                        p.example()
                        p.checkTaskAlerts()
                        check(p.notice.isEmpty())
                        val rows=s.pc.info!!.getJSONObject("tasks").getJSONObject("rows")
                        for((key,name) in listOf("codex" to "Codex","antigravity" to "Antigravity")){
                            rows.getJSONObject(key).put("alerts",1)
                            p.checkTaskAlerts()
                            check(p.notice=="$name 已完成")
                            p.notice=""
                            p.checkTaskAlerts()
                            check(p.notice.isEmpty())
                        }
                        val face=Face(p,now,palette).render()
                        face.tap(face.targets.first{it.label=="提示音开"}.key)
                        check(p.d.b("silent"))
                        val pair=args.getString("pair")
                        if(pair!=null)withContext(Dispatchers.IO){
                            val session=checkNotNull(PcSession.parse(pair.replace('_',' ')))
                            val first=org.json.JSONObject(session.request("pair").decodeToString())
                            File(folder,"check.txt").writeText(first.getString("code"))
                            try{
                                val state=withTimeout(20000){
                                    var data:org.json.JSONObject?=null
                                    while(data?.optJSONObject("tasks")?.has("rows")!=true){
                                        delay(500)
                                        data=runCatching { org.json.JSONObject(session.request("state").decodeToString()) }.getOrNull()
                                    }
                                    checkNotNull(data)
                                }
                                s.pc.info=state
                            }finally{session.request("disconnect")}
                        }
                        val art=Face(p,now,palette).render()
                        validate(art)
                        write("tasks",art)
                        p.close()
                    }
                    "sessionFields"->sessionFields(app,folder)
                    "players"->playerLooks(app){name,art->validate(art);write(name,art)}
                    "playerWindow"->verifyPlayer(app,folder,start==1)
                    "bookChecks"->bookChecks(app,folder)
                    "playerFilm"->playerFilm(app,folder)
                    "songRaces"->songRaces(app,folder)
                    "railChecks"->railChecks(app,folder)
                    "railWindows"->checkRailWindows(app,folder)
                    "sound"->soundChecks(app,folder)
                    "home"->homeChecks(app,palette){name,art->validate(art);write(name,art)}
                    "homeReopen"->homeReopenChecks(app)
                    "homeLife"->File(folder,"homeLife.txt").writeText(homeLifeChecks(app))
                    "scenes"->sceneChecks(app,folder,start,palette)
                    "renderBench"->sceneChecks(app,folder,start,palette,true)
                    "miniPrepare"->miniPrepare(app,start,end,dark)
                    "mini"->miniCheck(app,folder,start,end)
                    "miniRecovery"->miniCheck(app,folder,start,end,recovery=true)
                    "miniCache"->miniCacheChecks(app,folder)
                    "library"->{
                        write("home",hubArt(app,now,true,palette))
                        write("library",libraryArt(s,palette))
                        s.detail=start
                        write("detail",libraryArt(s,palette))
                        s.detail=0
                        s.filter(-4);s.page=widgets.lastIndex/6
                        write("end",libraryArt(s,palette))
                    }
                    "pc"->withContext(Dispatchers.IO){
                        val s=checkNotNull(PcSession.parse(args.getString("pair")!!.replace('_',' ')))
                        val first=org.json.JSONObject(s.request("pair").decodeToString())
                        val code=first.getString("code")
                        File(folder,"check.txt").writeText(code)
                        var info:org.json.JSONObject?=null
                        for(i in 0..30){
                            delay(600)
                            val state=runCatching {org.json.JSONObject(s.request("state").decodeToString())}.getOrNull()
                            if(state!=null && state.has("in") && state.optJSONObject("metrics")?.has("ram")==true){info=state;break}
                        }
                        val arrived=checkNotNull(info)
                        check(!arrived.optBoolean("keys"))
                        val h=mapOf("X-Item" to arrived.getJSONObject("in").getString("id"))
                        check(s.request("fetch",headers=h).decodeToString()=="from-pc")
                        s.request("ack",headers=h)
                        s.request("put","from-pico".toByteArray(),mapOf("X-Kind" to "text","X-Filename" to "note.txt"))
                        if(args.getString("binary")=="true"){
                            var packet:org.json.JSONObject?=null
                            for (i in 0..40) {
                                delay(350)
                                val current=org.json.JSONObject(s.request("state").decodeToString())
                                if(!current.isNull("in") && current.isNull("out")){
                                    packet=current.getJSONObject("in")
                                    break
                                }
                            }
                            val item=checkNotNull(packet)
                            val sel=mapOf("X-Item" to item.getString("id"))
                            val bytes=s.request("fetch",headers=sel)
                            check(bytes.size==1048576 && bytes.indices.all { bytes[it]==(it%251).toByte() })
                            s.request("ack",headers=sel)
                            s.request("put",bytes.reversedArray(),mapOf("X-Filename" to "loop.bin"))
                        }
                    }
                    "audio"->withContext(Dispatchers.Default){
                        homeAudioChecks(folder)
                        for(plan in listOf(SoundPlan(ocean=88),SoundPlan(rain=68),SoundPlan(wind=85),SoundPlan(crackle=60),SoundPlan(bpm=120),SoundPlan(notes=listOf(0 to 1,420 to 4),length=950))){
                            val gen=Generator()
                            val sound=ShortArray(48000)
                            gen.produce(plan,sound)
                            check(sound.count{it.toInt()!=0}>600)
                            check(sound.max()<30000 && sound.min()>(-30000))
                            if(plan.bpm>0) {
                                for(j in 0..3){
                                    check(sound[j*12000+50].toInt()!=0)
                                    check(sound[j*12000+6220].toInt()==0)
                                }
                            }
                        }
                    }
                    "media"->mediaChecks(app,folder)
                    "gallery"->{
                        val pad=Pad(s,spec(80))
                        for(i in 0..29) {
                            last="art $i";pad.v.set("offset" to i)
                            val art=pad.curated()
                            val b=withContext(Dispatchers.IO){pad.artBitmap(art)}
                            check(b.width>64 && b.height>64)
                            b.recycle()
                        }
                        pad.close()
                    }
                    "hosts"->{
                        val checkList=listOf("www.ecb.europa.eu","www.nyse.com","www.sse.com.cn","www.federalreserve.gov","www.bea.gov","api.frankfurter.dev","api.github.com","www.ithome.com","api.openligadb.de","raw.githubusercontent.com","cdn.jsdelivr.net","api.tvmaze.com","push2.eastmoney.com","www.stats.gov.cn","www.artic.edu","api.artic.edu","images.metmuseum.org","collectionapi.metmuseum.org")
                        val results=withContext(Dispatchers.IO){
                            checkList.chunked(3).flatMap {batch->batch.map{h->async {h+" "+runCatching{java.net.InetAddress.getAllByName(h).size}.getOrDefault(-1)}}.awaitAll()}
                        }
                        File(folder,"hosts.txt").writeText(results.joinToString("\n"))
                    }
                    "weather","wxlive","places"->weatherChecks(app,mode,start,end,palette,::write)
                    "dials"->dialChecks(app,palette,::write)
                    "tapecheck"->marketChecks(app,palette,::write)
                    "tapelayout"->prepareTapes(app,start==2)
                    "tapewindow"->testTapes(app,File(folder,"windows.txt"),start==2)
                    "overview"->overviewChecks(app,palette,::write)
                    "marketbackup"->marketBackup()
                    "tapelive"->tapeLive(app,folder,start,end,palette,::write)
                    "wxcheck"->catalogAudit(app,File(folder,"checks.txt"))
                    "wxwindow"->checkWeatherWindow(app,File(folder,"window.txt"))
                    "behavior"->fullBehavior(app)
                    "news","newsLive"->checkNews(app,mode=="newsLive",folder,::write)
                    "resets"->checkResets(s,::write)
                    "games"->gameChecks(app)
                    "layout"->{
                        // Only these isolated QA preferences are seeded. Launch in a new process afterwards.
                        val grouped=start==2 || start==4 || start==5
                        val ids=when(start){5->listOf(1,2,11);3->emptyList();4->listOf(101,41,73);2->listOf(1,2,82);else->listOf(11,81)}
                        val saved=ids.map{spec(it).key}
                        val tiles=org.json.JSONArray()
                        for((j,k) in saved.withIndex())tiles.put(obj("key" to k,"x" to 14+j*440,"y" to 25,"w" to 428))
                        check(context.getSharedPreferences("groups",0).edit().clear()
                            .putBoolean("mode",grouped).putBoolean("initialized",true)
                            .putBoolean("showTop",grouped).putString("Top",tiles.toString()).commit())
                        check(context.getSharedPreferences("islands",0).edit().clear().putStringSet("open",if(start==3)setOf("Weather") else emptySet()).commit())
                        check(context.getSharedPreferences("workshop",0).edit().clear()
                            .putString("library",obj("open" to org.json.JSONArray(saved),"favorites" to org.json.JSONArray(saved)).toString())
                            .putString("w11",feedRows(listOf(obj("text" to "浮岛 · 便签恢复测试","color" to 0))).toString())
                            .putString("w82",obj("name" to "潮芽","hat" to 1).toString())
                            .putString("w2",feedRows(listOf(obj("id" to "qa","text" to "调试浮岛"))).toString()).commit())
                    }
                    "clicks","export"->{
                        val summary=matrix(app,start,end,folder,mode=="clicks")
                        File(folder,"summary.txt").writeText(summary)
                    }
                    "sky"->{
                        val date=java.time.LocalDate.of(2026,2,17)
                        check(lunarOf(date)==LunarDate(2026,1,1,false))
                        check(termAfter(java.time.LocalDate.of(2026,6,20)).first=="夏至")
                        for(i in -365..800 step 9){
                            val x=date.plusDays(i.toLong())
                            check(gregorian(lunarOf(x))==x){"lunar $x"}
                        }
                    }
                    "internet"->{
                        val bad=mutableListOf<String>()
                        coroutineScope {
                            (start..end).filter{it in onlineIds}.map{i->async {
                                val pad=Pad(s,spec(i))
                                try {
                                    if(i==70)pad.d.set("titles" to listOf("Severance"))
                                    val req=checkNotNull(pad.request())
                                    val data=withContext(Dispatchers.IO){req.load()}
                                    check(data.length()>0)
                                    if(i==64)check(data.getJSONArray("cn").length()>0 && data.getJSONArray("us").length()>0)
                                    if(i==65)check(data.optInt("sources")==4)
                                    if(i==69)check(data.optInt("matched")>0 && data.list().any{it.optString("score").isNotBlank()} && data.list().any{it.optLong("ms")>now})
                                    if(i==62)check(data.list().isNotEmpty())
                                    if(i==120)check(resetServices.all { data.getJSONObject(it.key).list().isNotEmpty() })
                                    pad.d.set("feed" to data,"fWhen" to System.currentTimeMillis(),"fKey" to req.key)
                                    val face=Face(pad,System.currentTimeMillis(),palette).render()
                                    validate(face);write("source$i",face)
                                }catch(e:Exception) {bad.add("$i ${e.stackTraceToString().take(290)}")}
                                finally {pad.close()}
                            }}.awaitAll()
                        }
                        check(bad.isEmpty()){bad.joinToString()}
                    }
                    "device"->{
                        for(i in 21..23) {
                            val pad=Pad(app.workshop,spec(i))
                            pad.deviceSample(System.currentTimeMillis())
                            if(i==23){delay(1000);pad.deviceSample(System.currentTimeMillis())}
                            check(when(i){21->pad.v.n("pct",-1) in 0..100;22->pad.v.l("mem")>0;else->pad.v.b("valid")})
                            pad.close()
                        }
                    }
                    "groups"->checkGroupPreview(app)
                    "render"->for(w in widgets) {
                        val i=w.id
                        if(i !in start..end)continue
                        last="render $i"
                        val pad=Pad(s,w)
                        if(demo)pad.example()
                        val face=Face(pad,now,palette).render()
                        validate(frame=face)
                        write("card$i",face)
                        pad.close()
                        yield()
                    }
                }
                finish(-1,android.os.Bundle().apply{putString("status","PASS")})
                Log.i("WidgetCheck","PASS $mode $start $end dark=$dark sample=$demo")
            } catch (e:Throwable) {
                Log.e("WidgetCheck","FAIL $mode $last",e)
                finish(0,android.os.Bundle().apply{putString("error",e.stackTraceToString().take(1300))})
            }
        }
    }
    private fun validate(frame:Face) {
        frame.targets.forEach { check(it.x>=0 && it.y>=0 && it.w>0 && it.h>0 && it.x+it.w<=frame.w && it.y+it.h<=frame.h){ "hit $it" } }
    }
}
