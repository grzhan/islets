package dev.goldpulse

import android.content.*
import android.graphics.*
import android.util.Log
import kotlinx.coroutines.*
import java.io.File

// Test runner for our disposable QA app. The production manifest has no instrumentation.
class WidgetCheck:android.app.Instrumentation() {
    private lateinit var args:android.os.Bundle
    override fun onCreate(arguments:android.os.Bundle) {super.onCreate(arguments);args=arguments;start()}
    override fun onStart() {
        val context=targetContext
        check(context.packageName.endsWith(".qa"))
        val app=context.applicationContext as IsletsApp
        val start=args.getString("start")?.toInt()?:1
        val end=args.getString("end")?.toInt()?:10
        val dark=args.getString("dark")=="true"
        val demo=args.getString("example")!="false"
        val mode=args.getString("mode")?:"render"
        val palette=if(dark)Palette.Dark else Palette.Light
        val now=System.currentTimeMillis()
        val folder=File(context.filesDir,"qa").apply{mkdirs()}
        fun write(name:String,a:Art) {
            val out=if(a.picture!=null) Bitmap.createBitmap(a.w*2,a.h*2,Bitmap.Config.ARGB_8888).also {
                Canvas(it).apply {scale(2f,2f);drawPicture(a.picture)}
            } else a.bmp
            File(folder,"$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG,100,it) }
            out.recycle()
        }
        app.scope.launch {
            var last="starting"
            try {
                val s=Workshop(app,true)
                check(widgets.size==106 && widgetsByKey.size==106)
                widgets.forEachIndexed { i,w->check(w.id==i+1 && w.matches(w.title)) }
                check(spec(2).matches("Todo"))
                check(widgets.count{it.requirement=="电脑配合"}==3)
                when(mode) {
                    "library"->{
                        write("home",hubArt(app,now,true,palette))
                        write("library",libraryArt(s,palette))
                        s.detail=start
                        write("detail",libraryArt(s,palette))
                        s.detail=0
                        s.filter(-4);s.page=17
                        write("end",libraryArt(s,palette))
                    }
                    "device"->{
                        for(i in 21..23) {
                            val pad=Pad(app.workshop,spec(i))
                            pad.deviceSample(System.currentTimeMillis())
                            if(i==23){delay(1000);pad.deviceSample(System.currentTimeMillis())}
                            check(when(i){21->pad.v.n("pct",-1) in 0..100;22->pad.v.l("mem")>0;else->pad.v.b("valid")})
                            pad.close()
                        }
                    }
                    "groups"->checkGroupPreview(app)
                    "render"->for(i in start..end) {
                        last="render $i"
                        val pad=Pad(s,spec(i))
                        if(demo)pad.example()
                        val face=Face(pad,now,palette).render()
                        validate(frame=face)
                        write("card$i",face)
                        pad.close()
                        yield()
                    }
                }
                finish(-1,android.os.Bundle().apply{putString("status","PASS")})
                Log.i("WidgetCheck","PASS $mode $start $end dark=$dark sample=$demo")
            } catch (e:Throwable) {
                Log.e("WidgetCheck","FAIL $mode $last",e)
                finish(0,android.os.Bundle().apply{putString("error",e.stackTraceToString().take(1300))})
            }
        }
    }
    private fun validate(frame:Face) {
        frame.targets.forEach { check(it.x>=0 && it.y>=0 && it.w>0 && it.h>0 && it.x+it.w<=frame.w && it.y+it.h<=frame.h){ "hit $it" } }
    }
}
