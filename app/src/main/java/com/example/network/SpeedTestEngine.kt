package com.example.network

import com.example.model.LiveTestState
import com.example.model.ServerProvider
import com.example.model.ServerStatus
import com.example.model.SpeedSample
import com.example.model.SpeedServer
import com.example.model.TestPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

class SpeedTestEngine(
    private val serverVerifier: ServerVerifier,
    private val dnsBenchmarkService: DnsBenchmarkService
) {
    private class WireTiming {
        @Volatile var reqHeadersEndNs: Long = 0L
        @Volatile var respHeadersStartNs: Long = 0L
    }

    private val transferClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(10, 2, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    // Reusable 64KB pseudo-random buffer to avoid allocations/GC pressure during upload
    private val uploadChunkBuffer: ByteArray by lazy {
        ByteArray(64 * 1024).also { Random(2026).nextBytes(it) }
    }

    fun runSpeedTest(
        preferredServer: SpeedServer,
        backupServers: List<SpeedServer>,
        failoverLabelPrefix: String
    ): Flow<LiveTestState> = flow {
        var state = LiveTestState(
            phase = TestPhase.VERIFYING_SERVER,
            progress = 0.02f,
            activeServer = preferredServer
        )
        emit(state)

        // 1. Verify selected server or fail over to working verified backup
        val candidates = buildList {
            add(preferredServer)
            backupServers.filter { it.id != preferredServer.id }.forEach { add(it) }
        }

        var workingServer: SpeedServer? = null
        var failoverMsg: String? = null

        for ((index, candidate) in candidates.withIndex()) {
            val verified = serverVerifier.verifyServer(candidate)
            if (verified.status == ServerStatus.AVAILABLE) {
                workingServer = verified
                if (index > 0) {
                    failoverMsg = "$failoverLabelPrefix ${verified.name}"
                }
                break
            }
        }

        if (workingServer == null) {
            emit(
                state.copy(
                    phase = TestPhase.ERROR,
                    errorMessage = "All selected servers are unreachable. Check internet connection."
                )
            )
            return@flow
        }

        state = state.copy(
            activeServer = workingServer,
            failoverNotice = failoverMsg,
            phase = TestPhase.DNS_CHECK,
            progress = 0.08f
        )
        emit(state)

        // 2. Independent 1.1.1.1 DNS Response Time check
        val dnsResult = dnsBenchmarkService.measureCloudflare1111()
        state = state.copy(
            dnsResponseMs = dnsResult.responseMs ?: 0.0,
            phase = TestPhase.PING_JITTER,
            progress = 0.14f
        )
        emit(state)

        // 3. Warm up transferClient TCP/TLS socket + measure real Idle Latency, Jitter & Packet Loss
        val latencyMetrics = measureIdleLatencyAndLoss(workingServer.pingUrl)
        if (latencyMetrics.successfulCount == 0) {
            emit(
                state.copy(
                    phase = TestPhase.ERROR,
                    errorMessage = "Server ping probes failed during test."
                )
            )
            return@flow
        }

        state = state.copy(
            pingMs = latencyMetrics.pingMs,
            idleLatencyMs = latencyMetrics.pingMs,
            jitterMs = latencyMetrics.jitterMs,
            packetLossPercent = latencyMetrics.packetLossPercent,
            phase = TestPhase.DOWNLOAD,
            progress = 0.22f
        )
        emit(state)

        // 4. Multi-Connection Real Download + Loaded Latency
        val dlResult = measureDownloadWithLoadedLatency(
            server = workingServer,
            onProgress = { progressFraction, instantMbps, samples, loadedLat, bytesRead ->
                state = state.copy(
                    phase = TestPhase.DOWNLOAD,
                    progress = 0.22f + progressFraction * 0.39f,
                    currentSpeedMbps = instantMbps,
                    downloadMbps = instantMbps,
                    downloadSamples = samples,
                    downloadLoadedLatencyMs = loadedLat,
                    bytesTransferred = bytesRead
                )
                emit(state)
            }
        )

        state = state.copy(
            downloadMbps = dlResult.finalMbps,
            currentSpeedMbps = dlResult.finalMbps,
            downloadLoadedLatencyMs = dlResult.loadedLatencyMs,
            downloadSamples = dlResult.samples,
            phase = TestPhase.UPLOAD,
            progress = 0.62f
        )
        emit(state)

        // 5. Multi-Connection Real Upload + Loaded Latency
        val ulResult = measureUploadWithLoadedLatency(
            server = workingServer,
            onProgress = { progressFraction, instantMbps, samples, loadedLat, bytesSent ->
                state = state.copy(
                    phase = TestPhase.UPLOAD,
                    progress = 0.62f + progressFraction * 0.36f,
                    currentSpeedMbps = instantMbps,
                    uploadMbps = instantMbps,
                    uploadSamples = samples,
                    uploadLoadedLatencyMs = loadedLat,
                    bytesTransferred = dlResult.totalBytes + bytesSent
                )
                emit(state)
            }
        )

        emit(
            state.copy(
                phase = TestPhase.COMPLETE,
                progress = 1f,
                currentSpeedMbps = dlResult.finalMbps,
                downloadMbps = dlResult.finalMbps,
                uploadMbps = ulResult.finalMbps,
                uploadLoadedLatencyMs = ulResult.loadedLatencyMs,
                uploadSamples = ulResult.samples,
                bytesTransferred = dlResult.totalBytes + ulResult.totalBytes
            )
        )
    }.flowOn(Dispatchers.IO)

    private data class LatencyMetrics(
        val pingMs: Double,
        val jitterMs: Double,
        val packetLossPercent: Double,
        val successfulCount: Int
    )

    private suspend fun measureIdleLatencyAndLoss(pingUrl: String): LatencyMetrics {
        // Warm up DNS + TCP + TLS + HTTP/2 connection on transferClient before recording samples
        repeat(3) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            executeSingleWirePing(pingUrl)
            delay(30)
        }

        val totalMeasuredProbes = 14
        val rtts = mutableListOf<Double>()
        var failures = 0

        for (i in 0 until totalMeasuredProbes) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            val rtt = executeSingleWirePing(pingUrl)
            if (rtt != null && rtt > 0.1) {
                rtts.add(rtt)
            } else {
                failures++
            }
            delay(45)
        }

        if (rtts.isEmpty()) {
            return LatencyMetrics(0.0, 0.0, 100.0, 0)
        }

        // Compute robust Ping (median / lower-80% trimmed mean to prevent cold tail spikes)
        val sorted = rtts.sorted()
        val keepCount = (sorted.size * 0.8).roundToInt().coerceAtLeast(1)
        val trimmed = sorted.take(keepCount)
        val medianPing = sorted[sorted.size / 2]
        val robustPing = round1((trimmed.average() + medianPing) / 2.0)

        // Compute RFC-3550 smoothed jitter (IPDV) ignoring extreme >3.5x median OS/radio spikes
        val cleanSeries = rtts.filter { it <= medianPing * 3.5 }.ifEmpty { rtts }
        var rfcJitter = 0.0
        for (i in 1 until cleanSeries.size) {
            val d = abs(cleanSeries[i] - cleanSeries[i - 1])
            rfcJitter += (d - rfcJitter) / 16.0
        }
        // Also blend with median consecutive delta for responsive short-burst measurement
        val medianDelta = if (cleanSeries.size >= 2) {
            cleanSeries.zipWithNext { a, b -> abs(a - b) }.sorted().let { it[it.size / 2] }
        } else 0.0
        val finalJitter = round1((rfcJitter * 0.4 + medianDelta * 0.6))

        val loss = round1((failures.toDouble() / totalMeasuredProbes.toDouble()) * 100.0)
        return LatencyMetrics(robustPing, finalJitter, loss, rtts.size)
    }

    /**
     * Measures accurate HTTP wire RTT (responseHeadersStart - requestHeadersEnd) via EventListener
     * on a reused connection pool so local setup overhead does not inflate Ping/Jitter.
     */
    private fun executeSingleWirePing(pingUrl: String): Double? {
        val timing = WireTiming()
        val timedClient = transferClient.newBuilder()
            .eventListener(object : EventListener() {
                override fun requestHeadersEnd(call: Call, request: Request) {
                    timing.reqHeadersEndNs = System.nanoTime()
                }

                override fun responseHeadersStart(call: Call) {
                    timing.respHeadersStartNs = System.nanoTime()
                }
            })
            .build()

        val sep = if (pingUrl.contains("?")) "&" else "?"
        val request = Request.Builder()
            .url("${pingUrl}${sep}r=${System.nanoTime()}")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .get()
            .build()

        val fallbackStartNs = System.nanoTime()
        return try {
            timedClient.newCall(request).execute().use { resp ->
                resp.body?.close()
                val fallbackMs = (System.nanoTime() - fallbackStartNs) / 1_000_000.0
                if (resp.isSuccessful || resp.code == 204) {
                    if (timing.respHeadersStartNs > timing.reqHeadersEndNs && timing.reqHeadersEndNs > 0L) {
                        (timing.respHeadersStartNs - timing.reqHeadersEndNs) / 1_000_000.0
                    } else {
                        fallbackMs
                    }
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private data class TransferResult(
        val finalMbps: Double,
        val loadedLatencyMs: Double,
        val samples: List<SpeedSample>,
        val totalBytes: Long
    )

    private suspend fun measureDownloadWithLoadedLatency(
        server: SpeedServer,
        onProgress: suspend (Float, Double, List<SpeedSample>, Double, Long) -> Unit
    ): TransferResult = coroutineScope {
        val durationMs = 8000L
        val warmupMs = 1000L
        val concurrency = 4
        val totalBytes = AtomicLong(0L)
        val loadedLatencies = mutableListOf<Double>()
        val samples = mutableListOf<SpeedSample>()
        val startMs = System.currentTimeMillis()

        val workerJobs = List(concurrency) { workerIndex ->
            launch(Dispatchers.IO) {
                val readBuffer = ByteArray(16 * 1024)
                while (isActive && (System.currentTimeMillis() - startMs) < durationMs) {
                    val dlUrl = buildDownloadUrl(server, workerIndex)
                    val request = Request.Builder()
                        .url(dlUrl)
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .get()
                        .build()
                    try {
                        transferClient.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val source = resp.body?.source() ?: return@use
                            val stream = source.inputStream()
                            while (isActive && (System.currentTimeMillis() - startMs) < durationMs) {
                                val read = stream.read(readBuffer)
                                if (read <= 0) break
                                totalBytes.addAndGet(read.toLong())
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        delay(120)
                    }
                }
            }
        }

        val latencyProbeJob = launch(Dispatchers.IO) {
            delay(600)
            while (isActive && (System.currentTimeMillis() - startMs) < durationMs) {
                executeSingleWirePing(server.pingUrl)?.let { rtt ->
                    synchronized(loadedLatencies) { loadedLatencies.add(rtt) }
                }
                delay(800)
            }
        }

        var prevBytes = 0L
        var prevTimeMs = startMs
        var steadyStartBytes = 0L
        var steadyStartTimeMs = 0L
        var smoothedMbps = 0.0

        while (isActive) {
            delay(150)
            val nowMs = System.currentTimeMillis()
            val elapsedMs = nowMs - startMs
            val currentBytes = totalBytes.get()

            if (elapsedMs >= warmupMs && steadyStartTimeMs == 0L) {
                steadyStartBytes = currentBytes
                steadyStartTimeMs = nowMs
            }

            val deltaMs = (nowMs - prevTimeMs).coerceAtLeast(1L)
            val deltaBytes = (currentBytes - prevBytes).coerceAtLeast(0L)
            val instantMbps = (deltaBytes * 8.0) / (deltaMs / 1000.0) / 1_000_000.0
            smoothedMbps = if (smoothedMbps == 0.0) instantMbps else (smoothedMbps * 0.65 + instantMbps * 0.35)

            prevBytes = currentBytes
            prevTimeMs = nowMs

            samples.add(SpeedSample(elapsedMs, round2(smoothedMbps), TestPhase.DOWNLOAD))
            val currentLoadedLat = synchronized(loadedLatencies) {
                if (loadedLatencies.isNotEmpty()) round1(loadedLatencies.sorted().let { it[it.size / 2] }) else 0.0
            }
            val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            onProgress(progress, round2(smoothedMbps), samples.toList(), currentLoadedLat, currentBytes)

            if (elapsedMs >= durationMs) break
        }

        workerJobs.forEach { it.cancel() }
        latencyProbeJob.cancel()

        val finalBytes = totalBytes.get()
        val endMs = System.currentTimeMillis()
        val measuredDurationSec = if (steadyStartTimeMs > 0L && endMs > steadyStartTimeMs) {
            (endMs - steadyStartTimeMs) / 1000.0
        } else {
            ((endMs - startMs).coerceAtLeast(1L)) / 1000.0
        }
        val measuredBytes = if (steadyStartTimeMs > 0L) {
            (finalBytes - steadyStartBytes).coerceAtLeast(0L)
        } else {
            finalBytes
        }

        val finalMbps = round2((measuredBytes * 8.0) / measuredDurationSec / 1_000_000.0)
        val finalLoadedLat = synchronized(loadedLatencies) {
            if (loadedLatencies.isNotEmpty()) round1(loadedLatencies.sorted().let { it[it.size / 2] }) else 0.0
        }

        TransferResult(finalMbps, finalLoadedLat, samples, finalBytes)
    }

    private suspend fun measureUploadWithLoadedLatency(
        server: SpeedServer,
        onProgress: suspend (Float, Double, List<SpeedSample>, Double, Long) -> Unit
    ): TransferResult = coroutineScope {
        val durationMs = 7500L
        val warmupMs = 1000L
        val concurrency = 3
        val totalBytes = AtomicLong(0L)
        val loadedLatencies = mutableListOf<Double>()
        val samples = mutableListOf<SpeedSample>()
        val startMs = System.currentTimeMillis()

        val workerJobs = List(concurrency) {
            launch(Dispatchers.IO) {
                while (isActive && (System.currentTimeMillis() - startMs) < durationMs) {
                    val body = createStreamingUploadBody(
                        payloadSizeBytes = 8 * 1024 * 1024L,
                        isActiveCheck = { isActive && (System.currentTimeMillis() - startMs) < durationMs },
                        onBytesWritten = { written -> totalBytes.addAndGet(written) }
                    )
                    val sep = if (server.uploadUrl.contains("?")) "&" else "?"
                    val request = Request.Builder()
                        .url("${server.uploadUrl}${sep}r=${System.nanoTime()}")
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .post(body)
                        .build()
                    try {
                        transferClient.newCall(request).execute().use { resp ->
                            resp.body?.close()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        delay(120)
                    }
                }
            }
        }

        val latencyProbeJob = launch(Dispatchers.IO) {
            delay(600)
            while (isActive && (System.currentTimeMillis() - startMs) < durationMs) {
                executeSingleWirePing(server.pingUrl)?.let { rtt ->
                    synchronized(loadedLatencies) { loadedLatencies.add(rtt) }
                }
                delay(800)
            }
        }

        var prevBytes = 0L
        var prevTimeMs = startMs
        var steadyStartBytes = 0L
        var steadyStartTimeMs = 0L
        var smoothedMbps = 0.0

        while (isActive) {
            delay(150)
            val nowMs = System.currentTimeMillis()
            val elapsedMs = nowMs - startMs
            val currentBytes = totalBytes.get()

            if (elapsedMs >= warmupMs && steadyStartTimeMs == 0L) {
                steadyStartBytes = currentBytes
                steadyStartTimeMs = nowMs
            }

            val deltaMs = (nowMs - prevTimeMs).coerceAtLeast(1L)
            val deltaBytes = (currentBytes - prevBytes).coerceAtLeast(0L)
            val instantMbps = (deltaBytes * 8.0) / (deltaMs / 1000.0) / 1_000_000.0
            smoothedMbps = if (smoothedMbps == 0.0) instantMbps else (smoothedMbps * 0.65 + instantMbps * 0.35)

            prevBytes = currentBytes
            prevTimeMs = nowMs

            samples.add(SpeedSample(elapsedMs, round2(smoothedMbps), TestPhase.UPLOAD))
            val currentLoadedLat = synchronized(loadedLatencies) {
                if (loadedLatencies.isNotEmpty()) round1(loadedLatencies.sorted().let { it[it.size / 2] }) else 0.0
            }
            val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            onProgress(progress, round2(smoothedMbps), samples.toList(), currentLoadedLat, currentBytes)

            if (elapsedMs >= durationMs) break
        }

        workerJobs.forEach { it.cancel() }
        latencyProbeJob.cancel()

        val finalBytes = totalBytes.get()
        val endMs = System.currentTimeMillis()
        val measuredDurationSec = if (steadyStartTimeMs > 0L && endMs > steadyStartTimeMs) {
            (endMs - steadyStartTimeMs) / 1000.0
        } else {
            ((endMs - startMs).coerceAtLeast(1L)) / 1000.0
        }
        val measuredBytes = if (steadyStartTimeMs > 0L) {
            (finalBytes - steadyStartBytes).coerceAtLeast(0L)
        } else {
            finalBytes
        }

        val finalMbps = round2((measuredBytes * 8.0) / measuredDurationSec / 1_000_000.0)
        val finalLoadedLat = synchronized(loadedLatencies) {
            if (loadedLatencies.isNotEmpty()) round1(loadedLatencies.sorted().let { it[it.size / 2] }) else 0.0
        }

        TransferResult(finalMbps, finalLoadedLat, samples, finalBytes)
    }

    private fun buildDownloadUrl(server: SpeedServer, workerIndex: Int): String {
        val base = server.downloadUrl
        val sep = if (base.contains("?")) "&" else "?"
        return when (server.provider) {
            ServerProvider.CLOUDFLARE -> {
                val bytes = 25_000_000L
                "${base}${sep}bytes=$bytes&w=$workerIndex&r=${System.nanoTime()}"
            }
            ServerProvider.LIBRESPEED -> {
                if (base.contains("ckSize=")) {
                    "${base}${sep}w=$workerIndex&r=${System.nanoTime()}"
                } else {
                    "${base}${sep}ckSize=100&w=$workerIndex&r=${System.nanoTime()}"
                }
            }
            ServerProvider.CUSTOM -> "${base}${sep}w=$workerIndex&r=${System.nanoTime()}"
        }
    }

    private fun createStreamingUploadBody(
        payloadSizeBytes: Long,
        isActiveCheck: () -> Boolean,
        onBytesWritten: (Long) -> Unit
    ): RequestBody = object : RequestBody() {
        override fun contentType() = "application/octet-stream".toMediaType()
        override fun contentLength(): Long = payloadSizeBytes

        override fun writeTo(sink: BufferedSink) {
            var remaining = payloadSizeBytes
            while (remaining > 0 && isActiveCheck()) {
                val toWrite = minOf(remaining, uploadChunkBuffer.size.toLong()).toInt()
                sink.write(uploadChunkBuffer, 0, toWrite)
                sink.flush()
                onBytesWritten(toWrite.toLong())
                remaining -= toWrite
            }
        }
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
