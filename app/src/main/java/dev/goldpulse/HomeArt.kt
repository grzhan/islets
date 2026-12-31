package dev.goldpulse

import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin

// Shared art for the egg, home shortcut and shop. Draw in local coordinates
// so the same marks stay crisp on the compact and enlarged workspace tiles.
private inline fun Art.atHome(x: Float, y: Float, scale: Float = 1f, draw: Art.() -> Unit) {
    g.save()
    g.translate(x, y)
    g.scale(scale, scale)
    draw()
    g.restore()
}

private fun Art.sparkle(x: Float, y: Float, r: Float, c: Int) {
    val q = r * .24f
    poly(c, x, y-r, x+q, y-q, x+r*.78f, y, x+q, y+q, x, y+r, x-q, y+q, x-r*.78f, y, x-q, y-q)
}

internal fun Art.homeCoin(x: Float, y: Float, r: Float) = atHome(x, y, r/12f) {
    dot(0f, 1f, 11.5f, col("BD6B1C"))
    dot(0f, -.6f, 11.2f, col("FFCE59"))
    dot(0f, -.6f, 8.4f, col("EA982C"))
    dot(0f, -.4f, 7.1f, col("FFBC38"))
    arc(0f, -.6f, 9.7f, 193f, 94f, col("FFF7BF"), 2.1f)
    sparkle(0f, -.4f, 6.4f, col("FFFADE"))
}

internal fun Art.careFlower(day: CareFlower, index: Int, x: Float, y: Float, scale: Float = 1f) = atHome(x,y,scale) {
    val kind = index / CareFlower.PAGE % 4
    val petals = when (kind) { 0 -> 5; 1 -> 8; 2 -> 4; else -> 6 }
    val dark = when (day.color) { 1 -> col("C14762"); 2 -> col("2277AD"); else -> col("C47518") }
    val petal = when (day.color) { 1 -> col("FF90A5"); 2 -> col("78CFFA"); else -> col("FFC542") }
    val shine = when (day.color) { 1 -> col("FFE3D4"); 2 -> col("D9FAFF"); else -> col("FFF3AD") }
    val r = when (kind) { 0 -> 5.6f; 1 -> 3.4f; 2 -> 6.2f; else -> 4.6f }
    g.rotate(13f * (index % 5))
    line(-10f,3f,-7f,6f,col("358966"),7f)
    line(7f,-5f,10f,-2f,col("81BE78"),7f)
    repeat(petals) {
        g.rotate(360f/petals)
        line(0f,-3f,0f,-14f+r,dark,2*r)
        line(0f,-3f,0f,-14f+r,petal,2*r-1.5f)
        line(0f,-4f,0f,-9f,shine,1.7f)
    }
    when (day.color) {
        1 -> {
            dot(0f,0f,4.5f,dark)
            dot(0f,-.6f,3.1f,col("FFF3B6"))
        }
        2 -> {
            dot(0f,0f,4f,dark)
            dot(0f,0f,2.5f,shine)
            dot(0f,0f,1.2f,dark)
        }
        else -> {
            dot(0f,0f,5f,dark)
            sparkle(0f,0f,4f,col("FFFFD7"))
        }
    }
}

internal fun Art.keepsakeIcon(motif: HomeMotif, x: Float, y: Float, found: Boolean = true) = atHome(x, y) {
    if (motif.kind == GiftKind.Lantern) {
        homeIcon(HomeItem.Lantern,0f,0f,.64f)
        return@atHome
    }
    val coin = motif.kind == GiftKind.Coin
    val dyes = if (coin) listOf("067968","287DC4","CD3423","283568")
        else listOf("31845B","963B60","7E3340","4B439A","177886")
    val dye = if (found) col(dyes[motif.style]) else colors.tone("D9DDE3","505763")
    val shell = if (found) col("FFCB58") else colors.tone("ACB3BD","788291")
    val shine = if (found) col("FFF5BC") else colors.tone("F7F9FE","BDC7D4")
    val ink = if (found) col("FFE990") else colors.secondaryText
    fun paint(hex: String) = if (found) col(hex) else ink
    if (!coin) {
        g.translate(0f,2f)
        dot(0f,-17f,4f,shell,2.4f)
        g.scale(.9f,.9f)
    }
    dot(0f,1f,18.8f,if (found) col("AF5823") else colors.divider)
    dot(0f,-.6f,18.6f,shell)
    arc(0f,-.6f,17.5f,200f,100f,shine,2f)
    dot(0f,-.6f,15.1f,dye)
    fun petal(angle: Float, c: Int) {
        g.save()
        g.rotate(angle)
        line(0f,-1f,0f,-9.2f,c,4.8f)
        g.restore()
    }
    if (coin) when (motif.style) {
        0 -> {
            g.translate(0f,5f)
            for(i in -2..2)petal(34f*i,if (i%2==0) ink else shell)
            dot(0f,0f,2.5f,shine)
        }
        1 -> {
            for(i in 0..5)petal(60f*i,if (i%2==0) ink else paint("D8EEFF"))
            dot(0f,0f,3f,shell)
        }
        2 -> {
            line(-5.3f,0f,.6f,0f,ink,10.3f)
            poly(ink,3f,0f,11f,-6f,10f,0f,11f,6f)
            dot(-6f,-1f,1.4f,dye)
        }
        3 -> {
            dot(-1f,0f,10f,ink)
            dot(3f,-3f,9.4f,dye)
            sparkle(7f,-1f,4f,shine)
        }
    } else when (motif.style) {
        0 -> {
            line(-2f,9f,1f,0f,shine,2.5f)
            line(2f,0f,8f,-7f,paint("B3F295"),6.5f)
            line(-2f,1f,-8f,-3f,paint("86D892"),6f)
        }
        1 -> {
            g.rotate(36f)
            for (i in -1..1)line(0f,-4f,i*4f,-10f,paint("A5E871"),3.7f)
            poly(paint("FF914D"),-7f,-5f,7f,-5f,0f,13f)
            line(-3f,0f,0f,0f,shine,1.7f)
        }
        2 -> {
            for(i in -1..1)dot(i*7f,-8f+i*i*3f,3.2f,paint("FFB4AE"))
            line(-2f,4f,2f,4f,paint("FF999D"),11f)
            dot(-2f,2f,1.2f,shine)
        }
        3 -> {
            sparkle(-2f,0f,12f,ink)
            sparkle(7f,-6f,4.2f,shine)
        }
        4 -> for(side in listOf(-1,1)) {
            g.save()
            g.scale(side.toFloat(),1f)
            poly(paint("BAF5D4"),0f,8f,3f,-3f,12f,-8f,10f,1f,7f,0f,6f,5f,3f,4f)
            g.restore()
        }
    }
}

internal fun Face.hatchCaption(line: String) {
    val distance = 22f + line.length * 11f
    for (side in listOf(-1, 1)) {
        val x = 240f + side * distance
        glow(x, 293f, 17f, fade(colors.goldTint, 51))
        sparkle(x, 293f, 8.5f, colors.goldTint)
        sparkle(x + side*10f, 284f, 3.2f, colors.goldTint)
    }
    middle(line, 301, 22, ink, 340, 240, 680)
}

// Match the projection of StarEgg at rest in hatch.js. Keeping the initial
// drawing native lets an unclaimed egg respond before a renderer is available.
internal fun Face.hatchArt(tall: Boolean = false, waiting: Float = 0f, reveal: Float = 0f) {
    g.save()
    g.translate(20f, 63f)
    g.scale(.5f, if (tall) .5f else 167f / 360f)
    clip(0f, 0f, 880f, 360f, 40f)
    tint(0f, 0f, 880f, 360f, 0f, col("192F65"), col("535FAD"))
    glow(440f, 194f, 299f, col("DA24B0DF"))
    val dotColor = col("A2E3F4FF")
    for (i in 0..148) dot((i*193 % 877).toFloat(), (i*i*11+i*41)%355f, .55f+i%3*.23f, dotColor)

    fun crystal(x: Float, y: Float, r: Float, color: Int) {
        val q = r * .45f
        poly(color, x, y-r, x+q, y-q, x+r, y, x+q, y+q, x, y+r, x-q, y+q, x-r, y, x-q, y-q)
    }
    fun starlight(x: Float, y: Float, r: Float) {
        val pulse = if (waiting > 0f) 1f+.24f*sin(5.2f*waiting+x) else 1f
        atHome(x, y, pulse) {
            g.rotate(13f*sin(x))
            glow(0f, 0f, r*2.3f, col("52FFDC70"))
            crystal(0f, 0f, r, col("FFDE98"))
            crystal(-.6f, -1f, r*.72f, col("FFEDBA"))
        }
    }
    starlight(118f, 64f, 13f)
    starlight(98f, 119f, 11f)
    starlight(182f, 82f, 7f)
    starlight(204f, 25f, 6f)
    starlight(162f, 138f, 7f)
    starlight(587f, 275f, 12f)
    starlight(630f, 200f, 8f)
    starlight(652f, 257f, 8f)
    starlight(767f, 162f, 10f)
    starlight(789f, 220f, 11f)
    // Use the same cloud silhouettes as the opening frame of hatchSky.
    for (front in listOf(false, true)) {
        val path = Path().apply {
            moveTo(0f, 360f)
            for (i in 0..176) {
                val x = (i*5f-440f)/360f
                val h = if (front) .022f+.054f*x*x+.034f*sin(20*x)+.011f*cos(31*x)
                    else .047f+.08f*x*x+.041f*cos(18*x)+.017f*cos(37*x)
                lineTo(i*5f, 360f*(1f-h))
            }
            lineTo(880f, 360f)
            close()
        }
        g.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (front) col("BCECFC") else col("A685CFEA")
        })
    }
    atHome(440f, 306f) {
        g.scale(1f, .12f)
        glow(0f, 0f, 155f, col("7530334D"))
    }
    atHome(440f, 172f) {
        if (waiting > 0f) {
            val n = (waiting % .92f/.52f).coerceAtMost(1f)
            val spring = sin(n*3.14159f)*(1f-reveal)
            g.rotate(10f*spring*sin(6.28318f*n), 0f, 111f)
            g.scale(1f+.035f*spring, 1f-.04f*spring, 0f, 111f)
        }
        val shell = Path().apply {
            moveTo(0f, -115f)
            cubicTo(47f, -115f, 92f, -42f, 92f, 14f)
            cubicTo(92f, 150f, -92f, 150f, -92f, 14f)
            cubicTo(-92f, -42f, -47f, -115f, 0f, -115f)
        }
        g.save()
        g.clipPath(shell)
        tint(-94f, -115f, 188f, 156f, 0f, col("FFFFFC"), col("E19B5C"))
        glow(-32f, -63f, 125f, col("D4FFFACD"))
        g.save()
        val band = Path().apply {
            moveTo(-94f, 0f)
            lineTo(-82f, 36f); lineTo(-64f, 6f); lineTo(-37f, 39f); lineTo(-4f, 1f)
            lineTo(29f, 33f); lineTo(57f, -2f); lineTo(78f, 35f); lineTo(94f, 0f)
            lineTo(94f, 120f); lineTo(-94f, 120f)
            close()
        }
        g.drawPath(band, Paint(Paint.ANTI_ALIAS_FLAG).apply { color=col("205758") })
        g.clipPath(band)
        glow(-21f, -10f, 164f, col("FF78F4CF"))
        g.restore()
        dot(-49f, -46f, 9f, col("FFFFEE"))
        dot(-36f, -68f, 3.8f, col("FFFFF0"))
        g.restore()
        for (x in listOf(-77f, -35f, 27f, 74f)) atHome(x, 68f) {
            if (x < -60f || x > 60f) g.scale(.6f, 1f)
            crystal(0f, 0f, 14f, col("E7AF57"))
            crystal(-1f, -2f, 11f, col("F8DF9F"))
            crystal(-2f, -3f, 6f, col("FFF5BC"))
        }
        atHome(18f, -56f) {
            g.rotate(-9f)
            glow(0f, 2f, 38f, col("9DCD6A28"))
            crystal(0f, 0f, 26f, col("D56919"))
            crystal(0f, -3f, 21f, col("F69F2A"))
            crystal(0f, -5f, 16f, col("FFDA52"))
            crystal(-1f, -7f, 9f, col("FFF6AC"))
        }
    }
    g.restore()
    g.restore()
}

internal fun Art.homeIcon(item: HomeItem, x: Float, y: Float, scale: Float = 1f) = atHome(x,y,scale) {
    val (a,b) = when (item) {
        HomeItem.Ball -> "FFEFBA" to "FFCE99"
        HomeItem.Butterfly -> "CCFAEC" to "83D7EE"
        HomeItem.Lights -> "135966" to "137B62"
        HomeItem.Koi -> "BFF5ED" to "59BACF"
        HomeItem.Night -> "23295E" to "5471CF"
        HomeItem.Blossom -> "FFF1EC" to "FAB6BE"
        HomeItem.Aurora -> "142355" to "462986"
        HomeItem.Lantern -> "673F66" to "BE6548"
    }
    tint(-29f, -29f, 58f, 58f, 18f, col(a), col(b))
    val cream = col("FFF6CB")
    when (item) {
        HomeItem.Ball -> {
            arc(11f,9f,11f,15f,176f,col("C34737"),3f)
            dot(-3f,-1f,18f,col("D85038"))
            dot(-5f,-3f,15f,col("FF7652"))
            for (j in 0..3) arc(-13f+j*3,-8f,18f,1f+j*3,70f,cream,1.5f)
            for (j in 0..2) arc(-6f+j*4,6f,15f,186f,73f,col("FEAC71"),1.9f)
        }
        HomeItem.Butterfly -> {
            for (side in listOf(-1,1)) {
                g.save()
                g.scale(side.toFloat(),1f)
                dot(9f,8f,8f,col("2972B5"))
                dot(11f,-8f,10f,col("784CCE"))
                dot(13f,-9f,5f,col("C3A1FF"))
                dot(11f,8f,3f,col("FFE4A0"))
                line(0f,-7f,5f,-18f,col("332559"),1.3f)
                g.restore()
            }
            line(0f,-7f,0f,10f,col("332559"),4f)
        }
        HomeItem.Lights -> {
            for (j in 0..4) {
                val u = floatArrayOf(-12f,14f,-3f,13f,-15f)[j]
                val v = floatArrayOf(9f,-13f,-4f,13f,-15f)[j]
                glow(u,v,14f,col("C8D4FF4D"))
                dot(u,v,if(j==2)4f else 2.5f,col("FFFFA7"))
            }
            sparkle(9f,2f,5f,cream)
        }
        HomeItem.Koi -> {
            for (i in 0..1) {
                g.rotate(180f)
                arc(0f,0f,12f,198f,103f,if(i==0) col("D23420") else cream,9f)
                dot(7f,-10f,5.8f,if(i==0) cream else col("FE884B"))
                dot(9f,-12f,1.3f,col("273D4B"))
                poly(col("FC733E"),-12f,-6f,-19f,3f,-13f,2f,-9f,4f)
            }
        }
        HomeItem.Night -> {
            dot(-3f,0f,18f,cream)
            dot(4f,-6f,16f,col("394B99"))
            sparkle(11f,-2f,8f,col("FFD957"))
            sparkle(12f,-15f,3.8f,cream)
        }
        HomeItem.Blossom -> {
            repeat(5) {
                g.rotate(72f)
                dot(0f,-12f,8.5f,col("FF7898"))
                dot(0f,-9f,6f,col("FFD1D0"))
                line(0f,-2f,0f,-10f,col("E84468"),1.4f)
            }
            dot(0f,0f,5f,cream)
        }
        HomeItem.Aurora -> {
            for (j in -10..10) {
                val t = j*.21f
                val v = 7f * sin(t*2f)
                line(j*2f,v-7f-6f*cos(t),j*2f,v+8f,if(j>0) col("87B0FF") else col("55EDCA"),1.8f)
            }
            sparkle(-11f,-15f,5f,cream)
            sparkle(9f,13f,3f,cream)
        }
        HomeItem.Lantern -> {
            glow(0f,0f,29f,col("EEFFAC33"))
            line(0f,-26f,0f,23f,col("FFCE58"),2.5f)
            rect(-9f,-18f,18f,35f,4f,col("FFBB3F"))
            rect(-17f,-14f,34f,27f,11f,col("E74125"))
            rect(-11f,-14f,22f,27f,10f,col("FF6932"))
            sparkle(0f,0f,10f,cream)
        }
    }
}
