package dev.goldpulse

import kotlin.math.*

internal fun Vista.pine(x:Int,y:Int,s:Float)=at(x,y,s) {
    p(ink,"M0 -58 L-8 -39 H-4 L-12 -25 H-7 L-17 -8 H-2 V0 H2 V-8 H17 L7 -25 H12 L4 -39 H8Z")
    if(snow || terrain==Terrain.PEAKS)p(fade(white,165),"M0 -58 L-8 -39 L-2 -41 L3 -40 M-5 -35 L-12 -25 L-5 -28 L0 -27 M-8 -23 L-17 -8 L-5 -14")
}
internal fun Vista.palm(x:Int,y:Int,s:Float)=at(x,y,s) {
    p(ink,"M0 0 Q-3 -48 -24 -77 Q-4 -60 6 0Z")
    p(leaf,"M-23 -73 Q-41 -79 -62 -57 Q-57 -78 -37 -79 Q-51 -85 -68 -73 Q-52 -94 -25 -79 Q-49 -89 -46 -103 Q-31 -99 -22 -80 Q-14 -105 6 -101 Q-9 -94 -19 -77 Q5 -98 21 -75 Q-1 -81 -18 -73 Q6 -73 8 -51 Q-10 -69 -19 -70 Q-15 -58 -22 -45 Q-22 -59 -26 -67 Q-35 -52 -50 -48 Q-38 -71 -23 -73")
    o(-22,-72,4,ink)
}
internal fun Vista.peak(x:Int,y:Int,scale:Float=1f,volcano:Boolean=false)=at(x,y,scale) {
    val rock=blend(edge,horizon,.18f)
    if(volcano) {
        p(rock,"M-137 0 Q-50 -23 -13 -85 H12 Q45 -34 137 0Z")
        p(edge,"M-13 -85 H12 Q45 -34 137 0 L44 -4 L14 -31 L16 -22 L-8 -55 L-26 -27 L-13 -62Z")
        p(white,"M-40 -50 L-13 -85 H12 L43 -49 L22 -60 L25 -52 L8 -69 L5 -54 L-3 -66 L-23 -49 L-17 -63Z")
    } else {
        p(rock,"M-124 0 L-81 -39 L-65 -35 L-37 -60 L-29 -54 L1 -94 L24 -64 L31 -68 L60 -43 L70 -48 L116 0Z")
        p(edge,"M0 -92 L24 -64 L31 -68 L60 -43 L70 -48 L116 0 H-25 L13 -35 L5 -48 L12 -48 L-5 -71Z")
        p(if(day)white else stone,"M-72 -28 L-37 -60 L-29 -54 L1 -94 L24 -64 L31 -68 L65 -38 L27 -56 L38 -38 L13 -56 L14 -44 L0 -71 L-16 -51 L-12 -63 L-36 -39 L-38 -48Z")
    }
}
internal fun Vista.block(x:Int,y:Int,w:Int,bottom:Int=180,tone:Int=deep,design:Int=0) {
    if(bottom<=y)return
    val h=bottom-y
    val side=(w*.35f).roundToInt()
    r(x,y,w,h,tone)
    r(x,y,side,h,blend(tone,edge,.62f))
    ln(x,y,x+w,y,if(lit)fade(gold,183) else stone,1.4f)
    if(design==1 || design==4) {
        for(i in x+2 until x+w-1 step 4)ln(i,y+3,i,bottom,fade(edge,117),1.4f)
        if(design==4)ln(x+w-2,y+2,x+w-2,bottom,if(lit)gold else white,1f)
    }
    if(design==3) {
        r(x+3,y-6,w-6,6,tone);ln(x+w/2,y-16,x+w/2,y-5,tone,1.6f)
        if(lit)o(x+w/2,y-16,1,red)
    }
    val salt=x*131+y*29+seed
    for(j in y+4 until bottom-1 step 5) {
        if(design==2)ln(x+2,j,x+w-2,j,fade(if(lit)gold else edge,if(j%3==0)180 else 90),1.25f)
        else for(i in x+3 until x+w-2 step 5) {
            val t=Math.floorMod(i*73+j*29+i*j+salt,37)
            if(t<if(lit)14 else 8)ln(i,j,i+1.4f,j,fade(if(t%3==0)gold else lamp,if(lit)180 else 120),1.3f)
        }
    }
}
internal fun Vista.highrise(x:Int,y:Int,s:Float=1f)=at(x,y,s) {
    p(deep,"M-19 0 L-16 -103 L8 -112 L16 -106 L20 0Z")
    p(edge,"M-16 -103 L8 -112 L3 0 H-19Z")
    for(i in 0..13)ln(-14,-98+i*7,6,-105+i*7,fade(face,147),2f)
    ln(8,-112,16,-106,lamp,1.3f)
    ln(16,-106,20,0,fade(lamp,180),1.2f)
}
internal fun Vista.archBridge(x:Int,y:Int,s:Float=1f)=at(x,y,s) {
    p(deep,"M-82 0 V-7 Q-32 -38 0 -38 Q32 -38 82 -7 V0 H39 C23 -39 -23 -39 -39 0Z")
    p(stone,"M-82 -9 Q0 -71 82 -9",3.5f)
    for(i in -6..6) {
        val y0=-40f+i*i*.68f
        ln(i*12,y0,i*12,y0-8,stone,2f)
        if(lit)o(i*12,y0-8,1.3,gold)
    }
    p(stone,"M-75 -21 Q0 -74 75 -21",1.5f)
    p(if(lit)gold else edge,"M-39 0 C-23 -39 23 -39 39 0",2f)
}
internal fun Vista.bridge(x:Int,y:Int,s:Float=1f,color:Int=red)=at(x,y,s) {
    val c=if(lit)blend(color,ink,.2f) else color
    for(side in listOf(-1,1))at(0,0,side.toFloat(),1f) {
        p(c,"M-69 0 L-66 -83 H-61 L-61 0 M-54 0 L-55 -83 H-50 L-46 0")
        for(i in 0..3)r(-65,-80+16*i,14,4,c)
        p(c,"M-150 -19 Q-96 -44 -64 -78 Q-34 -37 0 -37",2.6f)
        repeat(17){i->
            val x0=-117+i*7
            val f=x0/64f
            val y0=if(x0< -64)-79-(x0+64)*.78f else -37-f*f*41
            ln(x0,y0,x0,-22,fade(c,194),1f)
        }
        if(lit){o(-63,-85,1.5f,red);glow(-63,-85,8,fade(red,145))}
    }
    r(-150,-23,300,6,c);ln(-150,-17,150,-17,ink,2f)
    for(i in -15..15)ln(i*9,-23,i*9+3,-23,if(lit)gold else white,1.6f)
}
internal fun Vista.wheel(x:Int,y:Int,s:Float=1f)=at(x,y,s) {
    val c=if(lit)gold else white
    for(i in 0..23) {
        val t=i*PI/12
        ln(0,0,sin(t)*48,cos(t)*48,fade(c,183),1.2f)
        o(sin(t)*52,cos(t)*52,3.1,if(i%3==0)red else deep)
    }
    o(0,0,50,c,2f);o(0,0,46,c,1.4f)
    ln(0,0,-26,60,deep,4.4f);ln(0,0,25,60,deep,4.4f)
    o(0,0,6,deep);o(0,0,3,c)
}
internal fun Vista.roof(x:Number,y:Number,s:Float=1f,c:Int=deep)=at(x,y,s) {
    p(c,"M-50 -8 Q-30 -1 -10 -20 L0 -26 L10 -20 Q30 -1 50 -8 Q44 2 25 2 H-25 Q-44 2 -50 -8Z")
    p(fade(lamp,194),"M-49 -8 Q-20 -6 0 -25 Q21 -6 49 -8",1.5f)
    p(if(lit)gold else red,"M-45 -4 Q-32 1 -14 0 H14 Q32 1 45 -4",2f)
    for(i in -3..3)ln(i*5,-18+abs(i)*2,i*8,-5,fade(edge,151),1f)
}
internal fun Vista.temple(x:Int,y:Int,s:Float=1f,levels:Int=2,c:Int=red)=at(x,y,s) {
    r(-45,-8,90,8,stone,1f)
    for(i in 0 until levels) {
        val k=1-i*.112f
        val dy=-8-i*24
        r(-34*k,dy-23,68*k,23,blend(c,ink,.36f))
        for(j in -3..3){
            val x0=j*10*k
            r(x0-2.3f,dy-17,4.6f,11,if(j%2==0)lamp else gold)
            ln(x0+4*k,dy,x0+4*k,dy-23,c,2.7f)
        }
        ln(-35*k,dy,35*k,dy,if(lit)gold else stone,2.5f)
        roof(0,dy-22,k)
    }
}
internal fun Vista.pagoda(x:Int,y:Int,s:Float=1f,n:Int=5)=at(x,y,s) {
    r(-24,-6,48,6,deep)
    val cy=-n*14-5
    ln(0,cy-28,0,cy-2,ink,2.5f)
    for(i in 1..3)o(0,cy-11-4*i,3-i*.4,if(lit)gold else ink)
    for(i in 0 until n) {
        val w=17-i*1.32f; val h=-5-i*14
        r(-w,h-14,2*w,14,if(lit)face else red)
        for(j in -1..1)r(j*w*.59f-2,h-10,4,8,if(lit)gold else lamp)
        roof(0,h-14,(w+11)/50f)
    }
}
internal fun Vista.canalHouses(x:Int,y:Int,n:Int,s:Float=1f)=at(x,y,s) {
    var start=0
    repeat(n){ i->
        val h=23+Math.floorMod(seed+i*31,19)
        val w=24+(i%3)*6
        at(start,-h) {
            r(0,0,w,h,if(lit)stone else blend(stone,white,.68f))
            p(deep,"M-3 1 L9 -12 H25 L34 1Z")
            r(0,1,w,3,deep)
            for(j in 0..1){r(3+j*11,9,7,9,ink); r(5+j*11,11,3,5,if(lit)gold else face)}
            if(h>34)r(10,23,8,h-23,deep)
            if(i%2==0){ln(1,1,1,12,deep,1.3f);o(1,13,3.4,red)}
        }
        start+=w
    }
}
internal fun Vista.dome(x:Int,y:Int,s:Float,c:Int=face)=at(x,y,s) {
    r(-23,-47,46,47,stone)
    for(i in -2..2)r(i*9-2,-41,5,29,deep,2.5f)
    p(c,"M-28 -46 Q-29 -70 -12 -76 Q-3 -80 0 -88 Q3 -80 12 -76 Q29 -70 28 -46Z")
    p(fade(white,112),"M-24 -46 Q-21 -69 -5 -76 Q-15 -64 -16 -46Z")
    ln(-29,-45,29,-45,gold,3f)
    ln(0,-85,0,-99,deep,2f)
    o(0,-94,2.7,gold)
}
internal fun Vista.gables(x:Int,y:Int,num:Int,s:Float=1f)=at(x,y,s) {
    for(i in 0 until num)at(i*27,0) {
        val h=35+Math.floorMod(seed+i*43,27)
        val c=listOf(red,stone,edge,face,gold)[i%5]
        r(0,-h,25,h,c)
        at(0,-h) {
            if(i%2==1)p(c,"M0 0 L13 -19 L25 0Z") else p(c,"M1 0 V-6 H6 V-11 H10 V-15 H16 V-11 H21 V-6 H25 V0Z")
            o(13,-6,2.6,deep)
            for(j in 0 until h/14)for(k in 0..1)r(4+11*k,5+j*13,5,8,if(lit && j%2==0)lamp else ink)
            r(23,0,2,h,fade(ink,104))
        }
    }
}
