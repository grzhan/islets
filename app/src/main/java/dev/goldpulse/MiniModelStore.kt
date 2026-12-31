package dev.goldpulse

import android.os.StatFs
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

// The installed app, never a network manifest, defines which bytes may reach
// the native scene loader. A model update changes its key independently of
// every other season or species.
internal data class MiniModel(
    val fileName: String,
    val size: Long,
    val hash: String,
    val packedSize: Long,
    val packedHash: String,
) {
    val cacheName get() = "$hash.glb"
}

internal class MiniCatalog(lines: List<String>) {
    val origin = lines.first()
    val models: Map<String, MiniModel>
    init {
        require(origin in listOf(
            "https://static.willow-ai.cc/releases/islets/models/v1/",
            "https://static-canary.willow-ai.cc/releases/islets/models/v1/"
        ))
        val digest = Regex("[0-9a-f]{64}")
        val names = Regex("(11[124568]_0|113_[0-3]|117_[0-4]|12[45]_0)\\.glb")
        val entries = lines.drop(1).map { row ->
            val fields = row.split('\t')
            require(fields.size == 5 && names.matches(fields[0]))
            val m = MiniModel(fields[0], fields[1].toLong(), fields[2], fields[3].toLong(), fields[4])
            require(m.size in 12..64L*1024*1024 && m.packedSize in 1..m.size)
            require(digest.matches(m.hash) && digest.matches(m.packedHash))
            m
        }
        models = entries.associateBy { it.fileName }
        require(models.isNotEmpty() && models.size == entries.size)
    }
}

internal class BadModel : IOException("Invalid model download")
internal class NoModelSpace : IOException("Insufficient space for model")
internal class ModelUnavailable(val status: Int) : IOException("Model HTTP $status")

private fun MessageDigest.hex() = digest().joinToString("") { "%02x".format(it) }

// Enforce the compressed limit even with chunked responses. Inflated bytes
// have a separate, exact bound before any of them are written to disk.
private class ModelInput(stream: InputStream, private val model: MiniModel) : FilterInputStream(stream) {
    private val hash = MessageDigest.getInstance("SHA-256")
    var received = 0L
        private set

    override fun read(): Int {
        val b = super.read()
        if (b >= 0) {
            if (++received > model.packedSize) throw BadModel()
            hash.update(b.toByte())
        }
        return b
    }
    override fun read(buf: ByteArray, off: Int, len: Int): Int {
        val n = super.read(buf, off, len)
        if (n > 0) {
            received += n
            if (received > model.packedSize) throw BadModel()
            hash.update(buf, off, n)
        }
        return n
    }
    fun verify() {
        if (received != model.packedSize || read() != -1 || hash.hex() != model.packedHash) throw BadModel()
    }
}

internal class MiniModelStore(
    private val folder: File,
    private val catalog: MiniCatalog,
    private val availableBytes: (File) -> Long = { StatFs(it.absolutePath).availableBytes },
    private val connect: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    private val locks = catalog.models.values.associate { it.hash to Mutex() }
    private val transfers = Semaphore(2)
    private val pending = mutableMapOf<File, Long>()
    private val initialize = Mutex()
    private var cleaned = false
    fun downloadBytes(name: String) = catalog.models.getValue(name).packedSize

    // Optional models must fit in currently free space, without asking Android
    // to evict other apps' caches. Count only the unwritten part of each GLB.
    private fun beginDownload(model: MiniModel): File = synchronized(pending) {
        val reserved = pending.entries.sumOf { (file, length) -> (length - file.length()).coerceAtLeast(0) }
        if (availableBytes(folder) < reserved + model.size) throw NoModelSpace()
        File.createTempFile("download-", ".part", folder).also { pending[it] = model.size }
    }

    // Only touch files owned by this cache. Old hashes and interrupted
    // transfers can be removed after a process restart, before the first load.
    private suspend fun prepare() = initialize.withLock {
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Model cache unavailable")
        if (!cleaned) {
            val live = catalog.models.values.map { it.cacheName }.toSet()
            folder.listFiles()?.forEach {
                if (it.name !in live && it.isFile && (it.extension == "glb" || it.extension == "part")) it.delete()
            }
            cleaned = true
        }
    }

    suspend fun obtain(
        name: String,
        progress: suspend (Int) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val model = catalog.models.getValue(name)
        prepare()
        locks.getValue(model.hash).withLock {
            val file = File(folder, model.cacheName)
            if (matches(file, model)) return@withLock file
            if (file.exists() && !file.delete()) throw IOException("Damaged cache entry")
            transfers.withPermit {
                currentCoroutineContext().ensureActive()
                val part = beginDownload(model)
                try {
                    progress(0)
                    download(model, part, progress)
                    currentCoroutineContext().ensureActive()
                    Files.move(part.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    synchronized(pending) { pending.remove(part) }
                    part.delete()
                }
                progress(100)
            }
            file
        }
    }

    private suspend fun matches(file: File, model: MiniModel): Boolean {
        if (!file.isFile || file.length() != model.size) return false
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        file.inputStream().use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.hex() == model.hash
    }

    private suspend fun download(model: MiniModel, part: File, progress: suspend (Int) -> Unit) {
        val http = connect(URL(catalog.origin + model.packedHash + ".bin"))
        try {
            http.connectTimeout = 12_000
            http.readTimeout = 20_000
            http.useCaches = false
            http.instanceFollowRedirects = false
            http.setRequestProperty("Accept-Encoding", "identity")
            val status = http.responseCode
            if (status != 200) throw ModelUnavailable(status)
            if (http.contentLengthLong >= 0 && http.contentLengthLong != model.packedSize) throw BadModel()
            http.inputStream.use { body ->
                val wire = ModelInput(body, model)
                val raw = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(64 * 1024)
                var size = 0L
                var last = 0
                GZIPInputStream(wire, buffer.size).use { gzip ->
                    part.outputStream().buffered(buffer.size).use { out ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = gzip.read(buffer)
                            if (n < 0) break
                            size += n
                            if (size > model.size) throw BadModel()
                            raw.update(buffer, 0, n)
                            out.write(buffer, 0, n)
                            val percent = (wire.received * 100 / model.packedSize).toInt().coerceAtMost(99)
                            if (percent >= last + 2) {
                                last = percent
                                progress(percent)
                            }
                        }
                    }
                    wire.verify()
                }
                if (size != model.size || raw.hex() != model.hash) throw BadModel()
            }
        } finally {
            http.disconnect()
        }
    }
}
