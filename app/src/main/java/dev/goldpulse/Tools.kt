package dev.goldpulse

import android.graphics.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.re2j.Pattern
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.*

internal fun Face.tools() {
    when(id) {
        51->calculator()
        52->units()
        53->exchange()
        54->splitBill()
        55->dateAlgebra()
        56->qrCode()
        57->palette()
        58->regex()
        59->unix()
        60->screen()
    }
}
private val nums=listOf("AC","±","%","÷","7","8","9","×","4","5","6","−","1","2","3","+","历史","0",".","=")
private val ops=listOf("÷","×","−","+")
private fun BigDecimal.short()=round(MathContext.DECIMAL64).stripTrailingZeros().toString().let { if(scale() in -10..15)round(MathContext.DECIMAL64).stripTrailingZeros().toPlainString() else it }
internal fun Pad.calc(key:String) {
    val value=d.s("val","0");val op=d.s("op")
    val a=d.s("left","0").toBigDecimalOrNull()?:BigDecimal.ZERO
    val b=value.toBigDecimalOrNull()?:BigDecimal.ZERO
    val reset=d.b("reset")
    fun compute()=when(op) {
        "+"->a+b;"−"->a-b;"×"->a*b;"÷"->a.divide(b,MathContext.DECIMAL64);else->b
    }
    val log=d.rows()
    when {
        key=="历史"->choose("点一次回填结果",log.map{it.optString("line")}+if(log.isEmpty())emptyList()else listOf("清空历史")) {i->
            if(i==log.size)ask("清空历史？"){d.set("rows" to null)}
            else d.set("left" to null,"op" to null,"val" to log[i].optString("answer"),"reset" to true)
        }
        key=="AC"->d.set("left" to null,"val" to "0","op" to null,"reset" to false)
        key=="±"->d.set("val" to b.negate().short(),"reset" to false)
        key=="%"->{
            val q=if(op in listOf("+","−"))a*b else b
            d.set("val" to q.movePointLeft(2).short(),"reset" to false)
        }
        key in ops || key=="="->{
            if(reset && op.isNotBlank() && key!="="){d.set("op" to key);return}
            val ans=runCatching{compute().short()}.getOrNull()
            if(ans==null || ans.toDoubleOrNull()?.isFinite()!=true){toast(if(b.signum()==0)"不能除以零" else "超出计算范围");return}
            val row=obj("line" to "${a.short()} $op $value = $ans","answer" to ans)
            d.set("val" to ans,"left" to ans,"op" to if(key=="=")null else key,"reset" to true,
                "rows" to if(op.isBlank())log else (listOf(row)+log).take(36))
        }
        else->{
            val before=if(reset)"0" else value
            if(before.length>=16 || (key=="." && before.contains(".")))return
            val out=if(before=="0" && key!=".")key else before+key
            d.set("val" to out,"reset" to false)
        }
    }
}
private fun Face.calculator() {
    label(d.s("op"),32,99,49,23,accent)
    label(d.s("val","0"),452,99,369,32,ink,610,right)
    action("复制结果",88,57,363,50){pad.copyText(d.s("val","0"))}
    nums.forEachIndexed{i,key->
        btn(key,20+(i%4)*112,111+i/4*47,105,42,when{key=="="->1;key in ops->2;key=="AC"->3;else->0},if(key.length>1)17 else 21){pad.calc(key)}
    }
}
private val unitNames=listOf("长度","重量","温度","面积","数据容量")
private val conversions=listOf(
    linkedMapOf("米" to 1.0,"厘米" to .01,"毫米" to .001,"千米" to 1000.0,"英寸" to .0254,"英尺" to .3048,"英里" to 1609.344,"海里" to 1852.0),
    linkedMapOf("千克" to 1.0,"克" to .001,"斤" to .5,"磅" to .45359237,"盎司" to .028349523125,"吨" to 1000.0),
    linkedMapOf("°C" to 1.0,"°F" to 1.0,"K" to 1.0),
    linkedMapOf("平方米" to 1.0,"平方英尺" to .09290304,"公顷" to 10000.0,"亩" to 10000.0/15,"平方千米" to 1e6,"英亩" to 4046.8564224),
    linkedMapOf("MB" to 1e6,"MiB" to 1048576.0,"GB" to 1e9,"GiB" to 1073741824.0,"TB" to 1e12,"TiB" to 1099511627776.0,"KB" to 1e3,"KiB" to 1024.0,"B" to 1.0,"bit" to .125)
)
internal fun convertUnit(type:Int,from:Int,to:Int,x:Double):Double {
    if(type==2) {
        val c=when(from){1->(x-32)/1.8;2->x-273.15;else->x}
        return when(to){1->c*1.8+32;2->c+273.15;else->c}
    }
    val f=conversions[type].values.toList()
    return x*f[from]/f[to]
}
private fun Face.units() {
    val cat=d.n("cat")
    val names=conversions[cat].keys.toList()
    val a=d.n("a");val b=d.n("b",1)
    val n=d.f("v",1.0)
    val m=convertUnit(cat,a,b,n)
    for(i in 0..1){
        val y=76+i*107
        val idx=if(i==0)a else b
        val value=if(i==0)n else m
        box(20,y,440,92)
        label(fmt(value,7),39,y+57,253,28,if(i==0)ink else accent,620)
        action("输入数量",22,y,265,91){
            pad.number("输入 · "+names[idx],fmt(value,8),-1e15,1e15){d.set("v" to if(i==0)it else convertUnit(cat,b,a,it))}
        }
        btn(names[idx]+" ▾",297,y+18,147,56,2){pad.choose("选择单位",names){j->d.set((if(i==0)"a" else "b") to j)}}
    }
    buttons(unitNames[cat]+" ▾" to {pad.choose("换算类别",unitNames){i->d.set("cat" to i,"a" to 0,"b" to 1,"v" to 1)}},
        "交换" to {d.set("a" to b,"b" to a,"v" to m)},"复制结果" to {pad.copyText(fmt(m,7))})
}
private val currencies=listOf("CNY","USD","EUR","JPY","HKD","GBP","AUD","SGD","KRW")
internal fun rates()=Request("fx",360) {
    runCatching {
        val a=remoteText("https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml",102400)
        val date=checkNotNull(Regex("""time=['"]([0-9-]+)['"]""").find(a)).groupValues[1]
        val map=JSONObject().put("EUR",1.0)
        Regex("""currency=['"]([A-Z]{3})['"]\s+rate=['"]([0-9.]+)['"]""").findAll(a).forEach {r->map.put(r.groupValues[1],r.groupValues[2].toDouble())}
        require(dateOf(date)!=null && currencies.all {map.optDouble(it)>0})
        obj("rates" to map,"date" to date,"source" to "欧洲央行")
    }.getOrElse {frankfurter()}
}
private fun frankfurter():JSONObject {
    val url="https://api.frankfurter.dev/v1/latest?base=CNY&symbols="+currencies.drop(1).joinToString(",")
    val fx=JSONObject(remoteText(url))
    require(fx.getString("base")=="CNY" && dateOf(fx.getString("date"))!=null)
    val map=fx.getJSONObject("rates").put("CNY",1.0)
    check(currencies.all{map.optDouble(it)>0})
    return fx.put("source","Frankfurter")
}
private fun Face.exchange() {
    val r=feed
    val key=d.s("currency","CNY")
    val amount=d.f("money",100.0)
    fun edit(k:String) {
        pad.number("输入 $k 金额",if(k==key)fmt(amount) else "",0.0,1e12){d.set("currency" to k,"money" to it)}
    }
    if(r==null)onlineEmpty("欧洲央行 · Frankfurter")
    else {
        val rates=r.getJSONObject("rates")
        val cny=amount/rates.optDouble(key)
        currencies.forEachIndexed{i,k->
            val y=66+i/3*60
            val x=20+i%3*149
            box(x,y,142,55,if(k==key)fade(accent,34)else soft,16)
            label(k,x+13,y+21,115,15,if(k==key)accent else muted)
            label(moneyText(cny*rates.optDouble(k)),x+13,y+43,118,19,if(k==key)accent else ink,610)
            action("输入 $k",x,y,142,55){edit(k)}
        }
        middle("${r.optString("source","欧洲央行")}   ·   参考汇率 ${r.optString("date")}   ·   ${stamp()}",270,14,muted)
    }
    buttons("刷新" to {pad.refreshData(true)},"输入币种和金额" to {pad.choose("选择币种",currencies){edit(currencies[it])}})
}

// All shares are integer cents. The first remainder participants get one extra cent.
internal fun balances(people:List<String>,rows:List<JSONObject>):LongArray {
    val net=LongArray(people.size)
    for(r in rows) {
        val paid=r.optInt("payer")
        val who=r.optInt("mask")
        val indices=people.indices.filter{who and (1 shl it)!=0}
        if(indices.isEmpty() || paid !in people.indices)continue
        val total=r.optLong("cents")
        net[paid]+=total
        for((j,i) in indices.withIndex())net[i]-=total/indices.size+if(j<total%indices.size)1L else 0L
    }
    return net
}
internal fun settle(people:List<String>,net:LongArray):List<String> {
    val n=net.copyOf()
    return buildList {
        for(i in n.indices)if(n[i]<0)for(j in n.indices)if(n[j]>0 && n[i]<0) {
            val x=min(-n[i],n[j]);n[i]+=x;n[j]-=x
            add("${people[i]} → ${people[j]}   ¥${moneyText(x/100.0)}")
        }
    }
}
private fun Face.splitBill() {
    val people=d.strings("people")
    val rows=d.rows()
    fun members() {
        pad.edit=Draft("参与人 · 空格分隔",people.joinToString(" "),limit=130,hint="小林 阿禾 小舟"){t->
            val p=ingredients(t)
            if(p.size !in 2..12 || p.distinct().size!=p.size || p.any{it.length>10})"请填 2 至 12 个不同的短名称" else {
                d.set("people" to p,"rows" to null);v.set("page" to 0,"summary" to false);null
            }
        }
    }
    val draft=v.sub("draft")
    if(draft!=null) {
        val mask=draft.optInt("mask")
        middle("选择分摊「${draft.optString("name")}」的人",90,20)
        people.forEachIndexed{i,t->
            val bit=1 shl i
            btn((if(mask and bit!=0)"✓ " else "")+t,20+i%3*149,104+i/3*46,142,42,if(mask and bit!=0)2 else 0) {
                v.set("draft" to draft.changed("mask" to (mask xor bit)))
            }
        }
        buttons("取消" to {v.set("draft" to null)},"全选" to {v.set("draft" to draft.changed("mask" to (1 shl people.size)-1))},"保存" to {
            if(mask==0)pad.toast("请至少选一个人")else {
                d.save(listOf(draft)+rows);v.set("draft" to null,"summary" to false,"page" to 0)
            }
        })
        return
    }
    val summary=v.b("summary")
    val n=if(summary)people.size else rows.size
    if(people.isEmpty()) {
        empty("一起算一笔账","先添加参与人，每笔支出可单独选择分摊对象")
        btn("添加参与人",20,293,440,kind=1){members()};return
    }
    val net=balances(people,rows)
    val p=page(n,3)
    if(summary) {
        val debits=balances(people,rows).also { a->rows.forEach{a[it.optInt("payer")]-=it.optLong("cents")} }
        people.drop(p*3).take(3).forEachIndexed {i,t->
            val j=i+p*3
            row(67+56*i,t,"应摊 ¥"+moneyText(-debits[j]/100.0),(if(net[j]>0)"收 " else "付 ")+moneyText(abs(net[j])/100.0),if(net[j]>=0)colors.rising else colors.alertInk)
        }
    } else {
        if(rows.isEmpty())middle("已有 ${people.size} 人，添加一笔共同支出",158,19,muted)
        rows.drop(p*3).take(3).forEachIndexed{i,r->
            val title=r.optString("name")
            row(67+56*i,title,"${people[r.optInt("payer")]} 垫付 · ${r.optInt("mask").countOneBits()} 人分摊","¥"+moneyText(r.optLong("cents")/100.0)){
                pad.choose(title,listOf("查看参与人","移除此笔")){
                    if(it==0)pad.read("分摊对象",people.filterIndexed{j,_->(r.optInt("mask") and (1 shl j))!=0}.joinToString("、"))
                    else pad.remove(title){d.save(rows.removed(i+p*3))}
                }
            }
        }
    }
    pager(n,3,y=238,width=180)
    btn(if(summary)"转账方案" else "合计 ¥"+moneyText(rows.sumOf{it.optLong("cents")}/100.0),214,238,246,kind=2){
        val bills=settle(people,net)
        pad.read("转账方案",if(bills.isEmpty())"已平衡" else bills.joinToString("\n"))
    }
    buttons("成员" to {
        if(rows.isEmpty())members()else pad.ask("更换成员并开新账？","当前所有分摊记录会清空，保留前请先记下结算方案。","继续"){members()}
    },(if(summary)"明细" else "结算") to {v.set("summary" to !summary,"page" to 0)},"＋ 支出" to {
        pad.input("消费项目",limit=32){name->
            pad.number("总金额 · 元",min=.01,max=1e8){m->
                pad.choose("谁垫付了？",people){payer->
                    v.set("draft" to obj("name" to name,"cents" to (m*100).roundToLong(),"payer" to payer,"mask" to (1 shl people.size)-1))
                }
            }
        }
    })
}
private fun Face.dateAlgebra() {
    val a=dateOf(d.s("a"))?:today;val b=dateOf(d.s("b"))?:a.plusDays(30)
    val n=ChronoUnit.DAYS.between(a,b)
    fun pick(k:String,dt:LocalDate){pad.dateInput("选择日期",dt.toString()){d.set(k to it.toString())}}
    btn(a.toString()+" "+weekday(a),20,74,211,54){pick("a",a)}
    middle("→",108,18,muted,26)
    btn(b.toString()+" "+weekday(b),249,74,211,54){pick("b",b)}
    middle((if(n>0)"+" else "")+"$n 天",202,42,accent)
    middle("相隔 ${abs(n)/7} 周 ${abs(n)%7} 天   ·   含首尾 ${abs(n)+1} 天",250,18,muted)
    buttons("从今天起" to {d.set("a" to day)},"交换" to {d.set("a" to b.toString(),"b" to a.toString())},"推算日期" to {
        pad.number("从 $a 往前或后推几天",n.toString(),-3652058.0,3652058.0,true){
            val target=a.plusDays(it.toLong())
            if(target.year in 1..9999)d.set("b" to target.toString())else pad.toast("推算结果超出日期范围")
        }
    })
}

internal fun makeQr(value:String)=QRCodeWriter().encode(value,BarcodeFormat.QR_CODE,1,1,mapOf(
    EncodeHintType.CHARACTER_SET to "UTF-8",EncodeHintType.MARGIN to 4))
private fun Face.qrCode() {
    val s=d.s("code")
    if(s.isEmpty()) {
        empty("把文字带到手机上","本地生成二维码，内容不会上传")
        btn("输入文字或链接",20,293,440,kind=1){pad.input("二维码内容",limit=450,multi=true){d.set("code" to it)}}
        return
    }
    val code=runCatching{makeQr(s)}.getOrNull()
    val big=v.b("big")
    if(code!=null) {
        val size=if(big)280 else 224
        val n=code.width
        val m=(size*2/n)/2f
        val r=n*m
        val x=(if(big)240f else 133f)-r/2
        val y=(if(big)203f else 174f)-r/2
        rect(x,y,r,r,4f,Color.WHITE)
        val pixel=Paint().apply{color=Color.BLACK}
        for(j in 0 until n)for(i in 0 until n)if(code[i,j])g.drawRect(x+i*m,y+j*m,x+(i+1)*m,y+(j+1)*m,pixel)
    }
    if(big) {
        action("缩小",80,63,320,292){v.toggle("big")};return
    }
    label("扫码带走",261,98,170,23,ink,660)
    lines(s,134,185,16,4,261)
    btn("放大",258,229,189,46,2){v.toggle("big")}
    action("放大二维码",22,62,222,224){v.toggle("big")}
    buttons("清除" to {pad.ask("清除保存的内容？"){d.set("code" to null)}},"编辑内容" to {
        pad.input("二维码内容",s,450,true){d.set("code" to it)}
    })
}
private fun hexColor(c:Int)=String.format(java.util.Locale.US,"#%06X",c and 0xffffff)
private fun rgbColor(c:Int)="rgb(${Color.red(c)}, ${Color.green(c)}, ${Color.blue(c)})"
private fun Face.palette() {
    fun component(k:String,def:Double)=v.f(k,d.f(k,def))
    val hue=component("hue",205.0);val sat=component("sat",69.0);val light=component("light",85.0)
    val mode=d.n("mode")
    val shifts=listOf(listOf(0,-18,18,-36,36),listOf(0,180,155,205,25),listOf(0,120,240,100,260))[mode]
    fun shifted(by:Int)=(hue+by+360.0)%360.0
    val list=shifts.map{Color.HSVToColor(floatArrayOf(shifted(it).toFloat(),sat.toFloat()/100f,light.toFloat()/100f))}
    list.forEachIndexed{i,c->
        val x=20+i*89
        box(x,63,84,85,c,15)
        val bright=Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114>137000
        middle(hexColor(c),131,14,if(bright)Color.BLACK else Color.WHITE,80,x+42)
        action("复制色值",x,63,84,85){
            pad.choose(hexColor(c),listOf("复制 HEX","复制 RGB","设为主色")){j->
                if(j==2)d.set("hue" to shifted(shifts[i]))else pad.copyText(if(j==0)hexColor(c)else rgbColor(c))
            }
        }
    }
    listOf("色相" to hue.roundToInt()%360,"饱和" to sat.roundToInt(),"明度" to light.roundToInt()).forEachIndexed{i,(name,n)->
        val y=156+i*45
        val key=listOf("hue","sat","light")[i];val max=if(i==0)359 else 100
        label(name,26,y+26,61,16)
        label(n.toString(),106,y+26,42,17,accent,560,right)
        action("修改$name",20,y,94,41){pad.number(name,n.toString(),0.0,max.toDouble(),true){d.set(key to it.toInt())}}
        fun move(delta:Int){d.set(key to if(i==0)Math.floorMod(n+delta,360)else (n+delta).coerceIn(0,max))}
        btn("−",120,y,50,40,0,21){move(-5)}
        progressBar(183,y+16,207,n.toDouble()/max,list[0])
        btn("＋",404,y,55,40,0,20){move(5)}
    }
    buttons(listOf("邻近色","互补色","三角色")[mode] to {d.cycle("mode",3)},"输入 HEX" to {
        pad.edit=Draft("主色 HEX",hexColor(list[0]),7){s->
            val clean=s.trim().removePrefix("#")
            if(!clean.matches(Regex("[a-fA-F0-9]{6}")))"请输入六位十六进制色值"
            else {
                val out=FloatArray(3);Color.colorToHSV(col(clean),out)
                d.set("hue" to out[0].toDouble(),"sat" to 100.0*out[1],"light" to 100.0*out[2]);null
            }
        }
    },"复制主色" to {pad.copyText(hexColor(list[0]))})
}
private const val defaultExpression="([a-zA-Z]+)-(\\d+)"
private const val defaultText="PICO-2026  island-14  hello"
internal fun matchesOf(expr:String,s:String):List<String> {
    val m=Pattern.compile(expr).matcher(s)
    return buildList {
        while(size<80 && m.find()){
            val groups=(1..min(m.groupCount(),15)).joinToString("   "){"#$it  "+(m.group(it)?:"∅").take(256)}
            add("[${m.start()}, ${m.end()})  "+m.group().take(512)+if(groups.isEmpty())"" else "\n$groups")
        }
    }
}
private fun Face.regex() {
    val expr=d.s("re",defaultExpression)
    val text=d.s("sample",defaultText)
    val results=runCatching{matchesOf(expr,text)}
    val list=results.getOrNull().orEmpty()
    row(63,expr,"RE2 · 点此修改表达式",if(results.isFailure)"语法错误" else "${list.size} 处匹配",if(results.isFailure)colors.alertInk else accent) {
        pad.input("正则表达式 · RE2",expr,256){d.set("re" to it);v.set("page" to 0)}
    }
    row(120,text,"样例文本","编辑"){
        pad.input("样例文本",text,4096,true){d.set("sample" to it);v.set("page" to 0)}
    }
    val selected=list.getOrNull(page(list.size,1))
    val info=results.exceptionOrNull()?.message?:selected?:"没有匹配。表达式支持 (?i) 等 RE2 标志。"
    lines(info,204,415,16,3,32,if(results.isFailure)colors.alertInk else ink)
    pager(list.size,1)
    btn("详情",212,293,117){pad.read("匹配与分组",info+"\n最多显示前 80 处匹配和每处的前 15 个组。")}
    btn("复制",338,293,122,kind=1){pad.copyText(info)}
}
private val localFormat=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(java.time.format.ResolverStyle.STRICT)
internal fun parseTime(s:String,zone:ZoneId):Long?=runCatching {
    val date=LocalDateTime.parse(s.trim().replace('T',' '),localFormat)
    val offsets=zone.rules.getValidOffsets(date)
    if(date.year !in 1..9999 || offsets.isEmpty())null else date.toInstant(offsets.first()).toEpochMilli()
}.getOrNull()
private fun Face.unix() {
    val instant=d.l("instant",now)
    val sys=ZoneId.systemDefault()
    val sec=Math.floorDiv(instant,1000L).toString()
    val local=Instant.ofEpochMilli(instant).atZone(sys).format(localFormat)
    val utc=Instant.ofEpochMilli(instant).atZone(ZoneOffset.UTC).format(localFormat)
    val values=listOf(sec,instant.toString(),local,utc)
    fun edit(i:Int) {
        pad.edit=Draft(if(i<2)"Unix "+if(i==0)"秒" else "毫秒" else if(i==2)"本地时间" else "UTC 时间",values[i],24){s->
            val t=if(i>=2)parseTime(s,if(i==2)sys else ZoneOffset.UTC)
                else s.trim().toLongOrNull()?.let { if(i==0)runCatching{Math.multiplyExact(it,1000L)}.getOrNull()else it }
            if(t==null || t !in -62135596800000L..253402300799999L)"日期无效，请按示例格式输入" else {d.set("instant" to t);null}
        }
    }
    values.forEachIndexed{i,s->
        row(64+56*i,s,listOf("Unix 秒","Unix 毫秒","本地 · ${sys.id}","UTC")[i],"编辑"){
            edit(i)
        }
    }
    buttons("复制" to {pad.choose("选择格式",values){pad.copyText(values[it])}},(if(d.l("instant",-1)==-1L)"跟随此刻" else "回到此刻") to {d.set("instant" to null)})
}
private fun Face.screen() {
    val px=d.n("width",3840);val py=d.n("height",2160)
    val a=d.f("a",16.0);val b=d.f("b",9.0)
    val diag=d.f("diag",27.0)
    val norm=hypot(a,b);val w=diag*a/norm;val h=diag*b/norm
    val fw=(195*a/max(a,b)).roundToInt().coerceAtLeast(6)
    val fh=(180*b/max(a,b)).roundToInt().coerceAtLeast(6)
    val x=131-fw/2;val y=170-fh/2
    rect(x.toFloat(),y.toFloat(),fw.toFloat(),fh.toFloat(),9f,accent,3f)
    line(x.toFloat(),y+fh.toFloat(),x+fw.toFloat(),y.toFloat(),fade(accent,155),1.5f)
    box(82,149,98,42,colors.paper)
    middle("${fmt(diag)}″",177,19,ink,89,131)
    label("宽   ${fmt(w*2.54,2)} cm",250,105,207,19)
    label("高   ${fmt(h*2.54,2)} cm",250,147,207,19)
    label("${fmt(hypot(px.toDouble(),py.toDouble())/diag,1)} PPI",249,197,203,24,accent)
    label(if(abs((px/py.toDouble())/(a/b)-1)<.01)"比例与分辨率相符" else "注意宽高比不同",250,243,202,16,muted)
    buttons("${fmt(a)} : ${fmt(b)}" to {
        pad.number("比例 · 宽",fmt(a),.1,9999.0){r->pad.number("比例 · 高",fmt(b),.1,9999.0){d.set("a" to r,"b" to it)}}
    },"$px × $py" to {
        pad.number("水平像素",px.toString(),1.0,99999.0,true){r->pad.number("垂直像素",py.toString(),1.0,99999.0,true){d.set("width" to r.toInt(),"height" to it.toInt())}}
    },"对角线" to {pad.number("对角线 · 英寸",fmt(diag),.1,5000.0){d.set("diag" to it)}})
}
