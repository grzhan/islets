package dev.goldpulse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

internal val cityTabs=listOf("我的","最近","热门","国内","海外")
internal data class CityRoute(
    val tab:Int=0,val page:Int=0,val kind:String="root",val key:String="",val title:String="",val area:String=""
) {
    val nested get()=kind=="branch" || kind=="countries" || kind=="regions" || kind=="area"
    val searching get()=kind=="local" || kind=="online"
    val perPage get()=when {
        kind=="countries" || kind=="regions" || kind=="root" && tab==3->12
        kind=="root" && tab==0->3
        else->6
    }
}
internal data class CityResults(
    val cities:List<City> = emptyList(),val regions:List<Region> = emptyList(),
    val more:Boolean=false,val note:String="",val loading:Boolean=false,val finer:Boolean=false
)
internal fun cityPage(daily:Daily,current:City,r:CityRoute,online:List<City> = emptyList()):CityResults {
    val page=r.perPage
    val start=r.page*page
    val book=daily.index
    fun regions(list:List<Region>)=CityResults(regions=list.drop(start).take(page),more=list.size>start+page)
    fun places(list:List<City>,skip:Int=start):CityResults {
        val rows=list.drop(skip)
        return CityResults(rows.take(page),more=rows.size>page)
    }
    return when {
        r.kind=="local"->places(book.search(r.key,start,page+1),0)
        r.kind=="online"->places(online)
        r.kind=="countries"->regions(book.regions(r.key))
        r.kind=="regions"->regions(book.subdivisions(r.key))
        r.kind=="area"->places(book.inSubdivision(r.key,r.area,start,page+1),0)
        r.kind=="branch"->{
            val rows=places(book.children(r.key,start,page+1),0)
            val finer=r.tab==4 && (rows.more || r.page>0) && book.subdivisions(r.key).size>1
            rows.copy(finer=finer)
        }
        r.tab==0->places((listOf(current)+daily.saved).distinctBy{it.id})
        r.tab==1->places(daily.recent)
        r.tab==2->{
            val domestic=book.popular(true)
            val overseas=book.popular(false)
            places(domestic.zip(overseas).flatMap {listOf(it.first,it.second)})
        }
        r.tab==3->regions(book.regions("CN"))
        else->regions(listOf("亚洲","欧洲","美洲","大洋洲","非洲","南极洲").map { Region(it,it) })
    }
}

@Composable
internal fun CityChooser(app:IsletsApp,modifier:Modifier,w:Int,h:Int,current:City,follow:Boolean?=null,
                         onDismiss:()->Unit,onSelect:(City?)->Unit) {
    val daily=app.daily
    val colors=app.colors
    var input by remember {mutableStateOf("")}
    var stack by remember {mutableStateOf(listOf(CityRoute()))}
    var online by remember {mutableStateOf<List<City>?>(null)}
    var retry by remember {mutableIntStateOf(0)}
    val route=stack.last()
    val pins=daily.saved
    val visits=daily.recent
    var results by remember(route,retry) {mutableStateOf(CityResults(loading=true))}
    val keyboard=LocalSoftwareKeyboardController.current
    val focus=LocalFocusManager.current
    fun blur(){keyboard?.hide();focus.clearFocus()}
    fun go(tab:Int) {
        blur();stack=listOf(CityRoute(tab=tab))
        input="";online=null
    }
    fun search(s:String) {
        input=s.take(80)
        online=null
        val previous=stack.dropLastWhile {it.searching}
        val phrase=input.trim()
        stack=if(phrase.isEmpty())previous else previous+CityRoute(kind="local",key=phrase)
    }
    fun exit() {
        blur()
        if(route.searching)search("")
        else if(stack.size>1)stack=stack.dropLast(1)
        else onDismiss()
    }
    LaunchedEffect(route,retry,if(route.tab==0)pins else visits,current.id) {
        if(route.kind=="local")delay(130)
        try {
            if(route.kind=="online" && online==null) {
                online=withContext(Dispatchers.IO){daily.index.online(route.key)}
            }
            results=if(route.kind=="root" && route.tab<2)cityPage(daily,current,route)
                else withContext(Dispatchers.IO){cityPage(daily,current,route,online.orEmpty())}
            if(route.kind=="root" && route.tab==0) {
                delay(450)
                results.cities.forEach { daily.refresh(place=it) }
            }
        } catch(e:CancellationException){throw e}
        catch(e:Exception) {
            results=CityResults(note=if(route.kind=="online")"联网搜索失败，请检查头显网络" else "无法读取城市库，请重试")
        }
    }
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit) {while(isActive){delay(60000-now%60000+50);now=System.currentTimeMillis()}}
    val previews=if(route.kind=="root"&&route.tab==0)results.cities.associate {it.id to daily.weatherFor(it)} else emptyMap()
    val art=remember(colors,route,results,input,pins,current,now,previews,follow) {
        Art(w,h,colors,true).apply {
            citySheet(current,route,results,pins,now,previews,follow,input.isNotEmpty())
            picture!!.endRecording()
        }
    }
    fun move(direction:Int) {
        if(direction>0 && !results.more || direction<0 && route.page==0)return
        stack=stack.dropLast(1)+route.copy(page=route.page+direction)
    }
    val pager=if(results.more || route.page>0)Modifier.pointerInput(route,results.more) {
        var dx=0f
        detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
            if(abs(dx)>size.width*.16f)move(if(dx<0)1 else -1)
        }){change,delta->dx+=delta;change.consume()}
    } else Modifier
    Box(modifier.size(w.dp,h.dp).then(pager)) {
        CanvasPanel(art,Modifier,"选择天气城市"){ k->
            blur()
            val i=k.substringAfter('/').toIntOrNull()?:0
            val picked=results.cities.getOrNull(i)
            when(k.substringBefore('/')) {
                "done"->onDismiss()
                "back"->exit()
                "clear"->search("")
                "tab"->go(i)
                "follow"->onSelect(null)
                "previous","next"->move(if(k=="previous")-1 else 1)
                "areas"->stack=stack+CityRoute(4,kind="regions",key=route.key,title=route.title+" · 地区")
                "city"->picked?.let {onSelect(it)}
                "pin"->picked?.let {
                    if(route.tab==0 && route.kind=="root" && route.page>0 &&
                        results.cities.size==1 && daily.favorite(it))stack=stack.dropLast(1)+route.copy(page=route.page-1)
                    daily.saveCity(it)
                }
                "region"->results.regions.getOrNull(i)?.let {region->
                    val countries=route.kind=="root" && route.tab==4
                    stack=stack+if(route.kind=="regions")CityRoute(4,kind="area",key=route.key,title=region.code,area=region.code)
                        else CityRoute(route.tab,kind=if(countries)"countries" else "branch",key=region.code,title=region.name)
                }
                "sub"->picked?.let {
                    stack=stack+CityRoute(route.tab,kind="branch",key=it.anchor.toString(),title=it.name+" · 区县")
                }
                "online"->if(route.kind=="online")search(input)
                    else {online=null;stack=stack.dropLast(1)+CityRoute(kind="online",key=input.trim())}
                "retry"->{online=null;retry++}
                "erase"->{daily.clearRecent();go(1)}
            }
        }
        BasicTextField(
            value=input,onValueChange={search(it)},singleLine=true,
            modifier=Modifier.offset(18.dp,12.dp).size((w-148).dp,48.dp)
                .semantics{contentDescription="搜索城市、区县或拼音"},
            textStyle=TextStyle(color=Color(colors.primaryText),fontSize=18.sp),
            cursorBrush=SolidColor(Color(colors.actionInk)),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={blur()},onDone={blur()}),
            decorationBox={inner->Box(Modifier.fillMaxSize().padding(start=39.dp),contentAlignment=Alignment.CenterStart){inner()}}
        )
    }
}

internal fun Art.citySheet(current:City,route:CityRoute,data:CityResults,saved:List<City>,
                           now:Long,weather:Map<Int,Weather?>,follow:Boolean?,hasText:Boolean) {
    panelSurface()
    val ink=colors.primaryText;val soft=colors.secondaryText;val accent=colors.actionInk
    rect(17f,12f,w-103f,48f,24f,colors.buttonFill)
    dot(38f,34f,7.6f,soft,2.2f);line(44f,40f,49f,45f,soft,2.2f)
    if(!hasText)fitText("城市、区县、拼音或英文",58f,42f,w-196f,17f,colors.quietText,480)
    else {
        val x=w-109f
        dot(x,36f,11f,colors.quietText)
        line(x-4,32f,x+4,40f,colors.porcelain,2f);line(x+4,32f,x-4,40f,colors.porcelain,2f)
        hit("clear","清空搜索",w-130,12,44,48)
    }
    text("完成",w-46f,42f,18f,accent,660,center)
    hit("done","关闭城市列表",w-82,7,73,54)
    if(route.nested || route.searching) {
        arrow(32f,88f,-1,accent)
        text("返回",48f,94f,16.5f,accent,610)
        hit("back","返回上一级",15,64,86,47)
        val online=route.kind=="online"
        val title=when {online->"联网结果";route.searching->"本地城市库";else->route.title}
        fitText(title,110f,95f,w-257f,18.5f,ink,660)
        if(route.searching && route.key.length>=2 || data.finer) {
            rect(w-142f,67f,123f,40f,20f,colors.buttonFill)
            val label=if(data.finer)"按地区" else if(online)"本地结果" else "联网搜索"
            text(label,w-81f,93f,16f,accent,640,center)
            hit(if(data.finer)"areas" else "online",label,w-150,63,134,48)
        } else if(route.nested) {
            fitText(if(route.tab==3)"国内" else "海外",w-25f,94f,96f,16f,soft,530,right)
        }
    } else {
        val cw=(w-32)/cityTabs.size
        cityTabs.forEachIndexed {i,name->
            val x=16+cw*i
            val active=i==route.tab
            if(active)rect(x+3f,68f,cw-6f,39f,19.5f,colors.selectedFill)
            text(name,x+cw*.5f,94f,17.5f,if(active)colors.onAccent else soft,620,center)
            hit("tab/$i",name,x,64,cw,47)
        }
    }
    val footer=h-50
    val rh=(footer-112)/3
    val mine=route.kind=="root" && route.tab==0
    fun blank(title:String,subtitle:String) {
        text(title,w*.5f,197f,19f,ink,650,center)
        fitText(subtitle,w*.5f,230f,w-70f,16f,soft,520,center)
    }
    if(data.loading)blank(if(route.kind=="online")"正在联网搜索" else "正在查找城市","")
    else if(data.note.isNotBlank()) {
        blank(data.note,"轻点重试")
        hit("retry","重新查询",20,125,w-40,164)
    } else if(data.regions.isNotEmpty()) {
        val continents=route.kind=="root" && route.tab==4
        val cols=if(continents)2 else 4
        val width=(w-30)/cols
        data.regions.forEachIndexed { i,r->
            val x=15+i%cols*width;val y=112+i/cols*rh
            rect(x+3f,y+3f,width-6f,rh-6f,16f,colors.buttonFill)
            if(continents) {
                text(r.name,x+17f,y+26f,17.5f,ink,650)
                val hint=listOf("东京 · 新加坡 · 首尔","巴黎 · 伦敦 · 罗马","纽约 · 温哥华","悉尼 · 奥克兰","开罗 · 开普敦","南大西洋岛屿")[i]
                fitText(hint,x+17f,y+46f,width-53f,13.5f,soft,530)
                arrow(x+width-25f,y+rh*.5f,1,accent)
            } else fitText(r.name,x+width*.5f,y+rh*.5f+6,width-18f,17f,ink,590,center)
            hit("region/$i",r.name,x,y,width,rh)
        }
    } else if(!mine && data.cities.isEmpty()) {
        when {
            route.tab==1 && route.kind=="root"->blank("还没有最近访问的城市","从热门、国内或海外选一座城市")
            route.kind=="online"->blank("未找到更多地点","换个写法，或试试当地名称")
            route.searching->blank("本地未找到该地点",if(route.key.length<2)"再输入一个字即可联网搜索" else "试试拼音、英文，或点右上方联网搜索")
            else->blank("这个地区暂无城市","请返回重选")
        }
    } else if(mine) {
        for(i in 0..2) {
            val y=112+i*rh
            val place=data.cities.getOrNull(i)
            if(place==null) {
                if(route.page==0) {
                    val overseas=i==2
                    val title=if(overseas)"浏览海外城市" else "按省份找城市"
                    rect(18f,y+4f,w-36f,rh-8f,16f,colors.buttonFill)
                    val cx=48f;val cy=y+.5f*rh
                    dot(cx,cy,13f,fade(accent,28))
                    line(cx-6,cy,cx+6,cy,accent,2.1f);line(cx,cy-6,cx,cy+6,accent,2.1f)
                    text(title,74f,cy+6f,17f,ink,620)
                    fitText(if(overseas)"东京 · 纽约 · 巴黎" else "北京 · 深圳 · 杭州",w-64f,cy+5,175f,15f,soft,520,right)
                    arrow(w-40f,cy,1,accent)
                    hit(if(overseas)"tab/4" else "tab/3",title,14,y,w-28,rh)
                }
                continue
            }
            val active=place.id==current.id
            val pin=saved.any{it.id==place.id}
            val q=weather[place.id]
            val height=rh-6f
            val x=w-211f
            clip(18f,y+3f,w-36f,height,16f)
            rect(18f,y+3f,w-36f,height,0f,colors.buttonFill)
            g.save();g.translate(x,y+3f)
            landscape(136f,height,place,SkyLight.at(place,now,q),false,true)
            g.restore();g.restore()
            if(active)rect(18f,y+3f,w-36f,height,16f,fade(accent,172),1.65f)
            fitText(place.name,34f,y+28f,x-125f,19f,ink,680)
            fitText(place.time(now)+" · "+place.detail,34f,y+rh-13f,x-110f,14f,soft,530)
            if(q!=null && !q.stale(now/1000)) {
                fitText("${q.temp}°",x-13,y+29f,73f,24f,ink,590,right)
                fitText(q.description,x-13,y+rh-13f,71f,13.5f,soft,540,right)
            } else if(active)text("当前",x-19,y+rh*.5f+5,14f,accent,590,right)
            star(w-47f,y+rh*.5f,11f,pin)
            hit("city/$i",place.name+"，"+place.detail,15,y,w-90,rh)
            hit("pin/$i",(if(pin)"取消收藏" else "收藏")+place.name,w-75,y,60,rh)
        }
    } else {
        val width=(w-30)/2
        for((i,place)in data.cities.withIndex()) {
            val x=15+i%2*width;val y=112+i/2*rh
            val active=place.id==current.id
            val pin=saved.any{it.id==place.id}
            val drill=route.tab==3 && place.children>0 && !route.searching
            rect(x+3f,y+3f,width-6f,rh-6f,16f,if(active)fade(accent,30) else colors.buttonFill)
            if(active)rect(x+3f,y+3f,width-6f,rh-6f,16f,fade(accent,172),1.6f)
            fitText(place.name,x+16f,y+27f,width-71f,18f,if(active)accent else ink,650)
            fitText(place.detail,x+16f,y+rh-13f,width-68f,13.8f,soft,510)
            hit("city/$i",place.name+"，"+place.detail,x,y,width-49,rh)
            if(drill) {
                text("区县",x+width-28f,y+rh*.5f+5f,14f,accent,620,center)
                hit("sub/$i",place.name+"的区县",x+width-49,y,49,rh)
            } else {
                star(x+width-28f,y+rh*.5f,10.8f,pin)
                hit("pin/$i",(if(pin)"取消收藏" else "收藏")+place.name,x+width-49,y,49,rh)
            }
        }
    }
    val mid=h-25f
    val paging=route.page>0 || data.more
    when {
        follow!=null && mine->{
            val label=if(follow)"✓ 跟随天气" else "跟随天气卡"
            fitText(label,24f,mid+5f,163f,15.5f,accent,620)
            hit("follow","跟随天气卡城市",15,footer,168,50)
        }
        route.tab==1 && route.kind=="root" && data.cities.isNotEmpty()->{
            text("清空最近",24f,mid+5f,15.5f,accent,580)
            hit("erase","清空最近访问",13,footer,130,50)
        }
        else->{
            val label=when{
                mine->"点星标收藏 · 左右滑动切换"
                route.kind=="online"->"Open-Meteo · GeoNames"
                route.kind=="root" && route.tab==3->"选择省份或直辖市"
                route.kind=="root" && route.tab==4->"选择所在大洲"
                else->"城市数据 · GeoNames"
            }
            fitText(label,24f,mid+5f,w-224f,14.8f,soft,510)
        }
    }
    if(paging) {
        fun page(cx:Float,dir:Int,enabled:Boolean) {
            if(enabled) {
                dot(cx,mid,19f,colors.buttonFill)
                hit(if(dir<0)"previous" else "next",if(dir<0)"上一页" else "下一页",cx.toInt()-28,footer,56,50)
            }
            arrow(cx,mid,dir,if(enabled)accent else fade(soft,74))
        }
        page(w-159f,-1,route.page>0)
        fitText("第 ${route.page+1} 页",w-100f,mid+5f,64f,15.5f,ink,590,center)
        page(w-41f,1,data.more)
    }
    frame()
}
