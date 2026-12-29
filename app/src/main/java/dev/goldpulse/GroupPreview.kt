package dev.goldpulse

import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Developer opt-in only. Use separate storage and render controls, never RemoteViews.
internal suspend fun checkGroupPreview(app:IsletsApp) {
    val test="rail-preview-test"
    app.deleteSharedPreferences(test)
    try {
        val r=Rail.Left
        val group=groupArt(app)
        val controls=barArt(r,true,3,true)
        val main=hubArt(app,System.currentTimeMillis())
        val all=app.cards().associateBy { it.key }
        val c=all.getValue("Clock")
        val keys=listOf("Clock","Bitcoin","Gold")
        // Exercise the actual slot and preference code with synthetic cards.
        val clean=Groups(app,test)
        clean.save(r,pack(planFor(Grid(3,1),keys),all))
        val initial=clean.tiles(r)
        val editor=Editor(clean,r)
        editor.run("edit",all)
        val old=initial.first()
        val small=editor.transform(old,c,-64f,-64f,true)
        val moved=editor.transform(small,c,37.5f,46.25f,false)
        check(moved.width<old.width && moved.x>old.x && moved.y>old.y)
        val after=initial-old+moved
        editor.commit(after)
        check(Groups(app,test).tiles(r)==after)
        val quad=clean.preview(r,Grid(2,2)).swap(1,3)
        check(clean.applyPlan(r,quad))
        val restarted=Groups(app,test)
        check(restarted.plan(r)==quad && restarted.tiles(r)==pack(quad,all))
        check(restarted.applyPlan(r,restarted.preview(r,Grid(3,1))))
        check(restarted.tiles(r)==after)
        check(restarted.applyPlan(r,restarted.preview(r,Grid(2,2))))
        check(restarted.plan(r)==quad)
        val panel=app.groups.plan(Rail.Right)
        val dialog=if(panel.keys.size==3)layoutPicker(Rail.Right,panel,null,all) else layoutPicker(r,quad,null,all)
        withContext(Dispatchers.IO) {
            for((name,a) in mapOf("group" to group,"edit" to controls,"home" to main,"picker" to dialog))
                File(app.filesDir,"rail-"+name+".png").outputStream().use {
                    a.bmp.compress(Bitmap.CompressFormat.PNG,100,it)
                }
        }
        Log.i("Islets","Group check passed: empty slot, resize, drag, reload, templates")
    } finally { app.deleteSharedPreferences(test) }
}
