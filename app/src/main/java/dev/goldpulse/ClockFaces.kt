package dev.goldpulse

import android.graphics.*
import java.time.ZonedDateTime
import kotlin.math.*
import kotlin.random.Random

internal enum class Dial(val label:String,val glow:String) {
    Silver("银辉","76B8DB"),Coast("海上日月","ED9968"),Diver("深潜","21B8B0"),
    Porcelain("青瓷","47B6B0"),Bauhaus("几何","F19750"),Orbit("星轨","8F80DA"),
    Flip("翻页","B7A48A"),Pixel("点阵","4DBCA0"),Rings("光环","D682AB");
    fun step(n:Int)=entries[Math.floorMod(ordinal+n,entries.size)]
}
private inline fun Art.turn(angle:Float,draw:()->Unit) {
    g.save();g.rotate(angle);draw();g.restore()
}
private fun Art.disc(r:Float,vararg shades:Int) {
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader=LinearGradient(-r*.61f,-r,r*.53f,r,shades,null,Shader.TileMode.CLAMP)
    }
    g.drawCircle(0f,0f,r,paint)
}
private val ZonedDateTime.hourAngle get()=hour%12*30f+minute*.5f+second/120f
private val ZonedDateTime.minAngle get()=minute*6f+second*.1f
private fun Art.ticks(c:Int,fine:Int,outer:Float=136f,major:Float=11f) {
    for(i in 0 until 60)turn(i*6f) {
        if(i%5==0)line(0f,-outer,0f,-outer+major,c,3.5f)
        else line(0f,-outer,0f,-outer+4f,fine,1.3f)
    }
}
private fun Art.numerals(c:Int,r:Float,step:Int=3,z:Float=25f) {
    for(i in step..12 step step){
        val a=i*Math.PI/6
        text(i.toString(),sin(a).toFloat()*r,-cos(a).toFloat()*r+z*.35f,z,c,650,center)
    }
}
private fun Art.lance(angle:Float,len:Float,wide:Float,outside:Int,inside:Int) {
    turn(angle) {
        poly(outside,-wide*.64f,10f,-wide,-len*.76f,0f,-len,wide,-len*.76f,wide*.64f,10f)
        line(0f,-len*.24f,0f,-len*.77f,inside,wide*.72f)
    }
}
private fun Art.seconds(t:ZonedDateTime,c:Int,core:Int,len:Float=125f) {
    turn(t.second*6f){line(0f,-len,0f,28f,c,2.1f);dot(0f,26f,3f,c)}
    dot(0f,0f,6.6f,c);dot(0f,0f,2.6f,core)
}
internal fun Art.drawDial(dial:Dial,t:ZonedDateTime,x:Float,y:Float,r:Float,mini:Boolean=false) {
    if(dial==Dial.Silver){face(x,y,r,t,!mini);return}
    g.save();g.translate(x,y);g.scale(r/150f,r/150f)
    if(dial!=Dial.Flip && dial!=Dial.Pixel) {
        dot(0f,4f,151f,col("24151C2D"))
        dot(0f,1.4f,151f,colors.rim,1.5f)
    }
    when(dial) {
        Dial.Coast->coastDial(t,mini)
        Dial.Diver->diveDial(t,mini)
        Dial.Porcelain->ceramicDial(t,mini)
        Dial.Bauhaus->graphicDial(t)
        Dial.Orbit->orbitalDial(t,mini)
        Dial.Flip->flipDial(t)
        Dial.Pixel->pixelDial(t)
        Dial.Rings->ringDial(t)
        else->Unit
    }
    g.restore()
}
private fun Art.coastDial(t:ZonedDateTime,mini:Boolean) {
    val h=t.hour+t.minute/60f
    val evening=h in 16.75f..19.5f || h in 5f..7.25f
    val night=h<5f || h>19.5f
    val sky=when {
        night->listOf("111C47","3A5183","867FAB")
        evening->listOf("704F98","DD7080","FFCF88")
        else->listOf("247ABC","6DC8CF","FFE8AA")
    }.map(::col)
    val white=col("FFFBE8")
    clip(-150f,-150f,300f,300f,150f)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,-145f,0f,31f,sky.toIntArray(),null,Shader.TileMode.CLAMP)}
    g.drawRect(-152f,-152f,152f,45f,paint)
    if(night) {
        val rand=Random(436)
        repeat(if(mini)16 else 62) {
            dot(rand.nextFloat()*250f-125f,rand.nextFloat()*121f-122f,rand.nextFloat()+.3f,fade(white,rand.nextInt(80,225)))
        }
    }
    val progress=if(night)((h+4.5f)%24)/9.5f else (h-5f)/14.5f
    val sx=(progress-.5f)*163
    val sy=7f-sin(progress*PI).toFloat()*76f
    glow(sx,sy,57f,if(night)col("6EDAEAFF") else col("A3FFF0AF"))
    dot(sx,sy,22f,if(night)col("EEF6FF") else col("FFF2B0"))
    if(night)dot(sx+9f,sy-7f,19f,sky[1])
    val distant=col(if(night)"364374" else if(evening)"AD5E71" else "549697")
    val cape=col(if(night)"232E5D" else if(evening)"783F5F" else "1C6375")
    poly(distant,-154f,38f,-154f,-31f,-115f,-51f,-82f,-16f,-62f,-26f,6f,33f,45f,1f,72f,-6f,96f,-29f,124f,-15f,155f,-23f,155f,38f)
    poly(cape,-156f,35f,-156f,-12f,-127f,-24f,-93f,4f,-72f,8f,-28f,35f,2f,35f,64f,13f,86f,9f,148f,-17f,156f,35f)
    tint(-151f,32f,302f,122f,0f,if(night)col("2F4772") else if(evening)col("B0637F") else col("2A8798"),
        if(night)col("111D38") else col("123A5B"))
    val rng=Random(26)
    repeat(if(mini)16 else 61) {i->
        val y=34f+i*1.85f
        val xx=sx+(rng.nextFloat()-.5f)*(12+i*.83f)
        val len=2+rng.nextFloat()*14f
        line(xx-len,y,xx+len,y,fade(white,170-i*2),1.7f)
    }
    for(i in 0..1){
        val bx=if(sx<0)38+i*20f else -54+i*21f
        val y=-41f-i*12
        line(bx-8,y-4,bx,y,cape,2f);line(bx,y,bx+7,y-5,cape,2f)
    }
    // A small sail, its hull and a broken reflection.
    poly(white,-60f,61f,-44f,32f,-44f,61f)
    poly(col("FF9C5D"),-41f,41f,-29f,61f,-41f,61f)
    poly(cape,-64f,64f,-27f,64f,-34f,70f,-58f,70f)
    line(-53f,74f,-36f,74f,fade(white,80),2f)
    g.restore()
    dot(0f,0f,148.5f,col("85ECF7FF"),2.5f)
    ticks(white,fade(white,156),139f,8f)
    numerals(white,108f,3,22f)
    val ink=col("13263D")
    lance(t.hourAngle,77f,7f,ink,white);lance(t.minAngle,108f,5f,ink,white)
    seconds(t,col("FFCD60"),ink)
}

private fun Art.diveDial(t:ZonedDateTime,mini:Boolean) {
    val white=col("E7FFF2");val sea=col("0A3A47");val lime=col("B9F7A3")
    disc(150f,col("D6E0E5"),col("5D7282"),col("F6F8FF"),col("60778C"))
    dot(0f,0f,145.5f,col("081D29"))
    arc(0f,0f,131f,-89f,89f,col("11796F"),22f)
    for(i in 0 until 60)turn(i*6f) {
        when{
            i==0->poly(lime,-7f,-139f,7f,-139f,0f,-124f)
            i%10==0->text(two(i),0f,-125f,15.5f,white,680,center)
            i%5==0->line(0f,-140f,0f,-128f,white,3f)
            else->line(0f,-140f,0f,-136f,fade(white,180),1.2f)
        }
    }
    disc(118f,col("17677A"),sea,col("031624"))
    dot(0f,0f,118f,col("849FA4"),1.2f)
    for(i in 0 until 60)turn(i*6f) {
        line(0f,-112f,0f,-109f,fade(white,178),1f)
        if(i%5==0)when(i){
            0->{rect(-8f,-104f,6f,17f,1f,white);rect(2f,-104f,6f,17f,1f,white)}
            15->Unit
            30,45->rect(-5f,-103f,10f,17f,2f,white)
            else->{dot(0f,-96f,7.5f,col("567780"));dot(0f,-96f,5.7f,white)}
        }
    }
    rect(74f,-12f,34f,24f,4f,col("91BCB6"))
    rect(76f,-10f,30f,20f,2f,white)
    text(two(t.dayOfMonth),91f,6f,16f,sea,770,center)
    if(!mini) {
        text("I S L E T S",0f,-48f,13.5f,white,710,center)
        for(i in 0..2) {
            val v=46f+i*5f
            for(j in -2..1)line(9f*j,v+abs(j%2)*3f,9f*(j+1),v+abs((j+1)%2)*3f,col("6BD9CF"),1.7f)
        }
    }
    lance(t.hourAngle,68f,9f,col("B1C3C9"),lime)
    turn(t.minAngle) {
        val orange=col("FF823B")
        poly(orange,-5f,12f,-5f,-79f,-10f,-79f,0f,-108f,10f,-79f,5f,-79f,5f,12f)
        line(0f,-18f,0f,-76f,white,4f)
    }
    turn(t.second*6f){
        line(0f,-111f,0f,32f,white,1.7f)
        dot(0f,-75f,6f,white);dot(0f,-75f,4f,col("FF823B"))
    }
    dot(0f,0f,8f,white);dot(0f,0f,4f,sea)
}

private val romans=listOf("XII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI")
private fun Art.ceramicDial(t:ZonedDateTime,mini:Boolean) {
    val dark=colors.dark
    val gold=colors.tone("916026","FFCC8A")
    val ink=colors.tone("16525C","D7F4EA")
    val paper=colors.tone("E0F0E8","26444A")
    disc(150f,col("A36C32"),col("FFE7AA"),col("9A622C"),col("FAEDBB"),col("AF7F47"))
    dot(0f,0f,144f,col("345E5C"))
    disc(142f,paper,colors.tone("FCF9E8","0D2E35"),colors.tone("BDDAD3","182E36"))
    dot(0f,0f,135f,gold,1.1f);dot(0f,0f,127f,gold,1f)
    for(i in 0..59)turn(i*6f){
        if(i%5==0)dot(0f,-131f,2.7f,ink) else line(0f,-134f,0f,-129f,gold,.9f)
    }
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface=Typeface.create(Typeface.SERIF,if(dark)Typeface.NORMAL else Typeface.BOLD)
        color=ink;textSize=21f;textAlign=Paint.Align.CENTER
    }
    for(i in 0..11)turn(i*30f){
        if(i in 4..8)g.rotate(180f,0f,-109f)
        g.drawText(romans[i],0f,-102f,p)
    }
    dot(0f,0f,91f,gold,1f)
    dot(0f,0f,86f,gold,.8f)
    if(!mini){
        p.color=fade(ink,28);p.style=Paint.Style.STROKE;p.strokeWidth=.9f
        for(i in 0..35)turn(i*10f){g.drawOval(-19f,-83f,19f,48f,p)}
        for(i in 0..11)turn(i*30f){dot(0f,-88.5f,1.65f,gold)}
        text("浮  岛",0f,-49f,12.5f,ink,560,center)
    }
    fun fine(angle:Float,length:Float,width:Float) {
        turn(angle){
            poly(ink,0f,-length,-width,-length*.72f,0f,21f,width,-length*.72f)
            dot(0f,-length*.72f,width+2f,ink)
            dot(0f,-length*.72f,width-1.5f,paper)
            dot(0f,-length*.72f,1.65f,gold)
        }
    }
    fine(t.hourAngle,78f,5.4f);fine(t.minAngle,119f,4.3f)
    seconds(t,gold,ink,129f)
}
private fun Art.graphicDial(t:ZonedDateTime) {
    val base=colors.tone("F6E9CF","343331")
    val main=colors.tone("272422","FCECD1")
    val red=colors.tone("CE3921","FF6740")
    val blue=colors.tone("15599C","77B2FF")
    dot(0f,0f,150f,base)
    dot(0f,0f,146f,fade(main,44),1.3f)
    for(i in 0 until 60)turn(i*6f) {
        if(i%5==0)rect(-2.5f,-140f,5f,13f,1f,main)
        else dot(0f,-137f,1.45f,main)
    }
    for((i,x,y) in listOf(Triple("12",0f,-82f),Triple("3",99f,17f),Triple("6",0f,119f),Triple("9",-99f,17f)))
        text(i,x,y,50f,main,870,center,-.06f)
    turn(t.hourAngle) {
        rect(-10f,-77f,20f,93f,3f,main)
        rect(-10f,-77f,20f,18f,3f,blue)
    }
    turn(t.minAngle) {
        rect(-6f,-110f,12f,130f,2f,red)
        dot(0f,-101f,10f,red)
    }
    turn(t.second*6f){
        line(0f,-137f,0f,44f,blue,2.5f)
        dot(0f,39f,11f,col("F0B42C"))
    }
    dot(0f,0f,12f,main);dot(0f,0f,7f,base);dot(0f,0f,4f,red)
}

private fun Art.orbitalDial(t:ZonedDateTime,mini:Boolean) {
    val pale=col("F8EBFF");val cyan=col("97DAFF");val violet=col("C8B6FF")
    disc(150f,col("8272AD"),col("252646"),col("AA9BCD"),col("403D70"))
    disc(146f,col("141832"),col("292550"),col("0B1831"))
    val rng=Random(7549)
    if(!mini) {
        glow(-49f,7f,100f,col("54435FD6"))
        glow(46f,-45f,87f,col("5F9F44B4"))
        repeat(120){
            val a=rng.nextDouble()*2*PI
            val r=128f*sqrt(rng.nextFloat())
            val x=r*sin(a).toFloat();val y=r*cos(a).toFloat()
            dot(x,y,rng.nextFloat()*1.1f+.4f,fade(pale,rng.nextInt(60,228)))
        }
    }
    ticks(pale,fade(violet,128),138f,6f)
    for(i in 1..12){
        val a=PI*i/6
        val x=sin(a).toFloat()*116f;val y=-cos(a).toFloat()*116f
        if(i%3==0)text(i.toString(),x,y+7f,20f,pale,550,center)
        else dot(x,y,2.1f,violet)
    }
    for(r in listOf(52f,83f,101f))dot(0f,0f,r,fade(cyan,70),1f)
    turn(t.second*6f) {
        arc(0f,0f,101f,-138f,46f,fade(cyan,135),1.5f)
        glow(0f,-101f,16f,fade(cyan,177))
        dot(0f,-101f,4.5f,cyan)
    }
    turn(t.hourAngle) {
        line(0f,4f,0f,-51f,pale,6.5f)
        dot(0f,-52f,11.5f,col("FBA672"))
        arc(0f,-52f,8.7f,211f,87f,col("FFE6B5"),2f)
        g.save();g.rotate(-30f,0f,-52f)
        g.drawOval(-16.5f,-56f,16.5f,-48f,Paint(Paint.ANTI_ALIAS_FLAG).apply{
            color=col("FFDCB6");style=Paint.Style.STROKE;strokeWidth=1.65f
        });g.restore()
    }
    turn(t.minAngle) {
        line(0f,9f,0f,-83f,violet,3.6f)
        glow(0f,-83f,15f,fade(pale,150));dot(0f,-83f,7.5f,pale)
        dot(3f,-84f,6.4f,col("6864A3"))
    }
    dot(0f,0f,7f,pale);dot(0f,0f,3f,col("393761"))
}

private fun Art.flipDial(t:ZonedDateTime) {
    val panel=col("191B20");val paper=col("F6F3EB");val orange=col("FF9A4A")
    rect(-165f,-117f,330f,245f,34f,col("3321160C"))
    tint(-167f,-127f,334f,250f,32f,col("656667"),col("1C2022"))
    rect(-164f,-124f,328f,244f,29f,panel)
    rect(-160f,-120f,320f,236f,25f,col("473B3E43"),1f)
    val time=two(t.hour)+two(t.minute)
    val label=when {t.hour<6->"夜间";t.hour<12->"上午";t.hour<18->"下午";else->"晚间"}
    text(label,-143f,-87f,15.5f,orange,620)
    text("I  S  L  E  T  S",0f,-87f,13f,col("D4D0C8"),590,center)
    text(two(t.second),139f,-87f,18f,paper,660,right)
    for(i in 0..3){
        val x=-149f+i*70f+if(i>1)22f else 0f
        rect(x-1,-66f,68f,134f,10f,col("0A0C0E"))
        tint(x,-68f,66f,66.5f,8.5f,col("484A50"),col("36373C"))
        tint(x,1.5f,66f,64f,8f,col("494A50"),col("2D3036"))
        val c=if(i<2)paper else orange
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface=Typeface.create("sans-serif-condensed",Typeface.BOLD)
            textSize=113f;color=c;textAlign=Paint.Align.CENTER
        }
        g.drawText(time[i].toString(),x+33f,39f,p)
        rect(x,-2.4f,66f,4.1f,.8f,col("D316171A"))
        for(edge in listOf(x+2f,x+64f))rect(edge-1.6f,-7f,3.2f,14f,1.4f,col("111113"))
    }
    for(y in listOf(-19f,19f))dot(0f,y,4.4f,orange)
    for(i in 0..59) {
        val x=-145f+i*4.9f
        rect(x,if(i%5==0)81f else 86f,2f,if(i%5==0)13f else 8f,1f,
            if(i<=t.second)orange else col("505155"))
    }
}
private val dotFont=arrayOf(
    "01110100011001110101110011000101110","00100011000010000100001000010001110",
    "01110100010000100110010001000011111","11110000010000101110000010000111110",
    "00010001100101010010111110001000010","11111100001000011110000010000111110",
    "01110100001000011110100011000101110","11111000010001000100010000100001000",
    "01110100011000101110100011000101110","01110100011000101111000010000101110"
)
private fun Art.pixelDial(t:ZonedDateTime) {
    val mint=col("84FFD3");val ash=col("344945");val yellow=col("FAD575")
    tint(-169f,-120f,338f,245f,32f,col("425456"),col("0C1B1E"))
    rect(-166f,-118f,332f,238f,30f,col("102020"))
    rect(-160f,-112f,320f,226f,26f,col("526762"),1.1f)
    for(i in 0..6){
        val x=-117f+i*39
        val active=i+1==t.dayOfWeek.value
        if(active)rect(x-17,-94f,34f,26f,9f,mint)
        text("一二三四五六日"[i].toString(),x,-75f,17f,if(active)col("0C2921") else col("8FA9A3"),620,center)
    }
    val time=two(t.hour)+two(t.minute)
    fun draw(form:Char,x:Float,y:Float,step:Float,c:Int) {
        val digits=dotFont[form.digitToInt()]
        for(i in 0..34) {
            val cx=x+i%5*step;val cy=y+i/5*step
            val active=digits[i]=='1'
            if(active && step>8)glow(cx,cy,step*.96f,fade(c,60))
            dot(cx,cy,step*.381f,if(active)c else ash)
        }
    }
    val unit=12.1f
    for(i in 0..3) draw(time[i],-139.15f+i*6*unit+if(i>1)unit else 0f,-42f,unit,mint)
    for(y in listOf(-24f,12f))dot(0f,y,5f,if(t.second%2==0)yellow else mint)
    for(i in 0 until 60){
        val x=-141f+i%30*7.65f
        val y=62f+i/30*12
        dot(x,y,2.5f,if(i<=t.second)mint else ash)
    }
    draw(two(t.second)[0],91f,54f,5.1f,yellow)
    draw(two(t.second)[1],122f,54f,5.1f,yellow)
}
private fun Art.ringDial(t:ZonedDateTime){
    val bands=listOf(col("FF6D91"),col("FFC75C"),col("5DE6D0"))
    val values=listOf(t.hourAngle,t.minAngle,t.second*6f)
    disc(150f,col("383245"),col("171E2B"))
    for(i in 0..2){
        val r=131f-i*22f
        val c=bands[i]
        dot(0f,0f,r,fade(c,31),16f)
        if(values[i]>0)arc(0f,0f,r,-90f,values[i],c,16f)
        turn(values[i]){
            dot(0f,-r,7.5f,c);dot(0f,-r,3f,col("25313D"))
        }
    }
    text(two(t.hour)+":"+two(t.minute),0f,14f,44f,col("FFF8F8"),680,center,-.05f)
    text(two(t.second),0f,49f,24f,bands[2],610,center)
    for(i in 0..2)dot(-14f+i*14,-35f,4f,bands[i])
}

internal fun Art.clockPanel(time:ZonedDateTime,city:String,dial:Dial=Dial.Silver) {
    panelSurface()
    val glow=col(dial.glow)
    glow(148f,83f,300f,fade(glow,if(colors.dark)37 else 57))
    drawDial(dial,time,200f,if(dial==Dial.Flip || dial==Dial.Pixel)176f else 165f,148f)
    grid(364,36)
    dot(36f,36f,20f,colors.buttonFill)
    // Dial selector. Three colored swatches stay visible on both system themes.
    dot(31f,32f,5f,colors.actionInk);dot(41f,32f,5f,col("E88D45"));dot(36f,41f,5f,colors.rising)
    hit("styles","更换表盘",8,8,56,56)
    hit("styles","切换表盘 · "+dial.label,65,10,270,305)
    rect(22f,327f,356f,55f,26f,colors.buttonFill)
    fitText(city,40f,361f,88f,18f,colors.primaryText,650)
    val timeLabel=if(dial in listOf(Dial.Flip,Dial.Pixel,Dial.Rings))"UTC"+time.offset.id.replace("Z","+00:00")
        else two(time.hour)+":"+two(time.minute)
    fitText(timeLabel,175f,362f,90f,if(timeLabel.length>6)15f else 22f,colors.actionInk,660,center,13f)
    val dt=time.toLocalDate()
    fitText("${dt.monthValue}月${dt.dayOfMonth}日  ${weekday(dt)}",324f,361f,101f,16f,colors.secondaryText,550,right)
    arrow(350f,354f,1,colors.actionInk)
    hit("pick","选择时区",20,322,360,64)
    frame()
}
internal fun Art.dialGallery(time:ZonedDateTime,dial:Dial) {
    panelSurface()
    text("选择表盘",23f,41f,22.5f,colors.primaryText,690)
    text("左右滑动也可切换",129f,40f,14f,colors.quietText,510)
    text("返回",353f,40f,17f,colors.actionInk,620,center)
    hit("styles","返回表盘",309,6,79,49)
    Dial.entries.forEachIndexed{i,face->
        val x=17+i%3*124
        val y=60+i/3*109
        val on=face==dial
        rect(x.toFloat(),y.toFloat(),117f,102f,18f,if(on)fade(colors.actionInk,28) else colors.buttonFill)
        if(on)rect(x+1f,y+1f,115f,100f,17f,colors.actionInk,1.85f)
        drawDial(face,time,x+58.5f,y+40.5f,if(face==Dial.Flip || face==Dial.Pixel)39.5f else 35.5f,true)
        text(face.label,x+58.5f,y+94f,15f,if(on)colors.actionInk else colors.primaryText,610,center)
        hit("dial/$i",face.label,x,y,117,102)
    }
    frame()
}
