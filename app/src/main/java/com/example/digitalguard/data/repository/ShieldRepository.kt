package com.example.digitalguard.data.repository

import com.example.digitalguard.data.analyzer.SecurityDecisionEngine
import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.data.local.ScanHistoryDataStore
import com.example.digitalguard.data.local.UserPreferences
import com.example.digitalguard.data.remote.AdGuardDnsClient
import com.example.digitalguard.data.remote.AdGuardDnsLookupResult
import com.example.digitalguard.data.remote.LiveLinkInspectionResult
import com.example.digitalguard.data.remote.LiveLinkInspector
import com.example.digitalguard.domain.model.AdGuardStatus
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.domain.model.RiskReason
import com.example.digitalguard.domain.model.RiskResult
import com.example.digitalguard.domain.model.ScanRecord
import com.example.digitalguard.domain.model.ScanSource
import com.example.digitalguard.domain.model.toScanRecord
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ShieldRepository(
    private val urlAnalyzer: UrlAnalyzer,
    private val historyDataStore: ScanHistoryDataStore?,
    private val adGuardDnsClient: AdGuardDnsClient? = null,
    private val liveLinkInspector: LiveLinkInspector? = null,
    private val decisionEngine: SecurityDecisionEngine = SecurityDecisionEngine()
) {

    val scanHistory: Flow<List<ScanRecord>>?
        get() = historyDataStore?.scanHistory

    val userPreferences: Flow<UserPreferences>?
        get() = historyDataStore?.userPreferences

    fun isSubresourceBlockedByAdGuardSync(host: String, enabled: Boolean): Boolean {
        return adGuardDnsClient?.isSubresourceHostBlockedSync(host, enabled = enabled) == true
    }

    suspend fun scanUrl(
        rawInput: String,
        source: ScanSource = ScanSource.MANUAL,
        adGuardEnabled: Boolean = true,
        recordInHistory: Boolean = true
    ): RiskResult {
        val localResult = urlAnalyzer.analyze(
            rawInput = rawInput,
            source = source
        )

        if (!localResult.isValidForBrowsing) {
            return decisionEngine.decide(
                localResult = localResult,
                adGuardResult = AdGuardDnsLookupResult.Disabled
            )
        }

        // Never probe a locally flagged HIGH_RISK phishing host over the network
        if (localResult.riskLevel == RiskLevel.HIGH_RISK) {
            val adGuardLookup = adGuardDnsClient?.checkHost(localResult.host, enabled = adGuardEnabled)
                ?: AdGuardDnsLookupResult.Disabled
            val result = decisionEngine.decide(
                localResult = localResult,
                adGuardResult = adGuardLookup,
                liveInspection = null
            )
            if (recordInHistory && rawInput.isNotBlank()) {
                historyDataStore?.addScanRecord(result.toScanRecord(id = UUID.randomUUID().toString()))
            }
            return result
        }

        val (liveInspection, initialAdGuard) = coroutineScope {
            val liveDeferred = async {
                liveLinkInspector?.inspect(localResult.normalizedUrl) { redirectUrl ->
                    urlAnalyzer.analyze(redirectUrl, source = ScanSource.REDIRECT).riskLevel == RiskLevel.HIGH_RISK
                }
            }
            val adGuardDeferred = async {
                adGuardDnsClient?.checkHost(localResult.host, enabled = adGuardEnabled)
                    ?: AdGuardDnsLookupResult.Disabled
            }
            liveDeferred.await() to adGuardDeferred.await()
        }

        val inspected = liveInspection as? LiveLinkInspectionResult.Inspected
        val unsafeRedirect = liveInspection as? LiveLinkInspectionResult.UnsafeRedirect
        val hasRedirected = (inspected != null &&
            inspected.redirectChain.isNotEmpty() &&
            inspected.finalUrl != localResult.normalizedUrl) || unsafeRedirect != null

        val redirectTargetResult = when {
            unsafeRedirect != null -> urlAnalyzer.analyze(unsafeRedirect.targetUrl, source = ScanSource.REDIRECT)
            inspected != null && hasRedirected -> urlAnalyzer.analyze(inspected.finalUrl, source = ScanSource.REDIRECT)
            else -> null
        }

        val effectiveHost = redirectTargetResult?.host ?: localResult.host
        val finalAdGuard = if (initialAdGuard is AdGuardDnsLookupResult.Blocked) {
            initialAdGuard
        } else if (hasRedirected && effectiveHost.isNotBlank()) {
            adGuardDnsClient?.checkHost(effectiveHost, enabled = adGuardEnabled) ?: initialAdGuard
        } else {
            initialAdGuard
        }

        val finalResult = decisionEngine.decide(
            localResult = localResult,
            adGuardResult = finalAdGuard,
            liveInspection = liveInspection,
            redirectTargetResult = redirectTargetResult
        )

        if (recordInHistory && rawInput.isNotBlank()) {
            historyDataStore?.addScanRecord(
                finalResult.toScanRecord(id = UUID.randomUUID().toString())
            )
        }

        return finalResult
    }

    suspend fun recordThreatFromWebView(
        url: String,
        threatDescription: String
    ): RiskResult {
        val base = urlAnalyzer.analyze(
            rawInput = url,
            source = ScanSource.BROWSER_NAVIGATION
        )
        val updatedReasons = listOf(
            RiskReason(
                id = "webview_safe_browsing_hit",
                title = "Blocked by Browser Safe Browsing",
                description = threatDescription,
                severity = ReasonSeverity.CONFIRMED_THREAT,
                isConfirmedThreat = true
            )
        ) + base.reasons

        val result = base.copy(
            riskLevel = RiskLevel.HIGH_RISK,
            decisionClassification = DecisionClassification.DANGEROUS,
            adGuardStatus = AdGuardStatus.ALLOWED,
            reasons = updatedReasons,
            recommendedAction = "Go back to safety immediately. Do not continue to this website.",
            simpleExplanation = "Android WebView Safe Browsing flagged this website as dangerous while loading."
        )
        historyDataStore?.addScanRecord(result.toScanRecord(id = UUID.randomUUID().toString()))
        return result
    }

    suspend fun clearScanHistory() {
        historyDataStore?.clearScanHistory()
    }

    suspend fun markDefaultBrowserPrompted() {
        historyDataStore?.markDefaultBrowserPrompted()
    }

    suspend fun setAutoOpenLowRisk(enabled: Boolean) {
        historyDataStore?.setAutoOpenLowRisk(enabled)
    }

    suspend fun setAdGuardEnabled(enabled: Boolean) {
        historyDataStore?.setAdGuardEnabled(enabled)
    }
}
