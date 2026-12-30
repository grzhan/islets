package dev.goldpulse

import android.graphics.*
import kotlin.math.*

internal fun Face.musicCard()=PlayerPanel(this).draw()

internal class PlayerPanel(val face:Face){
    val deck=face.pad.deck
    val words=deck.words
    val skin=deck.skin?:AlbumSkin.neutral
    val poster=deck.look==PlayerLook.Poster&&deck.loaded&&!deck.inLyrics&&!deck.inSettings&&deck.versions.isEmpty()
    val dark=face.colors.dark||poster
    val fg=if(dark)col("FAF9F9")else col("1B1A20")
    val sub=fade(fg,if(dark)197 else 190)
    val low=fade(fg,if(dark)155 else 154)
    val subtle=fade(fg,if(dark)24 else 18)
    val accent=brand(skin.accent,dark)
    val controls=Turntable(face,skin,fg)
    val pos=deck.position()
    val whole=deck.length
    val progress=if(whole<=0)0f else (pos.toDouble()/whole).toFloat().coerceIn(0f,1f)
    val song=deck.song
    val title=song?.title.orEmpty().ifBlank{if(deck.remote)"正在播放" else face.d.s("name","本地音乐")}
    val artist=song?.artist.orEmpty().ifBlank{deck.source}
    private fun brand(color:Int,onDark:Boolean):Int{
        val hsv=FloatArray(3)
        Color.colorToHSV(color,hsv)
        if(hsv[1]<.1f){hsv[0]=211f;hsv[1]=.24f}
        hsv[1]=hsv[1].coerceIn(.38f,.84f)
        hsv[2]=if(onDark)1f else .59f
        val c=Color.HSVToColor(hsv)
        return if(onDark)blend(c,Color.WHITE,if(Color.green(c)<148).50f else .25f)
            else blend(c,col("151323"),if(Color.green(c)>110).36f else .21f)
    }

    private fun tone(color:Int):Int {
        val y=(.213f*Color.red(color)+.715f*Color.green(color)+.072f*Color.blue(color))/255f
        return when{
            dark && y>.355f->blend(color,col("111522"),(y-.355f)/(y-.082f))
            !dark && y<.405f->blend(color,col("F3F4F8"),(.405f-y)/(.956f-y))
            else->color
        }
    }
    private fun backdrop()=with(face){
        val primary=tone(skin.first);val secondary=tone(skin.second)
        val a=if(dark)col("1F2026")else col("F7F6F7")
        val b=if(dark)col("101217")else col("DEDFE5")
        base(blend(a,primary,if(dark).13f else .088f),blend(b,secondary,if(dark).161f else .08f))
        skin.haze?.let{src->
            g.drawBitmap(src,null,RectF(-70f,-65f,515f,452f),Paint(Paint.FILTER_BITMAP_FLAG).apply{alpha=if(dark)26 else 32})
        }
        val flow=sin((pos%24000)*PI/12000).toFloat()
        glow(72f+19f*flow,141f+16f*flow,286f,fade(primary,if(dark)156 else 92))
        glow(46f-34f*flow,329f,280f,fade(secondary,if(dark)87 else 65))
        glow(426f,29f,298f,if(dark)0x2513161a else 0x99ffffff.toInt())
        glow(382f,303f,224f,if(dark)0x5a101018 else 0x429b9fb2)
        if(poster){
            val cover=skin.image
            if(cover!=null){
                val size=min(cover.width,cover.height)
                val half=(cover.width-size)/2
                val y=(cover.height-size)/2+(size*.087f).roundToInt()
                g.drawBitmap(cover,Rect(half,y,half+size,y+size*3/4),RectF(0f,0f,480f,360f),Paint(Paint.FILTER_BITMAP_FLAG))
            }else controls.image(0f,-60f,480f,0f)
            satin(0f,0f,480f,360f,0f,0f,0f,0f,359f,
                intArrayOf(col("AE060711"),col("16060711"),col("51060711"),col("C2080912"),col("F10A0A10")),
                floatArrayOf(0f,.238f,.374f,.678f,1f))
            glow(21f,199f,249f,col("96070810"))
        }
        satin(.6f,.6f,478.8f,358.8f,33.3f,0f,0f,82f,360f,
            intArrayOf(if(dark)0x44ffffff else 0x79ffffff,0x1bffffff,0x11111820),stroke=1.35f)
    }
    private fun source()=with(face){
        if(deck.inLyrics&&song!=null){
            controls.image(22f,10f,43f,9f)
            label(title,76,28,218,18,fg,710)
            label(artist,76,48,218,14,sub,520)
            action("返回封面",12,4,282,53){deck.lyrics(false)}
        }else{
            val name=deck.source
            val maxWidth=194
            val word=Paint().apply{typeface=Typeface.create(Typeface.SANS_SERIF,620,false);textSize=16f}
            val length=min(maxWidth,ceil(word.measureText(name)).toInt())
            val c=if(poster)fg else accent
            if(deck.remote){
                for(i in 0..4){
                    val f=when{
                        !deck.running->when(i){0,4->4f;1->10f;2->17f;else->8f}
                        else->5f+abs(sin(pos*.0047+i*.77)*cos(i*1.03+pos*.0021)).toFloat()*17f
                    }
                    rect(25f+i*4.52f,33f-f*.5f,2.84f,f,1.42f,c)
                }
            }else glyph(24,35f,33f,21f,c)
            label(name,56,39,maxWidth,16,fg,630)
            if(deck.granted){
                val x=length+68f
                line(x-3.6f,32f,x,35.6f,sub,1.72f)
                line(x,35.6f,x+3.6f,32f,sub,1.72f)
                action(if(deck.remote)"选择播放来源" else "选音乐",11,5,length+82,51){
                    if(deck.remote)deck.bridge.sources()else deck.choose()
                }
            }
        }
        if(song!=null){
            val x=321f;val y=33f
            if(deck.inLyrics){
                // Inline lyrics settings keep the timeline and transport available.
                text("Aa",x,y+6f,18f,fg,630,center)
                action("歌词字号",297,7,49,52){words.textSize()}
            }else{
                when(deck.look){
                    PlayerLook.Sleeve->{
                        dot(x,y,10.3f,fg,1.9f)
                        dot(x,y,3.45f,fg,1.71f)
                        arc(x,y,7f,211f,42f,fg,1.48f);arc(x,y,7f,31f,42f,fg,1.48f)
                    }
                    PlayerLook.Vinyl->{
                        rect(x-10f,y-9f,20f,18f,4.4f,fg,1.84f)
                        dot(x+4.5f,y-3.42f,1.85f,fg)
                        line(x-9f,y+4f,x-3f,y-2f,fg,1.8f)
                        line(x-3f,y-2f,x+6.76f,y+7.76f,fg,1.8f)
                    }
                    PlayerLook.Poster->{
                        rect(x-10f,y-10f,16f,17f,3.4f,fg,1.94f)
                        arc(x+3f,y+2f,9f,-49f,129f,fg,1.81f)
                    }
                }
                action("切换外观",295,7,52,52){deck.setLook(PlayerLook.entries[(deck.look.ordinal+1)%3])}
            }
        }else{
            for(i in -1..1)dot(321f+9f*i,33f,2.45f,sub)
            action("播放器设置",295,7,52,52){deck.settings=true}
        }
        val favorite=item.key in pad.store.favorites
        star(382f,33f,11.5f,favorite,if(favorite)col("F6A431")else sub)
        hit("star",if(favorite)"取消收藏" else "收藏",356,6,52,52)
        grid(444,33,poster)
    }

    fun draw()=with(face){
        backdrop()
        when{
            deck.versions.isNotEmpty()->versionPanel()
            deck.inSettings->musicSettings()
            else->{
                source()
                when{
                    !deck.granted || song==null->waiting()
                    else->{
                        when{
                            deck.inLyrics->verses()
                            poster->fullArt()
                            else->album()
                        }
                        timeline()
                        transport()
                    }
                }
            }
        }
    }

    private fun waiting()=with(face){
        val allow=deck.granted
        val caption=when{
            !allow->"连接音乐应用"
            deck.remote->"等待播放"
            else->"为唱机选一首歌"
        }
        val line1=when{
            !allow->"允许通知访问后，浮岛可跟随"
            deck.remote->"在音乐应用播放一首歌，"
            else->"支持本地音频、内嵌封面"
        }
        val line2=when{
            !allow->"正在播放的音乐和专辑封面"
            deck.remote->"封面和歌词会出现在这里"
            else->"和同步歌词"
        }
        controls.player(0f,0f)
        label(caption,241,116,220,23,fg,730)
        label(line1,242,154,221,16,sub,500)
        label(line2,242,179,221,16,sub,500)
        box(25,273,430,58,fg,29)
        val action=when{
            !allow->"打开通知访问设置"
            deck.remote->"重新检测"
            else->"选取音乐"
        }
        middle(action,309,18,if(dark)col("1C1D22")else Color.WHITE,367)
        action(action,25,273,430,58){deck.startAction()}
    }
    private fun album()=with(face){
        val vinyl=deck.look==PlayerLook.Vinyl
        val angle=pos%4000L*.09f
        if(vinyl)controls.player(angle,progress) else controls.sleeve(angle)
        action("查看大封面",18,60,209,174){deck.setLook(PlayerLook.Poster)}
        val x=244;val w=214
        val name=title
        val titlePaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.create(Typeface.SANS_SERIF,710,false);textSize=25f}
        val split=titlePaint.measureText(name)>w*1.15f
        val names=if(split)deck.displayName(name)else null
        if(names!=null&&names.rows.size>1){
            fitText(names.rows[0].label,x.toFloat(),91f,w.toFloat(),names.size,fg,715)
            fitText(names.rows[1].label,x.toFloat(),117f,w.toFloat(),names.size,fg,715)
        }else label(name,x,110,w,26,fg,720)
        label(artist,x+1,if(names==null)139 else 143,w,18,sub,560)
        action("查看歌曲信息",234,67,232,84){details()}
        val book=words.page
        val current=book?.indexAt(pos+words.adjustment)?:-1
        val verse=book?.lines?.getOrNull(current)
        val playingText=verse?.text?.takeIf{it.isNotBlank()}
        val peek=if(book!=null&&!book.timed)book.lines.firstOrNull()?.text else null
        val caption=when{
            deck.pending->"正在缓冲"
            playingText!=null->playingText
            peek!=null->peek
            book!=null&&current<0->"前奏"
            book!=null&&current==book.lines.lastIndex->"尾奏"
            book!=null->"间奏"
            else->song?.album?.takeIf{it.isNotBlank()}?:if(deck.running)"正在播放" else "已暂停"
        }
        val alt=if(words.bilingual)verse?.other.orEmpty() else ""
        val content=deck.displayCaption(caption)
        val two=alt.isNotEmpty()&&content.rows.size<2
        val hue=if(playingText!=null)fg else sub
        rect(x+2f,161f,24f,3.1f,1.55f,accent)
        val y=if(two||content.rows.size>1)190 else 202
        fitText(content.rows.firstOrNull()?.label.orEmpty(),x+1f,y.toFloat(),w-3f,content.size,hue,625)
        if(two)label(alt,x+1,216,w-3,16,sub,540)
        else if(content.rows.size>1)fitText(content.rows[1].label,x+1f,215f,w-3f,content.size,hue,625)
        action("进入歌词",234,152,232,79){deck.lyrics(true)}
    }
    private fun fullArt()=with(face){
        label(title,25,177,430,30,fg,730)
        val suffix=song?.album?.takeIf{it.isNotEmpty()&&it!=title}?.let{"   ·   $it"}.orEmpty()
        label(artist+suffix,27,208,425,18,sub,530)
        action("返回唱片",14,59,452,169){
            deck.setLook(if(deck.remote)PlayerLook.Sleeve else PlayerLook.Vinyl)
        }
    }
    private fun details()=with(face){
        val lines=listOfNotNull(artist,song?.album?.ifBlank{null},deck.source,
            words.choice?.let{it.source+" · "+it.label})
        pad.ask(title,lines.distinct().joinToString("\n"),if(deck.remote)"打开应用" else "选音乐"){
            if(deck.remote)deck.bridge.openApp()else deck.choose()
        }
    }
    private fun timeline()=with(face){
        val left=25f;val y=245f;val span=430f
        val seeking=deck.scrubbing!=null
        val thick=if(seeking)8.5f else 5.2f
        val x=left+span*progress
        val handle=if(seeking)10.7f else 6.53f
        val base=if(poster)Color.WHITE else accent
        if(whole>0){
            rect(left,y-thick/2,span,thick,thick/2,fade(fg,if(poster)66 else 38))
            if(x>left)rect(left,y-thick/2,max(thick,x-left),thick,thick*.5f,if(poster)fg else base)
            if(deck.canSeek){
                dot(x,y+1.2f,handle+1f,0x2812141a)
                dot(x,y,handle,if(poster)fg else base)
                dot(x,y,handle*.56f,Color.WHITE)
            }
        }else{
            rect(left,y-2.4f,span,4.8f,2.4f,fade(fg,45))
        }
        val c=if(seeking)fg else sub
        label(duration(pos),25,268,113,14,c,590)
        label(if(whole>0)duration(whole)else "直播",455,268,113,14,c,590,right)
        if(seeking)middle("松手跳转",268,14,sub,166)
    }
    private fun skip(x:Float,y:Float,dir:Int,c:Int,back:Boolean)=with(face){
        g.save();g.translate(x,y);g.scale(dir.toFloat(),1f)
        if(!deck.remote&&!back){
            rect(-12f,-9f,24f,19f,3.1f,c,2.1f)
            line(-10f,-11.6f,-3f,-11.6f,c,2f)
            line(-5f,0f,5f,0f,c,2f);line(0f,-5f,0f,5f,c,2f)
        }else{
            val p=Path().apply{
                moveTo(-8.3f,-10.6f);quadTo(-11f,-12f,-11f,-8.8f)
                lineTo(-11f,8.8f);quadTo(-11f,12f,-8.3f,10.6f)
                lineTo(7.4f,1.6f);quadTo(9.7f,0f,7.4f,-1.6f);close()
            }
            g.drawPath(p,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=c})
            rect(8.32f,-11.4f,3.88f,22.8f,1.9f,c)
        }
        g.restore()
    }
    private fun transport()=with(face){
        val mid=310f
        fun ok(key:MediaKey)=!deck.remote||deck.bridge.supports(key)
        val available=ok(MediaKey.Toggle)
        for((k,x)in listOf(MediaKey.Previous to 145,MediaKey.Next to 335)){
            val back=k==MediaKey.Previous
            val enabled=ok(k)
            skip(x.toFloat(),mid,if(back)-1 else 1,if(enabled)fg else fade(fg,69),back)
            if(enabled)action(if(deck.remote){if(back)"上一首" else "下一首"}else if(back)"从头" else "选音乐",
                x-31,281,62,58){deck.command(k)}
        }
        controls.key(240f,mid,dark,available)
        val c=if(!available)fade(fg,100) else if(dark)col("16181C")else col("F9F9F9")
        if(deck.pending){
            arc(240f,mid,12.4f,(now%1250)*.288f,268f,c,3f)
        }else if(deck.running){
            for(x in listOf(229.9f,243.2f))rect(x,mid-11.5f,6.9f,23f,2.21f,c)
        }else{
            val p=Path().apply{
                moveTo(231.6f,mid-10.3f);quadTo(231.6f,mid-14.1f,235.2f,mid-12f)
                lineTo(252.6f,mid-1.93f);quadTo(255.87f,mid,252.6f,mid+1.93f)
                lineTo(235.2f,mid+12f);quadTo(231.6f,mid+14.1f,231.6f,mid+10.3f);close()
            }
            g.drawPath(p,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=c})
        }
        if(available)action(if(deck.running)"暂停" else if(deck.pending)"取消" else "播放",201,276,78,72){deck.command(MediaKey.Toggle)}
        val active=deck.inLyrics
        val tone=if(active)accent else if(poster)fg else sub
        if(active)dot(49f,mid,22f,fade(tone,34))
        rect(37.6f,mid-10f,23f,18.9f,4.3f,tone,1.85f)
        line(43f,mid-3.61f,55f,mid-3.61f,tone,1.94f)
        line(43f,mid+2.1f,51f,mid+2.1f,tone,1.94f)
        line(45.4f,mid+9f,41.1f,mid+12.65f,tone,1.96f)
        if(words.page?.timed==true&&!active){
            dot(61f,mid-9f,5f,if(dark)col("21232A") else col("E5E5E8"))
            dot(61f,mid-9f,3.75f,if(poster)col("89EACE") else accent)
        }
        action(if(active)"收起歌词" else "歌词",19,281,60,58){deck.lyrics()}
        for(i in -1..1)dot(431f+9f*i,mid,2.45f,if(poster)fg else sub)
        action("播放器设置",400,281,62,58){deck.settings=true}
    }
}
