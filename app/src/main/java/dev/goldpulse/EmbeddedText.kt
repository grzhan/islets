package dev.goldpulse

import java.io.InputStream
import java.nio.charset.StandardCharsets

// Only inspect the beginning of the audio document explicitly chosen for
// the local player. Skip pictures, audio payloads and unknown frames.
internal object EmbeddedText {
    private const val MAX=8*1024*1024
    private fun InputStream.chunk(n:Int):ByteArray {
        require(n in 0..SongText.LIMIT)
        val bytes=ByteArray(n)
        var at=0
        while(at<n){
            val got=read(bytes,at,n-at)
            require(got>0)
            at+=got
        }
        return bytes
    }
    private fun InputStream.pass(size:Int){
        require(size in 0..MAX)
        var left=size
        while(left>0){
            val n=skip(left.toLong()).toInt()
            if(n<=0){require(read()>=0);left--}else left-=n
        }
    }
    private fun be(b:ByteArray,start:Int,bits:Int,len:Int=4):Int{
        var result=0
        for(i in start until start+len){
            val v=b[i].toInt() and 255
            require(v<(1 shl bits))
            result=(result shl bits) or v
        }
        return result
    }
    private fun text(frame:ByteArray,from:Int):String?{
        if(frame.size<=from)return null
        val charset=when(frame[0].toInt()){
            0->StandardCharsets.ISO_8859_1
            1->Charsets.UTF_16
            2->Charsets.UTF_16BE
            3->Charsets.UTF_8
            else->return null
        }
        val step=if(frame[0].toInt() in 1..2)2 else 1
        var i=from
        while(i+step<=frame.size){
            if(frame[i].toInt()==0 && (step==1||frame[i+1].toInt()==0))break
            i+=step
        }
        if(from==1){
            val name=String(frame,from,i-from,charset).removePrefix("\ufeff")
            if(name.lowercase() !in listOf("lyrics","unsyncedlyrics","syncedlyrics","lrc"))return null
        }
        i+=step
        if(i>=frame.size)return null
        val actual=if(frame[0].toInt()==1&&frame[from].toInt()==-1&&frame[i].toInt()!=-1)Charsets.UTF_16LE else charset
        return String(frame,i,frame.size-i,actual).trim('\u0000','\ufeff',' ','\n').takeIf{it.isNotBlank()}
    }
    // ID3v2 SYLT / SLT. Only millisecond timing is unambiguous without
    // decoding MPEG audio frames. Preserve exact syllable boundaries in LRC.
    private fun synchronizedText(frame:ByteArray):String?{
        if(frame.size<13||frame[4].toInt()!=2||frame[5].toInt()!=1)return null
        var charset=when(frame[0].toInt()){
            0->Charsets.ISO_8859_1
            1->Charsets.UTF_16
            2->Charsets.UTF_16BE
            3->Charsets.UTF_8
            else->return null
        }
        val step=if(frame[0].toInt() in 1..2)2 else 1
        var cursor=6
        fun readString():String{
            val start=cursor
            while(cursor+step<=frame.size){
                if(frame[cursor].toInt()==0&&(step==1||frame[cursor+1].toInt()==0)){
                    if(frame[0].toInt()==1&&cursor-start>=2){
                        if(frame[start].toInt()==-1&&frame[start+1].toInt()==-2)charset=Charsets.UTF_16LE
                        if(frame[start].toInt()==-2&&frame[start+1].toInt()==-1)charset=Charsets.UTF_16BE
                    }
                    val text=String(frame,start,cursor-start,charset)
                    cursor+=step
                    return text.removePrefix("\ufeff")
                }
                cursor+=step
            }
            throw IllegalArgumentException("ID3 string terminator")
        }
        readString()
        val result=StringBuilder()
        var prev= -1
        var newLine=true
        var column=0
        var parts=0
        while(cursor<frame.size){
            val part=readString()
            val ms=be(frame,cursor,8)
            if(ms<0||ms<prev||ms>=60_000_000||++parts>12000)return null
            cursor+=4
            val label=part.trim('\n','\r').replace('\n',' ').replace('\r',' ')
            if(label.isNotEmpty()){
                val stamp=(ms/60000).toString()+":"+(ms/1000%60).toString().padStart(2,'0')+"."+(ms%1000).toString().padStart(3,'0')
                if(newLine||part.firstOrNull()=='\n'||part.firstOrNull()=='\r'||column>=64||ms-prev>=2100){
                    if(result.isNotEmpty())result.append('\n')
                    result.append('[').append(stamp).append(']')
                    column=0
                }
                result.append('<').append(stamp).append('>').append(label)
                column+=label.length
                if(result.length>SongText.LIMIT)return null
            }
            newLine=part.endsWith('\n')||part.endsWith('\r')
            prev=ms
        }
        return result.toString().takeIf{it.isNotEmpty()}
    }

    // Only follow the iTunes metadata path. Unknown boxes and audio bytes
    // are skipped within an 8 MiB budget. No arbitrary recursive descent.
    private fun mp4(input:InputStream,head:ByteArray):String?{
        val size=be(head,0,8)
        if(size !in 12..4096||String(input.chunk(4),Charsets.US_ASCII)!="ftyp")return null
        input.pass(size-8)
        val allowed=listOf("moov","udta","meta","ilst","©lyr","data")
        var boxes=0
        fun readBoxes(budget:Int,level:Int):String?{
            var left=budget
            while(left>=8&&++boxes<2048){
                val header=input.chunk(8)
                val atom=String(header,4,4,Charsets.ISO_8859_1)
                val length=be(header,0,8)
                require(length in 8..left)
                val body=length-8
                if(atom==allowed[level]){
                    when(atom){
                        "data"->{
                            require(body in 9..SongText.LIMIT+8)
                            val kind=be(input.chunk(8),0,8)
                            val bytes=input.chunk(body-8)
                            val text=when(kind){
                                1->bytes.decodeToString(throwOnInvalidSequence=true)
                                2->String(bytes,Charsets.UTF_16)
                                else->return null
                            }
                            return text.trim(' ','\u0000','\ufeff').takeIf{it.isNotBlank()}
                        }
                        "meta"->{
                            require(body>=4)
                            input.pass(4)
                            return readBoxes(body-4,level+1)
                        }
                        else->return readBoxes(body,level+1)
                    }
                }
                input.pass(body)
                left-=length
            }
            return null
        }
        return readBoxes(MAX-size,0)
    }
    private fun id3(input:InputStream,head:ByteArray):String? {
        val version=head[3].toInt()
        if(version !in 2..4)return null
        val tail=input.chunk(6)
        if(tail[1].toInt() and 0xc0!=0)return null
        var left=be(tail,2,7)
        if(left !in 1..MAX)return null
        val size=if(version==2)6 else 10
        var fallback:String?=null
        repeat(160){
            if(left<size)return fallback
            val bytes=input.chunk(size)
            if(bytes[0].toInt()==0)return fallback
            val tag=String(bytes,0,if(version==2)3 else 4,Charsets.US_ASCII)
            val count=if(version==2)be(bytes,3,8,3) else be(bytes,4,if(version==4)7 else 8)
            if(count !in 0..left-size)return fallback
            left-=size+count
            if(count in 6..SongText.LIMIT && tag in listOf("ULT","USLT","TXX","TXXX","SLT","SYLT") && (size==6||bytes[9].toInt()==0)){
                val frame=input.chunk(count)
                if(tag.startsWith("S")){
                    runCatching{synchronizedText(frame)}.getOrNull()?.let{return it}
                }else if(fallback==null){
                    val value=text(frame,if(tag.startsWith("U"))4 else 1)
                    if(value!=null&&SongText.parse(value)?.timed==true)return value
                    fallback=value
                }
            }else input.pass(count)
        }
        return fallback
    }
    private fun flac(input:InputStream):String?{
        var budget=MAX
        repeat(40){
            val block=input.chunk(4)
            val count=be(block,1,8,3)
            budget-=count+4
            if(budget<0)return null
            if(block[0].toInt() and 127==4 && count<=SongText.LIMIT){
                val buf=java.nio.ByteBuffer.wrap(input.chunk(count)).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                val vendor=buf.int
                require(vendor in 0..buf.remaining())
                buf.position(buf.position()+vendor)
                repeat(buf.int.coerceIn(0,1024)){
                    val n=buf.int
                    require(n in 0..buf.remaining())
                    val entry=ByteArray(n).also{buf.get(it)}.decodeToString()
                    if(entry.substringBefore('=').lowercase() in listOf("lyrics","unsyncedlyrics","syncedlyrics","lrc"))
                        return entry.substringAfter('=',"").trim().takeIf{it.isNotBlank()}
                }
                return null
            }
            if(block[0].toInt()<0)return null
            input.pass(count)
        }
        return null
    }
    fun read(input:InputStream):String?=runCatching{
        val head=input.chunk(4)
        when{
            String(head,0,3,Charsets.US_ASCII)=="ID3"->id3(input,head)
            String(head,Charsets.US_ASCII)=="fLaC"->flac(input)
            else->mp4(input,head)
        }
    }.getOrNull()
}
