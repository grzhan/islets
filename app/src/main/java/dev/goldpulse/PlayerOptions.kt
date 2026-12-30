package dev.goldpulse

import android.graphics.Color
import kotlin.math.*

private fun PlayerPanel.back(caption:String,text:String,go:()->Unit)=with(face){
    dot(40f,35f,20f,subtle)
    arrow(39f,35f,-1,fg)
    action("返回",12,6,57,56,go)
    label(caption,75,33,300,20,fg,700)
    label(text,75,54,365,14,sub,520)
}
internal fun PlayerPanel.pill(text:String,x:Int,y:Int,w:Int,on:Boolean=false,h:Int=43,tap:()->Unit)=with(face){
    box(x,y,w,h,if(on)fg else subtle,h/2)
    middle(text,y+h/2+6,16,if(on){if(dark)col("202126") else Color.WHITE}else fg,w-14,x+w/2,605)
    action(text,x,y,w,h,tap)
}
internal fun PlayerPanel.musicSettings()=with(face){
    back("播放器设置",words.choice?.let{it.source+"  ·  "+it.label}?:"歌词与外观"){deck.settings=false}
    val styles=listOf("封套","唱机","大图")
    for(i in styles.indices){
        pill(styles[i],21+i*148,70,142,i==deck.look.ordinal){deck.setLook(PlayerLook.entries[i])}
    }
    val on=words.automatic
    label("自动补全歌词",27,144,305,18,fg,640)
    label(if(on)"缺失时查询网易云音乐和 LRCLIB" else "仅读取已有歌词和导入文件",27,166,346,14,sub,510)
    val x=385
    box(x,128,65,35,if(on)accent else fade(fg,55),18)
    dot(x+(if(on)47f else 18f),145.5f,13.1f,if(on&&dark)col("1C1D21")else Color.WHITE)
    action(if(on)"关闭自动补全" else "开启自动补全",21,118,438,56){words.toggle()}
    if(!deck.loaded){
        label("自动补全会发送哪些信息？",27,216,416,17,fg,625)
        label("仅查询歌名、歌手等曲目信息，不上传音频。",27,243,425,15,sub,510)
        label("两款播放器共用开关，导入歌词可离线使用。",27,266,425,15,sub,510)
        pill("完成",21,297,438,true){deck.settings=false}
        return@with
    }
    pill("换版本",21,182,142){words.alternate()}
    if(words.choice?.source=="已导入")pill("移除导入",169,182,142){words.removeFile()}
    else pill("导入歌词",169,182,142){words.importFile()}
    pill(if(words.bilingual)"译文 · 开" else "译文 · 关",317,182,142,words.bilingual){words.translation()}
    val delta=words.adjustment
    label("歌词时间",26,260,158,17,fg,630)
    label(when{delta<0->"延后";delta>0->"提前";else->"原始时间"}+
        if(delta==0)"" else " "+fmt(abs(delta)/1000.0,1)+" 秒",26,280,158,14,sub,545)
    pill("提前 0.5",165,238,101){words.shift(500)}
    pill("延后 0.5",272,238,101){words.shift(-500)}
    pill("重置",379,238,80){words.shift(0)}
    if(deck.remote){
        pill("打开应用",21,297,142){deck.bridge.openApp()}
        pill("切换来源",169,297,142){deck.bridge.sources()}
    }else{
        pill("选择音乐",21,297,142){deck.choose()}
        pill("从头播放",169,297,142){deck.command(MediaKey.Previous);deck.settings=false}
    }
    pill("查看歌词",317,297,142,true){deck.settings=false;deck.lyrics(true)}
}
internal fun PlayerPanel.versionPanel()=with(face){
    val list=deck.versions
    val count=(list.size+3)/4
    val page=deck.sheet.coerceIn(0,count-1)
    val pages=if(count>1)"  ·  "+(page+1)+" / "+count else ""
    back("选择歌词版本","核对歌手、专辑和时长  ·  当前 "+duration(whole)+pages){deck.select(-1)}
    for(j in 0..3){
        val index=page*4+j
        val item=list.getOrNull(index)?:break
        val y=70+j*54
        val hit=words.choice?.let{it.source==item.source&&it.remoteId==item.remoteId}==true
        box(20,y,440,50,if(hit)fade(accent,38)else subtle,15)
        label(item.song.title+"  ·  "+item.song.artist,32,y+21,310,16,fg,630)
        label(item.source+"  /  "+item.song.album,32,y+41,316,14,sub)
        label(duration(item.song.duration),446,y+21,92,15,fg,610,right)
        label(item.label,446,y+41,88,14,accent,590,right)
        action("选择版本 "+(index+1),20,y,440,50){deck.select(index)}
    }
    if(count>1){
        pill("上一页",20,297,122){deck.sheet=(page+count-1)%count}
        if(words.hasPreferred)pill("恢复自动",149,297,182){words.restoreAutomatic()}
        else middle("${page+1} / $count",325,17,fg,159)
        pill("下一页",338,297,122){deck.sheet=(page+1)%count}
    }else if(words.hasPreferred){
        pill("恢复自动",20,297,216){words.restoreAutomatic()}
        pill("取消",244,297,216){deck.select(-1)}
    }else pill("取消",20,297,440){deck.select(-1)}
}

internal fun PlayerPanel.trackPanel()=with(face){
    val source=deck.source
    val time=if(whole>0)"   ·   "+duration(whole) else ""
    back("歌曲信息",source+time){deck.details=false}
    controls.jacket(29f,77f,148f,-2.6f)
    val name=splitSongLine(title,258f,23f,710,3,17f)
    val credits=splitSongLine(artist,256f,17.5f,552,2,15f)
    val top=150f-(name.height+credits.height+14f)*.5f
    for((j,row)in name.rows.withIndex()){
        fitText(row.label,198f,top+name.size*.85f+name.step*j,258f,name.size,fg,710)
    }
    val y=top+name.height+14f+credits.size*.85f
    for((j,row)in credits.rows.withIndex()){
        fitText(row.label,199f,y+credits.step*j,256f,credits.size,sub,552)
    }
    val album=song?.album.orEmpty().ifBlank{"暂无专辑信息"}
    label("专辑",27,256,55,15,sub,540)
    label(album,86,256,370,16,fg,604)
    label("歌词",27,281,55,15,sub,540)
    label(words.choice?.let{it.source+"  ·  "+it.label}?:if(words.state==WordsState.Loading)"正在查找" else "暂无歌词",
        86,281,370,16,fg,604)
    pill(if(deck.remote)"打开应用" else "选择音乐",21,299,142){
        if(deck.remote)deck.bridge.openApp()else deck.choose()
    }
    pill("查看歌词",169,299,142){deck.details=false;deck.lyrics(true)}
    pill("返回播放",317,299,142,true){deck.details=false}
}
