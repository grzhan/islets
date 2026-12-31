package dev.goldpulse

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MiniModelStoreTest {
    @get:Rule val temp = TemporaryFolder()
    private val origin = "https://static.willow-ai.cc/releases/islets/models/v1/"
    private val name = "117_0.glb"
    private val other = "117_1.glb"
    private val raw = ByteArray(240_000) { (it % 73).toByte() }
    private val packed = gzip(raw)
    private val entry = row(name, raw, packed)
    private val catalog = MiniCatalog(listOf(origin, entry))
    private val cache get() = File(temp.root, "mini-models-v1")
    private fun testStore(index: MiniCatalog, connect: (URL) -> HttpURLConnection) =
        MiniModelStore(cache, index, { Long.MAX_VALUE }, connect)

    private fun hash(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun gzip(bytes: ByteArray) = ByteArrayOutputStream().apply {
        GZIPOutputStream(this).use { it.write(bytes) }
    }.toByteArray()

    private fun row(name: String, data: ByteArray, body: ByteArray) =
        listOf(name, data.size, hash(data), body.size, hash(body)).joinToString("\t")

    private class Response(url: URL, val body: ByteArray, val code: Int = 200, val length: Long = body.size.toLong()) :
        HttpURLConnection(url) {
        var closed = false
        override fun getResponseCode(): Int {
            assertEquals("identity", getRequestProperty("Accept-Encoding"))
            assertFalse(instanceFollowRedirects)
            assertFalse(useCaches)
            assertTrue(connectTimeout > 0 && readTimeout > 0)
            return code
        }
        override fun getContentLengthLong() = length
        override fun getInputStream() = body.inputStream()
        override fun connect() = Unit
        override fun usingProxy() = false
        override fun disconnect() { closed = true }
    }

    @Test fun onlyTheRequestedVariantUsesNetwork() = runBlocking<Unit> {
        val second = raw.reversedArray()
        val body = gzip(second)
        val both = MiniCatalog(listOf(origin, entry, row(other, second, body)))
        val requests = mutableListOf<String>()
        val store = testStore(both) { url ->
            requests.add(url.toString())
            Response(url, if (url.path.endsWith(hash(packed) + ".bin")) packed else body)
        }
        assertFalse(cache.exists())
        assertTrue(runCatching { store.obtain("../117_0.glb") }.isFailure)
        assertTrue(requests.isEmpty())
        val progress = mutableListOf<Int>()
        val first = store.obtain(name) { progress.add(it) }
        assertEquals(listOf(origin + hash(packed) + ".bin"), requests)
        assertArrayEquals(raw, first.readBytes())
        assertEquals(listOf(first), cache.listFiles()!!.toList())
        assertEquals(0, progress.first())
        assertEquals(100, progress.last())
        assertTrue(progress.zipWithNext().all { (a, b) -> b > a })
        assertArrayEquals(second, store.obtain(other).readBytes())
        assertEquals(2, requests.size)
        val offline = testStore(both) { error("network unavailable") }
        assertEquals(first, offline.obtain(name) { fail("cached model downloaded") })
        assertArrayEquals(second, offline.obtain(other).readBytes())
    }

    @Test fun expandingCatalogPreservesOldCacheAndFetchesDeskModelsIndependently() = runBlocking<Unit> {
        val existing = testStore(catalog) { Response(it, packed) }.obtain(name)
        val box = raw.copyOf(131_000)
        val puppet = raw.copyOf(87_000)
        val boxBody = gzip(box)
        val puppetBody = gzip(puppet)
        val expanded = MiniCatalog(listOf(origin, entry,
            row("124_0.glb", box, boxBody), row("125_0.glb", puppet, puppetBody)))
        val requests = mutableListOf<String>()
        val store = testStore(expanded) { url ->
            requests.add(url.toString())
            Response(url, if (url.path.endsWith(hash(boxBody) + ".bin")) boxBody else puppetBody)
        }
        assertEquals(existing, store.obtain(name))
        assertTrue(requests.isEmpty())
        assertArrayEquals(box, store.obtain("124_0.glb").readBytes())
        assertEquals(listOf(origin + hash(boxBody) + ".bin"), requests)
        assertArrayEquals(puppet, store.obtain("125_0.glb").readBytes())
        assertEquals(listOf(origin + hash(boxBody) + ".bin", origin + hash(puppetBody) + ".bin"), requests)
        val offline = testStore(expanded) { error("unexpected download") }
        assertArrayEquals(box, offline.obtain("124_0.glb").readBytes())
        assertArrayEquals(puppet, offline.obtain("125_0.glb").readBytes())
        assertArrayEquals(raw, offline.obtain(name).readBytes())
    }

    @Test fun simultaneousRequestsShareOneDownload() = runBlocking<Unit> {
        val calls = AtomicInteger()
        val store = testStore(catalog) {
            calls.incrementAndGet()
            Response(it, packed)
        }
        val hits = List(10) { async { store.obtain(name) } }.awaitAll()
        assertEquals(1, calls.get())
        assertEquals(1, hits.distinct().size)
        assertEquals(1, cache.listFiles()!!.size)
        assertArrayEquals(raw, hits.first().readBytes())
    }

    @Test fun repairsChangedContentAndRetiresStaleFiles() = runBlocking<Unit> {
        val calls = AtomicInteger()
        fun store() = testStore(catalog) {
            calls.incrementAndGet()
            Response(it, packed)
        }
        val file = store().obtain(name)
        file.writeBytes(raw.reversedArray())
        val old = File(cache, "0".repeat(64) + ".glb").apply { writeText("old") }
        val part = File(cache, "download-old.part").apply { writeText("interrupted") }
        val otherFile = File(cache, "note.txt").apply { writeText("unrelated") }
        assertArrayEquals(raw, store().obtain(name).readBytes())
        assertFalse(old.exists())
        assertFalse(part.exists())
        assertTrue(otherFile.exists())
        assertEquals(2, calls.get())
    }

    @Test fun refusesRedirectsAndServiceFailuresBeforeRetry() = runBlocking<Unit> {
        var status = 302
        lateinit var response: Response
        val store = testStore(catalog) {
            Response(it, packed, status).also { result -> response = result }
        }
        for (code in listOf(302, 404, 503)) {
            status = code
            val failure = runCatching { store.obtain(name) }.exceptionOrNull()
            assertEquals(code, (failure as ModelUnavailable).status)
            assertTrue(response.closed)
            assertTrue(cache.listFiles()!!.isEmpty())
        }
        status = 200
        assertArrayEquals(raw, store.obtain(name).readBytes())
        assertTrue(response.closed)
    }

    @Test fun rejectsIncompleteOversizedOrWrongBytesBeforeCommit() = runBlocking<Unit> {
        suspend fun reject(body: ByteArray, line: String = entry, length: Long = -1) {
            val bad = testStore(MiniCatalog(listOf(origin, line))) {
                Response(it, body, length = length)
            }
            val failure = runCatching { bad.obtain(name) }.exceptionOrNull()
            assertTrue("unexpected failure $failure", failure is IOException)
            assertTrue(cache.listFiles()!!.isEmpty())
        }
        reject(packed, length = packed.size.toLong() + 1)
        reject(packed.copyOf(packed.size / 2))
        reject(packed + byteArrayOf(1))
        reject(packed, entry.replace(hash(packed), "a".repeat(64)))
        reject(packed, entry.replace(hash(raw), "b".repeat(64)))
        reject(packed, row(name, raw.copyOf(raw.size - 1), packed))
        reject(packed, row(name, raw.copyOf(raw.size + 1), packed))
        val valid = testStore(catalog) { Response(it, packed, length = -1) }
        assertArrayEquals(raw, valid.obtain(name).readBytes())
    }

    @Test fun cancellationLeavesNoPartialAndCanRetry() = runBlocking<Unit> {
        val store = testStore(catalog) { Response(it, packed) }
        val job = launch {
            store.obtain(name) { if (it in 1..99) currentCoroutineContext().cancel() }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(cache.listFiles()!!.isEmpty())
        assertArrayEquals(raw, store.obtain(name).readBytes())
    }

    @Test fun lowSpaceStopsBeforeNetworkButExistingModelsStillOpen() = runBlocking<Unit> {
        var free = 0L
        val calls = AtomicInteger()
        val store = MiniModelStore(cache, catalog, { free }) {
            calls.incrementAndGet()
            Response(it, packed)
        }
        for (size in listOf(0L, raw.size - 1L)) {
            free = size
            assertTrue(runCatching { store.obtain(name) }.exceptionOrNull() is NoModelSpace)
            assertTrue(cache.listFiles()!!.isEmpty())
            assertEquals(0, calls.get())
        }
        free = raw.size.toLong()
        val file = store.obtain(name)
        free = 0
        assertEquals(file, store.obtain(name))
        assertEquals(1, calls.get())
    }

    @Test fun simultaneousVariantsCannotSpendTheSameDiskSpace() = runBlocking<Unit> {
        val second = raw.reversedArray()
        val index = MiniCatalog(listOf(origin, entry, row(other, second, gzip(second))))
        val store = MiniModelStore(cache, index, { raw.size.toLong() }) { Response(it, packed) }
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        withTimeout(10000) {
            val first = async {
                store.obtain(name) {
                    if (it == 0) {
                        started.complete(Unit)
                        finish.await()
                    }
                }
            }
            started.await()
            try {
                assertTrue(runCatching { store.obtain(other) }.exceptionOrNull() is NoModelSpace)
            } finally {
                finish.complete(Unit)
            }
            assertArrayEquals(raw, first.await().readBytes())
        }
    }

    @Test fun rejectsUntrustedOriginsInvalidVariantsAndDuplicates() {
        val invalid = listOf(
            listOf(origin.replace("https:", "http:"), entry),
            listOf(origin + "../", entry),
            listOf(origin, entry.replace(name, "../$name")),
            listOf(origin, entry.replace(name, "117_5.glb")),
            listOf(origin, entry.replace(name, "122_0.glb")),
            listOf(origin, entry.replace(name, "123_0.glb")),
            listOf(origin, entry.replace(name, "124_1.glb")),
            listOf(origin, entry.replace(name, "125_1.glb")),
            listOf(origin, entry.replace(hash(raw), "bad")),
            listOf(origin, entry.replace(raw.size.toString(), "10000000000")),
            listOf(origin, entry, entry),
            listOf(origin)
        )
        for (lines in invalid) assertThrows(IllegalArgumentException::class.java) { MiniCatalog(lines) }
    }
}
