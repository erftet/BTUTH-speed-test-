package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SpeedTestDatabase
import com.example.data.local.SpeedTestRepository
import com.example.model.QualityTier
import com.example.model.ServerProvider
import com.example.model.TestResult
import com.example.network.QualityEvaluator
import com.example.network.ServerVerifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpeedTestUnitTests {

    private lateinit var db: SpeedTestDatabase
    private lateinit var repo: SpeedTestRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SpeedTestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SpeedTestRepository(db.speedTestDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun qualityEvaluator_highSpeedLowLatency_returnsExcellent() {
        val eval = QualityEvaluator.evaluate(
            downloadMbps = 250.0,
            uploadMbps = 95.0,
            pingMs = 14.0,
            jitterMs = 2.0,
            packetLossPercent = 0.0,
            loadedLatencyMs = 22.0
        )
        assertEquals(QualityTier.EXCELLENT, eval.overallTier)
        assertEquals(QualityTier.EXCELLENT, eval.gaming.tier)
        assertEquals(QualityTier.EXCELLENT, eval.streaming.tier)
        assertTrue(eval.overallScore >= 85)
    }

    @Test
    fun qualityEvaluator_highLossAndLatency_degradesGamingScore() {
        val eval = QualityEvaluator.evaluate(
            downloadMbps = 18.0,
            uploadMbps = 3.0,
            pingMs = 135.0,
            jitterMs = 32.0,
            packetLossPercent = 4.0,
            loadedLatencyMs = 240.0
        )
        assertEquals(QualityTier.POOR, eval.gaming.tier)
    }

    @Test
    fun serverVerifier_parsesLibreSpeedDirectoryJsonCorrectly() {
        val sampleJson = """
            [
              {
                "name": "Frankfurt, Germany (LibreSpeed)",
                "server": "//fra.example.org/backend/",
                "dlURL": "garbage.php",
                "ulURL": "empty.php",
                "pingURL": "empty.php"
              },
              {
                "name": "Insecure HTTP Node",
                "server": "http://insecure.example.org/",
                "dlURL": "garbage.php",
                "ulURL": "empty.php",
                "pingURL": "empty.php"
              }
            ]
        """.trimIndent()

        val verifier = ServerVerifier()
        val parsed = verifier.parseLibreSpeedDirectory(sampleJson, limit = 5)
        assertEquals(1, parsed.size)
        val node = parsed.first()
        assertEquals("Frankfurt", node.city)
        assertEquals("Germany", node.country)
        assertEquals("https://fra.example.org/backend/garbage.php", node.downloadUrl)
        assertEquals("https://fra.example.org/backend/empty.php", node.uploadUrl)
    }

    @Test
    fun roomRepository_savesAndDeletesResults() = runBlocking {
        val result = TestResult(
            timestamp = 1700000000000L,
            serverId = "cf-global",
            serverName = "Cloudflare Speed Edge",
            serverLocation = "Nearest Edge PoP, Global Anycast",
            serverProvider = ServerProvider.CLOUDFLARE,
            downloadMbps = 185.4,
            uploadMbps = 64.2,
            pingMs = 18.5,
            jitterMs = 2.1,
            packetLossPercent = 0.0,
            idleLatencyMs = 18.5,
            downloadLoadedLatencyMs = 31.0,
            uploadLoadedLatencyMs = 29.0,
            dnsResponseMs = 14.2,
            connectionType = "Wi-Fi",
            ispName = "Example Fiber",
            publicIp = null
        )

        val insertedId = repo.saveTestResult(result)
        val stored = repo.testResults.first()
        assertEquals(1, stored.size)
        assertEquals(185.4, stored.first().downloadMbps, 0.01)

        repo.deleteTestResult(insertedId)
        val afterDelete = repo.testResults.first()
        assertTrue(afterDelete.isEmpty())
    }
}
