package dev.goldpulse

import android.content.Context
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.abs

// Muted instrumentation only. This plays the local media and opens the
// application's own output device without changing Android volume or
// asking another app to hand over audio focus.
internal suspend fun soundChecks(app:IsletsApp,folder:File){
    check(app.packageName.endsWith(".qa"))
    val bus=app.miniatures.audio
    val a=MiniatureSession(app,114)
    val b=MiniatureSession(app,117)
    val log=File(folder,"sound.txt")
    log.writeText("")
    val prefs=app.getSharedPreferences("miniatures",Context.MODE_PRIVATE)
    val keys=listOf("bgmOn","cuesOn","bgmLevel","cuesLevel")
    val old=keys.associateWith{prefs.all[it]}
    fun line(s:String){log.appendText(s+"\n")}
    check(bus.master==0f && bus.listeners==0)
    try{
        if(!bus.music)bus.switchMusic()
        if(!bus.effects)bus.switchEffects()
        val n=bus.opens
        bus.participate(a,true,true)
        withTimeout(6900){while(!bus.playing)delay(43)}
        val p=bus.position
        check(bus.bgmDuration in 153480..153810)
        bus.participate(b,true,true)
        check(bus.listeners==2 && bus.opens==n+1)
        delay(723)
        check(bus.position>p+360)
        line("Shared score durationMs=${bus.bgmDuration} advanced=${bus.position-p} opens=${bus.opens-n}")
        val blocks=bus.blocks
        b.foley.action()
        withTimeout(3600){while(bus.blocks<=blocks+8)delay(21)}
        bus.gain(-1,false)
        bus.switchMusic()
        delay(517)
        check(!bus.playing && !bus.music && bus.effects)
        val t=bus.blocks
        a.foley.action()
        delay(354)
        check(bus.blocks>t)
        bus.switchEffects()
        delay(105)
        val stopped=bus.blocks
        a.foley.action()
        delay(226)
        check(!bus.activeOutput && bus.blocks==stopped)
        line("Stereo stream delivered ${stopped-blocks} blocks, silent after switch")
        val test=MiniAudio(app,prefs)
        check(!test.music && !test.effects && test.fxLevel==bus.fxLevel)
        bus.switchEffects()
        bus.gain(1,false)
        bus.switchMusic()
        withTimeout(5900){while(!bus.playing)delay(50)}
        bus.participate(a,false,false)
        delay(592)
        check(bus.playing && bus.listeners==1)
        bus.participate(b,true,false)
        delay(551)
        check(!bus.playing)
        bus.participate(b,true,true)
        delay(103)
        bus.participate(b,false,false)
        bus.participate(a,true,true)
        withTimeout(4400){while(!bus.playing)delay(51)}
        delay(640)
        val saved=bus.position
        check(saved>=p+360)
        bus.participate(a,false,false)
        delay(550)
        check(!bus.playing && bus.listeners==0 && !bus.activeOutput)
        line("Remembered switches, independent volume, last pause, rapid reopen and resume $saved ms OK")
        val bank=TapBank(app.resources.openRawResource(R.raw.mini_taps))
        val scratch=ShortArray(24000)
        for(zone in TouchPart.entries){
            val h=MiniTouch(.082f)
            val mix=MiniMixer(bank)
            val instrument=MiniFoley(117,mix::submit)
            h.begin(1L,TouchZone(zone),Tip(.4f,.41f,.6f),1)
            instrument.down(h,2)
            mix.render(scratch,.714f)
            check(scratch.maxOf{abs(it.toInt())} in 185..30999){zone.name}
        }
        line("Decoded ${bank.clips.size} clips, ${TouchPart.entries.size} contact types audible offline")
        line("PASS")
    }finally{
        bus.participate(a,false,false);bus.participate(b,false,false)
        prefs.edit().apply{
            for((key,value) in old)when(value){
                is Boolean->putBoolean(key,value)
                is Int->putInt(key,value)
                else->remove(key)
            }
        }.apply()
    }
}
