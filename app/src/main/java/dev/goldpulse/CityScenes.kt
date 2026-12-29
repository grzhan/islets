package dev.goldpulse

import android.graphics.*
import android.util.LruCache
import androidx.core.graphics.PathParser
import io.github.cosinekitty.astronomy.*
import kotlin.math.*
import kotlin.random.Random

internal fun City.sunAngle(ms:Long):Double {
    val t=Time.fromMillisecondsSince1970(ms)
    val observer=Observer(lat,lon,0.0)
    val sun=equator(Body.Sun,t,observer,EquatorEpoch.OfDate,Aberration.Corrected)
    return horizon(t,observer,sun.ra,sun.dec,Refraction.None).altitude
}

// A city always has the same geography, including when weather is unavailable.
// Only sky, atmospheric depth, lights, reflections and precipitation change with time.
internal data class SkyLight(val day:Boolean,val low:Boolean,val rising:Boolean,val code:Int) {
    companion object {
        fun at(city:City,ms:Long,weather:Weather?,mode:Int=0,sky:Int=0):SkyLight {
            val fresh=weather?.takeUnless {it.stale(ms/1000) || it.city!=city.id}
            val sun=if(mode==0)city.sunAngle(ms) else if(mode==1)45.0 else -45.0
            val day=if(mode==0)fresh?.day?:(sun>=-.83) else mode==1
            val localHour=((ms/3600000.0+city.lon/15)%24+24)%24
            return SkyLight(day,sun in -6.5..9.0,localHour<12,
                when(sky){1->0;2->63;else->fresh?.code?:-1})
        }
    }
}
internal fun Art.landscape(w:Float,h:Float,city:City,sky:SkyLight,readout:Boolean=true,crop:Boolean=false) {
    g.save()
    g.clipRect(0f,0f,w,h)
    val zoom=if(crop)max(w/260f,h/210f) else w/500f
    val sy=if(crop)zoom else h/210f
    g.translate(w-500f*zoom,(h-210f*sy)*.5f)
    g.scale(zoom,sy)
    Vista(this,city,sky).draw(readout)
    g.restore()
}

private val paths=object:LruCache<String,Path>(512) {
    override fun create(key:String)=PathParser.createPathFromPathData(key)
}
internal fun blend(a:Int,b:Int,f:Float):Int {
    fun ch(v:Int,w:Int)=(v+(w-v)*f).roundToInt().coerceIn(0,255)
    return Color.rgb(ch(Color.red(a),Color.red(b)),ch(Color.green(a),Color.green(b)),ch(Color.blue(a),Color.blue(b)))
}
internal enum class Terrain { HARBOR, RIVER, KARST, DUNES, PEAKS, TROPICS, TOWN, OLD, NORTH, CANAL, HILLS, PLAIN }

internal class Vista(val a:Art,val place:City,val sky:SkyLight) {
    val g=a.g
    val key=place.anchor
    val seed=place.id*1239137+place.name.hashCode()*19+(place.lat*100).roundToInt()
    val random=Random(seed)
    val terrain=setting(place)
    val day=sky.day
    val low=sky.low
    val lit=!day || low
    val rainy=sky.code in 51..67 || sky.code in 80..82 || sky.code>=95
    val snow=sky.code in 71..77 || sky.code in 85..86
    val fog=sky.code==45 || sky.code==48
    val gray=rainy || snow || fog || sky.code==3
    val warm=terrain in setOf(Terrain.DUNES,Terrain.OLD,Terrain.PLAIN)
    val tropical=terrain==Terrain.TROPICS
    val water=terrain in setOf(Terrain.HARBOR,Terrain.RIVER,Terrain.KARST,Terrain.TROPICS,Terrain.CANAL)
    private val palette=when {
        low && gray->"52638C 9F91A5 F9C392 543F5B"
        low && sky.rising->"587CBB F2A695 FFE6AB 423867"
        low->"414582 F57D75 FFDB8D 363261"
        !day && gray->"142539 354C63 6F7887 162336"
        !day->listOf("101C40 284981 A77D97 121E3B","121937 244570 668BB7 131D38",
            "171B40 3B4578 9D82A3 171B36","10253F 19506C 71A8B8 11273B")[Math.floorMod(seed,4)]
        snow->"768FAD C3D9E6 FFF5EF 344862"
        fog->"90A9B6 C4D7D4 FFF7E2 3F5961"
        rainy->"405D7C 7599AF C3D3CF 21394D"
        gray->"617D9C 99B8C9 F2E2C9 324766"
        tropical->"0E85B0 5AC6CE FFF0B1 125665"
        warm->"509FC3 96CDD8 FBD5A1 444461"
        else->listOf("2E86C5 78C8ED FFE3B6 253C61","1E8CBA 71CBDA F6ECC2 1C475D",
            "426DBD 82BEED FAD5B6 293D65","428FC8 84CEDF F3E6C0 304A64")[Math.floorMod(seed,4)]
    }.split(' ').map(::col)
    val top=palette[0];val mid=palette[1];val horizon=palette[2];val deep=palette[3]
    val ink=blend(deep,col("081126"),.3f)
    val face=blend(deep,mid,if(day).33f else .22f)
    val edge=blend(deep,if(low)horizon else mid,if(lit).72f else .65f)
    val stone=blend(deep,horizon,if(day).65f else .32f)
    val gold=if(lit)col("FFD083") else col("FFBC58")
    val red=if(!day)col("BF564F") else col("DC5444")
    val white=if(lit)col("E6E8E6") else col("FFF9EA")
    val leaf=if(lit)blend(deep,col("124D50"),.29f) else blend(deep,col("237A66"),.66f)
    val lamp=if(lit)col("FFF1AC") else blend(horizon,white,.54f)
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin=Paint.Join.ROUND
        strokeCap=Paint.Cap.ROUND
    }
    fun p(color:Int,path:String,stroke:Float=0f) {
        brush.color=color
        brush.style=if(stroke>0)Paint.Style.STROKE else Paint.Style.FILL
        brush.strokeWidth=stroke
        g.drawPath(paths.get(path),brush)
    }
    fun ln(x:Number,y:Number,x2:Number,y2:Number,c:Int,s:Float=1f)=a.line(x.toFloat(),y.toFloat(),x2.toFloat(),y2.toFloat(),c,s)
    fun r(x:Number,y:Number,w:Number,h:Number,c:Int,rad:Float=0f)=a.rect(x.toFloat(),y.toFloat(),w.toFloat(),h.toFloat(),rad,c)
    fun o(x:Number,y:Number,r:Number,c:Int,s:Float=0f)=a.dot(x.toFloat(),y.toFloat(),r.toFloat(),c,s)
    fun glow(x:Number,y:Number,r:Number,c:Int)=a.glow(x.toFloat(),y.toFloat(),r.toFloat(),c)
    fun grad(y:Float,h:Float,vararg colors:Int) {
        val shader=LinearGradient(0f,y,0f,y+h,colors,null,Shader.TileMode.CLAMP)
        g.drawRect(0f,y,500f,y+h,Paint().apply {this.shader=shader})
    }
    inline fun at(x:Number,y:Number,s:Float=1f,sy:Float=s,draw:()->Unit) {
        g.save();g.translate(x.toFloat(),y.toFloat());g.scale(s,sy)
        draw();g.restore()
    }
    fun draw(readout:Boolean) {
        grad(0f,176f,top,mid,horizon)
        r(0,175,500,35,horizon)
        atmosphere()
        hills()
        if(!domesticMark() && !globalMark()) regional()
        foreground()
        precipitation()
        if(a.colors.dark && day)r(0,0,500,210,fade(col("0D182D"),48))
        if(readout) {
            val left=when {
                low->col("402842")
                !day->col("0C1B32")
                warm->col("313654")
                tropical->col("083B4C")
                else->blend(deep,col("0B263F"),.55f)
            }
            val shader=LinearGradient(0f,0f,294f,0f,intArrayOf(
                fade(left,if(day)181 else 111),fade(left,if(day)163 else 107),fade(left,0)),
                floatArrayOf(0f,.56f,1f),Shader.TileMode.CLAMP)
            g.drawRect(0f,0f,300f,210f,Paint().apply {this.shader=shader})
        }
    }
    private fun atmosphere() {
        val stars=Random(seed+719)
        if(!day && !low && !gray) {
            for(i in 0..56) {
                val x=stars.nextInt(100,500);val y=stars.nextInt(3,128)
                val c=fade(white,stars.nextInt(82,238))
                o(x,y,if(i%8==0)1.1f else .65f,c)
                if(i%12==0) {ln(x-2,y,x+2,y,c,.7f);ln(x,y-2,x,y+2,c,.7f)}
            }
            if(terrain==Terrain.NORTH && abs(place.lat)>58) {
                for(i in 0..18) at(0,i*1.5f){p(col("1755F6C2"),"M100 0 Q240 120 330 43 T540 12",3f)}
            }
        }
        val x=when(key) {
            310100,510100,810000,-5128581->278
            110100,420100,440100,-2643743->285
            else->280+Math.floorMod(seed,55)
        }
        val y=if(low)103 else 40+Math.floorMod(seed/11,28)
        if(!gray && sky.code>=0 || low && !rainy) {
            val radius=if(low)26 else if(day)19 else 15
            glow(x,y,96,if(day || low)col("AAFED980") else col("6666BCFF"))
            glow(x,y,44,if(day || low)col("AFFFF5A0") else col("7792D7FF"))
            if(day || low) {
                o(x,y,radius,if(low)col("FFFFBE") else col("FFF8D5"))
                o(x,y,radius+4,fade(white,75),.9f)
            } else at(x,y) {p(col("EBF7FF"),"M5 -15 A16 16 0 1 0 16 4 A14 14 0 0 1 5 -15Z")}
        }
        val count=when {gray->11;sky.code==2->8;sky.code==1->6;else->3}
        repeat(count){i->
            val x0=stars.nextInt(114,485)
            val y0=if(gray)stars.nextInt(10,126) else stars.nextInt(19,102)
            val s=stars.nextInt(58,145)/100f
            at(x0,y0,s*1.38f,s*(if(gray || count>3)1f else .34f)) {
                p(fade(if(rainy)top else white,if(!day && !low)24 else if(gray)76 else 98),
                    "M-21 5 Q-15 1 -10 2 Q-7 -6 1 -3 C9 -21 31 -19 36 -5 Q49 -9 55 1 Q68 1 77 5 Q35 9 -21 5")
                ln(-8,9,37,9,fade(white,40),1.3f)
            }
        }
        if(day && !gray && terrain!=Terrain.TOWN) {
            at(257,82,.76f){p(fade(deep,145),"M-8 -2 Q-3 -3 0 1 Q4 -4 9 -4 M14 6 Q19 5 21 9 Q23 6 27 6",1.5f)}
        }
    }

    private fun hills() {
        val shape=Random(seed xor 9207)
        val peaks=terrain==Terrain.PEAKS
        for(j in 0..1) {
            val ridge=Path()
            val c=blend(horizon,face,if(j==0).27f else .52f)
            val high=when(terrain) {
                Terrain.PEAKS->62;Terrain.HILLS,Terrain.NORTH->46
                Terrain.KARST,Terrain.DUNES->34;Terrain.HARBOR,Terrain.TROPICS->19
                else->21
            }
            val base=if(peaks)126 else 139
            val y=base+j*21
            val w=if(peaks)35 else if(terrain==Terrain.DUNES)120 else 64
            ridge.moveTo(-20f,200f)
            var previous=y.toFloat()
            var x=-w
            while(x<=500+w) {
                val next=y-shape.nextFloat()*high
                if(peaks) {
                    ridge.lineTo(x+w*.54f,previous*.38f+next*.62f+shape.nextFloat()*11)
                    ridge.lineTo(x+w.toFloat(),next)
                } else ridge.cubicTo(x+w*.42f,previous,x+w*.68f,next,x+w.toFloat(),next)
                x+=w
                previous=next
            }
            ridge.lineTo(540f,200f);ridge.close()
            brush.color=c;brush.style=Paint.Style.FILL;g.drawPath(ridge,brush)
        }
        if(terrain==Terrain.KARST) {
            repeat(8){i->at(197+i*45,173,shape.nextInt(5,12)/10f,shape.nextInt(5,13)/10f){
                p(blend(horizon,face,if(i%2==0).56f else .76f),
                    "M-45 0 Q-16 -20 -17 -59 C-16 -84 -7 -81 -5 -95 Q12 -108 14 -71 Q18 -24 36 0Z")
                p(fade(horizon,47),"M-28 -14 Q-13 -35 -13 -69 L-1 -87 L-4 -62 L-8 -45 L-13 -22Z")
            }}
        }
        if(terrain in setOf(Terrain.RIVER,Terrain.TOWN,Terrain.HARBOR,Terrain.PLAIN,Terrain.CANAL) ||
            key in listOf(110100,500100,610100,810000,330100,440300,-1850147)) {
            for(layer in 0..1) {
                val tone=blend(horizon,face,if(layer==0).46f else .72f)
                var x=0
                while(x<500) {
                    val w=shape.nextInt(8,25)
                    val ht=shape.nextInt(16,if(terrain==Terrain.TOWN || terrain==Terrain.HARBOR)72 else 48)-layer*9
                    r(x,180-ht,w,ht,tone)
                    if(shape.nextBoolean())r(x+2,176-ht,w-6,5,tone)
                    if(layer==1)for(i in 0 until (ht-3)/6) {
                        if(shape.nextBoolean())ln(x+2,184-ht+i*6,x+w*.56f,184-ht+i*6,fade(lamp,if(lit)135 else 62),1.2f)
                    }
                    x+=w+shape.nextInt(0,4)
                }
            }
        }
    }
    private fun foreground() {
        val fg=Random(seed+811)
        if(water) {
            grad(180f,30f,blend(edge,horizon,.35f),deep)
            r(0,178,500,3,deep)
            ln(0,181,500,181,fade(lamp,147),1.1f)
            for(i in 0..86) {
                val x=fg.nextInt(5,496);val y=fg.nextInt(182,210)
                val c=fade(if(i%4==0)ink else horizon,fg.nextInt(26,112))
                ln(x,y,x+fg.nextInt(4,28),y,c,fg.nextInt(1,3).toFloat())
            }
            for(i in 0..11) {
                val x=225+24*i+fg.nextInt(-9,10)
                val c=if(i%4==0 && lit)red else lamp
                if(lit) {o(x,178,1.15,c);glow(x,178,6,fade(c,192))}
                for(j in 0..fg.nextInt(2,9)) {
                    val h=fg.nextInt(2,9)+j*.6f
                    val dx=x+fg.nextInt(-4,5)
                    ln(dx-h/2,183+j*3,dx+h/2,183+j*3,fade(c,if(lit)175-j*11 else 105-j*9),1.35f)
                }
            }
            if(terrain in setOf(Terrain.KARST,Terrain.CANAL, Terrain.TROPICS) || key in listOf(330100,450300,320500)) {
                at(293+fg.nextInt(-14,12),192,.82f) {
                    p(ink,"M-22 -4 L22 -4 L16 0 H-14Z")
                    p(if(lit)gold else white,"M-16 -5 Q-10 -12 -2 -29 L-2 -5Z")
                    ln(0,-27,0,-4,ink,1.6f);p(red,"M2 -23 L11 -5 H2Z")
                }
            }
        } else {
            val ground=if(terrain==Terrain.DUNES)stone else if(snow)blend(white,edge,.52f) else deep
            r(0,179,500,32,ground)
            p(blend(ground,edge,.28f),"M0 179 Q214 182 500 194 V210 H0Z")
            p(fade(ink,135),"M0 188 Q189 213 500 188 V210 H0Z")
            for(i in 0..20) {
                val x=fg.nextInt(205,500);val y=fg.nextInt(185,209)
                ln(x,y,x+fg.nextInt(4,20),y,fade(horizon,65),.93f)
            }
            if(terrain !in setOf(Terrain.DUNES,Terrain.NORTH,Terrain.PEAKS)) {
                for(i in 0..7) {
                    val x=248+34*i
                    ln(x,180,x,186,ink,1.1f)
                    if(lit) {o(x,179,1.65f,gold);glow(x,179,7,fade(gold,173))}
                }
            }
        }
        if(terrain==Terrain.TROPICS) {
            palm(487,207,.9f)
            palm(231,201,.57f)
        } else if(terrain!=Terrain.DUNES && terrain!=Terrain.TOWN) {
            repeat(12){ i->
                val x=if(i<6)fg.nextInt(163,248) else fg.nextInt(470,510)
                val y=fg.nextInt(188,216)
                if(terrain in setOf(Terrain.PEAKS,Terrain.NORTH) || snow)pine(x,212,fg.nextInt(5,16)/10f)
                else {
                    o(x,y,fg.nextInt(7,22),if(i%3==0)leaf else ink)
                    o(x+7,y+8,fg.nextInt(7,18),ink)
                }
            }
        }
    }
    private fun precipitation() {
        val rng=Random(seed xor 9921)
        if(fog || snow || rainy) {
            val c=if(fog)fade(horizon,113) else fade(mid,41)
            grad(89f,109f,fade(c,0),c,fade(c,0))
        }
        if(sky.code>=95) {
            glow(285,66,69,col("44AAAFFF"))
            p(col("CFF5F3FF"),"M304 19 L271 64 H287 L266 105 L307 57 H289Z")
        }
        if(rainy || snow)repeat(if(snow)98 else 75){
            val x=rng.nextInt(105,510);val y=rng.nextInt(0,210)
            if(snow)o(x,y,.7f+rng.nextFloat()*1.5f,fade(white,rng.nextInt(95,212)))
            else ln(x,y,x-3,y+rng.nextInt(7,16),fade(white,rng.nextInt(30,106)),1.05f)
        }
    }
}

private fun setting(c:City):Terrain {
    val k=c.anchor
    when(k) {
        -1850147,-5128581->return Terrain.HARBOR
        -2643743->return Terrain.RIVER
        450300,450200->return Terrain.KARST
        330100,320500,320200,330600,370100,441300,430600,330700,350500,330400,321000,320100,320600,360100,330200->return Terrain.CANAL
        460100,460200,532800,530800,460300,460400,450500,469001,469002,469003,469005,469006,469007->return Terrain.TROPICS
        110100,610100,410100,410300,140100,140200,210100,350100->return Terrain.OLD
        540100,630100,650100,530700,533400,532900,513200,513300,659005->return Terrain.PEAKS
        430800,341000->return Terrain.HILLS
        230100,220100,232700,232701->return Terrain.NORTH
        350200,370200,370600,371000,210200,440800,330300,330500,350300,120100,440300,440400,810000,820000,440500,330900->return Terrain.HARBOR
        310100,440100,420100,500100,510100,430100,620100,340100,450100,520100,530100,
        710100,710200,440600,441900->return Terrain.RIVER
        620900,640100,150600->return Terrain.DUNES
    }
    if(abs(c.lat)>55)return Terrain.NORTH
    if(c.altitude>1750)return Terrain.PEAKS
    if(c.iso=="CN")return when(k/10000) {
        54,63->Terrain.PEAKS
        53,52,51,50,36,43,45,35->Terrain.HILLS
        65,64,62,15->if(c.altitude>=1500)Terrain.PEAKS else Terrain.DUNES
        23,22->Terrain.NORTH
        46->Terrain.TROPICS
        32,33,34,42->Terrain.CANAL
        44,71->if(c.altitude<60)Terrain.HARBOR else Terrain.HILLS
        14,41,61->Terrain.OLD
        else->if(c.altitude>390)Terrain.HILLS else Terrain.PLAIN
    }
    return when(c.iso) {
        "AE","SA","EG","QA","JO","OM","KW","BH","MA","TN","DZ","LY"->Terrain.DUNES
        "CH","AT","NP","BT","KG","TJ"->Terrain.PEAKS
        "JP","KR","VN"->if(c.altitude<35)Terrain.HARBOR else Terrain.HILLS
        "SE","FI","NO","IS","RU"->Terrain.NORTH
        "DE","IT","FR","PT","GB","ES","CZ","PL","BE"->if(c.altitude<18)Terrain.HARBOR else Terrain.OLD
        "NL","DK"->Terrain.CANAL
        else->when {
            abs(c.lat)<24 && c.altitude<35->Terrain.TROPICS
            c.altitude in 0..22->Terrain.HARBOR
            c.altitude>650->Terrain.HILLS
            c.altitude in 23..120->Terrain.RIVER
            else->Terrain.TOWN
        }
    }
}
