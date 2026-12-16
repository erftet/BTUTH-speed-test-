package com.example.network

import com.example.model.DnsBenchmarkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class DnsBenchmarkService(
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()
) {
    suspend fun measureCloudflare1111(): DnsBenchmarkResult = withContext(Dispatchers.IO) {
        val url = "https://1.1.1.1/dns-query?name=cloudflare.com&type=A"
        val samples = mutableListOf<Double>()
        var resolvedIp: String? = null
        var lastError: String? = null

        // 1 warmup + 4 measured probes for realistic DoH latency
        for (i in 0 until 5) {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build()

            val startNs = System.nanoTime()
            try {
                baseClient.newCall(request).execute().use { response ->
                    val body = response.body?.string()
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
                    if (response.isSuccessful && !body.isNullOrBlank()) {
                        if (resolvedIp == null) {
                            resolvedIp = parseResolvedIp(body)
                        }
                        if (i > 0) { // Skip TLS handshake warmup for steady-state DNS response time
                            samples.add(elapsedMs)
                        }
                    } else {
                        lastError = "HTTP ${response.code}"
                    }
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "DNS request failed"
            }
        }

        if (samples.isEmpty()) {
            DnsBenchmarkResult(
                resolverName = "Cloudflare 1.1.1.1",
                endpoint = "https://1.1.1.1/dns-query",
                responseMs = null,
                timestamp = System.currentTimeMillis(),
                error = lastError ?: "Unreachable"
            )
        } else {
            val sorted = samples.sorted()
            val median = sorted[sorted.size / 2]
            DnsBenchmarkResult(
                resolverName = "Cloudflare 1.1.1.1",
                endpoint = "https://1.1.1.1/dns-query",
                responseMs = (median * 10.0).roundToInt() / 10.0,
                minMs = (sorted.first() * 10.0).roundToInt() / 10.0,
                maxMs = (sorted.last() * 10.0).roundToInt() / 10.0,
                resolvedAddress = resolvedIp,
                timestamp = System.currentTimeMillis(),
                error = null
            )
        }
    }

    private fun parseResolvedIp(jsonText: String): String? {
        return runCatching {
            val obj = JSONObject(jsonText)
            val answers = obj.optJSONArray("Answer") ?: return null
            for (i in 0 until answers.length()) {
                val ans = answers.optJSONObject(i) ?: continue
                if (ans.optInt("type", 0) == 1) {
                    val data = ans.optString("data")
                    if (data.isNotBlank()) return data
                }
            }
            null
        }.getOrNull()
    }
}
