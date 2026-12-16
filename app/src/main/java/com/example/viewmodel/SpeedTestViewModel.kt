package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.local.SpeedTestDatabase
import com.example.data.local.SpeedTestRepository
import com.example.i18n.stringsFor
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.DnsBenchmarkResult
import com.example.model.GaugeStyle
import com.example.model.LiveTestState
import com.example.model.NetworkTelemetry
import com.example.model.QualityEvaluation
import com.example.model.ServerProvider
import com.example.model.ServerStatus
import com.example.model.SpeedServer
import com.example.model.SpeedUnit
import com.example.model.TestPhase
import com.example.model.TestResult
import com.example.model.ThemeMode
import com.example.network.DnsBenchmarkService
import com.example.network.NetworkInfoProvider
import com.example.network.QualityEvaluator
import com.example.network.ResultExporter
import com.example.network.ServerVerifier
import com.example.network.SpeedTestEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SpeedTestViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SpeedTestDatabase.getInstance(application)
    private val repository = SpeedTestRepository(database.speedTestDao())
    private val preferencesRepo = PreferencesRepository(application)
    private val serverVerifier = ServerVerifier()
    private val dnsBenchmarkService = DnsBenchmarkService()
    private val speedTestEngine = SpeedTestEngine(serverVerifier, dnsBenchmarkService)
    private val networkInfoProvider = NetworkInfoProvider(application)

    val preferences: StateFlow<AppPreferences> = preferencesRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val testResults: StateFlow<List<TestResult>> = repository.testResults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val discoveredLibreSpeedServers = MutableStateFlow<List<SpeedServer>>(emptyList())
    private val serverStatusCache = MutableStateFlow<Map<String, SpeedServer>>(emptyMap())

    val servers: StateFlow<List<SpeedServer>> = combine(
        repository.customServers,
        discoveredLibreSpeedServers,
        serverStatusCache
    ) { custom, libre, statusMap ->
        val allBase = repository.builtInServers() + libre + custom
        allBase.distinctBy { it.id }.map { srv ->
            statusMap[srv.id]?.let { verified ->
                srv.copy(
                    status = verified.status,
                    pingMs = verified.pingMs,
                    jitterMs = verified.jitterMs,
                    lastCheckedAt = verified.lastCheckedAt,
                    errorMessage = verified.errorMessage
                )
            } ?: srv
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, repository.builtInServers())

    private val _selectedServerId = MutableStateFlow<String?>(null)
    val activeServer: StateFlow<SpeedServer?> = combine(
        servers,
        _selectedServerId,
        preferences
    ) { list, manualId, prefs ->
        val available = list.filter { it.status == ServerStatus.AVAILABLE }
        when {
            manualId != null -> list.find { it.id == manualId }
            prefs.autoSelectBestServer && available.isNotEmpty() -> {
                available.minByOrNull { it.pingMs ?: Double.MAX_VALUE }
            }
            else -> list.find { it.id == prefs.defaultServerId }
                ?: available.minByOrNull { it.pingMs ?: Double.MAX_VALUE }
                ?: list.firstOrNull()
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, repository.builtInServers().firstOrNull())

    private val _isVerifyingServers = MutableStateFlow(false)
    val isVerifyingServers: StateFlow<Boolean> = _isVerifyingServers.asStateFlow()

    private val _liveTestState = MutableStateFlow(LiveTestState())
    val liveTestState: StateFlow<LiveTestState> = _liveTestState.asStateFlow()

    private val _networkTelemetry = MutableStateFlow(NetworkTelemetry())
    val networkTelemetry: StateFlow<NetworkTelemetry> = _networkTelemetry.asStateFlow()

    private val _dnsBenchmark = MutableStateFlow(DnsBenchmarkResult())
    val dnsBenchmark: StateFlow<DnsBenchmarkResult> = _dnsBenchmark.asStateFlow()

    val qualityEvaluation: StateFlow<QualityEvaluation?> = combine(
        _liveTestState,
        testResults
    ) { live, history ->
        when {
            live.phase == TestPhase.COMPLETE -> QualityEvaluator.evaluate(
                downloadMbps = live.downloadMbps,
                uploadMbps = live.uploadMbps,
                pingMs = live.pingMs,
                jitterMs = live.jitterMs,
                packetLossPercent = live.packetLossPercent,
                loadedLatencyMs = maxOf(live.downloadLoadedLatencyMs, live.uploadLoadedLatencyMs)
            )
            history.isNotEmpty() -> {
                val latest = history.first()
                QualityEvaluator.evaluate(
                    downloadMbps = latest.downloadMbps,
                    uploadMbps = latest.uploadMbps,
                    pingMs = latest.pingMs,
                    jitterMs = latest.jitterMs,
                    packetLossPercent = latest.packetLossPercent,
                    loadedLatencyMs = maxOf(latest.downloadLoadedLatencyMs, latest.uploadLoadedLatencyMs)
                )
            }
            else -> null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private var activeTestJob: Job? = null

    init {
        refreshNetworkInfo()
        verifyAllServers(discoverRemote = true)
    }

    fun refreshNetworkInfo() {
        viewModelScope.launch {
            val base = networkInfoProvider.readSystemNetworkTelemetry()
            val prefs = preferences.first()
            if (base.isConnected && prefs.allowPublicIpLookup) {
                _networkTelemetry.value = base.copy(isLoadingPublicMeta = true)
                _networkTelemetry.value = networkInfoProvider.fetchPublicMetadata(base)
            } else {
                _networkTelemetry.value = base
            }
        }
    }

    fun runIndependentDnsBenchmark() {
        if (_dnsBenchmark.value.isRunning) return
        viewModelScope.launch {
            _dnsBenchmark.update { it.copy(isRunning = true, error = null) }
            val result = dnsBenchmarkService.measureCloudflare1111()
            _dnsBenchmark.value = result
        }
    }

    fun verifyAllServers(discoverRemote: Boolean = true) {
        if (_isVerifyingServers.value) return
        viewModelScope.launch {
            _isVerifyingServers.value = true
            try {
                if (discoverRemote && discoveredLibreSpeedServers.value.isEmpty()) {
                    val discovered = serverVerifier.discoverLibreSpeedServers(limit = 8)
                    if (discovered.isNotEmpty()) {
                        discoveredLibreSpeedServers.value = discovered
                    }
                }
                val currentList = servers.value
                // Mark all checking
                serverStatusCache.update { cache ->
                    cache.toMutableMap().apply {
                        currentList.forEach { put(it.id, it.copy(status = ServerStatus.CHECKING)) }
                    }
                }
                val verified = serverVerifier.verifyAllServers(currentList)
                serverStatusCache.update { cache ->
                    cache.toMutableMap().apply {
                        verified.forEach { put(it.id, it) }
                    }
                }
            } finally {
                _isVerifyingServers.value = false
            }
        }
    }

    fun selectServer(server: SpeedServer) {
        if (server.status != ServerStatus.AVAILABLE) return
        _selectedServerId.value = server.id
        viewModelScope.launch {
            preferencesRepo.setDefaultServerId(server.id)
        }
    }

    suspend fun addAndVerifyCustomServer(
        name: String,
        city: String,
        country: String,
        provider: ServerProvider,
        baseUrl: String,
        pingUrl: String,
        downloadUrl: String,
        uploadUrl: String
    ): Result<SpeedServer> {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val resolvedPing = if (provider == ServerProvider.LIBRESPEED) "$cleanBase/empty.php" else pingUrl.trim()
        val resolvedDl = if (provider == ServerProvider.LIBRESPEED) "$cleanBase/garbage.php" else downloadUrl.trim()
        val resolvedUl = if (provider == ServerProvider.LIBRESPEED) "$cleanBase/empty.php" else uploadUrl.trim()

        if (resolvedPing.isBlank() || resolvedDl.isBlank() || resolvedUl.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing endpoint URLs"))
        }

        val host = runCatching { java.net.URI(resolvedPing).host ?: resolvedPing }.getOrDefault(resolvedPing)
        val candidate = SpeedServer(
            id = "custom-${System.currentTimeMillis()}",
            name = name.trim().ifBlank { host },
            country = country.trim().ifBlank { "Private" },
            city = city.trim().ifBlank { "Custom Node" },
            provider = provider,
            host = host,
            pingUrl = resolvedPing,
            downloadUrl = resolvedDl,
            uploadUrl = resolvedUl,
            isCustom = true,
            status = ServerStatus.CHECKING
        )

        val verified = serverVerifier.verifyServer(candidate)
        if (verified.status != ServerStatus.AVAILABLE) {
            return Result.failure(IllegalStateException(verified.errorMessage ?: "Verification failed"))
        }

        repository.saveCustomServer(verified)
        serverStatusCache.update { it + (verified.id to verified) }
        _selectedServerId.value = verified.id
        return Result.success(verified)
    }

    fun deleteCustomServer(serverId: String) {
        viewModelScope.launch {
            repository.deleteCustomServer(serverId)
            serverStatusCache.update { it - serverId }
            if (_selectedServerId.value == serverId) {
                _selectedServerId.value = null
            }
        }
    }

    fun startOrStopTest() {
        val phase = _liveTestState.value.phase
        if (phase == TestPhase.VERIFYING_SERVER ||
            phase == TestPhase.DNS_CHECK ||
            phase == TestPhase.PING_JITTER ||
            phase == TestPhase.DOWNLOAD ||
            phase == TestPhase.UPLOAD
        ) {
            activeTestJob?.cancel()
            activeTestJob = null
            _liveTestState.update { it.copy(phase = TestPhase.CANCELLED, progress = 0f) }
            return
        }

        val currentServers = servers.value
        val available = currentServers.filter { it.status == ServerStatus.AVAILABLE }
            .sortedBy { it.pingMs ?: Double.MAX_VALUE }
        val primary = activeServer.value ?: available.firstOrNull() ?: currentServers.firstOrNull() ?: return
        val backups = (available + currentServers).distinctBy { it.id }

        val strings = stringsFor(preferences.value.language)

        activeTestJob = viewModelScope.launch {
            refreshNetworkInfo()
            speedTestEngine.runSpeedTest(
                preferredServer = primary,
                backupServers = backups,
                failoverLabelPrefix = strings.failoverNoticePrefix
            ).collect { newState ->
                _liveTestState.value = newState
                if (newState.phase == TestPhase.COMPLETE) {
                    newState.activeServer?.let { srv ->
                        serverStatusCache.update { it + (srv.id to srv) }
                    }
                    if (newState.dnsResponseMs > 0.0) {
                        _dnsBenchmark.update {
                            it.copy(
                                responseMs = newState.dnsResponseMs,
                                timestamp = System.currentTimeMillis()
                            )
                        }
                    }
                    persistResultIfEnabled(newState)
                }
            }
        }
    }

    private suspend fun persistResultIfEnabled(state: LiveTestState) {
        val prefs = preferences.first()
        if (!prefs.autoSaveResults) return
        val srv = state.activeServer ?: return
        val net = _networkTelemetry.value
        val result = TestResult(
            timestamp = System.currentTimeMillis(),
            serverId = srv.id,
            serverName = srv.name,
            serverLocation = listOf(srv.city, srv.country).filter { it.isNotBlank() }.joinToString(", "),
            serverProvider = srv.provider,
            downloadMbps = state.downloadMbps,
            uploadMbps = state.uploadMbps,
            pingMs = state.pingMs,
            jitterMs = state.jitterMs,
            packetLossPercent = state.packetLossPercent,
            idleLatencyMs = state.idleLatencyMs,
            downloadLoadedLatencyMs = state.downloadLoadedLatencyMs,
            uploadLoadedLatencyMs = state.uploadLoadedLatencyMs,
            dnsResponseMs = state.dnsResponseMs,
            connectionType = net.connectionType,
            ispName = net.isp,
            publicIp = if (prefs.storeIpInHistory) net.publicIp else null
        )
        repository.saveTestResult(result)
    }

    fun deleteTestResult(id: Long) {
        viewModelScope.launch { repository.deleteTestResult(id) }
    }

    fun clearAllResults() {
        viewModelScope.launch { repository.clearAllResults() }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            val list = testResults.value
            if (list.isNotEmpty()) ResultExporter.exportCsvAndShare(context, list)
        }
    }

    fun exportJson(context: Context) {
        viewModelScope.launch {
            val list = testResults.value
            if (list.isNotEmpty()) ResultExporter.exportJsonAndShare(context, list)
        }
    }

    fun shareResultCard(context: Context, result: TestResult) {
        viewModelScope.launch {
            ResultExporter.shareResultAsImage(context, result, preferences.value.speedUnit)
        }
    }

    // Settings mutations
    fun setLanguage(language: AppLanguage) = viewModelScope.launch { preferencesRepo.setLanguage(language) }
    fun setSpeedUnit(unit: SpeedUnit) = viewModelScope.launch { preferencesRepo.setSpeedUnit(unit) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepo.setThemeMode(mode) }
    fun setAccentPalette(palette: AccentPalette) = viewModelScope.launch { preferencesRepo.setAccentPalette(palette) }
    fun setGaugeStyle(style: GaugeStyle) = viewModelScope.launch { preferencesRepo.setGaugeStyle(style) }
    fun setGlassEffects(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setGlassEffectsEnabled(enabled) }
    fun setAnimations(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setAnimationsEnabled(enabled) }
    fun setTiltReflection(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setTiltReflectionEnabled(enabled) }
    fun setAutoSelectServer(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setAutoSelectBestServer(enabled)
        if (enabled) _selectedServerId.value = null
    }
    fun setAutoSaveResults(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setAutoSaveResults(enabled) }
    fun setAllowPublicIpLookup(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setAllowPublicIpLookup(enabled)
        if (!enabled) {
            _networkTelemetry.update { it.copy(publicIp = null, isp = null, country = null, city = null, colo = null) }
        } else {
            refreshNetworkInfo()
        }
    }
    fun setStoreIpInHistory(enabled: Boolean) = viewModelScope.launch { preferencesRepo.setStoreIpInHistory(enabled) }
}
