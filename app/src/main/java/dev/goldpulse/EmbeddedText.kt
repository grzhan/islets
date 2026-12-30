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
    private fun id3(input:InputStream,head:ByteArray):String? {
        val version=head[3].toInt()
        if(version !in 2..4)return null
        val tail=input.chunk(6)
        if(tail[1].toInt() and 0xc0!=0)return null
        var left=be(tail,2,7)
        if(left !in 1..MAX)return null
        val size=if(version==2)6 else 10
        repeat(160){
            if(left<size)return null
            val bytes=input.chunk(size)
            if(bytes[0].toInt()==0)return null
            val tag=String(bytes,0,if(version==2)3 else 4,Charsets.US_ASCII)
            val count=if(version==2)be(bytes,3,8,3) else be(bytes,4,if(version==4)7 else 8)
            if(count !in 0..left-size)return null
            left-=size+count
            if(count in 6..SongText.LIMIT && tag in listOf("ULT","USLT","TXX","TXXX") && (size==6||bytes[9].toInt()==0)){
                text(input.chunk(count),if(tag.startsWith("U"))4 else 1)?.let{return it}
            }else input.pass(count)
        }
        return null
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
            else->null
        }
    }.getOrNull()
}
