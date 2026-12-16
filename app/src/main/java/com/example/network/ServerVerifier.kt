package com.example.network

import com.example.model.ServerProvider
import com.example.model.ServerStatus
import com.example.model.SpeedServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

class ServerVerifier {

    private class TimingHolder {
        var reqEndNs: Long = 0L
        var respStartNs: Long = 0L
    }

    private val probeClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(16, 1, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectTimeout(4500, TimeUnit.MILLISECONDS)
        .readTimeout(4500, TimeUnit.MILLISECONDS)
        .writeTimeout(4500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    /**
     * Fetches real public LibreSpeed server entries from LibreSpeed's public directory.
     * Uses standard User-Agent and tries multiple official endpoints.
     */
    suspend fun discoverLibreSpeedServers(limit: Int = 18): List<SpeedServer> = withContext(Dispatchers.IO) {
        val directoryUrls = listOf(
            "https://librespeed.org/backend-servers/servers.php",
            "https://librespeed.org/servers.json"
        )
        for (url in directoryUrls) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SpeedTestLiquidGlass/1.0")
                .header("Accept", "application/json")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build()

            val parsed = runCatching {
                probeClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val raw = response.body?.string() ?: return@use emptyList()
                    parseLibreSpeedDirectory(raw, limit)
                }
            }.getOrDefault(emptyList())

            if (parsed.isNotEmpty()) return@withContext parsed
        }
        emptyList()
    }

    internal fun parseLibreSpeedDirectory(json: String, limit: Int): List<SpeedServer> {
        val array = JSONArray(json)
        val result = mutableListOf<SpeedServer>()
        for (i in 0 until array.length()) {
            if (result.size >= limit) break
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            var base = obj.optString("server").trim()
            if (name.isBlank() || base.isBlank()) continue
            if (base.startsWith("//")) base = "https:$base"
            if (!base.startsWith("https://")) continue

            val dlRel = obj.optString("dlURL", "garbage.php").trim()
            val ulRel = obj.optString("ulURL", "empty.php").trim()
            val pingRel = obj.optString("pingURL", "empty.php").trim()

            val baseNormalized = if (base.endsWith("/")) base else "$base/"
            val dlUrl = resolveEndpoint(baseNormalized, dlRel)
            val ulUrl = resolveEndpoint(baseNormalized, ulRel)
            val pingUrl = resolveEndpoint(baseNormalized, pingRel)
            val host = runCatching { URI(baseNormalized).host ?: baseNormalized }.getOrDefault(baseNormalized)

            val (city, country) = parseLocationFromName(name)
            result.add(
                SpeedServer(
                    id = "ls-${host.hashCode()}-${result.size}",
                    name = name,
                    country = country,
                    city = city,
                    provider = ServerProvider.LIBRESPEED,
                    host = host,
                    pingUrl = pingUrl,
                    downloadUrl = dlUrl,
                    uploadUrl = ulUrl,
                    isCustom = false,
                    status = ServerStatus.UNCHECKED
                )
            )
        }
        return result
    }

    private fun resolveEndpoint(baseWithSlash: String, rel: String): String {
        return when {
            rel.startsWith("http://") || rel.startsWith("https://") -> rel
            rel.startsWith("//") -> "https:$rel"
            rel.startsWith("/") -> {
                val uri = URI(baseWithSlash)
                "${uri.scheme}://${uri.authority}$rel"
            }
            else -> "$baseWithSlash$rel"
        }
    }

    private fun parseLocationFromName(name: String): Pair<String, String> {
        val parenCleaned = name.substringBefore("(").trim()
        val parts = parenCleaned.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> parts[0] to parts[1]
            parts.size == 1 -> parts[0] to "Public Node"
            else -> name to "Public Node"
        }
    }

    suspend fun verifyServer(server: SpeedServer): SpeedServer = withContext(Dispatchers.IO) {
        // For LibreSpeed servers, if /backend/empty.php gives 404, try root /empty.php fallback
        var resolvedServer = server
        val candidatePingUrls = buildList {
            add(server.pingUrl)
            if (server.provider == ServerProvider.LIBRESPEED && server.pingUrl.contains("/backend/")) {
                add(server.pingUrl.replace("/backend/", "/"))
            }
        }

        var workingPingUrl: String? = null
        var lastError: String? = null
        val rtts = mutableListOf<Double>()

        for (pingCandidate in candidatePingUrls) {
            rtts.clear()
            // 2 warmup probes + 4 measured RTT probes using EventListener for accurate wire RTT
            for (attempt in 0 until 6) {
                val timing = TimingHolder()
                val timedClient = probeClient.newBuilder()
                    .eventListener(object : EventListener() {
                        override fun requestHeadersEnd(call: Call, request: Request) {
                            timing.reqEndNs = System.nanoTime()
                        }

                        override fun responseHeadersStart(call: Call) {
                            timing.respStartNs = System.nanoTime()
                        }
                    })
                    .build()

                val probeUrl = appendCacheBuster(pingCandidate)
                val request = Request.Builder()
                    .url(probeUrl)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .get()
                    .build()

                val fallbackStartNs = System.nanoTime()
                try {
                    timedClient.newCall(request).execute().use { response ->
                        response.body?.close()
                        val fallbackMs = (System.nanoTime() - fallbackStartNs) / 1_000_000.0
                        val wireMs = if (timing.respStartNs > timing.reqEndNs && timing.reqEndNs > 0L) {
                            (timing.respStartNs - timing.reqEndNs) / 1_000_000.0
                        } else {
                            fallbackMs
                        }
                        if (response.isSuccessful || response.code == 204) {
                            if (attempt >= 2) rtts.add(wireMs)
                        } else {
                            lastError = "HTTP ${response.code}"
                        }
                    }
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Connection failed"
                }
            }
            if (rtts.size >= 2) {
                workingPingUrl = pingCandidate
                if (pingCandidate != server.pingUrl && server.provider == ServerProvider.LIBRESPEED) {
                    resolvedServer = server.copy(
                        pingUrl = pingCandidate,
                        downloadUrl = server.downloadUrl.replace("/backend/", "/"),
                        uploadUrl = server.uploadUrl.replace("/backend/", "/")
                    )
                }
                break
            }
        }

        if (workingPingUrl != null && rtts.size >= 2) {
            val sorted = rtts.sorted()
            val medianPing = sorted[sorted.size / 2]
            val jitter = sorted.zipWithNext { a, b -> abs(a - b) }.average()
            resolvedServer.copy(
                status = ServerStatus.AVAILABLE,
                pingMs = (medianPing * 10.0).roundToInt() / 10.0,
                jitterMs = (jitter * 10.0).roundToInt() / 10.0,
                lastCheckedAt = System.currentTimeMillis(),
                errorMessage = null
            )
        } else {
            resolvedServer.copy(
                status = ServerStatus.UNAVAILABLE,
                pingMs = null,
                jitterMs = null,
                lastCheckedAt = System.currentTimeMillis(),
                errorMessage = lastError ?: "No response"
            )
        }
    }

    suspend fun verifyAllServers(servers: List<SpeedServer>): List<SpeedServer> = coroutineScope {
        servers.map { server ->
            async { verifyServer(server) }
        }.awaitAll()
    }

    private fun appendCacheBuster(url: String): String {
        val sep = if (url.contains("?")) "&" else "?"
        return "$url${sep}cb=${System.nanoTime()}"
    }
}
