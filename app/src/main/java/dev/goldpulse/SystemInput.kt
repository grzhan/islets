package dev.goldpulse

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.isActive

abstract class WidgetHostActivity:SpatialLaunchActivity() {
    private var permissionReply:((Boolean)->Unit)?=null
    private var fileReply:((Uri?)->Unit)?=null

    internal fun microphone(reply:(Boolean)->Unit) {
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)reply(true)
        else if(permissionReply==null) {
            permissionReply=reply
            runCatching { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),811) }
                .onFailure {permissionReply=null;reply(false)}
        }
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==811) {
            val callback=permissionReply;permissionReply=null
            callback?.invoke(grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)
        }
    }
    @Suppress("DEPRECATION")
    internal fun document(intent:Intent,callback:(Uri?)->Unit):Boolean {
        if(fileReply!=null)return false
        fileReply=callback
        return runCatching {startActivityForResult(intent,812);true}.getOrElse {fileReply=null;false}
    }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode!=812)return
        val fn=fileReply;fileReply=null
        fn?.invoke(data?.data?.takeIf {resultCode==Activity.RESULT_OK && it.scheme=="content"})
    }
}

internal fun Pad.selectFile(type:String,persist:Boolean=true,saveAs:String?=null,onFile:(Uri)->Unit) {
    val a=context.findHost<WidgetHostActivity>()
    val intent=Intent(if(saveAs==null)Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        this.type=type
        if(saveAs!=null)putExtra(Intent.EXTRA_TITLE,saveAs)
    }
    if(a==null || !a.document(intent){uri->
        if(scope.isActive && uri!=null) {
            if(persist && saveAs==null)runCatching {app.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            runCatching {onFile(uri)}.onFailure {toast("无法读取所选文件")}
        }
    })toast("无法打开系统文件选择器")
}
internal fun Context.fileName(uri:Uri):String=runCatching {
    contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use {
        if(it.moveToFirst())it.getString(0) else null
    }?.take(100)
}.getOrNull()?:"文件"
internal fun Pad.copyText(text:String) {
    if(store.sandbox)return
    runCatching {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("浮岛",text))
    }.onSuccess {toast("已复制")}.onFailure {toast("剪贴板不可用")}
}
internal fun Pad.launch(intent:Intent) {
    if(store.sandbox)return
    runCatching {context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
        .onFailure {toast("设备暂不支持此操作")}
}
internal fun Pad.browse(url:String) {
    val uri=Uri.parse(url)
    if(uri.scheme?.lowercase() !in listOf("https","http") || uri.host.isNullOrBlank())toast("链接无效")
    else launch(Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE))
}
