package dev.goldpulse

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.*
import java.util.Locale

internal fun tapePicker(p:Palette,shelf:MarketShelf,tab:Int,at:Int,query:String,items:List<Instrument>,
                        prices:Boolean=false,overview:Overview?=null,failed:Boolean=false,notice:String="")=
    Art(640,420,p,true).apply {
    val current=shelf.current
    val pins=shelf.favorites
    val title=when{prices->"报价总览";current.coin->"选择币种";current.future->"选择商品";else->shelf.island.title}
    panelSurface()
    text(title,25f,47f,24f,colors.primaryText,695)
    for((i,s) in listOf("全部","收藏","最近").withIndex()) {
        val x=150+72*i
        val on=query.isEmpty() && tab==i
        rect(x.toFloat(),16f,66f,44f,22f,if(on)colors.selectedFill else colors.buttonFill)
        text(s,x+33f,44f,17f,if(on)colors.onAccent else colors.primaryText,620,center)
        hit("tab/$i",s,x-2,9,71,58)
    }
    rect(375f,16f,168f,44f,22f,colors.buttonFill)
    dot(397f,36f,7f,colors.actionInk,1.8f)
    line(402f,41f,407f,46f,colors.actionInk,2f)
    fitText(query.ifEmpty{"名称或代码"},416f,44f,116f,16.5f,colors.actionInk,575)
    hit("find","查找名称或代码",371,9,175,58)
    text("完成",589f,45f,18f,colors.actionInk,670,center)
    hit("back","完成选择",550,9,77,58)
    val pages=maxOf(1,(items.size+11)/12)
    val page=at.coerceIn(0,pages-1)
    for((n,v)in items.drop(page*12).take(12).withIndex()){
        val x=18+n%3*204
        val y=76+n/3*70
        val on=v==current
        val accent=v.accent(p)
        rect(x.toFloat(),y.toFloat(),196f,63f,17f,if(on)fade(accent,28) else colors.buttonFill)
        if(on)rect(x+1f,y+1f,194f,61f,16f,accent,1.65f)
        val q=overview?.rows?.get(v.code)
        val first=when{v.coin->v.code;prices && v.board=="ETF"->v.code+" · ETF";else->v.title(q?.official.orEmpty())}
        val second=when {
            v.coin->v.name+" · USD"
            v.future->v.board+" · "+v.code
            v.name==v.label->"按代码查询"
            else->v.label+" · "+v.kind
        }
        val unit=when{!prices->"";v.future->v.unit;v.china && !v.index->q?.unit.orEmpty();else->""}
        val unitWidth=when {
            unit.isEmpty()->0f
            v.china->36f
            v.grain || v.code=="NG"->78f
            unit.length==4->44f
            else->58f
        }
        val budget=if(unitWidth==0f)137f else 132f-unitWidth
        val size=if(prices && (v.code=="LCO" || v.code=="NG"))16.5f else 18.5f
        fitText(first,x+12f,y+27f,budget,size,if(on)accent else colors.primaryText,655,minimum=13.5f)
        if(unit.isNotEmpty())text(unit,x+150f,y+26f,if(v.grain || v.code=="NG")11.5f else 12.5f,
            colors.secondaryText,530,right)
        if(!prices)fitText(second,x+13f,y+49f,134f,14f,colors.secondaryText,530)
        else {
            val price=q?.let {v.money(it.last)}?:if(overview==null && !failed)"…" else "—"
            fitText(price,x+13f,y+51f,82f,16f,colors.primaryText,630,minimum=12f)
            val change=q?.pct?.let{String.format(Locale.US,"%+.2f%%",it)}?:"—"
            fitText(change,x+139f,y+51f,55f,14.5f,v.signColor(q?.diff,colors),630,right,11f)
        }
        star(x+170f,y+31.5f,10.5f,v in pins)
        hit("select/${v.code}",v.name,x,y,145,63)
        hit("pin/${v.code}",(if(v in pins)"取消收藏" else "收藏")+v.name,x+145,y,51,63)
    }
    if(items.isEmpty()){
        val msg=when{query.isNotEmpty()->"没有匹配项";tab==1->"这里还没有收藏";else->"还没有切换过标的"}
        val hint=when {
            query.isNotEmpty() && current.china->"试试 SH600519、SZ000001 或 HK00700"
            query.isNotEmpty() && current.us->"输入美股代码，例如 AAPL 或 MSFT"
            query.isNotEmpty()->"点上方「全部」查看支持的列表"
            else->"点「全部」选择标的，点星标加入收藏"
        }
        text(msg,320f,193f,23f,colors.primaryText,640,center)
        text(hint,320f,233f,17f,colors.secondaryText,515,center)
    }
    val rows=overview?.rows?.values.orEmpty()
    val note=when {
        notice.isNotEmpty()->notice
        prices && items.isEmpty()->"暂无可显示的标的"
        prices && failed->"更新失败，点此重试"
        prices && overview==null->"正在获取报价…"
        prices && overview!=null->{
            val label=when{current.coin->"中间价 · 24h";current.future->"期货 · 延迟";else->"可能延迟"}
            val stamp=(if(current.us)"美东 " else "北京 ")+current.timeAt(overview.readAt,"HH:mm")
            val missing=if(rows.size<items.drop(page*12).take(12).size)" · 部分缺失" else ""
            rows.first().source+" · "+label+" · "+stamp+" 读取"+missing
        }
        query.isNotEmpty()->"共 ${items.size} 项  ·  点「全部」退出搜索"
        pins.size>=2->"已收藏 ${pins.size} 项  ·  在报价区左右滑动切换"
        current.us->"可按股票代码查找，点星标收藏"
        current.china->"可输入代码，如 SH600519、HK00700"
        current.coin->"美元现货  ·  点星标收藏常看币种"
        else->"期货报价有延迟  ·  点星标收藏"
    }
    rect(18f,361f,112f,43f,21.5f,colors.buttonFill)
    text(if(prices)"查看代码" else "报价总览",74f,389f,16f,colors.actionInk,635,center)
    hit("switch","切换报价与代码",16,355,118,54)
    fitText(note,144f,389f,if(pages>1)305f else 468f,15f,if(failed)colors.alertInk else if(notice.isNotEmpty())colors.actionInk else colors.secondaryText,540,minimum=12f)
    if(prices && failed)hit("retry","重试总览",137,355,310,54)
    if(pages>1) {
        for(dir in listOf(-1,1)){
            val x=if(dir<0)486 else 591
            dot(x.toFloat(),383f,20f,colors.buttonFill)
            arrow(x.toFloat(),383f,dir,colors.actionInk)
            hit(if(dir<0)"prev" else "next",if(dir<0)"上一页" else "下一页",x-27,356,54,54)
        }
        text("${page+1} / $pages",538f,389f,16f,colors.primaryText,600,center)
    }
    frame();picture!!.endRecording()
}
@Composable
internal fun TapeChooser(shelf:MarketShelf,p:Palette,modifier:Modifier,active:Boolean,initialPrices:Boolean,done:()->Unit) {
    var prices by remember{mutableStateOf(initialPrices)}
    var retry by remember{mutableIntStateOf(0)}
    var tab by remember{mutableIntStateOf(if(prices && shelf.favorites.size>1)1 else 0)}
    var page by remember{mutableIntStateOf(if(tab==1)0 else shelf.defaults.indexOf(shelf.current).coerceAtLeast(0)/12)}
    var query by remember{mutableStateOf("")}
    var search by remember{mutableStateOf(false)}
    val current=shelf.current
    val pins=shelf.favorites
    val items=when {
        query.isNotEmpty()->findListings(shelf.island,query)
        tab==1->pins
        tab==2->shelf.recent
        else->shelf.defaults
    }
    val pages=maxOf(1,(items.size+11)/12)
    val at=page.coerceIn(0,pages-1)
    val visible=items.drop(at*12).take(12)
    var snapshot by remember(visible,prices){mutableStateOf<Overview?>(null)}
    var failed by remember(visible,prices){mutableStateOf(false)}
    LaunchedEffect(visible,prices,active,retry) {
        if(!active || !prices || visible.isEmpty())return@LaunchedEffect
        delay(200)
        while(isActive){
            try {
                snapshot=fetchOverview(visible);failed=false
            }catch(cancel:CancellationException){throw cancel}
            catch(e:Exception){failed=true}
            delay(if(failed)60000L else if(current.coin)15000L else 30000L)
        }
    }
    var pending by remember {mutableStateOf<Pair<Instrument,Boolean>?>(null)}
    var notice by remember {mutableStateOf("")}
    fun select(v:Instrument,star:Boolean){
        if(v==current || v in shelf.defaults || v in pins || v in shelf.recent){
            if(star)shelf.star(v) else {shelf.choose(v);done()}
        }else pending=v to star
    }
    LaunchedEffect(pending){
        val (v,star)=pending?:return@LaunchedEffect
        notice="正在核对 "+v.label+" 的报价…"
        try {
            val q=fetchQuote(v,null,true)
            check(q.asset==v)
            withContext(Dispatchers.IO){TapeCache(shelf.cacheFolder,v).save(q)}
            if(star){shelf.star(v);notice="已收藏 "+v.label}
            else {shelf.choose(v);shelf.publish(q);done()}
            pending=null
        }catch(cancel:CancellationException){throw cancel}
        catch(e:Exception){notice="未取得有效行情，请检查代码或网络";pending=null}
    }
    val drawing=remember(p,current,pins,items,tab,at,query,prices,snapshot,failed,notice){
        tapePicker(p,shelf,tab,at,query,items,prices,snapshot,failed,notice)
    }
    fun move(dir:Int){pending=null;notice="";page=Math.floorMod(at+dir,pages)}
    val drag=if(pages==1)Modifier else Modifier.pointerInput(pages,at){
        var dx=0f
        detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
            if(abs(dx)>size.width*.13f)move(if(dx<0)1 else -1)
        }){c,d->dx+=d;c.consume()}
    }
    Box(modifier.size(640.dp,420.dp)) {
        CanvasPanel(drawing,drag,"选择标的"){key->
            val code=key.substringAfter('/')
            if(pending!=null && (key.startsWith("select/") || key.startsWith("pin/")))return@CanvasPanel
            pending=null;notice=""
            when(key.substringBefore('/')){
                "tab"->{tab=code.toInt();page=0;query=""}
                "switch"->prices=!prices
                "retry"->{failed=false;retry++}
                "back"->done()
                "prev"->move(-1)
                "next"->move(1)
                "select"->instrument(shelf.island,code)?.let{select(it,false)}
                "pin"->instrument(shelf.island,code)?.let{select(it,true)}
                "find"->search=true
            }
        }
        if(search) {
            val editor=remember {
                val hint=when{current.china->"上证、SH600519、SZ000001 或 HK00700"
                    current.us->"纳斯达克、AAPL 或其他美股代码"
                    current.coin->"BTC、以太坊或 DOGE"
                    else->"黄金、WTI 或天然气"}
                Draft("查找"+shelf.island.title,query,24,hint=hint) {v->
                    query=v.trim();page=0;tab=0;prices=false;null
                }
            }
            InputBox(editor,p){search=false}
        }
    }
}
