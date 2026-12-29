package dev.goldpulse

import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.*
import java.nio.ByteBuffer
import java.time.LocalDate
import kotlin.math.*

internal fun imageFrom(source:ImageDecoder.Source,maxSide:Int=1320):Bitmap=ImageDecoder.decodeBitmap(source){d,info,_->
    val w=info.size.width;val h=info.size.height
    require(w in 1..40000 && h in 1..40000)
    d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
    val k=min(1.0,maxSide.toDouble()/max(w,h))
    d.setTargetSize((w*k).roundToInt().coerceAtLeast(1),(h*k).roundToInt().coerceAtLeast(1))
}
internal fun Art.imageInside(bitmap:Bitmap,x:Int,y:Int,w:Int,h:Int,fill:Boolean=true,zoom:Float=1f,dx:Float=.5f,dy:Float=.5f) {
    val a=w.toFloat()/bitmap.width;val b=h.toFloat()/bitmap.height
    val s=(if(fill)max(a,b)else min(a,b))*zoom
    val left=x+(w-bitmap.width*s)*dx;val top=y+(h-bitmap.height*s)*dy
    g.drawBitmap(bitmap,null,RectF(left,top,left+bitmap.width*s,top+bitmap.height*s),Paint(Paint.FILTER_BITMAP_FLAG))
}
internal fun Art.postcard(x:Int,y:Int,w:Int,h:Int,style:Int=0) {
    g.save();g.translate(x.toFloat(),y.toFloat());g.scale(w/440f,h/211f)
    val a=style%3
    val sky=listOf("7CBAD5","354577","F29377")[a];val water=listOf("228E9D","344876","985174")[a]
    tint(0f,0f,440f,211f,0f,col(sky),col(if(a==1)"A27EB0" else "FFE2BD"))
    dot(321f,79f,42f,col("FFF1BD"))
    for(i in 0..3){
        line(34f+i*29,24f+i*9,87f+i*24,24f+i*9,col("50FFFFFF"),5f)
    }
    for(i in 0..1) {
        g.save();if(i==1){g.translate(440f,25f);g.scale(-.8f,.87f)}
        poly(col(if(i==0)"7589A0" else "4D687B"),0f,156f,0f,85f,52f,64f,92f,76f,144f,49f,207f,117f,261f,108f,326f,155f)
        poly(col("F2E4D4"),105f,69f,144f,49f,172f,79f,141f,63f,129f,74f,122f,68f)
        g.restore()
    }
    tint(0f,133f,440f,78f,0f,col(water),col("194663"))
    for(i in 0..46) {
        val u=(i*47)%440f;val v=136+i*27%72f
        line(u,v,u+4+i*17%44,v,col(if(abs(u-310)<40)"88FFE5B3" else "40CCEFF2"),1.5f)
    }
    poly(col("2A4657"),55f,171f,98f,149f,156f,141f,203f,163f,223f,172f)
    for(i in 0..17){
        val u=90+i*6.2f;val v=145+i*5%12f;val len=9+i*23%32f
        poly(col("1B3F50"),u-7,v+6,u,v-len,u+7,v+6)
    }
    rect(143f,116f,30f,34f,2f,col("F8CB8E"))
    poly(col("BA5042"),137f,117f,157f,101f,179f,117f)
    rect(150f,122f,9f,10f,1f,col("8D5448"));rect(161f,132f,7f,18f,1f,col("543955"))
    g.restore()
}
internal fun Pad.showPhoto(next:Int=d.n("photo")) {
    val files=d.strings("files")
    val i=if(files.isEmpty())0 else Math.floorMod(next,files.size)
    val chosen=files.getOrNull(i)
    imageJob?.cancel()
    if(i!=d.n("photo"))d.set("photo" to i)
    v.set("last" to System.currentTimeMillis(),"missing" to false)
    if(chosen==null || store.sandbox){photo=null;return}
    imageJob=scope.launch {
        val out=withContext(Dispatchers.IO) {
            runCatching {imageFrom(ImageDecoder.createSource(app.contentResolver,Uri.parse(chosen)))}.getOrNull()
        }
        photo=out;v.set("missing" to (out==null));wake.trySend(Unit)
    }
}
internal fun Pad.album(uri:String) {
    imageJob?.cancel();photo=null
    if(uri.isBlank() || store.sandbox)return
    imageJob=scope.launch {
        val out=withContext(Dispatchers.IO) {
            runCatching{
                MediaMetadataRetriever().use{r->
                    r.setDataSource(app,Uri.parse(uri))
                    val name=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    val artist=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    val duration=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull()?:0
                    val bitmap=r.embeddedPicture?.takeIf{it.size<8*1024*1024}?.let{
                        runCatching{imageFrom(ImageDecoder.createSource(ByteBuffer.wrap(it)),450)}.getOrNull()
                    }
                    bitmap to obj("title" to (name?:"").take(120),"artist" to (artist?:"").take(120),"length" to duration)
                }
            }.getOrNull()
        }
        if(out!=null) {
            photo=out.first
            val info=out.second
            v.set("len" to info.optInt("length"),"title" to info.optString("title"),"artist" to info.optString("artist"),"pos" to d.n("position"))
        }
    }
}
internal fun Face.photos() {
    val files=d.strings("files")
    val index=d.n("photo")
    val frame=d.n("frame")
    val locked=d.b("locked")
    val bmp=pad.photo
    val sample=pad.store.sandbox && v.b("sample")
    if(bmp==null && !sample)empty(when{files.isEmpty()->"把喜欢的照片放在这里";v.b("missing")->"照片不可用，请重新选择";else->"正在读取照片"},"仅访问你在系统选图器中选中的照片")
    else {
        val edge=when(frame){1->col("FAF5EA");2->col("4A3526");else->fade(ink,15)}
        val inset=if(frame==0)0 else 10
        box(20,62,440,219,edge,21)
        clip(20f+inset,62f+inset,440f-inset*2,219f-inset*2,if(inset==0)21f else 12f)
        if(bmp!=null)imageInside(bmp,20+inset,62+inset,440-inset*2,219-inset*2,!d.b("fit"))
        else postcard(20+inset,62+inset,440-inset*2,219-inset*2)
        g.restore()
        if(files.size>=2) {
            box(363,231,77,33,col("95222B34"))
            middle("${index+1} / ${files.size}",253,15,Color.WHITE,69,401)
        }
        action("下一张照片",21,63,438,215){if(files.size>1)pad.showPhoto(index+1)else d.toggle("fit")}
    }
    buttons("＋ 照片" to {
        if(files.size>=36)pad.toast("最多 36 张照片")else if(!pad.store.sandbox)pad.selectFile("image/*"){uri->
            val next=(files+uri.toString()).distinct()
            d.set("files" to next)
            pad.showPhoto(next.indexOf(uri.toString()))
        }
    },(if(locked)"已锁定" else "轮播中") to {d.toggle("locked");v.set("last" to System.currentTimeMillis())},
        "画框" to {d.cycle("frame",3)},"管理" to {
        pad.choose("照片管理",listOf("切换适应方式","轮播时间","上一张","下一张","移除当前照片")){i->
            when(i) {
                0->d.toggle("fit")
                1->{val x=listOf(10,20,30,60,180,600);pad.choose("间隔",x.map{"$it 秒"}){d.set("every" to x[it])}}
                2,3->pad.showPhoto(index+if(i==2)-1 else 1)
                else->if(files.isNotEmpty())pad.ask("从相框移除？","原照片仍保留在本地。","移除"){
                    val next=files.removed(index)
                    val uri=files[index]
                    d.set("files" to next)
                    runCatching{pad.app.contentResolver.releasePersistableUriPermission(Uri.parse(uri),android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}
                    pad.showPhoto(index)
                }
            }
        }
    })
}

private var metList:List<JSONObject>?=null
internal fun Pad.curated(day:LocalDate=LocalDate.now()):JSONObject {
    val list=metList?:JSONArray(app.assets.open("gallery.json").bufferedReader().use{it.readText()}).let{a->
        List(a.length()){a.getJSONObject(it)}.also {metList=it}
    }
    return list[Math.floorMod(day.toEpochDay().toInt()+v.n("offset"),list.size)]
}
internal fun Pad.artBitmap(art:JSONObject,size:Int=1450):Bitmap {
    val file="met/${art.getInt("id")}.jpg"
    return imageFrom(ImageDecoder.createSource(app.assets,file),size)
}
internal fun Pad.startGallery() {
    val art=curated()
    if(art.optInt("id")==v.sub("curated")?.optInt("id") && photo!=null)return
    imageJob?.cancel()
    imageJob=scope.launch {
        val bitmap=withContext(Dispatchers.IO){runCatching{artBitmap(art)}.getOrNull()}
        photo=bitmap
        v.set("curated" to art,"missing" to (bitmap==null))
    }
}
internal fun Face.gallery() {
    val art=v.sub("curated")?:pad.curated(today)
    val bmp=pad.photo
    val sample=pad.store.sandbox && v.b("sample")
    val zoom=v.b("zoom")
    if(bmp==null && !sample)empty(if(v.b("missing"))"加载失败" else "正在打开画作","The Met · 开放馆藏")
    else {
        val h=if(zoom)218 else 166
        clip(20f,62f,440f,h.toFloat(),18f)
        box(20,62,440,h,colors.tone("302E2A","131314"))
        if(bmp!=null)imageInside(bmp,20,62,440,h,zoom,if(zoom)1.35f else 1f,v.f("dx",.5).toFloat(),v.f("dy",.5).toFloat())
        else postcard(20,62,440,h,2)
        g.restore()
        if(!zoom){
            val label=if(sample)"浮岛 · 海湾" else art.optString("name")
            label(label,24,257,191,19,ink,660)
            label(if(sample)"预览插画" else art.optString("artist"),451,257,227,16,muted,550,right)
            middle("The Met  ·  公版馆藏    "+when{
                v.b("missing")->"读取失败"

                else->"点画面看局部"
            },279,14,muted)
            action("放大局部",20,63,440,h){v.set("zoom" to true,"dx" to .5,"dy" to .5)}
        }
    }
    fun turn(offset:Int){
        v.set("offset" to offset,"zoom" to false,"lastKey" to null)
        pad.startGallery()
    }
    buttons("今天" to {turn(0)},(if(zoom)"缩小" else "导览") to {
        if(zoom)v.set("zoom" to false)else pad.read(art.optString("name"),listOf(art.optString("artist"),art.optString("when"),art.optString("medium"),art.optString("note"),"The Metropolitan Museum of Art · CC0").filter{it.isNotEmpty()}.joinToString("\n"))
    },"馆藏页" to {pad.browse(art.optString("url"))},"下一幅" to {turn(v.n("offset")+1)})
}

// Pivot at (228,87), with the needle 20 units left and 108 below it before rotation.
internal fun armAngle(progress:Float)=-7f+26f*progress.coerceIn(0f,1f)
internal fun armProgress(x:Float,y:Float):Float {
    val a=atan2(228.0-x,max(1.0,y-87.0))-atan2(20.0,108.0)
    return ((Math.toDegrees(a)+7)/26).coerceIn(0.0,1.0).toFloat()
}
@Composable
internal fun MediaDrag(pad:Pad) {
    val zoom=pad.id==80
    val hue=pad.id==57
    val arm=pad.id==77
    val x=if(hue)183 else 20
    val y=if(hue)156 else 62
    val width=if(hue)207 else 440
    val height=if(hue)134 else 218
    Box(Modifier.offset(x.dp,y.dp).size(width.dp,height.dp).pointerInput(pad){
        awaitEachGesture {
            val first=awaitFirstDown(requireUnconsumed=false)
            val row=(first.position.y/size.height*3).toInt().coerceIn(0,2)
            val key=listOf("hue","sat","light")[row]
            val firstX=x+first.position.x*width/size.width
            val firstY=y+first.position.y*height/size.height
            val needle=arm && firstX<244f
            if(arm && (if(needle) firstX<105f || firstY !in 94f..241f else firstY !in 157f..271f))return@awaitEachGesture
            val old=pad.v.n("pos")
            var applied=false
            fun update(px:Float,py:Float,end:Boolean=false) {
                val a=(px/size.width).coerceIn(0f,1f)
                val b=(py/size.height).coerceIn(0f,1f)
                when{
                    zoom->pad.v.set("dx" to a.toDouble(),"dy" to b.toDouble())
                    hue->{
                        val value=(a*(if(row==0)359 else 100)).roundToInt()
                        if(end)pad.d.set(key to value) else pad.v.set(key to value)
                    }
                    arm->{
                        val f=if(needle)armProgress(x+a*width,y+b*height) else ((x+a*width-252)/192f).coerceIn(0f,1f)
                        if(end)pad.music.seek(f) else pad.v.set("pos" to (f*pad.v.n("len")).roundToInt())
                    }
                }
            }
            try {
                if(arm)pad.v.set("seeking" to true)
                update(first.position.x,first.position.y);first.consume()
                do {
                    val p=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                    update(p.position.x,p.position.y,!p.pressed)
                    applied=!p.pressed
                    p.consume()
                }while(p.pressed)
            }finally {
                if(hue)pad.v.set(key to null)
                if(arm){
                    pad.v.set("seeking" to false)
                    if(!applied)pad.v.set("pos" to old)
                }
            }
        }
    })
}
