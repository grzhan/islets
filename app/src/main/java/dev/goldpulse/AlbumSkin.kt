package dev.goldpulse

import android.content.Context
import android.graphics.*
import android.net.Uri
import java.net.InetAddress
import java.net.URL
import java.nio.ByteBuffer
import javax.net.ssl.HttpsURLConnection
import kotlin.math.*

// Keep the unaltered sleeve separate from the low-frequency lighting map.
// A tiny palette and bitmap are shared across all frames of the same track.
internal class AlbumSkin private constructor(
    val image:Bitmap?,val haze:Bitmap?,val first:Int,val second:Int,val accent:Int
) {
    companion object {
        val neutral by lazy{AlbumSkin(null,null,col("59779A"),col("786088"),col("6DA7CD"))}
        @Volatile private var sample:AlbumSkin?=null
        @Synchronized fun example(context:Context):AlbumSkin{
            sample?.let{return it}
            val image=imageFrom(ImageDecoder.createSource(context.resources,R.raw.album_summer),720)
            return make(image,null).also{sample=it}
        }
        fun make(bmp:Bitmap?,info:SongInfo?):AlbumSkin {
            if(bmp==null||bmp.isRecycled){
                val h=Math.floorMod((info?.artist.orEmpty()+info?.title.orEmpty()).hashCode(),360).toFloat()
                return AlbumSkin(null,null,Color.HSVToColor(floatArrayOf(h,.55f,.69f)),
                    Color.HSVToColor(floatArrayOf((h+62)%360,.53f,.57f)),
                    Color.HSVToColor(floatArrayOf(h,.64f,.91f)))
            }
            val size=36
            val tiny=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888)
            val l=(bmp.width-min(bmp.width,bmp.height))/2
            val t=(bmp.height-min(bmp.width,bmp.height))/2
            Canvas(tiny).apply{
                drawColor(Color.DKGRAY)
                drawBitmap(bmp,Rect(l,t,bmp.width-l,bmp.height-t),Rect(0,0,size,size),Paint(Paint.FILTER_BITMAP_FLAG))
            }
            val pixels=IntArray(size*size)
            tiny.getPixels(pixels,0,size,0,0,size,size)
            val score=FloatArray(24)
            val hsv=FloatArray(3)
            var best=0f
            var accent=0
            val tint=IntArray(24)
            val hues=FloatArray(24)
            var colorfulness=0f
            for(c in pixels){
                Color.colorToHSV(c,hsv)
                val idx=(hsv[0]/15).toInt().coerceIn(0,23)
                val salience=(.12f+hsv[1])*(.25f+hsv[2])*(1f-.48f*abs(hsv[2]-.78f))
                score[idx]+=salience*salience
                if(salience>hues[idx]){hues[idx]=salience;tint[idx]=c}
                colorfulness+=hsv[1]*hsv[2]
            }
            val winner=score.indices.maxByOrNull{score[it]}?:0
            val first=tint[winner]
            val contrast=score.indices.filter{min(abs(it-winner),24-abs(it-winner))>3}
                .maxByOrNull{score[it]}?:0
            for(i in score.indices){
                val weight=hues[i]*sqrt(score[i])
                if(weight>best){best=weight;accent=tint[i]}
            }
            if(colorfulness/pixels.size<.045f)accent=col("97ABBC")
            val second=if(score[contrast]>.022f*score[winner])tint[contrast] else blend(first,col("5E687F"),.57f)
            val aux=IntArray(pixels.size)
            // Three separable box passes approximate a Gaussian at 36×36.
            repeat(3){
                for(i in pixels.indices){
                    var r=0;var g=0;var b=0
                    for(k in -4..4){
                        val c=pixels[i/size*size+(i%size+k).coerceIn(0,size-1)]
                        r+=Color.red(c);g+=Color.green(c);b+=Color.blue(c)
                    }
                    aux[i]=Color.rgb(r/9,g/9,b/9)
                }
                for(i in pixels.indices){
                    var r=0;var g=0;var b=0
                    for(k in -4..4){
                        val c=aux[(i/size+k).coerceIn(0,size-1)*size+i%size]
                        r+=Color.red(c);g+=Color.green(c);b+=Color.blue(c)
                    }
                    pixels[i]=Color.rgb(r/9,g/9,b/9)
                }
            }
            tiny.setPixels(pixels,0,size,0,0,size,size)
            return AlbumSkin(bmp,tiny,first,second,accent)
        }

        private fun remote(uri:Uri):Bitmap?{
            if(!validHttps(uri.toString())||uri.port !in listOf(-1,443))return null
            val host=uri.host?:return null
            if(!host.contains('.')||host.endsWith(".local")||InetAddress.getAllByName(host).any{
                it.isAnyLocalAddress||it.isSiteLocalAddress||it.isLinkLocalAddress||it.isLoopbackAddress||it.isMulticastAddress
            })return null
            val c=URL(uri.toString()).openConnection() as HttpsURLConnection
            try{
                c.connectTimeout=3500;c.readTimeout=4500;c.useCaches=false;c.instanceFollowRedirects=false
                c.setRequestProperty("Accept","image/*")
                val limit=5*1024*1024
                if(c.responseCode!=200||c.contentLengthLong>limit||c.contentType?.startsWith("image/")!=true)return null
                val raw=c.inputStream.use{it.bounded(limit)}
                return imageFrom(ImageDecoder.createSource(ByteBuffer.wrap(raw)),720)
            }finally{c.disconnect()}
        }
        fun from(context:Context,input:SleeveInput,song:SongInfo):AlbumSkin {
            val direct=runCatching{
                val image=input.bitmap?.takeUnless{it.isRecycled}?:return@runCatching null
                val s=min(1f,780f/max(image.width,image.height))
                val safe=if(image.config==Bitmap.Config.HARDWARE){
                    if(image.width.toLong()*image.height>4096L*4096L)return@runCatching null
                    image.copy(Bitmap.Config.ARGB_8888,false)?:return@runCatching null
                }else image
                if(s==1f) safe else Bitmap.createScaledBitmap(safe,max(1,(image.width*s).roundToInt()),max(1,(image.height*s).roundToInt()),true)
            }.getOrNull()
            val redirected=if(direct!=null&&min(direct.width,direct.height)>=192)null else runCatching{
                val uri=input.uri?.let(Uri::parse)?:return@runCatching null
                when(uri.scheme){
                    "content","android.resource"->imageFrom(ImageDecoder.createSource(context.contentResolver,uri),720)
                    "https"->remote(uri)
                    else->null
                }
            }.getOrNull()
            val best=listOfNotNull(direct,redirected).maxByOrNull{min(it.width,it.height)}
            return runCatching{make(best,song)}.getOrElse{make(null,song)}
        }
    }
}
