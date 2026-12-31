package dev.goldpulse

import java.io.File
import java.net.UnknownHostException
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

// Run after "mini" has placed all ten widgets and cycled the seasons and pets.
// Block the test store's transport without changing the headset's connectivity.
internal suspend fun miniCacheChecks(app: IsletsApp, folder: File) = withContext(Dispatchers.IO) {
    check(app.packageName.endsWith(".qa") && BuildConfig.REMOTE_MODELS)
    val report = File(folder, "miniCache.txt").apply { writeText("") }
    val catalog = MiniCatalog(app.assets.open("mini-models-v1.tsv").bufferedReader().use { it.readLines() })
    val existing = MiniModelStore(File(app.cacheDir, "mini-models-v1"), catalog) {
        error("Network attempted on cache hit")
    }
    check(catalog.models.size == 17)
    val ids = catalog.models.keys.map { it.substringBefore('_').toInt() }.toSet()
    check(ids == widgets.filter { it.remoteModel }.map { it.id }.toSet())
    check(app.assets.list("models").isNullOrEmpty())
    check(app.assets.list("desk")?.toSet() == setOf("ruler.glb"))
    for ((name, model) in catalog.models) {
        val hit = existing.obtain(name) { error("Unexpected transfer") }
        check(hit.length() == model.size && hit.name == model.cacheName)
        report.appendText("offline $name ${hit.length()} OK\n")
    }

    val scratch = Files.createTempDirectory(app.cacheDir.toPath(), "qa-model-").toFile()
    try {
        val name = "117_0.glb"
        val offline = MiniModelStore(scratch, catalog) { throw UnknownHostException() }
        check(runCatching { offline.obtain(name) }.exceptionOrNull() is UnknownHostException)
        check(scratch.list()!!.isEmpty())
        report.appendText("offline miss left no files\n")
        val store = MiniModelStore(scratch, catalog)
        var progress = 0
        val interrupted = launch {
            store.obtain(name) {
                progress = it
                if (it in 10..99) currentCoroutineContext().cancel()
            }
        }
        interrupted.join()
        check(interrupted.isCancelled && progress in 10..99)
        check(scratch.list()!!.isEmpty())
        report.appendText("cancelled at $progress% with no partials\n")
        val retried = store.obtain(name)
        check(retried == offline.obtain(name) && scratch.list()!!.size == 1)
        report.appendText("retry and offline read OK\nPASS\n")
    } finally {
        scratch.deleteRecursively()
    }
}

// Simulate an unwritable model entry in the disposable QA cache. This tests
// the real spatial view, including the two actions available on a failed load.
internal suspend fun verifyVariantRecovery(app: IsletsApp, toy: MiniatureSession, log: (String) -> Unit) {
    check(app.packageName.endsWith(".qa") && toy.id in setOf(113, 117) && toy.variant == 0)
    val field = if (toy.id == 113) "season" else "species"
    val name = "${toy.id}_1.glb"
    val catalog = MiniCatalog(app.assets.open("mini-models-v1.tsv").bufferedReader().use { it.readLines() })
    val path = File(app.cacheDir, "mini-models-v1/" + catalog.models.getValue(name).cacheName)
    val backup = File(app.cacheDir, "qa-$name.bak")
    val marker = File(path, "blocked")
    check(path.isFile && !backup.exists() && path.renameTo(backup))
    fun restore() {
        if (marker.isFile) check(marker.delete())
        if (path.isDirectory) check(path.delete())
        check(backup.renameTo(path))
    }
    suspend fun failSwitch() {
        toy.nextVariant()
        withTimeout(15000) { while (!toy.failed) delay(60) }
        check(toy.switching && !toy.ready && toy.status == "读取模型失败")
        check(toy.d.n(field) == 0)
        log("failed switch to $name kept last choice")
    }
    suspend fun expectCached(index: Int) {
        withTimeout(30000) { while (!toy.ready || toy.variantLoaded != index) delay(60) }
        check(!toy.switching && toy.d.n(field) == index && toy.summary.startsWith("source=cache"))
    }
    try {
        check(path.mkdir() && marker.createNewFile())
        if (toy.id == 117) toy.d.set("asleep" to true)
        failSwitch()
        toy.previousVariant()
        expectCached(0)
        if (toy.id == 117) check(toy.d.b("asleep"))
        log("returned to previous $field OK")
        failSwitch()
    } finally {
        restore()
    }
    toy.reload++
    expectCached(1)
    if (toy.id == 117) {
        check(!toy.d.b("asleep") && toy.rig?.findEntity("Dream")?.selfEnabled == false)
    }
    log("retried $name OK")
}
