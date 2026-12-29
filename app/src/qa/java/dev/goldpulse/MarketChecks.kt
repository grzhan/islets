package dev.goldpulse

import android.util.Log
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*
import org.json.JSONObject

internal val allInstruments=commodities+cryptoPairs+usListings+chinaListings
internal fun checkButtons(a:Art){
    for((i,t) in a.targets.withIndex()){
        check(t.x>=0 && t.y>=0 && t.w>0 && t.h>0 && t.x+t.w<=a.w && t.y+t.h<=a.h){"bounds $t"}
        for(b in a.targets.take(i))check(t.x>=b.x+b.w || t.y>=b.y+b.h || t.x+t.w<=b.x || t.y+t.h<=b.y){"overlap $t $b"}
    }
}
internal suspend fun tapeLive(app:IsletsApp,folder:File,first:Int,last:Int,theme:Palette,write:(String,Art)->Unit) {
    val report=File(folder,"markets-$first.txt")
    report.writeText("")
    val items=allInstruments+listOf(instrument(Island.UsMarket,"PLTR")!!,instrument(Island.ChinaMarket,"sh601857")!!,
        instrument(Island.UsMarket,"F")!!,instrument(Island.ChinaMarket,"sh510300")!!,instrument(Island.ChinaMarket,"hk80700")!!)
    val errors=mutableListOf<String>()
    for(number in first..last) {
        val a=items[number-1]
        try {
            val memo=TapeCache(app.cacheDir,a)
            val h:History?
            val q:Quote
            val series=mutableMapOf<PeriodView,List<Bar>>()
            if(a.coin){
                val minutes=coinCandles(a,PeriodView.DAY)
                q=coinQuote(a,readBook(a),minutes)
                check(q.previous!=null)
                h=null
                series[PeriodView.HOUR]=minutes
                series[PeriodView.DAY]=rolledMinutes(minutes)
                for(period in listOf(PeriodView.WEEK,PeriodView.MONTH))series[period]=coinCandles(a,period)
                withContext(Dispatchers.IO) {
                    memo.saveCandles(PeriodView.DAY,minutes)
                    check(memo.readCandles(PeriodView.DAY)==minutes)
                }
            } else {
                q=fetchQuote(a,null,true)
                h=fetchHistory(q)
                withContext(Dispatchers.IO) {
                    memo.save(h)
                    check(memo.history(q)==h)
                }
            }
            withContext(Dispatchers.IO){
                memo.save(q)
                check(memo.quote()==q.copy(current=false))
            }
            val sizes=mutableListOf<Int>()
            for(view in PeriodView.entries){
                val plot=plotFor(q,view,h,series[view].orEmpty())
                sizes.add(plot.size)
                check(plot.points.all{it.time<=q.time && it.px>0})
                if(plot.points.isNotEmpty())check(plot.points.last()==Tick(q.time,q.last))
                val art=tapeArt(theme,a,q,view,plot,nowSecs(),number%2==1)
                checkButtons(art)
                if(number in setOf(1,2,3,6,7,8,10,13,14,15,16,17,25,26,27,28,30,35,49,50,52,58,59,61,74) ||
                    view==PeriodView.DAY) write("tape${number}_${view.ordinal}",art)
                if(theme==Palette.Light && number in setOf(1,2,6,13,14,15,25,26,35,49,50,58))
                    write("night${number}_${view.ordinal}",tapeArt(Palette.Dark,a,q,view,plot,nowSecs(),number%2==1))
                if(view==PeriodView.DAY && number in setOf(1,14,25,49))
                    write("point$number",tapeArt(theme,a,q,view,plot,nowSecs(),cursor=.62f))
            }
            if(a.code=="hk80700")check(q.unit=="CNY")
            val msg="$number ${a.label} ${q.source} ${q.contract} ${q.time} ${q.last} ${q.unit} $sizes"
            report.appendText(msg+"\n")
            Log.i("WidgetCheck",msg)
            check(sizes.all{it>=2}){"Undersampled $sizes"}
        } catch(cancel:CancellationException){throw cancel}
        catch(e:Exception){
            val msg="Failed $number ${a.label} ${e.javaClass.simpleName} ${e.message?.take(100)} ${e.stackTrace.firstOrNull{it.className.startsWith("dev.goldpulse")}}"
            Log.w("WidgetCheck",msg);errors.add(msg);report.appendText(msg+"\n")
        }
    }
    check(errors.isEmpty()){errors.take(4).joinToString("\n")}
}

internal suspend fun marketChecks(app:IsletsApp,p:Palette,write:(String,Art)->Unit) {
    check(allInstruments.size==72 && allInstruments.distinctBy{it.key}.size==72)
    check(widgets.slice(100..107).map{it.legacy}==Island.entries)
    check(restoreSelection(setOf("Gold","Bitcoin","UsMarket","ChinaMarket")).size==4)
    check(findListings(Island.UsMarket,".IXIC").first().index)
    check(findListings(Island.UsMarket,"F").first().code=="F")
    check(findListings(Island.UsMarket,"Nasdaq").first().code=="IXIC")
    check(tencentUnit(instrument(Island.ChinaMarket,"hk80700")!!){if(it==75)"CNY" else ""}=="CNY")
    check(findListings(Island.ChinaMarket,"SH510300").first().digits==3)
    check(findListings(Island.ChinaMarket,"SZ399101").first().index)
    check(findListings(Island.ChinaMarket,"000001").map{it.code}.containsAll(listOf("sz000001","sh000001")))
    check(findListings(Island.ChinaMarket,"HK00700").first().name=="腾讯控股")
    check(findListings(Island.ChinaMarket,"600519").first().name=="贵州茅台")
    check(findListings(Island.UsMarket,"../../GOOG").isEmpty())
    check(instrument(Island.Gold,"AAPL")==null)
    check(instrument(Island.UsMarket,"AAPL%26url=test")==null)
    val stamp=nowSecs()
    val btc=cryptoPairs.first()
    val live=coinQuote(btc,Book(stamp,101.0,103.0),emptyList())
    check(live.last==102.0 && live.pct==null && live.caption(stamp,false)=="实时中间价")
    check(live.caption(stamp+21,false)=="21 秒前" && live.caption(stamp,true)=="离线缓存")
    check(runCatching {Book(stamp,104.0,103.0)}.isFailure)
    check(runCatching {tencentUnit(chinaListings.first()){if(it==61)"GP-A" else ""}}.isFailure)
    check(runCatching {parseBook(btc,JSONObject().put("quotes",JSONObject().put("ETH/USD",JSONObject())))}.isFailure)
    check(commodities.first().signColor(1.0,p)==p.rising && chinaListings.first().signColor(1.0,p)==p.falling)
    for(item in Island.entries.filter{it.isTape}){
        val s=app.market(item)
        val prev=s.current
        val oldPeriod=s.period
        val first=s.defaults.first()
        val other=s.defaults[1]
        val before=s.favorites
        try {
            s.choose(first)
            check(s.current==first)
            val f=Quote(first,stamp,10.0,9.0,11.0,8.0,listOf(Tick(stamp,10.0)),"Test")
            s.publish(f,true)
            check(s.latest==f && s.unavailable)
            s.publish(f)
            check(!s.unavailable)
            s.choose(other)
            s.markUnavailable(first)
            check(!s.unavailable)
            s.publish(f)
            check(s.latest==null)
            check(MarketShelf(app,item).current==other)
            if(other !in s.favorites)s.star(other)
            if(first !in s.favorites)s.star(first)
            check(MarketShelf(app,item).favorites==s.favorites)
            s.step(1);check(s.current!=other);s.step(-1);check(s.current==other)
            s.choose(first)
            for(i in 0..1){
                if(i==1 && s.defaults.size<=12)continue
                val art=tapePicker(p,s,0,i,"",s.defaults)
                checkButtons(art)
                write("choose"+item.ordinal+"_"+i,art)
            }
            for(v in PeriodView.entries){
                s.changePeriod(v)
                check(MarketShelf(app,item).period==v)
                checkButtons(tapeArt(p,first,null,v,TapePlot(),stamp,offline=true))
            }
            val trend=History(f.identity,stamp/3600,emptyList(),listOf(Tick(stamp-50*86400,8.0),Tick(stamp-86400,9.0)))
            check(chartPoints(f,PeriodView.MONTH,trend).size==2)
            check(chartPoints(f.copy(asset=other),PeriodView.MONTH,trend).isEmpty())
            check(chartPoints(f.copy(contract="NEW"),PeriodView.MONTH,trend).isEmpty())
            check(chartPoints(f.copy(source="OTHER"),PeriodView.MONTH,trend).isEmpty())
        }finally{
            for(a in (s.favorites+before).distinct())if((a in s.favorites)!=(a in before))s.star(a)
            s.choose(prev);s.changePeriod(oldPeriod)
        }
    }
    for((i,a)in allInstruments.withIndex()){
        val memo=TapeCache(app.cacheDir,a)
        val q=withContext(Dispatchers.IO){memo.quote()}?:continue
        val h=withContext(Dispatchers.IO){memo.history(q)}
        val bars=if(a.coin)withContext(Dispatchers.IO){rolledMinutes(memo.readCandles(PeriodView.DAY))}else emptyList()
        val plot=plotFor(q,PeriodView.DAY,h,bars)
        val art=tapeArt(p,a,q,PeriodView.DAY,plot,stamp,offline=true)
        checkButtons(art)
        if(i in setOf(0,12,24,48,57,58,60))write("cached"+(i+1),art)
    }
    val main=hubArt(app,System.currentTimeMillis(),true,p)
    check(main.targets.count {t->Island.entries.any{it.name==t.key}}==8)
    write("home42",main)
    val shop=Workshop(app,true)
    shop.filter(-4);shop.page=17
    shop.memory.set("showPreview" to true)
    write("last42",libraryArt(shop,p))
    shop.filter(6)
    shop.memory.set("showPreview" to false)
    write("markets42",libraryArt(shop,p))
    for(i in 101..108){shop.detail=i;val art=libraryArt(shop,p);if(i>=105 || i==102)write("detail"+i,art)}
}

internal suspend fun overviewChecks(app:IsletsApp,p:Palette,write:(String,Art)->Unit) {
    for(item in Island.entries.filter{it.isTape}){
        val shelf=app.market(item)
        for((i,each) in shelf.defaults.chunked(12).withIndex()) {
            val snap=fetchOverview(each)
            val missing=each.map{it.code}.toSet()-snap.rows.keys
            Log.i("WidgetCheck","$item overview $i ${snap.rows.size} missing $missing")
            for((code,q)in snap.rows)check(q.asset.island==item && q.asset.code==code)
            val art=tapePicker(p,shelf,0,i,"",shelf.defaults,true,snap)
            checkButtons(art)
            write("overview${item.ordinal}_$i",art)
            check(missing.isEmpty()){"$item missing $missing"}
        }
    }
}
internal suspend fun marketBackup() {
    for(i in listOf(0,2,3,9,10)) {
        val a=usListings[i]
        val q=withContext(Dispatchers.IO){tencentQuote(a)}
        val h=fetchHistory(q)
        check(PeriodView.entries.all{chartPoints(q,it,h).size>1})
        Log.i("WidgetCheck","Tencent ${a.code} ${q.ticks.size} ${h.daily.size}")
    }
    // These alternative services are optional in some regions. Report actual coverage.
    for(origin in listOf("Yahoo","Eastmoney")) {
        try {
            val gold=commodities.first()
            val q=withContext(Dispatchers.IO){if(origin=="Yahoo")yahooQuote(gold) else eastQuote(gold)}
            val h=fetchHistory(q)
            Log.i("WidgetCheck","$origin GC ${q.ticks.size} ${chartPoints(q,PeriodView.MONTH,h).size}")
        }catch(cancel:CancellationException){throw cancel}
        catch(e:Exception){Log.w("WidgetCheck","$origin unavailable ${e.javaClass.simpleName} ${e.message?.take(69)}")}
    }
}
