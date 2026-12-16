package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ServerProvider
import com.example.model.SpeedServer
import com.example.model.TestResult

@Entity(tableName = "test_results")
data class TestResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val serverId: String,
    val serverName: String,
    val serverLocation: String,
    val serverProvider: String,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val packetLossPercent: Double,
    val idleLatencyMs: Double,
    val downloadLoadedLatencyMs: Double,
    val uploadLoadedLatencyMs: Double,
    val dnsResponseMs: Double,
    val connectionType: String,
    val ispName: String?,
    val publicIp: String?
) {
    fun toDomain(): TestResult = TestResult(
        id = id,
        timestamp = timestamp,
        serverId = serverId,
        serverName = serverName,
        serverLocation = serverLocation,
        serverProvider = runCatching { ServerProvider.valueOf(serverProvider) }
            .getOrDefault(ServerProvider.CUSTOM),
        downloadMbps = downloadMbps,
        uploadMbps = uploadMbps,
        pingMs = pingMs,
        jitterMs = jitterMs,
        packetLossPercent = packetLossPercent,
        idleLatencyMs = idleLatencyMs,
        downloadLoadedLatencyMs = downloadLoadedLatencyMs,
        uploadLoadedLatencyMs = uploadLoadedLatencyMs,
        dnsResponseMs = dnsResponseMs,
        connectionType = connectionType,
        ispName = ispName,
        publicIp = publicIp
    )

    companion object {
        fun fromDomain(result: TestResult): TestResultEntity = TestResultEntity(
            id = result.id,
            timestamp = result.timestamp,
            serverId = result.serverId,
            serverName = result.serverName,
            serverLocation = result.serverLocation,
            serverProvider = result.serverProvider.name,
            downloadMbps = result.downloadMbps,
            uploadMbps = result.uploadMbps,
            pingMs = result.pingMs,
            jitterMs = result.jitterMs,
            packetLossPercent = result.packetLossPercent,
            idleLatencyMs = result.idleLatencyMs,
            downloadLoadedLatencyMs = result.downloadLoadedLatencyMs,
            uploadLoadedLatencyMs = result.uploadLoadedLatencyMs,
            dnsResponseMs = result.dnsResponseMs,
            connectionType = result.connectionType,
            ispName = result.ispName,
            publicIp = result.publicIp
        )
    }
}

@Entity(tableName = "custom_servers")
data class CustomServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val city: String,
    val provider: String,
    val host: String,
    val pingUrl: String,
    val downloadUrl: String,
    val uploadUrl: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): SpeedServer = SpeedServer(
        id = id,
        name = name,
        country = country,
        city = city,
        provider = runCatching { ServerProvider.valueOf(provider) }
            .getOrDefault(ServerProvider.CUSTOM),
        host = host,
        pingUrl = pingUrl,
        downloadUrl = downloadUrl,
        uploadUrl = uploadUrl,
        isCustom = true
    )

    companion object {
        fun fromDomain(server: SpeedServer): CustomServerEntity = CustomServerEntity(
            id = server.id,
            name = server.name,
            country = server.country,
            city = server.city,
            provider = server.provider.name,
            host = server.host,
            pingUrl = server.pingUrl,
            downloadUrl = server.downloadUrl,
            uploadUrl = server.uploadUrl
        )
    }
}
