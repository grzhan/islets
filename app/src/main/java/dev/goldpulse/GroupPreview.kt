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
        val g=Groups(app,test)
        g.initialize()
        val r=Rail.Left
        val group=groupArt(app,g)
        val controls=barArt(r,true,3,true)
        val main=hubArt(app,System.currentTimeMillis())
        val all=app.cards().associateBy { it.key }
        val c=all.getValue("Clock")
        val initial=arrange(g.size(r),listOf(c,all.getValue("Timer"),all.getValue("Gold")))
        g.save(r,initial)
        val editor=Editor(g,r)
        editor.run("edit",all)
        val old=initial.first()
        val small=editor.transform(old,c,-64f,-64f,true)
        val moved=editor.transform(small,c,37.5f,46.25f,false)
        check(moved.width<old.width && moved.x>old.x && moved.y>old.y)
        val after=initial-old+moved
        editor.commit(after)
        editor.run("finish",all)
        check(Groups(app,test).tiles(r)==after)
        editor.run("edit",all)
        editor.run("cycle",all)
        check(editor.selected==after.first().key)
        editor.run("undo",all)
        check(g.tiles(r)==after)
        editor.run("undo",all)
        check(Groups(app,test).tiles(r)==initial)
        val other=g.tiles(Rail.Right)
        g.flip(r)
        val wide=g.tiles(r)
        check(g.size(r)==BoardSize.Wide && wide.zipWithNext().all { (a,b)->b.x>a.x+a.width })
        check(g.tiles(Rail.Right)==other)
        val changed=wide.toMutableList().also { it[0]=it[0].copy(width=it[0].width-10f) }
        g.save(r,changed)
        val restarted=Groups(app,test)
        check(restarted.size(r)==BoardSize.Wide && restarted.tiles(r)==changed)
        restarted.flip(r)
        check(restarted.tiles(r)==initial && restarted.size(r)==BoardSize.Tall)
        restarted.flip(r)
        check(restarted.tiles(r)==changed)
        val horizontal=barArt(r,false,3,false,BoardSize.Wide)
        val vertical=barArt(r,false,3,false)
        withContext(Dispatchers.IO) {
            for((name,a) in mapOf("group" to group,"edit" to controls,"home" to main,"horizontal" to horizontal,"vertical" to vertical))
                File(app.filesDir,"rail-"+name+".png").outputStream().use {
                    a.bmp.compress(Bitmap.CompressFormat.PNG,100,it)
                }
        }
        Log.i("Islets","Group check passed: resize, drag, reload, z-order, undo, both orientations")
    } finally { app.deleteSharedPreferences(test) }
}
