package com.example.digitalguard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.digitalguard.data.repository.ShieldRepository
import com.example.digitalguard.domain.model.AdGuardStatus
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.domain.model.RiskReason
import com.example.digitalguard.domain.model.RiskResult
import com.example.digitalguard.domain.model.ScanRecord
import com.example.digitalguard.domain.model.ScanSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import java.net.URI

enum class AppScreen {
    HOME,
    SCANNING,
    SCAN_RESULT,
    WARNING,
    BROWSER,
    SETTINGS
}

data class ShieldUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val backStack: List<AppScreen> = emptyList(),
    val lastSafeBrowserUrl: String? = null,
    val urlInput: String = "",
    val isScanning: Boolean = false,
    val scanningUrl: String = "",
    val scanningStage: Int = 0,
    val launchedFromExternalIntent: Boolean = false,
    val currentScanResult: RiskResult? = null,
    val activeBrowserUrl: String? = null,
    val browserApprovedUrls: Set<String> = emptySet(),
    val browserError: String? = null,
    val scanHistory: List<ScanRecord> = emptyList(),
    val isDefaultBrowser: Boolean = false,
    val hasPromptedDefaultBrowser: Boolean = false,
    val autoOpenLowRisk: Boolean = true,
    val adGuardEnabled: Boolean = true,
    val adGuardBlockedCount: Int = 0,
    val isOnline: Boolean = true,
    val statusBannerMessage: String? = null
)

class ShieldViewModel(
    private val repository: ShieldRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShieldUiState())
    val uiState: StateFlow<ShieldUiState> = _uiState.asStateFlow()

    private var activeScanJob: Job? = null
    private var lastExternalIntentUrl: String? = null
    private var lastExternalIntentAtMs: Long = 0L

    init {
        repository.scanHistory?.let { flow ->
            viewModelScope.launch {
                flow.collect { history ->
                    _uiState.update { it.copy(scanHistory = history) }
                }
            }
        }
        repository.userPreferences?.let { flow ->
            viewModelScope.launch {
                flow.collect { prefs ->
                    _uiState.update {
                        it.copy(
                            hasPromptedDefaultBrowser = prefs.hasPromptedDefaultBrowser,
                            autoOpenLowRisk = prefs.autoOpenLowRisk,
                            adGuardEnabled = prefs.adGuardEnabled
                        )
                    }
                }
            }
        }
    }

    fun updateEnvironmentStatus(isDefaultBrowser: Boolean, isOnline: Boolean) {
        _uiState.update {
            it.copy(
                isDefaultBrowser = isDefaultBrowser,
                isOnline = isOnline
            )
        }
    }

    fun onUrlInputChanged(newValue: String) {
        _uiState.update { it.copy(urlInput = newValue, statusBannerMessage = null) }
    }

    fun handleExternalIntentUrl(url: String, nowMs: Long = System.currentTimeMillis()) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return

        val isDuplicateWhileScanning = _uiState.value.isScanning && lastExternalIntentUrl == trimmed
        val isRecentDuplicate = lastExternalIntentUrl == trimmed &&
            (nowMs - lastExternalIntentAtMs) < DUPLICATE_INTENT_WINDOW_MS &&
            _uiState.value.currentScreen != AppScreen.HOME
        if (isDuplicateWhileScanning || isRecentDuplicate) {
            return
        }

        lastExternalIntentUrl = trimmed
        lastExternalIntentAtMs = nowMs

        _uiState.update {
            it.copy(
                urlInput = trimmed,
                launchedFromExternalIntent = true,
                backStack = emptyList(),
                lastSafeBrowserUrl = null,
                browserError = null,
                statusBannerMessage = null
            )
        }
        scanAndRoute(trimmed, ScanSource.EXTERNAL_LINK, pushOriginToBackStack = false)
    }

    fun scanEnteredUrl() {
        val currentInput = _uiState.value.urlInput
        if (currentInput.isBlank()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Please enter or paste a website link to check.")
            }
            return
        }
        _uiState.update { it.copy(launchedFromExternalIntent = false) }
        scanAndRoute(currentInput, ScanSource.MANUAL)
    }

    fun retryCurrentScan() {
        val target = _uiState.value.currentScanResult?.rawInput
            ?.ifBlank { _uiState.value.urlInput }
            ?: _uiState.value.urlInput
        if (target.isNotBlank()) {
            val source = _uiState.value.currentScanResult?.source ?: ScanSource.MANUAL
            scanAndRoute(target, source, pushOriginToBackStack = false)
        }
    }

    fun scanAndRoute(
        rawUrl: String,
        source: ScanSource = ScanSource.MANUAL,
        pushOriginToBackStack: Boolean = true
    ) {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            _uiState.update { state ->
                val origin = state.currentScreen
                val updatedBackStack = if (
                    pushOriginToBackStack &&
                    origin != AppScreen.SCANNING &&
                    state.backStack.lastOrNull() != origin
                ) {
                    state.backStack + origin
                } else {
                    state.backStack
                }
                val savedBrowserUrl = if (
                    origin == AppScreen.BROWSER && !state.activeBrowserUrl.isNullOrBlank()
                ) {
                    state.activeBrowserUrl
                } else {
                    state.lastSafeBrowserUrl
                }
                state.copy(
                    currentScreen = AppScreen.SCANNING,
                    backStack = updatedBackStack,
                    lastSafeBrowserUrl = savedBrowserUrl,
                    isScanning = true,
                    scanningUrl = rawUrl,
                    scanningStage = 0,
                    browserError = null,
                    statusBannerMessage = null
                )
            }

            val scanDeferred = async {
                repository.scanUrl(
                    rawInput = rawUrl,
                    source = source,
                    adGuardEnabled = _uiState.value.adGuardEnabled
                )
            }

            delay(STAGE_DELAY_MS)
            _uiState.update { it.copy(scanningStage = 1) }
            delay(STAGE_DELAY_MS)
            _uiState.update { it.copy(scanningStage = 2) }
            delay(STAGE_DELAY_MS)

            val result = scanDeferred.await()

            val shouldAutoOpenWebView = result.isValidForBrowsing &&
                result.decisionClassification == DecisionClassification.SAFE &&
                _uiState.value.autoOpenLowRisk

            val nextScreen = when {
                result.decisionClassification == DecisionClassification.DANGEROUS ||
                    result.riskLevel == RiskLevel.HIGH_RISK -> AppScreen.WARNING
                shouldAutoOpenWebView -> AppScreen.BROWSER
                else -> AppScreen.SCAN_RESULT
            }

            _uiState.update { state ->
                val updatedApproved = if (shouldAutoOpenWebView) {
                    state.browserApprovedUrls +
                        normalizeUrlKey(result.normalizedUrl) +
                        normalizeUrlKey(rawUrl)
                } else {
                    state.browserApprovedUrls
                }
                val finalBackStack = if (
                    nextScreen == AppScreen.BROWSER &&
                    state.backStack.lastOrNull() == AppScreen.BROWSER
                ) {
                    state.backStack.dropLast(1)
                } else {
                    state.backStack
                }
                state.copy(
                    isScanning = false,
                    scanningStage = 3,
                    urlInput = result.normalizedUrl.ifBlank { rawUrl },
                    currentScanResult = result,
                    currentScreen = nextScreen,
                    backStack = finalBackStack,
                    adGuardBlockedCount = if (shouldAutoOpenWebView) 0 else state.adGuardBlockedCount,
                    activeBrowserUrl = if (shouldAutoOpenWebView) {
                        result.normalizedUrl
                    } else if (nextScreen == AppScreen.WARNING) {
                        null
                    } else {
                        state.activeBrowserUrl
                    },
                    browserApprovedUrls = updatedApproved
                )
            }
        }
    }

    fun proceedToBrowserFromResult() {
        val result = _uiState.value.currentScanResult ?: return
        if (!result.isValidForBrowsing) return
        _uiState.update { state ->
            val updatedBackStack = if (state.backStack.lastOrNull() != state.currentScreen) {
                state.backStack + state.currentScreen
            } else {
                state.backStack
            }
            state.copy(
                currentScreen = AppScreen.BROWSER,
                backStack = updatedBackStack,
                lastSafeBrowserUrl = result.normalizedUrl,
                activeBrowserUrl = result.normalizedUrl,
                browserApprovedUrls = state.browserApprovedUrls + normalizeUrlKey(result.normalizedUrl),
                adGuardBlockedCount = 0,
                browserError = null
            )
        }
    }

    fun shouldBlockWebViewSubresource(requestUrl: String): Boolean {
        if (!_uiState.value.adGuardEnabled) return false
        val host = runCatching { URI(requestUrl).host }.getOrNull().orEmpty()
        if (host.isBlank()) return false
        val blocked = repository.isSubresourceBlockedByAdGuardSync(host, enabled = true)
        if (blocked) {
            _uiState.update { it.copy(adGuardBlockedCount = it.adGuardBlockedCount + 1) }
        }
        return blocked
    }

    fun isUrlApprovedForCurrentBrowserSession(url: String): Boolean {
        val normalized = normalizeUrlKey(url)
        if (normalized in _uiState.value.browserApprovedUrls) {
            return true
        }
        val targetHost = extractHost(url) ?: return false
        return _uiState.value.browserApprovedUrls.any { approved ->
            extractHost(approved) == targetHost
        }
    }

    private fun normalizeUrlKey(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.endsWith("/") && trimmed.count { it == '/' } == 3) {
            trimmed.dropLast(1)
        } else {
            trimmed
        }
    }

    private fun extractHost(url: String): String? {
        return runCatching { URI(url).host?.lowercase()?.removePrefix("www.") }.getOrNull()
    }

    fun onWebViewNavigationIntercepted(targetUrl: String, isRedirect: Boolean) {
        val source = if (isRedirect) ScanSource.REDIRECT else ScanSource.BROWSER_NAVIGATION
        scanAndRoute(targetUrl, source)
    }

    fun onWebViewBlockedScheme(url: String) {
        val scheme = url.substringBefore(':', "unknown")
        val blockedResult = RiskResult(
            rawInput = url,
            normalizedUrl = url,
            host = "",
            scheme = scheme,
            riskLevel = RiskLevel.HIGH_RISK,
            decisionClassification = DecisionClassification.DANGEROUS,
            adGuardStatus = AdGuardStatus.DISABLED,
            reasons = listOf(
                RiskReason(
                    id = "blocked_webview_scheme",
                    title = "Blocked unsupported link type ($scheme:)",
                    description = "Digital Guard only allows standard http:// and https:// pages inside the browser.",
                    severity = ReasonSeverity.DANGER
                )
            ),
            recommendedAction = "Go back to safety. Do not follow special command links.",
            simpleExplanation = "Blocked a link using '$scheme:' inside the web page.",
            isValidForBrowsing = false,
            source = ScanSource.BROWSER_NAVIGATION
        )
        _uiState.update { state ->
            val updatedBackStack = if (
                state.currentScreen == AppScreen.BROWSER &&
                state.backStack.lastOrNull() != AppScreen.BROWSER
            ) {
                state.backStack + AppScreen.BROWSER
            } else {
                state.backStack
            }
            state.copy(
                currentScanResult = blockedResult,
                currentScreen = AppScreen.WARNING,
                backStack = updatedBackStack,
                lastSafeBrowserUrl = state.activeBrowserUrl ?: state.lastSafeBrowserUrl,
                activeBrowserUrl = null
            )
        }
    }

    fun onWebViewSafeBrowsingThreat(url: String, threatDescription: String) {
        viewModelScope.launch {
            val result = repository.recordThreatFromWebView(url, threatDescription)
            _uiState.update {
                it.copy(
                    currentScanResult = result,
                    currentScreen = AppScreen.WARNING,
                    activeBrowserUrl = null,
                    browserApprovedUrls = it.browserApprovedUrls - url
                )
            }
        }
    }

    fun onWebViewSslError(url: String, reasonSummary: String) {
        val sslResult = RiskResult(
            rawInput = url,
            normalizedUrl = url,
            host = url.substringAfter("://").substringBefore('/'),
            scheme = "https",
            riskLevel = RiskLevel.HIGH_RISK,
            decisionClassification = DecisionClassification.DANGEROUS,
            adGuardStatus = if (_uiState.value.isOnline) {
                AdGuardStatus.ALLOWED
            } else {
                AdGuardStatus.OFFLINE
            },
            reasons = listOf(
                RiskReason(
                    id = "ssl_certificate_error",
                    title = "Security Certificate Error (HTTPS Untrusted)",
                    description = "This website's identity certificate could not be verified ($reasonSummary). Someone could be pretending to be this website or listening to your connection.",
                    severity = ReasonSeverity.DANGER
                )
            ),
            recommendedAction = "Go back to safety. Digital Guard never bypasses invalid security certificates.",
            simpleExplanation = "This site failed a security certificate check, so it was stopped safely.",
            isValidForBrowsing = false,
            source = ScanSource.BROWSER_NAVIGATION
        )
        _uiState.update {
            it.copy(
                currentScanResult = sslResult,
                currentScreen = AppScreen.WARNING,
                activeBrowserUrl = null,
                browserApprovedUrls = it.browserApprovedUrls - url
            )
        }
    }

    fun onBrowserLoadError(message: String) {
        _uiState.update { it.copy(browserError = message) }
    }

    fun clearBrowserError() {
        _uiState.update { it.copy(browserError = null) }
    }

    fun openScanDetailsFromWarning() {
        if (_uiState.value.currentScanResult != null) {
            _uiState.update { state ->
                val updatedBackStack = if (state.backStack.lastOrNull() != AppScreen.WARNING) {
                    state.backStack + AppScreen.WARNING
                } else {
                    state.backStack
                }
                state.copy(
                    currentScreen = AppScreen.SCAN_RESULT,
                    backStack = updatedBackStack
                )
            }
        }
    }

    fun openHistoryRecord(record: ScanRecord) {
        val reconstructedReasons = record.reasons.mapIndexed { index, text ->
            val parts = text.split(": ", limit = 2)
            val title = parts.getOrElse(0) { "Scan Detail" }
            val desc = parts.getOrElse(1) { text }
            val severity = when (record.riskLevel) {
                RiskLevel.HIGH_RISK -> ReasonSeverity.DANGER
                RiskLevel.MEDIUM_RISK -> ReasonSeverity.CAUTION
                RiskLevel.LOW_RISK -> ReasonSeverity.INFO
                RiskLevel.UNKNOWN -> ReasonSeverity.CAUTION
            }
            RiskReason(
                id = "history_${record.id}_$index",
                title = title,
                description = desc,
                severity = severity
            )
        }
        val scheme = record.url.substringBefore("://", "https").lowercase()
        val result = RiskResult(
            rawInput = record.url,
            normalizedUrl = record.url,
            host = record.host,
            scheme = scheme,
            riskLevel = record.riskLevel,
            adGuardStatus = record.adGuardStatus,
            liveInspectionStatus = record.liveInspectionStatus,
            reasons = reconstructedReasons,
            recommendedAction = record.recommendedAction,
            simpleExplanation = record.summary,
            isValidForBrowsing = scheme == "http" || scheme == "https",
            scannedAtMillis = record.timestampMillis,
            source = record.source
        )
        _uiState.update { state ->
            val updatedBackStack = if (state.backStack.lastOrNull() != state.currentScreen) {
                state.backStack + state.currentScreen
            } else {
                state.backStack
            }
            state.copy(
                launchedFromExternalIntent = false,
                currentScanResult = result,
                urlInput = record.url,
                backStack = updatedBackStack,
                currentScreen = if (result.riskLevel == RiskLevel.HIGH_RISK) {
                    AppScreen.WARNING
                } else {
                    AppScreen.SCAN_RESULT
                }
            )
        }
    }

    fun openCurrentPageScanReport() {
        val activeUrl = _uiState.value.activeBrowserUrl ?: return
        val current = _uiState.value.currentScanResult
        if (current != null && current.normalizedUrl == activeUrl) {
            _uiState.update { state ->
                val updatedBackStack = if (state.backStack.lastOrNull() != AppScreen.BROWSER) {
                    state.backStack + AppScreen.BROWSER
                } else {
                    state.backStack
                }
                state.copy(
                    currentScreen = AppScreen.SCAN_RESULT,
                    backStack = updatedBackStack,
                    lastSafeBrowserUrl = activeUrl
                )
            }
        } else {
            scanAndRoute(activeUrl, ScanSource.BROWSER_NAVIGATION)
        }
    }

    /**
     * Routes back to the previous screen/event in the back stack.
     * Returns true if handled within the app, or false if the Activity should finish()
     * (e.g. returning to the originating app when opened via an external link).
     */
    fun navigateBack(): Boolean {
        val state = _uiState.value
        activeScanJob?.cancel()

        if (state.backStack.isNotEmpty()) {
            val previousScreen = state.backStack.last()
            val remainingStack = state.backStack.dropLast(1)
            _uiState.update { current ->
                current.copy(
                    currentScreen = previousScreen,
                    backStack = remainingStack,
                    isScanning = false,
                    browserError = null,
                    statusBannerMessage = null,
                    activeBrowserUrl = when (previousScreen) {
                        AppScreen.BROWSER -> current.activeBrowserUrl ?: current.lastSafeBrowserUrl
                        AppScreen.HOME -> null
                        else -> current.activeBrowserUrl
                    },
                    launchedFromExternalIntent = if (previousScreen == AppScreen.HOME) {
                        false
                    } else {
                        current.launchedFromExternalIntent
                    }
                )
            }
            return true
        }

        if (state.launchedFromExternalIntent && state.currentScreen != AppScreen.HOME) {
            return false
        }

        if (state.currentScreen != AppScreen.HOME) {
            goBackToSafety()
            return true
        }

        return false
    }

    fun goBackToSafety() {
        activeScanJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                backStack = emptyList(),
                lastSafeBrowserUrl = null,
                isScanning = false,
                launchedFromExternalIntent = false,
                activeBrowserUrl = null,
                browserError = null,
                statusBannerMessage = null
            )
        }
    }

    fun openSettings() {
        _uiState.update { state ->
            val updatedBackStack = if (
                state.currentScreen != AppScreen.SETTINGS &&
                state.backStack.lastOrNull() != state.currentScreen
            ) {
                state.backStack + state.currentScreen
            } else {
                state.backStack
            }
            state.copy(
                currentScreen = AppScreen.SETTINGS,
                backStack = updatedBackStack
            )
        }
    }

    fun navigateHome() {
        activeScanJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                backStack = emptyList(),
                lastSafeBrowserUrl = null,
                isScanning = false,
                launchedFromExternalIntent = false,
                activeBrowserUrl = null,
                browserError = null
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearScanHistory()
            _uiState.update { it.copy(statusBannerMessage = "Scan history cleared.") }
        }
    }

    fun markDefaultBrowserPrompted() {
        viewModelScope.launch {
            repository.markDefaultBrowserPrompted()
        }
    }

    fun setAutoOpenLowRisk(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoOpenLowRisk(enabled)
        }
    }

    fun setAdGuardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAdGuardEnabled(enabled)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    private companion object {
        const val STAGE_DELAY_MS = 320L
        const val DUPLICATE_INTENT_WINDOW_MS = 2000L
    }
}

class ShieldViewModelFactory(
    private val repository: ShieldRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShieldViewModel::class.java)) {
            return ShieldViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
