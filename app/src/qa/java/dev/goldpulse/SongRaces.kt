package dev.goldpulse

import java.io.File
import kotlinx.coroutines.*

// An uncooperative HTTP read can finish long after the callback's Job is
// cancelled. Keep this adversarial ordering reproducible with no network.
internal suspend fun songRaces(app:IsletsApp,folder:File){
    check(app.packageName=="dev.goldpulse.qa")
    val report=File(folder,"races.txt")
    val pad=Pad(app.workshop,spec(26))
    val gate=CompletableDeferred<Unit>()
    val started=CompletableDeferred<Unit>()
    val ended=CompletableDeferred<Unit>()
    var requests=0
    val first=SongInfo("A","Test","Test",146000)
    val next=first.copy(title="B")
    val retry=first.copy(title="C")
    val work=object:SongCatalog{
        override fun clear(){}
        override suspend fun retrieve(edition:WordEdition)=edition
        override suspend fun lookup(info:SongInfo,full:Boolean,refresh:Boolean):SearchPages{
            requests++
            if(info==first)withContext(NonCancellable){
                started.complete(Unit)
                gate.await()
                ended.complete(Unit)
            }
            if(info==retry&&!refresh)return SearchPages(null,emptyList(),failed=true)
            val chosen=WordEdition(info,"test",1L,page=SongText.parse("[00:10.00]"+info.title))
            val alt=chosen.copy(remoteId=2L,page=SongText.parse("[00:11.50]B-alt"))
            return SearchPages(chosen,if(full)listOf(chosen,alt) else listOf(chosen))
        }
    }
    val book=LyricBook(pad,work)
    suspend fun settle(){withTimeout(3000){while(book.state==WordsState.Loading)delay(20)}}
    try{
        pad.d.set("automaticLyrics" to true)
        book.update(first,null,true,"A")
        withTimeout(3700){started.await()}
        book.update(next,null,true,"B")
        settle()
        check(book.choice?.song==next)
        gate.complete(Unit)
        withTimeout(3700){ended.await()}
        delay(130)
        check(book.choice?.song==next&&book.page?.lines?.first()?.text=="B")
        report.writeText("B retained after A returned late OK\n")
        book.alternate()
        withTimeout(3200){while(pad.deck.versions.isEmpty())delay(19)}
        pad.deck.select(1)
        withTimeout(3200){while(!book.hasPreferred)delay(15)}
        check(book.page?.lines?.first()?.text=="B-alt")
        book.update(next,null,true,"B")
        settle()
        check(book.choice?.remoteId==2L)
        book.restoreAutomatic()
        settle()
        check(!book.hasPreferred&&book.choice?.remoteId==1L)
        report.appendText("Preferred edition restored only for selected song, reset OK\n")
        book.update(retry,null,true,"C")
        settle()
        check(book.state==WordsState.Offline&&book.page==null)
        book.retry();settle()
        check(book.choice?.song==retry&&book.state==WordsState.Found)
        report.appendText("Offline clears previous lyrics, manual retry requests fresh text OK\n")
        val count=requests
        book.update(next,null,true,"B")
        delay(100)
        book.receive("[00:03]来自音频")
        settle();delay(480)
        check(book.choice?.source=="播放应用"&&requests==count)
        book.update(retry,null,true,"C")
        delay(150)
        book.toggle();settle();delay(540)
        check(requests==count&&book.state==WordsState.Disabled)
        report.appendText("Embedded arrival, opt-out during debounce suppress searches OK\nPASS")
    }finally{
        gate.complete(Unit)
        book.clear();pad.close()
        app.getSharedPreferences("workshop",0).edit().remove("w26").commit()
    }
}
