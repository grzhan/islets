package dev.goldpulse

import kotlin.math.*

// Each drawing lives in the right half of the weather card, above the waterline at 180.
internal fun Vista.domesticMark():Boolean {
    when(key) {
        310100->bund()
        110100->heaven()
        440100->canton()
        440300->shenzhen()
        330100->westLake()
        510100->anshun()
        320100->nanjing()
        320500->suzhou()
        420100->wuhan()
        810000->victoria()
        500100->chongqing()
        610100->wildGoose()
        else->return otherChina()
    }
    return true
}

// 陆家嘴
private fun Vista.bund() {
    block(251,128,28,design=2)
    block(277,107,17,design=1)
    block(355,126,22,design=3)
    block(455,100,26,design=2)
    p(deep,"M378 180 L383 73 L407 67 L412 180Z")
    p(edge,"M383 73 L405 68 L390 180 H378Z")
    p(mid,"M386 77 L402 74 L400 85 H387Z")
    ln(383,73,407,67,lamp,1.6f)
    for(i in 0..12)ln(385,96+i*6,406,91+i*6,fade(lamp,116),1.1f)
    p(deep,"M420 180 Q414 102 432 51 Q443 44 451 50 Q445 90 462 180Z")
    p(edge,"M420 180 Q415 110 432 51 Q445 54 451 50 Q433 84 427 180Z")
    p(fade(white,150),"M451 50 C433 92 450 125 462 180",1.7f)
    for(i in 0..15)ln(430-max(0,i-6)/3,61+i*7,448+i/2,58+i*7,fade(lamp,if(i%3==0)143 else 56))
    for(i in -1..1)ln(323+25*i,180,323+i*4,125,deep,6f)
    for(i in -1..1)ln(323+5*i,133,323+i*2,72,deep,2.8f)
    ln(323,24,323,78,deep,2.6f)
    ln(323,28,323,58,red,1.25f)
    for((y,rr) in listOf(61 to 5,83 to 12,133 to 19)) {
        o(323,y,rr,deep)
        o(323,y,rr-2,if(day)blend(red,deep,.41f) else col("A44B81"))
        a.arc(323f,y.toFloat(),rr-2f,188f,127f,if(day)lamp else col("FFBCAB"),1.8f)
        ln(322-rr,y,324+rr,y,gold,2.1f)
        if(rr>=12)ln(325-rr,y+4,321+rr,y+4,fade(lamp,177),1f)
    }
    o(323,23,1.7f,red);glow(323,23,8,fade(red,142))
    block(352,151,51,design=2)
    ln(257,171,486,171,edge,2.5f)
}

// 天坛祈年殿
private fun Vista.heaven() {
    for(i in 0..6)pine(265+i*39,181,.65f+(i%3)*.24f)
    val blue=if(day)col("185385") else col("223961")
    for(i in 0..2) {
        val y=174-i*8
        r(277+i*12,y,201-i*24,7,stone)
        ln(277+i*12,y,478-i*12,y,white,2f)
        for(x in 280+i*12..477-i*12 step 10)ln(x,y-5,x,y+1,white,1.8f)
    }
    for(i in 0..2)at(377,157-29*i,1f-i*.175f,1f) {
        r(-45,-30,90,29,blend(red,ink,.42f))
        for(j in -4..4){ln(j*10,-29,j*10,-2,red,4.1f);r(j*10-2,-19,4,11,if(lit)gold else ink)}
        r(-49,-30,98,8,blue);ln(-52,-29,52,-29,gold,2f)
        val steep=if(i==2)1.45f else 1f
        at(0,-30,1f,steep) {
            p(blue,"M-70 -5 Q-22 -11 0 -30 Q22 -11 70 -5 Q0 8 -70 -5Z")
            for(k in -6..6)ln(k*3,-18+abs(k),k*10,-2,fade(white,104),1.4f)
            p(if(lit)gold else lamp,"M-69 -5 Q0 7 69 -5",2f)
        }
    }
    o(377,26,5,gold);ln(377,19,377,28,gold,2f)
    p(white,"M347 181 L364 156 H390 L407 181Z")
    for(i in 0..4)ln(364-i*3,159+i*5,390+i*3,159+i*5,stone,1.5f)
    r(369,136,16,21,ink)
}

// 广州塔、珠江与海心桥
private fun Vista.canton() {
    highrise(294,180,.82f);block(326,119,19,design=2)
    block(430,98,24,design=1);block(460,113,25,design=2)
    at(388,180){
        ln(1,-160,1,-113,deep,2f);ln(1,-158,1,-139,white,1f);o(1,-160,1.7,red)
        p(face,"M-26 0 Q6 -76 -19 -127 H19 Q-7 -71 27 0Z")
        for(j in 0..20) {
            val y=j*6
            val span=8.6f+(y-78f)*(y-78f)*.0027f
            val c=if(lit)listOf("FF745C","F871B3","B597FC","78E3F7","FFE294")[j/5].let(::col) else lamp
            ln(-span,-y,span,-y,fade(c,175),1.55f)
        }
        for(i in -3..3) {
            g.save();g.translate(i*7f,0f)
            val path=android.graphics.Path().apply{
                moveTo(0f,0f);quadTo(-i*8.9f,-71f,-i*12f,-126f)
            }
            g.drawPath(path,android.graphics.Paint(1).apply {
                style=android.graphics.Paint.Style.STROKE;strokeWidth=1.2f;color=if(day)white else col("FFC0DF")
            })
            g.restore()
        }
        ln(-19,-126,19,-126,deep,4.5f);ln(-21,-122,21,-122,gold,1.8f)
    }
    p(red,"M230 175 Q343 90 455 175",5f)
    p(white,"M230 175 Q343 90 455 175",1.2f)
    for(i in -8..8)ln(343+i*12,133+i*i*.48f,343+i*12,173,stone,1.1f)
    r(238,171,244,7,ink);ln(238,172,482,172,lamp,1.75f)
}

// 平安金融中心、春笋与市民中心
private fun Vista.shenzhen() {
    highrise(287,180,.78f)
    block(318,121,23,design=2)
    p(deep,"M355 176 L361 62 L377 23 L393 62 L400 176Z")
    p(edge,"M355 176 L361 62 L377 23 V176Z")
    p(face,"M362 171 L366 62 L377 23 L388 62 L393 171Z")
    for(i in -2..2) {ln(377+i*7,167,377+i*4.8f,62,fade(mid,145),2f);ln(377+i*4.8f,62,377,24,white,1.3f)}
    ln(377,23,377,163,lamp,1.6f)
    p(deep,"M422 179 C410 127 428 97 444 69 Q463 91 460 179Z")
    p(edge,"M422 179 C410 127 428 97 444 69 Q429 123 440 179Z")
    for(i in 0..8)ln(425,118+i*6,455,107+i*6,fade(lamp,149),1.3f)
    r(315,151,127,28,face)
    r(334,140,27,38,red);r(397,140,27,38,gold)
    p(blend(deep,edge,.37f),"M286 135 Q327 149 378 137 Q416 148 473 132 L452 152 H305Z")
    p(lamp,"M286 135 Q327 149 378 137 Q416 148 473 132",2.8f)
    for(i in 0..10)r(321+i*11,157,4,16,stone)
}

private fun Vista.westLake() {
    peak(401,168,.77f)
    p(leaf,"M214 181 Q313 153 328 157 C371 145 376 123 422 135 Q458 139 508 156 V181Z")
    pagoda(412,143,.99f)
    archBridge(312,181,.9f)
    for(i in 0..2)at(387+i*26,175+(i%2)*4,.56f) {
        r(-7,-9,14,9,deep);o(0,-13,7,stone);o(0,-13,2,ink)
        p(deep,"M-10 -18 L0 -24 L10 -18Z");o(0,-25,2.5,gold)
    }
    p(leaf,"M220 -4 Q285 8 311 -2 Q274 20 218 16Z")
    for(i in 0..8)at(232+i*9,8-i,1f,.86f-i*.061f) {
        p(leaf,"M0 0 Q10 47 -5 66 Q5 42 0 0Z")
        p(fade(leaf,160),"M4 0 Q17 36 3 56 L8 22Z")
    }
}

// 锦江安顺廊桥
private fun Vista.anshun() {
    peak(391,147,1.12f)
    at(313,168,.74f){
        ln(0,-154,0,0,deep,3f)
        p(deep,"M-6 0 L-3 -100 H3 L8 0Z")
        r(-16,-114,32,11,face,4f);ln(-18,-108,18,-108,gold,2f)
        o(0,-119,9,edge);ln(0,-153,0,-129,red,2f)
    }
    for(i in 0..2)archBridge(307+64*i,180,.82f)
    r(269,145,204,9,deep)
    for(i in 0..2)temple(306+64*i,151,.79f,if(i==1)3 else 2)
    ln(269,150,472,150,gold,2f)
}
private fun Vista.nanjing() {
    highrise(427,175,1.12f)
    block(451,98,20,design=1);block(396,112,26,design=2)
    r(245,154,202,26,stone)
    for(i in 0..17)r(245+11*i,149,7,9,stone)
    for(i in 0..2)r(304+i*29,158,16,22,ink,7f)
    temple(341,154,1.09f,2)
    pagoda(262,154,.55f)
    ln(240,179,486,179,ink,5f)
}
private fun Vista.suzhou() {
    p(deep,"M350 178 L361 79 Q367 40 405 41 Q454 39 454 89 V180 H419 Q412 95 399 90 Q382 88 379 180Z")
    p(edge,"M356 174 L364 74 Q387 28 439 54 Q390 57 373 170Z")
    p(fade(white,166),"M360 170 Q396 39 420 93 L446 172 M363 97 Q380 37 446 66",1.5f)
    for(i in 0..10)ln(427,85+i*7,451,83+i*7,fade(lamp,133),1.35f)
    canalHouses(248,178,8,.98f)
    archBridge(335,181,.8f)
}

private fun Vista.wuhan() {
    highrise(435,180,.84f)
    p(leaf,"M221 181 Q300 135 345 143 Q404 167 430 177 V181Z")
    temple(332,155,.87f,5)
    r(374,149,135,18,deep)
    for(i in 0..6){
        val x=375+i*19
        ln(x,150,x+10,164,stone,2.1f);ln(x+10,164,x+19,150,stone,2.1f)
    }
    for(i in 0..2)r(381+i*54,166,8,15,deep)
    ln(374,149,500,149,lamp,2.4f)
}

private fun Vista.victoria() {
    p(face,"M221 174 L292 108 L308 119 L367 75 L408 117 L448 88 L500 104 V180Z")
    for(i in 0..13)block(254+i*18,108+Math.floorMod(i*73,46),16,180,blend(deep,edge,.42f),i%4)
    at(338,180) {
        p(deep,"M-23 0 V-110 L8 -143 L22 -126 V0Z")
        p(edge,"M-22 -109 L8 -142 V-76Z")
        p(face,"M-23 -110 L21 -76 L-23 -34Z")
        p(lamp,"M-22 -2 L21 -76 L-22 -110 L8 -142 V-92 M21 -2 L-22 -35 L21 -76 L8 -142 M-22 -35 V-110 M21 -76 V-126",1.5f)
        ln(8,-142,8,-157,deep,2f);ln(3,-137,3,-151,deep,1.2f)
    }
    block(404,77,36,design=1);block(409,69,26,79,deep,1)
    r(413,61,18,10,edge,4f)
    at(392,192,.82f) {
        p(ink,"M-48 -10 H43 L32 0 H-34Z")
        ln(-3,-66,-3,-7,deep,2f);ln(18,-47,18,-8,deep,2f)
        p(red,"M-5 -63 Q-15 -54 -35 -53 Q-22 -37 -33 -15 H-5Z M19 -46 L39 -38 V-15 H17Z")
        for(i in 0..3)ln(-27,-21-i*9,-6,-22-i*9,fade(ink,144),1.5f)
    }
}

private fun Vista.chongqing() {
    for(i in 0..3)at(371+i*26,168,if(i<2).62f else -.62f,if(i in 1..2)1.08f else .92f) {
        p(face,"M-17 0 Q-5 -68 -25 -108 H6 Q28 -57 20 0Z")
        p(edge,"M-16 0 Q-5 -68 -25 -108 L-16 -108 Q1 -47 -7 0Z")
        for(j in 0..13)ln(-12,-j*7,13,-j*7,fade(lamp,143),1.3f)
    }
    p(deep,"M346 63 Q408 48 474 63 L469 71 Q413 59 350 72Z")
    p(lamp,"M347 62 Q408 49 474 62",2.6f)
    for(i in 0..3) {
        val x=276+i*44
        temple(x,178-i%2*6,.71f,if(i<2)4-i else 2)
        ln(x-25,158,x+26,158,gold,1.9f)
    }
    at(440,178,.6f){bridge(0,0,1.12f)}
}

private fun Vista.wildGoose() {
    for(i in 0..6) {
        val y=143-i*16
        val w=35-i*3
        val sandstone=blend(stone,if(day)gold else face,.42f)
        r(386-w,y-17,2*w,18,sandstone)
        r(386+w*.42f,y-17,w*.59f,18,face)
        r(383,y-12,6,12,if(lit)lamp else ink,3f)
        ln(384-w,y-16,388+w,y-16,deep,3f)
        ln(385-w,y-18,387+w,y-18,lamp,1.2f)
    }
    roof(386,30,.36f)
    r(225,149,275,32,face)
    for(i in 0..24)r(226+i*12,142,7,10,face)
    temple(300,150,.9f,2)
    for(i in 0..3)r(269+i*22,159,15,29,ink,7.5f)
    ln(233,152,500,152,stone,2f)
}

private fun Vista.otherChina():Boolean {
    when(key) {
        120100->{ // 天津之眼
            block(452,88,24,design=1);highrise(292,180,.84f)
            wheel(370,111,1.13f);gables(249,178,4,.65f)
            ln(257,169,500,169,ink,7f);ln(255,167,500,167,gold,1.7f)
        }
        540100->{ // 布达拉宫
            peak(340,160,1.22f)
            p(leaf,"M245 180 L310 129 L429 118 L499 176Z")
            at(375,151) {
                val walls=if(day)white else stone
                for(i in -2..2)at(i*33,-21+abs(i)*10) {
                    val c=if(abs(i)<2)red else walls
                    r(-19,-43,38,52,c)
                    r(-16,-55,32,12,c)
                    for(j in 0..2)for(k in -2..2)r(k*6,-34+j*15,3,7,if(lit)gold else ink)
                    roof(0,-54,.37f)
                }
                for(i in -1..1)at(i*59,abs(i)*14) {
                    p(walls,"M-39 0 L-32 -47 H32 L39 0Z")
                    for(j in 0..2)for(k in -3..3)r(k*9-1,-41+j*14,3,7,ink)
                    ln(-34,-46,34,-46,red,3f)
                }
            }
            p(stone,"M251 180 L372 157 H411 L291 180Z")
        }
        230100->{ // 索菲亚教堂
            for(i in 0..6)pine(259+i*42,189,.65f+i%3*.19f)
            val c=blend(red,deep,.62f)
            r(316,129,129,53,c)
            for(i in -1..1)dome(380+i*49,141,if(i==0)1.21f else .66f,if(day)col("267073") else edge)
            r(357,137,46,44,c)
            p(c,"M354 142 Q380 101 406 142Z")
            r(367,146,26,35,ink,11f);r(376,155,8,26,gold,4f)
            ln(369,30,391,30,deep,2.8f)
            ln(380,18,380,42,deep,2.8f)
        }
        620100->{ // 兰州中山桥
            pagoda(405,131,.8f,6)
            for(i in 0..2)at(282+i*82,165,.86f){
                p(red,"M-48 0 Q0 -77 48 0",5f)
                for(j in -4..4)ln(j*10,-38+j*j*1.69f,j*10,0,deep,1.6f)
                r(-48,0,96,7,deep);r(-50,6,9,17,stone)
                ln(-48,0,48,0,lamp,1.6f)
            }
        }
        530100,532900->{
            peak(381,160,1.22f)
            if(key==530100){pagoda(312,180,1f,7);temple(406,180,1.2f,2)}
            else {pagoda(366,180,1.08f,8);pagoda(308,180,.75f,6);pagoda(425,180,.75f,6)}
        }
        530700->{peak(358,153,1.35f);pagoda(383,153,.89f,4);canalHouses(248,180,9,.9f)}
        450300->{ // 象鼻山
            p(leaf,"M492 172 Q473 107 442 112 Q423 80 380 110 Q322 115 320 175 H337 C348 116 391 143 385 175Z")
            p(fade(stone,155),"M332 155 Q340 120 388 115 Q361 124 354 139 Q345 140 332 155Z")
            pagoda(418,104,.4f,3);r(378,171,122,9,leaf)
        }
        370200->{ // 五月的风
            block(283,109,22,design=2)
            block(435,89,25,design=4)
            block(465,118,23,design=1)
            at(372,163) {
                r(-47,-4,94,21,stone,3f)
                val shadow=blend(red,deep,.5f)
                p(shadow,"M-42 0 Q47 -15 31 -43 Q-16 -71 9 -99 Q-27 -76 -27 -51 Q-16 -31 -42 0Z")
                p(red,"M0 -97 Q28 -132 47 -102 C11 -118 -9 -77 -13 -66 Q-14 -88 0 -97Z")
                for(i in 0..6)at(5,-11-i*12,1f-i*.073f,1f){
                    p(shadow,"M-62 11 Q-33 -16 26 -22 Q49 -22 49 -12 L30 -10 Q-16 -12 -62 11Z")
                    p(red,"M-62 11 Q-41 4 1 -5 C40 -13 51 -10 55 -22 Q54 -2 6 5 Q-47 18 -62 11Z")
                    p(fade(gold,196),"M-58 11 Q-34 4 2 -4 Q44 -9 52 -17",1.2f)
                }
            }
        }
        210200->{ // 星海湾
            highrise(433,180,.99f);wheel(310,135,.69f);bridge(374,180,1.18f,deep)
        }
        350200->{ // 双子塔与鼓浪屿
            for(i in 0..1)at(383+i*49,180,1f,1f+i*.19f) {
                p(deep,"M-33 0 Q2 -21 12 -106 Q39 -36 12 0Z")
                p(edge,"M-31 0 Q5 -31 12 -106 Q25 -32 -5 0Z")
                p(white,"M-30 -3 Q4 -38 12 -106",2f)
                for(j in 0..6)ln(-14+j*5,-10-j*8,17,-14-j*8,fade(lamp,137),1.2f)
            }
            dome(305,180,.68f,red);gables(235,181,5,.72f)
        }
        710100->{ // 台北 101
            block(300,107,33,design=2);block(426,131,28,design=3)
            r(363,132,51,48,face);ln(388,12,388,51,ink,2f)
            r(378,39,20,24,deep)
            for(i in 0..7)at(388,148-i*12,1f-i*.04f,1f) {
                p(if(day)col("266071") else deep,"M-20 0 L-25 -13 H25 L20 0Z")
                ln(-25,-12,25,-12,if(lit)gold else white,1.7f)
                ln(-17,-5,17,-5,edge,2f)
                ln(-8,-1,-10,-11,stone,1.2f)
            }
            o(388,148,7,gold);o(388,148,4,deep)
        }
        820000->{ // 大三巴牌坊、澳门塔
            at(301,176){ln(0,-137,0,0,deep,3f);o(0,-97,10,face);ln(-12,-100,12,-100,red,2f)}
            for(i in 0..3)at(394,179-i*27,1f-i*.13f,1f) {
                r(-60,-27,120,27,stone)
                for(j in -2..2) {
                    r(j*21-5,-20,10,20,ink,5f);ln(j*21+9,-24,j*21+9,-1,lamp,2f)
                }
                ln(-63,-26,63,-26,deep,3f);ln(-63,-24,63,-24,gold,1.5f)
            }
            p(stone,"M360 71 L394 43 L428 71Z")
            o(394,60,5,deep);ln(394,29,394,48,ink,2f);ln(389,35,399,35,ink,2f)
        }
        460100,460200->{
            if(key==460200) {
                p(white,"M336 178 Q408 128 417 48 Q450 93 424 140 Q404 167 383 178Z")
                p(edge,"M349 178 Q412 123 417 55 Q408 149 366 178Z")
                p(deep,"M370 178 Q421 132 418 71 Q449 130 398 178Z")
                for(i in 0..9)ln(417-i*i*.49f,84+i*10,433-i*i*.34f,83+i*10,fade(lamp,140),1.2f)
            } else {
                p(white,"M277 165 Q314 104 358 129 C412 53 458 137 470 175 H264Z")
                p(edge,"M294 175 Q340 113 389 159 Q425 116 450 174Z")
                r(289,166,165,12,deep)
            }
            palm(293,191,1.19f)
        }
        650100->{peak(409,160,1.28f);dome(335,180,.84f,red);minaret(404,180,1.25f);minaret(281,180,.76f)}
        640100->{ // 贺兰山与西夏陵
            p(face,"M203 149 L261 116 L284 121 L325 83 L339 96 L377 71 L407 108 L456 94 L509 135 V190 H203Z")
            for(i in 0..2)at(289+i*76,181,.53f+if(i==1).65f else 0f){
                for(j in 0..6)at(0,-j*12,1-j*.116f,1f) {
                    p(if(day)col("DDA261") else stone,"M-42 0 L-33 -14 H33 L42 0Z")
                    p(face,"M12 0 L8 -14 H33 L42 0Z")
                    ln(-40,0,39,0,fade(deep,152),1.4f)
                }
            }
            p(blend(stone,gold,.27f),"M123 189 Q274 143 509 183 V214 H123Z")
            p(face,"M198 214 Q422 160 543 188 V218Z")
        }
        630100->{ // 雪山下的白塔
            peak(382,150,1.37f)
            for(i in 0..6)at(256+i*38,181,if(i==3)1.17f else .59f+.11f*(i%2)) {
                r(-26,-10,52,10,stone);r(-20,-17,40,7,white)
                p(white,"M-14 -17 Q-24 -34 -15 -50 H15 Q24 -34 14 -17Z")
                r(-4,-40,8,16,red,3.5f)
                p(gold,"M-12 -49 L-4 -85 H4 L12 -49Z")
                for(j in 0..5)ln(-11+j,-51-j*5,11-j,-51-j*5,deep,1.8f)
                r(-8,-86,16,4,red);ln(0,-96,0,-85,deep,1.5f);o(0,-94,3,gold)
            }
        }
        150100->{ // 草原上的蒙古包
            p(leaf,"M72 185 Q263 96 521 165 V210 H70Z")
            for(i in 0..2)at(291+i*74,171-i%2*8,.62f+i%2*.45f) {
                r(-51,-35,102,36,white,3f)
                p(white,"M-53 -34 Q-48 -53 -8 -64 H8 Q45 -53 53 -34Z")
                ln(-52,-34,52,-34,red,4f);ln(-50,-6,50,-6,edge,3f)
                r(-9,-65,18,4,red,2f);r(-11,-29,22,29,deep);r(-7,-26,14,26,red)
                for(j in -3..3)ln(j*3,-60,j*13,-37,edge,1.25f)
                ln(0,-94,0,-66,ink,2f);p(red,"M0 -93 Q11 -100 24 -86 L0 -82Z")
            }
            p(leaf,"M143 187 Q338 163 500 184 V212 H136Z")
            for(i in 0..24)o(213+random.nextInt(290),random.nextInt(184,210),1.3,if(i%3==0)white else gold)
        }
        360100->{temple(379,179,1.21f,4);temple(291,178,.72f,1);temple(455,178,.72f,1)}
        430100->{highrise(438,180,1.15f);temple(326,171,.91f,2);bridge(414,179,.68f)}
        410100->{ // 中原福塔与千玺广场
            for(i in 0..22) {
                val w=27+abs(i-13)*.81f
                r(392-w,173-i*5,w*2,5,if(i%2==0)stone else face,2.5f)
                ln(394-w,173-i*5,390+w,173-i*5,gold,1f)
            }
            wheel(303,142,.67f)
        }
        140100,210100,220100,130100->{
            val x=339+Math.floorMod(seed,49)
            if(key==140100){pagoda(339,180,1.13f,7);pagoda(427,180,.91f,7)}
            else if(key==210100){temple(377,180,1.25f,3);temple(296,180,.64f,2);temple(460,180,.64f,2)}
            else if(key==220100){dome(374,181,1.1f,red);pine(315,186,1.42f);pine(435,186,1.1f)}
            else {block(x+58,73,29,design=3);pagoda(x-30,180,1.13f,7)}
        }
        340100->{highrise(435,178,.92f);pagoda(340,176,1.06f,7);archBridge(391,180,.76f)}
        350100->{temple(373,178,.91f,2);pagoda(308,178,.95f,6);pagoda(437,178,.82f,5)}
        450100->{block(318,97,29,design=1);highrise(436,178,1.15f);bridge(370,180,.9f,white)}
        520100->{temple(350,178,1.11f,3);archBridge(442,180,.8f);pine(274,182,1.05f)}
        440400->{ // 日月贝
            for(i in 0..1)at(333+71*i,179,.7f+i*.4f) {
                p(white,"M-18 0 C-52 -28 -42 -93 -8 -111 C26 -95 52 -34 14 0Z")
                p(stone,"M-8 -111 Q24 -21 -10 0 H14 C52 -34 26 -95 -8 -111")
                for(j in -4..4)ln(1,0,j*6,-65+abs(j)*7,fade(edge,127),1.2f)
            }
        }
        320200->{pagoda(382,175,1.16f,7);archBridge(301,180,.81f);canalHouses(410,178,4,.72f)}
        330200->{highrise(382,180,1.21f);bridge(359,180,.95f,white)}
        320400->{wheel(370,116,1.04f);pagoda(287,180,.76f,6);block(448,88,26,design=2)}
        370100->{ // 泉城
            pagoda(431,150,.83f,5);canalHouses(301,171,8,.78f)
            for(i in -1..1)at(340+i*52,183,if(i==0)1f else .64f) {
                glow(0,-25,34,fade(white,147))
                p(white,"M-16 0 Q-9 -6 -12 -37 Q-8 -27 -6 -23 Q-13 -69 0 -83 Q-3 -45 6 -36 Q17 -51 10 -19 Q6 -4 24 0Z")
                p(mid,"M-7 -2 Q3 -19 -2 -62 Q11 -17 4 -2Z")
                for(j in 0..16)o(random.nextInt(-24,25),-random.nextInt(9,64),1.5,white)
            }
        }
        321000->{ // 瘦西湖五亭桥
            pagoda(432,150,.66f,7)
            for(i in 0..2)archBridge(297+i*71,180,.91f)
            for(i in -2..2)temple(368+i*39,148,if(i==0).64f else .46f,if(i==0)2 else 1)
            ln(256,148,478,148,stone,5f)
        }
        330400,330600->{ // 嘉兴南湖红船 / 绍兴乌篷船
            canalHouses(239,161,10,.89f)
            archBridge(if(key==330400)299 else 426,176,.81f)
            at(if(key==330400)389 else 321,181) {
                if(key==330400) {
                    r(-48,-35,90,32,red)
                    roof(-6,-33,1.14f)
                    for(i in -4..3)r(i*11,-31,7,20,if(lit)lamp else deep)
                } else {
                    p(ink,"M-36 -5 Q-31 -37 -14 -34 H18 Q33 -33 37 -5Z")
                    p(stone,"M-36 -6 Q-27 -40 -15 -31 Q-7 -26 -7 -6Z")
                    for(i in 0..2)ln(i*9,-29,i*9+8,-8,fade(white,146),2f)
                    ln(39,-27,68,14,deep,3f)
                }
                p(if(key==330400)red else deep,"M-79 -12 Q-26 1 82 -11 L63 3 H-61Z")
                ln(-60,3,63,3,gold,2f)
            }
        }
        330500->{ // 太湖之滨
            p(deep,"M288 176 A90 97 0 1 1 464 176 H428 A59 74 0 1 0 324 176Z")
            for(i in 0..24)at(376,149) {
                g.rotate((i-12)*7.9f)
                ln(0,-92,0,-71,if(lit)gold else white,3.3f)
            }
            p(edge,"M299 176 A81 89 0 1 1 453 176",5f)
        }
        330300->{pagoda(298,176,.83f,6);pagoda(432,176,1f,6);temple(367,180,.85f,1)}
        330900,370600,371000->{
            val x=if(key==330900)415 else 345
            if(key==370600)temple(421,157,.76f,2)
            if(key==371000)bridge(422,181,.79f,stone)
            if(key==330900)peak(327,157,.79f)
            p(ink,"M225 180 L268 165 L326 154 L407 155 L481 180Z")
            at(x,164,.98f) {
                p(white,"M-18 0 L-9 -86 H9 L18 0Z")
                for(i in 0..2)r(-15+i*2,-22-i*25,30-i*4,11,red)
                r(-14,-101,28,16,deep);r(-11,-99,22,12,gold)
                p(red,"M-18 -101 L0 -117 L18 -101Z")
                ln(-16,-84,16,-84,ink,3f);glow(0,-93,32,fade(gold,179))
                if(lit)p(fade(gold,54),"M0 -93 L-149 -71 L-149 -119Z")
            }
        }
        320600->{pagoda(352,162,1.18f,6);bridge(435,178,.7f,stone)}
        350500->{for(i in 0..1)pagoda(312+i*113,180,1.19f,6);temple(366,180,.84f,1)}
        410300->{temple(414,181,1.23f,2);pagoda(313,180,1.02f,8)}
        430600->{temple(391,177,1.41f,3);pine(290,180,1.13f);pine(304,180,.85f)}
        430800,341000->{ // 奇峰
            for(i in 0..6)at(257+38*i,185,.95f,random.nextInt(6,14)/10f) {
                p(face,"M-21 0 L-14 -78 L-8 -91 L-6 -108 L11 -104 L20 0Z")
                p(edge,"M-21 0 L-14 -78 L-8 -91 L-6 -108 L-1 -98 L-13 0Z")
                for(j in -2..2)o(j*5,-104+j,6,leaf)
                if(key==341000)pine(0,-101,.47f)
            }
            if(key==430800)p(gold,"M270 84 Q360 141 462 59",2f)
            else p(leaf,"M491 132 Q425 142 379 83 L367 84 Q401 148 450 156Z")
            grad(137f,65f,fade(mid,0),fade(horizon,166),fade(mid,0))
        }
        440500,440600->{
            if(key==440500)gables(243,182,10,.9f) else canalHouses(242,181,10,.97f)
            temple(374,180,if(key==440500)1.05f else 1.34f,if(key==440500)3 else 2)
            if(key==440600)for(i in -2..2)at(374+i*22,91,.69f){p(gold,"M0 0 Q-14 -16 5 -26 Q-1 -12 13 -10 L8 0Z")}
        }
        441900->{
            highrise(441,180,1.27f);block(386,97,34,design=4)
            p(stone,"M239 180 Q286 146 321 147 Q362 120 431 168 L444 180Z")
            p(white,"M237 178 Q346 132 431 171",5f)
            for(i in 0..6)r(291+19*i,166,13,13,deep)
        }
        442000->{temple(370,180,1.18f,2);for(i in 0..3)pine(269+61*i,187,.77f)}
        530800->{
            peak(398,156,.93f);temple(390,165,.95f,2)
            for(i in 0..6)at(0,i*8){p(if(i%2==0)leaf else face,"M135 193 Q326 115 505 167 V196 H150Z")}
            for(i in 0..3)pine(267+52*i,176,.76f)
        }
        532800->{pagoda(391,180,1.12f,7);temple(307,180,.72f,2);palm(461,184,1.2f)}
        710200->{block(347,92,27,design=2);block(393,92,27,design=2);block(367,52,33,99,deep,1);ln(383,31,383,58,ink,2f);wheel(300,140,.67f)}
        710400->{p(white,"M286 179 V94 Q329 64 362 96 Q425 120 459 75 V179Z")
            for(i in 0..3)at(302+i*40,180){p(face,"M0 0 Q-4 -43 7 -75 Q11 -54 22 -44 Q31 -31 16 0Z")}}
        else->return false
    }
    return true
}
