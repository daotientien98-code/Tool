package com.example.ui

import android.app.Application
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PredictionResult
import com.example.core.RoadPredictor
import com.example.core.XorDecoder
import com.example.data.ApiUrlValidator
import com.example.data.AppSettings
import com.example.data.FetchTablesOutcome
import com.example.data.ParseOutcome
import com.example.data.SettingsStore
import com.example.data.TablesParser
import com.example.data.ToolSaiGonClient
import com.example.model.ConnectionBadgeState
import com.example.model.DataSource
import com.example.model.RoadSide
import com.example.model.TableRecord
import com.example.model.TableStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RoadViewMode {
    BEADS,
    BIG_ROAD
}

data class MainUiState(
    val tables: List<TableRecord> = emptyList(),
    val selectedTableId: String = "",
    val selectedTable: TableRecord? = null,
    val decodedRoad: List<RoadSide> = emptyList(),
    val effectiveStats: TableStats = TableStats(0, 0, 0),
    val prediction: PredictionResult = RoadPredictor.predict(emptyList()),
    val connectionState: ConnectionBadgeState = ConnectionBadgeState.Connecting,
    val dataSource: DataSource = DataSource.ONLINE,
    val isRefreshing: Boolean = false,
    val autoRefresh: Boolean = true,
    val pollIntervalSec: Int = 3,
    val apiUrl: String = ApiUrlValidator.DEFAULT_API_URL,
    val bearerToken: String = "",
    val hasCookie: Boolean = false,
    val roadViewMode: RoadViewMode = RoadViewMode.BIG_ROAD,
    val showWebLoginDialog: Boolean = false,
    val lastUpdatedMillis: Long? = null,
    // Lab state
    val labBase64: String = "",
    val labKey: String = "42",
    val labDecodedRoad: List<RoadSide> = emptyList(),
    val labDecodedRaw: String = "",
    val labPrediction: PredictionResult = RoadPredictor.predict(emptyList()),
    val labJsonInput: String = ""
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val apiClient = ToolSaiGonClient()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var pollingJob: Job? = null
    private var settingsSnapshot = AppSettings()
    private var webViewInitialized = false

    init {
        viewModelScope.launch {
            settingsSnapshot = settingsStore.settingsFlow.first()
            _uiState.update {
                it.copy(
                    selectedTableId = settingsSnapshot.selectedTableId,
                    autoRefresh = settingsSnapshot.autoRefresh,
                    pollIntervalSec = settingsSnapshot.pollIntervalSec,
                    apiUrl = settingsSnapshot.apiUrl,
                    bearerToken = settingsSnapshot.bearerToken,
                    hasCookie = settingsSnapshot.sessionCookie.isNotBlank()
                )
            }
            refreshTables()
            if (settingsSnapshot.autoRefresh) {
                startPolling()
            }
        }
    }

    private fun readCookieForUrl(apiUrl: String): String {
        if (!webViewInitialized) return ""
        return try {
            val origin = ApiUrlValidator.normalizeOrigin(apiUrl)
            CookieManager.getInstance().getCookie(origin).orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = (_uiState.value.pollIntervalSec.coerceIn(2, 30)) * 1000L
                delay(intervalMs)
                if (_uiState.value.autoRefresh && !_uiState.value.isRefreshing) {
                    refreshTables(silent = true)
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun toggleAutoRefresh() {
        val next = !_uiState.value.autoRefresh
        _uiState.update { it.copy(autoRefresh = next) }
        viewModelScope.launch {
            settingsStore.setAutoRefresh(next)
        }
        if (next) {
            refreshTables()
            startPolling()
        } else {
            stopPolling()
        }
    }

    fun setPollInterval(seconds: Int) {
        val safe = seconds.coerceIn(2, 30)
        _uiState.update { it.copy(pollIntervalSec = safe) }
        viewModelScope.launch { settingsStore.setPollIntervalSec(safe) }
        if (_uiState.value.autoRefresh) {
            startPolling()
        }
    }

    fun setRoadViewMode(mode: RoadViewMode) {
        _uiState.update { it.copy(roadViewMode = mode) }
    }

    fun selectTable(tableId: String) {
        viewModelScope.launch { settingsStore.setSelectedTableId(tableId) }
        _uiState.update { state ->
            applySelection(state.copy(selectedTableId = tableId), state.tables, state.dataSource)
        }
    }

    fun refreshTables(silent: Boolean = false) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshing = true,
                    connectionState = if (!silent && state.tables.isEmpty()) {
                        ConnectionBadgeState.Connecting
                    } else state.connectionState
                )
            }

            val currentSettings = _uiState.value
            val webCookie = readCookieForUrl(currentSettings.apiUrl)
            val cookieHeader = webCookie.ifBlank { settingsSnapshot.sessionCookie }

            when (val outcome = apiClient.fetchTables(currentSettings.apiUrl, cookieHeader, currentSettings.bearerToken)) {
                is FetchTablesOutcome.Success -> {
                    _uiState.update { state ->
                        val updated = applySelection(state, outcome.tables, DataSource.ONLINE)
                        updated.copy(
                            isRefreshing = false,
                            hasCookie = cookieHeader.isNotBlank(),
                            connectionState = ConnectionBadgeState.Connected(DataSource.ONLINE, outcome.tables.size),
                            lastUpdatedMillis = System.currentTimeMillis()
                        )
                    }
                }
                is FetchTablesOutcome.NeedLogin -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.NeedLogin(outcome.statusCode)
                        )
                    }
                    if (!silent) {
                        val msg = if (outcome.statusCode != null) {
                            "Cần đăng nhập (${outcome.statusCode})"
                        } else {
                            "Cần đăng nhập toolsaigon.com"
                        }
                        _messages.tryEmit(msg)
                    }
                }
                is FetchTablesOutcome.HttpError -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.Error("Lỗi HTTP ${outcome.statusCode}")
                        )
                    }
                }
                is FetchTablesOutcome.MissingList -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.Error(
                                outcome.message ?: "JSON không có danh sách bàn"
                            )
                        )
                    }
                }
                FetchTablesOutcome.InvalidJson -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.Error("Lỗi parse JSON")
                        )
                    }
                }
                FetchTablesOutcome.Timeout -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.Error("Timeout API")
                        )
                    }
                }
                is FetchTablesOutcome.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            connectionState = ConnectionBadgeState.Error("Lỗi mạng / bị chặn")
                        )
                    }
                }
            }
        }
    }

    private fun applySelection(
        state: MainUiState,
        tables: List<TableRecord>,
        source: DataSource
    ): MainUiState {
        if (tables.isEmpty()) {
            return state.copy(
                tables = emptyList(),
                selectedTable = null,
                decodedRoad = emptyList(),
                effectiveStats = TableStats(0, 0, 0),
                prediction = RoadPredictor.predict(emptyList()),
                dataSource = source
            )
        }
        val selected = tables.firstOrNull { it.tableId == state.selectedTableId } ?: tables.first()
        val road = XorDecoder.decodeXorRoad(selected.resultEncoded, selected.key)
        val prediction = RoadPredictor.predict(road)
        val stats = selected.tableStats ?: TableStats(
            b = road.count { it == RoadSide.BANKER },
            p = road.count { it == RoadSide.PLAYER },
            t = road.count { it == RoadSide.TIE }
        )
        return state.copy(
            tables = tables,
            selectedTableId = selected.tableId,
            selectedTable = selected,
            decodedRoad = road,
            effectiveStats = stats,
            prediction = prediction,
            dataSource = source
        )
    }

    fun openWebLogin() {
        webViewInitialized = true
        _uiState.update { it.copy(showWebLoginDialog = true) }
    }

    fun closeWebLogin() {
        _uiState.update { it.copy(showWebLoginDialog = false) }
    }

    fun onWebSessionSynced(cookie: String, token: String?) {
        viewModelScope.launch {
            settingsStore.saveSessionAuth(cookie, token)
            settingsSnapshot = settingsSnapshot.copy(
                sessionCookie = cookie,
                bearerToken = if (!token.isNullOrBlank()) token else settingsSnapshot.bearerToken
            )
            _uiState.update {
                it.copy(
                    hasCookie = cookie.isNotBlank(),
                    bearerToken = if (!token.isNullOrBlank()) token else it.bearerToken,
                    showWebLoginDialog = false
                )
            }
            if (cookie.isNotBlank() || !token.isNullOrBlank()) {
                _messages.tryEmit("Đã đồng bộ Cookie/Token từ phiên web")
                refreshTables()
            } else {
                _messages.tryEmit("Chưa phát hiện Cookie/Token đăng nhập trên trang")
            }
        }
    }

    fun saveConnectionSettings(apiUrl: String, token: String) {
        val trimmedUrl = apiUrl.trim().ifBlank { ApiUrlValidator.DEFAULT_API_URL }
        if (!ApiUrlValidator.isValidHttpsUrl(trimmedUrl)) {
            _messages.tryEmit("Chỉ chấp nhận đường dẫn HTTPS hợp lệ")
            return
        }
        val cleanToken = token.trim().removeSurrounding("\"")
        viewModelScope.launch {
            settingsStore.saveConnectionConfig(trimmedUrl, cleanToken)
            settingsSnapshot = settingsSnapshot.copy(apiUrl = trimmedUrl, bearerToken = cleanToken)
            _uiState.update {
                it.copy(apiUrl = trimmedUrl, bearerToken = cleanToken)
            }
            _messages.tryEmit("Đã lưu cấu hình kết nối")
            refreshTables()
        }
    }

    fun clearAuth() {
        viewModelScope.launch {
            if (webViewInitialized) {
                try {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                } catch (_: Exception) {
                }
            }
            settingsStore.clearAuth()
            settingsSnapshot = settingsSnapshot.copy(sessionCookie = "", bearerToken = "")
            _uiState.update { it.copy(hasCookie = false, bearerToken = "") }
            _messages.tryEmit("Đã xóa Cookie & Token đã lưu")
        }
    }

    // ---- XOR Lab ----
    fun updateLabBase64(value: String) {
        _uiState.update { it.copy(labBase64 = value) }
        decodeLabNow()
    }

    fun updateLabKey(value: String) {
        _uiState.update { it.copy(labKey = value.filter { ch -> ch.isDigit() || ch == '-' }.take(5)) }
        decodeLabNow()
    }

    fun decodeLabNow() {
        val state = _uiState.value
        val keyInt = state.labKey.toIntOrNull() ?: 0
        val road = XorDecoder.decodeXorRoad(state.labBase64, keyInt)
        val raw = XorDecoder.decodeXorRawText(state.labBase64, keyInt).orEmpty()
        val pred = RoadPredictor.predict(road)
        _uiState.update {
            it.copy(
                labDecodedRoad = road,
                labDecodedRaw = raw,
                labPrediction = pred
            )
        }
    }

    fun updateLabJsonInput(value: String) {
        _uiState.update { it.copy(labJsonInput = value) }
    }

    fun importJsonToDashboard(rawJson: String) {
        when (val outcome = TablesParser.parse(rawJson)) {
            is ParseOutcome.Success -> {
                if (outcome.tables.isEmpty()) {
                    _messages.tryEmit("JSON hợp lệ nhưng danh sách bàn trống")
                    return
                }
                stopPolling()
                viewModelScope.launch { settingsStore.setAutoRefresh(false) }
                _uiState.update { state ->
                    applySelection(state, outcome.tables, DataSource.MANUAL_JSON).copy(
                        autoRefresh = false,
                        connectionState = ConnectionBadgeState.Connected(DataSource.MANUAL_JSON, outcome.tables.size),
                        lastUpdatedMillis = System.currentTimeMillis()
                    )
                }
                _messages.tryEmit("Đã nạp ${outcome.tables.size} bàn từ JSON thủ công")
            }
            is ParseOutcome.MissingList -> {
                _messages.tryEmit(outcome.message ?: "JSON không có danh sách bàn")
            }
            ParseOutcome.InvalidJson -> {
                _messages.tryEmit("Lỗi parse JSON")
            }
        }
    }

    /**
     * Explicit offline algorithm test sample triggered only by user button in Lab tab.
     */
    fun loadSampleIntoLab() {
        val sampleRoad = "BBPPBPPPBBBPBPTBBPPBBPBPBBPTBBBPPBPB"
        val sampleKey = 42
        val encoded = XorDecoder.encodeXorRoad(sampleRoad, sampleKey)
        _uiState.update {
            it.copy(
                labBase64 = encoded,
                labKey = sampleKey.toString()
            )
        }
        decodeLabNow()
        _messages.tryEmit("Đã nạp mẫu kiểm thử thuật toán XOR (key=$sampleKey)")
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }
}
