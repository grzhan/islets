package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EmbeddedTextTest {
    private fun integer(n:Int)=ByteBuffer.allocate(4).putInt(n).array()
    private fun sync(n:Int)=ByteArray(4){((n ushr (7*(3-it))) and 127).toByte()}
    private fun ascii(s:String)=s.toByteArray(Charsets.US_ASCII)
    @Test fun id3V23AndV24WithLeadingArt(){
        val lyric="[00:01.01]灯塔与落日"
        for(v in 3..4){
            val text=byteArrayOf(3)+ascii("zho")+byteArrayOf(0)+lyric.toByteArray()
            val pic=ByteArray(240){it.toByte()}
            val tag=ascii("APIC")+(if(v==3)integer(pic.size)else sync(pic.size))+ByteArray(2)+pic+
                ascii("USLT")+integer(text.size)+ByteArray(2)+text
            val file=ascii("ID3")+byteArrayOf(v.toByte(),0,0)+sync(tag.size)+tag
            assertEquals(lyric,EmbeddedText.read(file.inputStream()))
            assertNull(EmbeddedText.read(file.copyOf(file.size-1).inputStream()))
        }
    }
    @Test fun flacCommentsSkipWrongKeys(){
        fun little(n:Int)=ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(n).array()
        fun field(s:String)=little(s.toByteArray().size)+s.toByteArray()
        val body=little(0)+little(2)+field("ARTIST=浮岛")+field("LyRiCs=海平面")
        val file=ascii("fLaC")+byteArrayOf(0,0,0,34)+ByteArray(34)+byteArrayOf(-124,0,0,body.size.toByte())+body
        assertEquals("海平面",EmbeddedText.read(file.inputStream()))
    }
    @Test fun invalidAndHugeHeadersCannotAllocateUnboundedMemory(){
        for(head in listOf(ascii("RIFF"),ascii("ID3")+byteArrayOf(4,0,0)+sync(99_999_999),
            ascii("fLaC")+byteArrayOf(4,127,127,127),ByteArray(0),ascii("ID3")+byteArrayOf(3,0,0)+ByteArray(4){-1})){
            assertNull(EmbeddedText.read(head.inputStream()))
        }
    }
}
