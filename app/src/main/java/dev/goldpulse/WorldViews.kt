package dev.goldpulse

import kotlin.math.*

internal fun Vista.minaret(x:Int,y:Int,s:Float)=at(x,y,s) {
    p(stone,"M-11 0 L-7 -99 H7 L11 0Z")
    p(face,"M-1 0 V-97 H6 L11 0Z")
    for(i in 0..5)ln(-9,-12-i*13,9,-12-i*13,deep,2f)
    r(-12,-94,24,5,deep);dome(0,-92,.35f,red)
}

private fun Vista.spire(x:Int,y:Int,s:Float,c:Int=ink)=at(x,y,s) {
    p(c,"M-15 0 V-51 L0 -99 L15 -51 V0Z")
    r(-18,-51,36,4,stone)
    r(-5,-40,10,23,if(lit)gold else edge,5f)
    ln(0,-105,0,-97,c,1.9f)
}
private fun Vista.tokyoTower(x:Int,y:Int,s:Float,towerColor:Int)=at(x,y,s) {
    val c=towerColor
    for(d in listOf(-1f,1f))at(0,0,d,1f) {
        p(c,"M-53 0 Q-13 -29 -5 -115 H0 L-1 -80 L-7 -44 L-19 -22 L-38 0Z")
        p(c,"M-42 -1 Q-26 -32 0 -32",6f)
        p(c,"M-5 -116 Q-14 -33 -52 0",4f)
        for(i in 0..7) {
            val y=i*12
            val x1=5+y*y*.00238f
            val x2=5+(y+11)*(y+11)*.00238f
            ln(-x1,-116+y,-x2+6,-104+y,if(lit)gold else stone,1.15f)
            ln(-x1+5,-116+y,-x2,-104+y,if(lit)gold else stone,1.15f)
        }
    }
    ln(0,-148,0,-109,c,4f)
    r(-8,-124,16,6,c)
    r(-21,-59,42,7,c);r(-36,-32,72,7,c)
    ln(-21,-54,21,-54,if(lit)lamp else edge,1.5f)
    ln(-35,-29,35,-29,gold,2f)
    o(0,-149,1.7,red)
}

internal fun Vista.globalMark():Boolean {
    when(key) {
        -1850147->{ // Tokyo
            peak(320,149,1.17f,true)
            block(456,101,22,design=3);block(303,132,39,design=2)
            tokyoTower(403,180,.96f,red)
            at(403,180) {
                r(-24,-60,48,10,white);r(-20,-57,40,4,ink)
                r(-9,-99,18,8,white);r(-5,-114,10,8,white)
                r(-2,-128,4,10,white)
            }
        }
        -5128581->newYork()
        -2643743->london()
        else->return false
    }
    return true
}

private fun Vista.newYork() {
    for(i in 0..5)block(343+i*25,98+i*31%46,23,design=i%3)
    block(383,77,47,design=1);block(388,62,37,97,face,1);block(394,50,25,71,deep,2)
    ln(406,22,406,58,stone,3.7f);o(406,22,1.7,red)
    at(311,179) {
        val patina=if(lit)col("409C91") else col("267C76")
        r(-25,-9,50,9,deep);r(-18,-23,36,14,stone);r(-22,-27,44,5,deep)
        p(patina,"M-17 -27 L-9 -69 L-16 -86 L-24 -111 L-17 -115 L-7 -94 L6 -91 L19 -78 L11 -65 L17 -27Z")
        p(edge,"M-8 -28 L-6 -69 L5 -82 L0 -29Z")
        p(ink,"M6 -80 L23 -92 L27 -76 L13 -64Z")
        o(1,-97,8,patina)
        for(i in -3..3) {
            val t=i*PI/7
            ln(1,-98,sin(t)*17,-98-16*cos(t),patina,1.7f)
        }
        r(-25,-125,8,17,patina);ln(-28,-124,-14,-124,deep,3f)
        p(gold,"M-25 -127 Q-29 -130 -18 -143 Q-20 -136 -16 -132 Q-14 -127 -25 -127Z")
        glow(-21,-133,14,fade(gold,154))
    }
}

private fun Vista.london() {
    wheel(431,124,.89f);gables(251,180,8,.99f)
    at(331,180) {
        val brown=blend(gold,deep,.59f)
        r(-20,-108,40,108,brown)
        for(i in -2..2)ln(i*7,-71,i*7,0,stone,2f)
        p(deep,"M-25 -105 L-14 -118 L0 -156 L14 -118 L25 -105Z")
        r(-18,-119,36,11,brown)
        for(i in -1..1)r(i*10-2,-118,5,9,lamp,2f)
        r(-24,-105,48,5,ink);r(-24,-69,48,5,ink)
        o(0,-85,16,ink);o(0,-85,14,if(lit)lamp else white)
        for(i in 0..11) {
            val theta=i*PI/6
            o(11*sin(theta),-85+11*cos(theta),1,deep)
        }
        ln(0,-85,7,-89,deep,1.9f);ln(0,-85,-7,-93,deep,1.8f)
    }
    archBridge(424,180,.91f)
}
private fun Vista.windmill(x:Int,y:Int,s:Float)=at(x,y,s) {
    p(stone,"M-28 0 L-12 -84 H12 L28 0Z")
    p(red,"M-20 -76 L0 -103 L20 -76Z")
    repeat(4){i->
        g.save();g.rotate(i*90f+32,0f,-77f)
        ln(0,-77,0,-140,ink,3.3f)
        r(1,-139,11,48,fade(white,199))
        for(j in 0..5)ln(0,-137+j*9,12,-137+j*9,ink,1.3f)
        g.restore()
    }
    o(0,-77,6,deep)
}
// Places without a custom landmark get a seeded, regional illustration. These
// are deliberately stylised scenery, not a claim to show a site's actual skyline.
internal fun Vista.regional() {
    val x=random.nextInt(321,428)
    val alt=.75f+random.nextFloat()*.44f
    val east=place.iso in setOf("CN","JP","KR","VN","TH","TW")
    val europe=place.tz.startsWith("Europe/")
    fun district(from:Int=252,to:Int=478) {
        var t=from
        while(t<to) {
            val w=random.nextInt(13,39)
            val h=random.nextInt(76,158)
            block(t,h,w,180,if(random.nextBoolean())deep else face,random.nextInt(5))
            t+=w+random.nextInt(2,7)
        }
    }
    when(terrain) {
        Terrain.TOWN,Terrain.PLAIN->{
            district()
            if(random.nextBoolean())highrise(x,180,alt)
            else if(east)temple(x,180,alt,random.nextInt(2,4))
            else wheel(x,129,.81f)
        }
        Terrain.OLD->{
            if(east) {
                if(random.nextBoolean())pagoda(x,180,alt,random.nextInt(5,8))
                else temple(x,180,alt,random.nextInt(2,4))
                canalHouses(if(x>366)247 else 384,180,4,.81f)
            } else {
                if(random.nextBoolean())dome(x,160,alt,if(random.nextBoolean())red else edge)
                else spire(x,166,alt)
                gables(242,180,10,.9f)
            }
        }
        Terrain.CANAL->{
            if(east) {pagoda(x,155,alt*.89f);canalHouses(236,180,10,.83f)}
            else {gables(250,180,9,alt);windmill(x,174,.76f)}
            archBridge(if(x>362)318 else 409,180,.91f)
        }
        Terrain.HARBOR,Terrain.RIVER->{
            if(europe)gables(235,180,11,.85f) else district()
            if(random.nextBoolean())bridge(x,180,.8f+random.nextFloat()*.6f,if(seed%3==0)white else red)
            else {
                if(east)highrise(x,180,alt) else wheel(x,126,.94f)
                archBridge(if(x>364)308 else 412,180,.82f)
            }
        }
        Terrain.KARST, Terrain.HILLS->{
            if(east) {
                pagoda(x,162,alt*.82f,random.nextInt(4,7))
                canalHouses(241,180,12,.73f)
            } else {gables(242,181,10,.88f);spire(x,166,alt)}
            for(i in 0..8)pine(random.nextInt(250,480),190,random.nextFloat()*.6f+.28f)
        }
        Terrain.DUNES->{
            if(place.iso=="CN" && place.anchor/10000 in setOf(15,62)) {
                for(i in 0..2)dome(x-85+i*69,174,if(i==1)alt*.81f else .48f,white)
            } else {
                dome(x,179,alt);minaret(x-54,180,alt*.87f);minaret(x+54,180,alt*.61f)
                if(!east)palm(273,190,.86f)
            }
        }
        Terrain.TROPICS->{
            if(random.nextBoolean())canalHouses(292,178,8,.66f)
            else {highrise(x,180,alt*.88f);district(330,462)}
            palm(298,189,alt*1.19f)
        }
        Terrain.NORTH,Terrain.PEAKS->{
            peak(x,160,alt*1.08f)
            if(east)canalHouses(301,183,6,.78f) else gables(287,182,7,.78f)
            for(i in 0..9)pine(random.nextInt(252,495),191,random.nextFloat()*.83f+.41f)
        }
    }
}
