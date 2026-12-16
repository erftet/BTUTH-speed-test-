package com.example.model

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية")
}

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

enum class AccentPalette(val id: String) {
    AQUA_SAPPHIRE("aqua"),
    PRISM_CYAN("cyan"),
    EMERALD_PULSE("emerald"),
    SUNSET_CORAL("coral"),
    VIOLET_FROST("violet")
}

enum class GaugeStyle(val id: String) {
    LIQUID_ARC("liquid_arc"),
    NEON_HALO("neon_halo"),
    PRECISION_DIAL("precision_dial")
}

enum class SpeedUnit(val id: String) {
    MBPS("mbps"),
    MB_PER_SEC("mbs")
}

enum class ServerProvider {
    CLOUDFLARE,
    LIBRESPEED,
    CUSTOM
}

enum class ServerStatus {
    UNCHECKED,
    CHECKING,
    AVAILABLE,
    UNAVAILABLE
}

data class SpeedServer(
    val id: String,
    val name: String,
    val country: String,
    val city: String,
    val provider: ServerProvider,
    val host: String,
    val pingUrl: String,
    val downloadUrl: String,
    val uploadUrl: String,
    val isCustom: Boolean = false,
    val status: ServerStatus = ServerStatus.UNCHECKED,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val lastCheckedAt: Long = 0L,
    val errorMessage: String? = null
)

enum class TestPhase {
    IDLE,
    VERIFYING_SERVER,
    DNS_CHECK,
    PING_JITTER,
    DOWNLOAD,
    UPLOAD,
    COMPLETE,
    CANCELLED,
    ERROR
}

data class SpeedSample(
    val elapsedMs: Long,
    val speedMbps: Double,
    val phase: TestPhase
)

data class LiveTestState(
    val phase: TestPhase = TestPhase.IDLE,
    val progress: Float = 0f,
    val currentSpeedMbps: Double = 0.0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val pingMs: Double = 0.0,
    val jitterMs: Double = 0.0,
    val packetLossPercent: Double = 0.0,
    val idleLatencyMs: Double = 0.0,
    val downloadLoadedLatencyMs: Double = 0.0,
    val uploadLoadedLatencyMs: Double = 0.0,
    val dnsResponseMs: Double = 0.0,
    val downloadSamples: List<SpeedSample> = emptyList(),
    val uploadSamples: List<SpeedSample> = emptyList(),
    val activeServer: SpeedServer? = null,
    val failoverNotice: String? = null,
    val errorMessage: String? = null,
    val bytesTransferred: Long = 0L
)

data class TestResult(
    val id: Long = 0L,
    val timestamp: Long,
    val serverId: String,
    val serverName: String,
    val serverLocation: String,
    val serverProvider: ServerProvider,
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
)

enum class QualityTier {
    EXCELLENT, GOOD, FAIR, POOR
}

data class QualityCategoryScore(
    val tier: QualityTier,
    val scorePercent: Int,
    val detailHint: String
)

data class QualityEvaluation(
    val overallScore: Int,
    val overallTier: QualityTier,
    val gaming: QualityCategoryScore,
    val streaming: QualityCategoryScore,
    val videoCalls: QualityCategoryScore,
    val browsing: QualityCategoryScore
)

data class DnsBenchmarkResult(
    val resolverName: String = "Cloudflare 1.1.1.1",
    val endpoint: String = "https://1.1.1.1/dns-query",
    val responseMs: Double? = null,
    val minMs: Double? = null,
    val maxMs: Double? = null,
    val resolvedAddress: String? = null,
    val isRunning: Boolean = false,
    val timestamp: Long = 0L,
    val error: String? = null
)

data class NetworkTelemetry(
    val isConnected: Boolean = false,
    val isValidatedInternet: Boolean = false,
    val isMetered: Boolean = false,
    val connectionType: String = "Disconnected",
    val transportKind: TransportKind = TransportKind.NONE,
    val wifiFrequencyMhz: Int? = null,
    val wifiBandLabel: String? = null,
    val wifiSignalDbm: Int? = null,
    val wifiSignalPercent: Int? = null,
    val linkSpeedMbps: Int? = null,
    val downstreamEstimateKbps: Int? = null,
    val upstreamEstimateKbps: Int? = null,
    val ipv4Addresses: List<String> = emptyList(),
    val ipv6Addresses: List<String> = emptyList(),
    val dnsServers: List<String> = emptyList(),
    val publicIp: String? = null,
    val isp: String? = null,
    val country: String? = null,
    val city: String? = null,
    val colo: String? = null,
    val isLoadingPublicMeta: Boolean = false,
    val publicMetaError: String? = null,
    val permissionNote: String? = null
)

enum class TransportKind {
    WIFI, CELLULAR_5G, CELLULAR_4G, CELLULAR_OTHER, ETHERNET, VPN, NONE
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val speedUnit: SpeedUnit = SpeedUnit.MBPS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPalette: AccentPalette = AccentPalette.AQUA_SAPPHIRE,
    val gaugeStyle: GaugeStyle = GaugeStyle.LIQUID_ARC,
    val glassEffectsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val tiltReflectionEnabled: Boolean = true,
    val autoSelectBestServer: Boolean = true,
    val defaultServerId: String = "cf-global",
    val autoSaveResults: Boolean = true,
    val allowPublicIpLookup: Boolean = true,
    val storeIpInHistory: Boolean = false
)
