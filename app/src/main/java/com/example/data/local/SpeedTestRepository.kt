package com.example.data.local

import com.example.model.ServerProvider
import com.example.model.SpeedServer
import com.example.model.TestResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SpeedTestRepository(private val dao: SpeedTestDao) {

    val testResults: Flow<List<TestResult>> = dao.observeTestResults()
        .map { list -> list.map { it.toDomain() } }

    val customServers: Flow<List<SpeedServer>> = dao.observeCustomServers()
        .map { list -> list.map { it.toDomain() } }

    suspend fun saveTestResult(result: TestResult): Long {
        return dao.insertTestResult(TestResultEntity.fromDomain(result))
    }

    suspend fun deleteTestResult(id: Long) {
        dao.deleteTestResultById(id)
    }

    suspend fun clearAllResults() {
        dao.deleteAllTestResults()
    }

    suspend fun saveCustomServer(server: SpeedServer) {
        dao.insertCustomServer(CustomServerEntity.fromDomain(server))
    }

    suspend fun deleteCustomServer(id: String) {
        dao.deleteCustomServerById(id)
    }

    /**
     * Curated global public speed test nodes (Cloudflare Anycast + public LibreSpeed nodes).
     * Every server remains UNCHECKED until verified by ServerVerifier via real HTTP probes.
     */
    fun builtInServers(): List<SpeedServer> = listOf(
        SpeedServer(
            id = "cf-global",
            name = "Cloudflare Speed Edge",
            country = "Global Anycast",
            city = "Nearest Edge PoP",
            provider = ServerProvider.CLOUDFLARE,
            host = "speed.cloudflare.com",
            pingUrl = "https://speed.cloudflare.com/__down?bytes=0",
            downloadUrl = "https://speed.cloudflare.com/__down",
            uploadUrl = "https://speed.cloudflare.com/__up",
            isCustom = false
        ),
        libreSpeedNode(
            id = "ls-clouvider-lon",
            name = "Clouvider London",
            city = "London",
            country = "United Kingdom",
            base = "https://lon.speedtest.clouvider.net/backend"
        ),
        libreSpeedNode(
            id = "ls-clouvider-fra",
            name = "Clouvider Frankfurt",
            city = "Frankfurt",
            country = "Germany",
            base = "https://fra.speedtest.clouvider.net/backend"
        ),
        libreSpeedNode(
            id = "ls-clouvider-ams",
            name = "Clouvider Amsterdam",
            city = "Amsterdam",
            country = "Netherlands",
            base = "https://ams.speedtest.clouvider.net/backend"
        ),
        libreSpeedNode(
            id = "ls-clouvider-nyc",
            name = "Clouvider New York",
            city = "New York",
            country = "United States",
            base = "https://nyc.speedtest.clouvider.net/backend"
        ),
        libreSpeedNode(
            id = "ls-clouvider-atl",
            name = "Clouvider Atlanta",
            city = "Atlanta",
            country = "United States",
            base = "https://atl.speedtest.clouvider.net/backend"
        ),
        libreSpeedNode(
            id = "ls-clouvider-la",
            name = "Clouvider Los Angeles",
            city = "Los Angeles",
            country = "United States",
            base = "https://la.speedtest.clouvider.net/backend"
        )
    )

    private fun libreSpeedNode(
        id: String,
        name: String,
        city: String,
        country: String,
        base: String
    ): SpeedServer {
        val clean = base.trimEnd('/')
        val host = runCatching { java.net.URI(clean).host ?: clean }.getOrDefault(clean)
        return SpeedServer(
            id = id,
            name = name,
            country = country,
            city = city,
            provider = ServerProvider.LIBRESPEED,
            host = host,
            pingUrl = "$clean/empty.php",
            downloadUrl = "$clean/garbage.php",
            uploadUrl = "$clean/empty.php",
            isCustom = false
        )
    }
}
