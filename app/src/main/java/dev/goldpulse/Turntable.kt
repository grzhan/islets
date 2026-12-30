package dev.goldpulse

import android.content.Context
import android.graphics.*
import kotlin.math.*

internal const val ARM_X=209f
internal const val ARM_Y=78f
internal const val ARM_LENGTH=119f
private const val LEAD_IN=15f
private const val SWEEP=19.5f
internal fun armAngle(progress:Float)=LEAD_IN+SWEEP*progress.coerceIn(0f,1f)
internal fun armProgress(x:Float,y:Float)=
    ((Math.toDegrees(atan2((ARM_X-x).toDouble(),max(1.0,(y-ARM_Y).toDouble())))-LEAD_IN)/SWEEP)
        .coerceIn(0.0,1.0).toFloat()

internal class DeckParts private constructor(context:Context) {
    private val resources=context.applicationContext.resources
    private fun part(id:Int)=checkNotNull(resources.openRawResource(id).use{BitmapFactory.decodeStream(it)})
    val record by lazy {part(R.raw.deck_record)}
    val platter by lazy {part(R.raw.deck_platter)}
    val bearing by lazy {part(R.raw.deck_bearing)}
    val arm by lazy {part(R.raw.deck_arm)}
    val pin by lazy {part(R.raw.deck_pin)}
    val wheel by lazy {part(R.raw.deck_wheel)}
    companion object {
        @Volatile private var one:DeckParts?=null
        fun of(context:Context)=one?:synchronized(this){one?:DeckParts(context).also{one=it}}
    }
}

internal fun Art.satin(x:Float,y:Float,width:Float,height:Float,radius:Float,startX:Float,startY:Float,
                       endX:Float,endY:Float,stops:IntArray,locations:FloatArray?=null,stroke:Float=0f) {
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader=LinearGradient(startX,startY,endX,endY,stops,locations,Shader.TileMode.CLAMP)
        if(stroke>0){style=Paint.Style.STROKE;strokeWidth=stroke}
    }
    g.drawRoundRect(x,y,x+width,y+height,radius,radius,paint)
}
internal fun Art.softLift(x:Float,y:Float,width:Float,height:Float,r:Float,spread:Float,darkness:Int){
    for(i in 20 downTo 1){
        val t=i/20f
        val n=t*t*spread
        rect(x-n+.09f*spread,y-n+.28f*spread,width+n*2,height+n*2,r+n,
            fade(0x090913,(darkness*(.096f-.087f*t)).roundToInt()))
    }
}

internal class Turntable(private val a:Face,private val style:AlbumSkin,private val ink:Int){
    private val g=a.g
    private val reveal=if(a.pad.deck.loaded)a.pad.deck.revealed(a.now)else 1f
    private val parts=DeckParts.of(a.pad.app)
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private fun stamp(image:Bitmap,x:Float,y:Float,w:Float,h:Float){
        g.drawBitmap(image,null,RectF(x,y,x+w,y+h),brush)
    }

    fun image(x:Float,y:Float,side:Float,r:Float) {
        a.clip(x,y,side,side,r)
        val cover=style.image
        if(cover!=null){
            val n=min(cover.width,cover.height)
            val dx=(cover.width-n)/2;val dy=(cover.height-n)/2
            g.drawBitmap(cover,Rect(dx,dy,dx+n,dy+n),RectF(x,y,x+side,y+side),brush)
        }else{
            g.save();g.translate(x,y);g.scale(side/168,side/168)
            a.tint(0f,0f,168f,168f,0f,blend(style.first,col("121828"),.25f),blend(style.second,col("0C1527"),.61f))
            a.glow(68f,61f,112f,fade(style.accent,188))
            g.save()
            g.rotate(-34f,84f,84f)
            for(i in 0 until 12){
                val p=iterated( i/11f )
                val ring=RectF(33f-p*19,31f+9*p,135f+p*19,121f+31*p)
                a.rect(ring.left,ring.top,ring.width(),ring.height(),ring.height()/2,fade(Color.WHITE,255-i*16),.7f)
            }
            g.restore()
            a.glyph(77,84f,84f,39f,col("F2F6FF"))
            g.restore()
        }
        g.restore()
    }
    private fun iterated(t:Float)=t*t*(3-2*t)
    fun jacket(x:Float,y:Float,side:Float,slant:Float) {
        g.save();g.rotate(slant,x+side*.5f,y+side*.5f)
        val r=.063f*side
        a.softLift(x+2,y+4,side,side,r,side*.119f,157)
        a.rect(x-1,y+.45f,side+2.1f,side+1.8f,r+.84f,col("53232632"))
        a.tint(x-.56f,y-.6f,side+1.2f,side+2,r+.45f,col("FFF8E8"),col("675F69"))
        image(x,y,side,r)
        // Faint reflections on the wrap, with a separate folded spine.
        a.satin(x,y,side,side,r,x,y,x+side*.96f,y+side,
            intArrayOf(0x49ffffff,0x04ffffff,0x04ffffff,0x13ffffff,0x00ffffff,0x0b000016),
            floatArrayOf(0f,.29f,.455f,.458f,.84f,1f))
        a.satin(x,y,side,side,r,x,y,x+side*.073f,y,
            intArrayOf(0x2e110910,0x0a000000,0x42311f1b,0x45fff9eb,0x00000000),
            floatArrayOf(0f,.145f,.31f,.42f,1f))
        a.satin(x+.25f,y+.25f,side-.5f,side-.5f,r,x,y,x+side*.28f,y+side,
            intArrayOf(0x77ffffff,0x1fffffff,0x0b000000),stroke=.84f)
        g.restore()
    }
    private fun record(x:Float,y:Float,scale:Float,spin:Float,platter:Boolean,arm:Float=0f){
        g.save();g.translate(x,y);g.scale(scale,scale)
        a.softLift(-99f,-96f,198f,198f,99f,14f,130)
        if(platter)stamp(parts.platter,-102f,-102f,204f,204f)
        stamp(parts.record,-96f,-96f,192f,192f)
        // The optical bands stay aligned to the light source. Only the
        // publisher label and the small pressing marks spin with the LP.
        g.save();g.rotate(spin-27f*(1f-reveal))
        a.dot(0f,0f,40.4f,col("050509"))
        a.dot(0f,0f,39.7f,col("3D4349"),.85f)
        image(-38.2f,-38.2f,76.4f,38.2f)
        a.dot(0f,0f,35.5f,0x33ffffff,.72f)
        for(i in 0..3)a.arc(0f,0f,93.4f,i*90f+7f,3.2f,0x488E969E,1.03f)
        g.restore()
        a.satin(-38.2f,-38.2f,76.4f,76.4f,38.2f,-23f,-32f,23f,32f,
            intArrayOf(0x45ffffff,0x00ffffff,0x30030016))
        stamp(parts.pin,-7f,-7f,14f,14f)
        if(platter) {
            val angle=Math.toRadians(armAngle(arm).toDouble())
            val r=hypot(ARM_X-x-ARM_LENGTH*sin(angle),ARM_Y-y+ARM_LENGTH*cos(angle)).toFloat()/scale
            a.dot(0f,0f,r,fade(style.accent,if(a.pad.deck.scrubbing!=null)192 else 58),.79f)
        }
        g.restore()
    }
    fun sleeve(spin:Float){
        val t=1f-reveal
        record(152.9f-46f*t,146.7f+2f*t,.778f,spin,false)
        jacket(24.5f+5f*t,68.6f+4f*t,154.8f,-3.15f-2.4f*t)
    }
    fun player(spin:Float,progress:Float) {
        record(116f,146f,.866f,spin,true,progress)
        g.save();g.translate(ARM_X,ARM_Y)
        a.softLift(-16f,-15f,34f,34f,17f,8f,166)
        val lifted=if(a.pad.deck.scrubbing!=null)1f else 1f-reveal
        g.save();g.rotate(2.5f+(armAngle(progress)-2.5f)*reveal)
        g.save();g.translate(5.1f*lifted,2.6f*lifted)
        for(n in 10 downTo 1) {
            val r=n*.66f
            a.line(4f,9f,5f,108f,0x0e030511,6.7f+r*2)
            a.rect(-1f-r,102f-r,11f+r*2,22f+r*2,2.6f+r,0x0d030511)
        }
        g.restore()
        g.scale(1f+.018f*lifted,1f+.012f*lifted)
        stamp(parts.arm,-20f,-26f,40f,156f)
        g.restore()
        stamp(parts.bearing,-19f,-19f,38f,38f)
        g.restore()
    }
    fun key(cx:Float,cy:Float,light:Boolean,enabled:Boolean=true){
        g.save();g.translate(cx,cy)
        a.softLift(-33f,-32f,66f,66f,33f,7.4f,118)
        stamp(parts.wheel,-35f,-35f,70f,70f)
        val top=if(light)col("FFFEFD")else col("36363C")
        val bottom=if(light)col("DEDDE1")else col("0C0C10")
        a.tint(-28.8f,-28.8f,57.6f,57.6f,28.8f,top,bottom)
        a.satin(-28.6f,-28.6f,57.2f,57.2f,28.6f,0f,-28f,0f,28f,
            intArrayOf(0x70ffffff,0x06ffffff,0x3203000a),stroke=1f)
        if(!enabled)a.dot(0f,0f,30f,0x44000000)
        g.restore()
    }
}
