package dev.goldpulse

import android.graphics.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

// Azimuthal equidistant projection. The viewer looks up at the chart,
// hence east is on the left. North is at the top in every hemisphere.
internal object SkyDial {
    private const val x=130f
    private const val y=172f
    private const val radius=93f
    private data class Star(val a:Double,val b:Double,val c:Double,val bin:Int)
    private var catalog:List<Star>?=null

    private fun load(pad:Pad):List<Star>{
        val bytes=pad.app.assets.open("scenes/hip.bin").use{it.readBytes()}
        val data=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return List(bytes.size/6){
            val ra=data.short*PI/32767
            val dec=data.short*PI/65534
            val mag=(data.get().toInt() and 255)/31.75-2
            val bv=(data.get().toInt() and 255)/96.0-.4
            val bin=when {
                mag>5.2->0
                mag>4.1->1
                mag>3.0->2
                mag>1.9->if(bv<.65)3 else 4
                else->if(bv<.65)5 else 6
            }
            Star(cos(dec)*cos(ra),cos(dec)*sin(ra),sin(dec),bin)
        }
    }

    private fun projection(h:Double)=if(h>=.999999)radius*2/PI
        else radius*(2/PI)*acos(h)/sqrt(1-h*h)

    fun position(north:Double,west:Double,h:Double):PointF?{
        if(h<=0)return null
        val r=projection(h)
        return PointF(x+(r*west).toFloat(),y-(r*north).toFloat())
    }

    fun base(face:Face,m:Array<DoubleArray>,detail:Boolean)=with(face) {
        dot(x,y,109f,col("0C182F"))
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader=RadialGradient(x,y,radius,intArrayOf(col("091329"),col("101F3B"),col("293F5C")),
                floatArrayOf(0f,.79f,1f),Shader.TileMode.CLAMP)
        }
        g.drawCircle(x,y,radius,paint)
        if(detail){
            // Trace the Galactic equator in the same reference frame as
            // the NASA panorama. Widths are illustrative on the small dial.
            val band=Path()
            var first=true
            for(i in 0..160){
                val l=PI*i/80
                val a=-.05487556*cos(l)+.49410943*sin(l)
                val b=-.87343709*cos(l)-.44482963*sin(l)
                val c=-.48383502*cos(l)+.74698224*sin(l)
                fun p(j:Int)=m[0][j]*a+m[1][j]*b+m[2][j]*c
                val pt=position(p(0),p(1),p(2))
                if(pt==null){first=true;continue}
                if(first)band.moveTo(pt.x,pt.y)else band.lineTo(pt.x,pt.y)
                first=false
            }
            g.save();g.clipPath(Path().apply{addCircle(x,y,radius,Path.Direction.CW)})
            paint.shader=null;paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND
            paint.color=col("065B9DFF")
            for(i in 1..9){paint.strokeWidth=i*4.4f;g.drawPath(band,paint)}
            g.restore()
        }
        for(i in 1..2)dot(x,y,radius*i/3,col("3674AFDA"),.68f)
        for(i in 0 until 6){
            val a=PI*i/6;val dx=radius*cos(a).toFloat();val dy=radius*sin(a).toFloat()
            line(x+dx,y+dy,x-dx,y-dy,col("236CA6C9"),.62f)
        }
        dot(x,y,radius,col("8B8CB7D5"),.83f)
        for(i in 0 until 72){
            if(i%18==0)continue
            val k=i*PI/36
            val dx=cos(k).toFloat();val dy=sin(k).toFloat()
            val d=if(i%6==0)100.8f else 97.8f
            line(x+95*dx,y+95*dy,x+d*dx,y+d*dy,if(i%6==0)col("BED5EF") else col("6B98ABCB"),.88f)
        }
        for((j,t) in "北西南东".withIndex()){
            val a=PI*j/2
            middle(t.toString(),176-(100*cos(a)).toInt(),12,if(j==0)col("FFD590")else col("D8E7FF"),22,130+(100*sin(a)).toInt())
        }
    }

    fun stars(face:Face,m:Array<DoubleArray>)=with(face){
        val hip=catalog?:load(pad).also{catalog=it}
        val points=FloatArray(hip.size*2)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
        val sizes=floatArrayOf(.52f,.72f,1.04f,1.6f,1.65f,2.4f,2.4f)
        val colors=intArrayOf(col("9082B4E3"),col("C7AECBEA"),col("DEDBEEFF"),
            col("D8EDFF"),col("FFDCB9"),col("F0FBFF"),col("FFF0D5"))
        var start=0;var prev=-1;var end=0
        fun flush(){
            if(end==start)return
            paint.color=colors[prev];paint.strokeWidth=sizes[prev]
            g.drawPoints(points,start,end-start,paint);start=end
        }
        for(s in hip){
            val h=m[0][2]*s.a+m[1][2]*s.b+m[2][2]*s.c
            if(h<=0)continue
            val r=projection(h)
            val px=x+(r*(m[0][1]*s.a+m[1][1]*s.b+m[2][1]*s.c)).toFloat()
            val py=y-(r*(m[0][0]*s.a+m[1][0]*s.b+m[2][0]*s.c)).toFloat()
            if(s.bin!=prev){flush();prev=s.bin}
            if(s.bin>=5)glow(px,py,5f,if(s.bin==5)col("A388BBFF")else col("99FF9A68"))
            points[end++]=px;points[end++]=py
        }
        flush()
    }
}
