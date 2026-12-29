package dev.goldpulse

import android.content.Context
import androidx.compose.runtime.*
import java.time.ZoneId
import java.util.Locale

internal val shanghai:ZoneId=ZoneId.of("Asia/Shanghai")
internal val eastern:ZoneId=ZoneId.of("America/New_York")
internal val Island.isTape get()=this==Island.Gold || this==Island.Bitcoin || this==Island.UsMarket || this==Island.ChinaMarket

// A feed symbol is specific to its market. Never share quotes by display name or price.
internal data class Instrument(
    val island:Island,val code:String,val name:String,val board:String,val unit:String,val digits:Int=2,
    val vendorId:String=code,val alternate:String="",val index:Boolean=false,val aliases:String=""
) {
    val key get()=island.tag+"-"+code
    val future get()=island==Island.Gold
    val coin get()=island==Island.Bitcoin
    val us get()=island==Island.UsMarket
    val china get()=island==Island.ChinaMarket
    val hongKong get()=china && code.startsWith("hk")
    val grain get()=board=="CBOT"
    val domesticIndex get()=china && index && !hongKong
    val label get()=when {
        coin->"$code / USD"
        china->code.uppercase(Locale.ROOT)
        else->code
    }
    val clock get()=if(us)eastern else shanghai
    val quotedUnit get()=when {
        index->"点"
        else->unit
    }
    val kind get()=when {
        future->"期货"
        coin->"现货"
        index->"指数"
        board=="ETF"->"ETF"
        else->"股票"
    }
    fun title(official:String="")=if(name==label && china && official.isNotBlank())official else name
    fun money(v:Double,signed:Boolean=false)=String.format(Locale.US,
        "%"+(if(signed)"+" else "")+",.${digits}f",v)
    val sessionZone get()=if(future || us)eastern else shanghai
    val closeHour get()=when {grain->14;future->17;us || hongKong->16;else->15}
}
private fun future(code:String,name:String,exchange:String,unit:String,digits:Int=2,sym:String=code)=
    Instrument(Island.Gold,code,name,exchange,unit,digits,"@$sym.1","$code=F")
private fun coin(code:String,name:String,digits:Int)=
    Instrument(Island.Bitcoin,code,name,"现货","USD",digits,"$code/USD")
private fun usIndex(code:String,name:String,yahoo:String=code,words:String="")=
    Instrument(Island.UsMarket,code,name,"美股","点",2,".$code","^$yahoo",true,words)
private fun usStock(code:String,name:String=code,etf:Boolean=false)=
    Instrument(Island.UsMarket,code,name,if(etf)"ETF" else "美股","USD",2,code,code.replace('.','-'))
private fun chinaStock(code:String,name:String=code.uppercase(Locale.ROOT),idx:Boolean=false,alt:String=""):Instrument {
    val hk=code.startsWith("hk")
    val board=if(hk)"港股" else if(code.startsWith("sh"))"沪市" else "深市"
    val yahoo=if(alt.isNotEmpty())alt else when {
        hk->code.drop(2).trimStart('0').padStart(4,'0')+".HK"
        else->code.drop(2)+if(code.startsWith("sh"))".SS" else ".SZ"
    }
    val unit=when {
        idx->"点"
        code.startsWith("sh9")->"USD"
        hk || code.startsWith("sz2")->"HKD"
        else->"CNY"
    }
    val precision=if(!idx && (hk || code.startsWith("sh9") || code.startsWith("sh5") ||
        code.startsWith("sz1")))3 else 2
    return Instrument(Island.ChinaMarket,code,name,board,unit,precision,code,yahoo,idx)
}
internal val commodities=listOf(
    future("GC","黄金","COMEX","美元/盎司"),
    future("SI","白银","COMEX","美元/盎司",3),
    future("HG","铜","COMEX","美元/磅",4),
    future("PL","铂金","NYMEX","美元/盎司"),
    future("PA","钯金","NYMEX","美元/盎司"),
    future("CL","WTI 原油","NYMEX","美元/桶"),
    future("LCO","布伦特原油","ICE","美元/桶").copy(alternate=""),
    future("NG","天然气","NYMEX","USD/MMBtu",3),
    future("RB","汽油","NYMEX","美元/加仑",4),
    future("ZC","玉米","CBOT","美分/蒲式耳",2,"C"),
    future("ZS","大豆","CBOT","美分/蒲式耳",2,"S"),
    future("ZW","小麦","CBOT","美分/蒲式耳",2,"W")
)
internal val cryptoPairs=listOf(
    coin("BTC","比特币",2),coin("ETH","以太坊",2),coin("SOL","Solana",3),
    coin("XRP","瑞波币",5),coin("DOGE","狗狗币",6),coin("ADA","艾达币",5),
    coin("LTC","莱特币",3),coin("BCH","比特币现金",2),coin("LINK","Chainlink",4),
    coin("AVAX","Avalanche",4),coin("DOT","波卡",5),coin("UNI","Uniswap",4)
)
internal val usListings=listOf(
    usIndex("IXIC","纳斯达克综合",words="纳指 纳综 Nasdaq COMP"),usIndex("NDX","纳斯达克 100",words="纳指100 Nasdaq100"),
    usIndex("SPX","标普 500","GSPC","标准普尔 SP500 S&P500"),usIndex("DJI","道琼斯工业",words="道指 DJIA"),
    usIndex("RUT","罗素 2000"),usIndex("VIX","波动率指数",words="恐慌"),
    usStock("QQQ","纳指 100",true),usStock("SPY","标普 500",true),usStock("DIA","道琼斯",true),
    usStock("AAPL","苹果"),usStock("NVDA","英伟达"),usStock("MSFT","微软"),
    usStock("GOOGL","谷歌 A"),usStock("AMZN","亚马逊"),usStock("META","Meta"),
    usStock("TSLA","特斯拉"),usStock("AVGO","博通"),usStock("AMD","超威半导体"),
    usStock("TSM","台积电"),usStock("BABA","阿里巴巴"),usStock("PDD","拼多多"),
    usStock("BRK.B","伯克希尔 B"),usStock("JPM","摩根大通"),usStock("NFLX","奈飞")
)
internal val chinaListings=listOf(
    chinaStock("sh000001","上证指数",true),chinaStock("sz399001","深证成指",true),
    chinaStock("sz399006","创业板指",true),chinaStock("sh000300","沪深 300",true),
    chinaStock("sh000016","上证 50",true),chinaStock("sh000688","科创 50",true),
    chinaStock("sh000905","中证 500",true),chinaStock("sz399673","创业板 50",true),
    chinaStock("sh000852","中证 1000",true),chinaStock("hkHSI","恒生指数",true,"^HSI"),
    chinaStock("hkHSTECH","恒生科技",true,"HSTECH.HK"),chinaStock("hkHSCEI","恒生国企",true,"^HSCE"),
    chinaStock("sh600519","贵州茅台"),chinaStock("sz300750","宁德时代"),chinaStock("sz002594","比亚迪"),
    chinaStock("sh601318","中国平安"),chinaStock("sh600036","招商银行"),chinaStock("sz000001","平安银行"),
    chinaStock("sh601398","工商银行"),chinaStock("sz000333","美的集团"),chinaStock("sh688981","中芯国际"),
    chinaStock("hk00700","腾讯控股"),chinaStock("hk09988","阿里巴巴"),chinaStock("hk01810","小米集团")
)
internal fun listings(item:Island)=when(item) {
    Island.Gold->commodities
    Island.Bitcoin->cryptoPairs
    Island.UsMarket->usListings
    Island.ChinaMarket->chinaListings
    else->error("not a market")
}

// Only an explicitly selected ticker leaves the device. Never interpolate a search term in a URL.
private val usSymbol=Regex("[A-Z]{1,6}(?:\\.[A-Z])?")
private val cnSymbol=Regex("(?:sh[0569]\\d{5}|sz[0123]\\d{5}|hk\\d{5})")
internal fun instrument(item:Island,code:String):Instrument? {
    listings(item).firstOrNull {it.code==code}?.let{return it}
    return when {
        item==Island.UsMarket && usSymbol.matches(code)->usStock(code)
        item==Island.ChinaMarket && cnSymbol.matches(code)->chinaStock(code,idx=code.startsWith("sh0") || code.startsWith("sz399"))
        else->null
    }
}
internal fun findListings(item:Island,phrase:String):List<Instrument> {
    val raw=phrase.trim().uppercase(Locale.ROOT).replace(" ","").removePrefix("^")
    if(raw.isEmpty())return listings(item)
    val code=when(item) {
        Island.UsMarket->raw.replace('-','.').removePrefix(".")
        Island.ChinaMarket->when {
            raw.startsWith("HK") && raw.length in 3..7 && raw.drop(2).all(Char::isDigit)->"hk"+raw.drop(2).padStart(5,'0')
            raw.startsWith("SH")||raw.startsWith("SZ")||raw.startsWith("HK")->raw.take(2).lowercase(Locale.ROOT)+raw.drop(2)
            raw.all(Char::isDigit) && raw.length==6->(if(raw.first() in "569")"sh" else "sz")+raw
            raw.all(Char::isDigit) && raw.length in 4..5->"hk"+raw.padStart(5,'0')
            else->raw
        }
        else->raw.removeSuffix("/USD")
    }
    val result=listings(item).filter {v->
        listOf(v.code,v.name,v.board,v.vendorId,v.alternate,v.aliases).any{ it.replace(" ","").contains(raw,true) }
    }
    val exact=instrument(item,code)
    return when {
        exact==null->result
        exact in listings(item)->(listOf(exact)+result).distinct()
        result.isNotEmpty() && result.any {v->v.name.equals(raw,true) || v.aliases.split(" ").any{it.equals(raw,true)}}->result
        else->(listOf(exact)+result).distinct()
    }
}

// Keep the 4.1 preference files and period keys. The four windows can be active together.
internal class MarketShelf(context:Context,val island:Island) {
    val cacheFolder=context.cacheDir
    private val prefs=context.getSharedPreferences(island.tag,0)
    private val storage=Record(prefs,"instruments")
    val defaults=listings(island)
    var current by mutableStateOf(instrument(island,storage.s("symbol"))?:defaults.first())
        private set
    var latest by mutableStateOf<Quote?>(null)
        private set
    var unavailable by mutableStateOf(false)
        private set
    val periodKey=if(island==Island.Bitcoin)"span" else "period"
    var period by mutableStateOf(PeriodView.entries.firstOrNull {it.name==prefs.getString(periodKey,null)}
        ?:if(island==Island.Gold)PeriodView.WEEK else PeriodView.DAY)
        private set
    val favorites get()=storage.strings("stars").mapNotNull {instrument(island,it)}
    val recent get()=storage.strings("recent").mapNotNull {instrument(island,it)}
    fun choose(asset:Instrument) {
        require(asset.island==island)
        if(current==asset)return
        val history=(listOf(asset,current)+recent).distinct().take(12)
        latest=null
        unavailable=false
        current=asset
        storage.set("symbol" to current.code,"recent" to history.map{it.code})
    }
    fun star(asset:Instrument) {
        require(asset.island==island)
        val pins=favorites
        storage.set("stars" to (if(asset in pins)pins-asset else pins+asset).map{it.code})
    }
    fun step(dir:Int) {
        val pins=favorites
        val all=(if(pins.size>=2)pins else defaults+recent).distinct()
        val at=all.indexOf(current)
        choose(all[if(at==-1)if(dir>0)0 else all.lastIndex else Math.floorMod(at+dir,all.size)])
    }
    fun changePeriod(view:PeriodView) {
        period=view
        prefs.edit().putString(periodKey,view.name).apply()
    }
    fun markUnavailable(asset:Instrument) {
        if(asset==current)unavailable=true
    }
    fun publish(q:Quote,fromCache:Boolean=false) {
        if(q.asset==current){latest=q;unavailable=fromCache}
    }
}
