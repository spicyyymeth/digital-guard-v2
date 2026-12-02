package com.example.digitalguard.data.analyzer

import com.example.digitalguard.data.remote.AdGuardDnsLookupResult
import com.example.digitalguard.data.remote.LiveLinkInspectionResult
import com.example.digitalguard.domain.model.AdGuardStatus
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.LiveInspectionStatus
import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.domain.model.RiskReason
import com.example.digitalguard.domain.model.RiskResult

/**
 * Centralized security decision engine combining:
 * 1. On-device UrlAnalyzer heuristics & protected brand whitelist
 * 2. AdGuard Family DNS-over-HTTPS verification
 * 3. Live HTTPS TLS certificate & redirect inspection
 */
class SecurityDecisionEngine {

    fun decide(
        localResult: RiskResult,
        adGuardResult: AdGuardDnsLookupResult = AdGuardDnsLookupResult.Disabled,
        liveInspection: LiveLinkInspectionResult? = null,
        redirectTargetResult: RiskResult? = null
    ): RiskResult {
        val agStatus = mapAdGuardStatus(adGuardResult)
        val liveStatus = mapLiveInspectionStatus(liveInspection, localResult.scheme)

        if (!localResult.isValidForBrowsing) {
            val decision = if (localResult.riskLevel == RiskLevel.HIGH_RISK) {
                DecisionClassification.DANGEROUS
            } else {
                DecisionClassification.UNKNOWN
            }
            return localResult.copy(
                decisionClassification = decision,
                adGuardStatus = agStatus,
                liveInspectionStatus = liveStatus
            )
        }

        // If a shortener redirected cleanly to another URL, unmask it and merge non-shortener findings
        val baseReasons = if (redirectTargetResult != null) {
            val nonShortenerLocal = localResult.reasons.filterNot {
                it.id == "url_shortener" || it.id == "local_checks_passed"
            }
            val unmaskReason = RiskReason(
                id = "unmasked_redirect",
                title = "Shortened link resolved to ${redirectTargetResult.host.ifBlank { redirectTargetResult.normalizedUrl }}",
                description = "Digital Guard checked the real destination (${redirectTargetResult.normalizedUrl}) before opening.",
                severity = ReasonSeverity.INFO
            )
            (listOf(unmaskReason) + nonShortenerLocal + redirectTargetResult.reasons)
                .distinctBy { it.id }
                .toMutableList()
        } else {
            localResult.reasons.toMutableList()
        }

        var isBlockedByAdGuard = false
        var isLiveSecurityFailure = false

        if (adGuardResult is AdGuardDnsLookupResult.Blocked) {
            isBlockedByAdGuard = true
            baseReasons.add(
                0,
                RiskReason(
                    id = "adguard_dns_blocked",
                    title = "Blocked by AdGuard Family DNS",
                    description = adGuardResult.reason,
                    severity = ReasonSeverity.CONFIRMED_THREAT,
                    isConfirmedThreat = true
                )
            )
        }

        when (liveInspection) {
            is LiveLinkInspectionResult.SslCertificateError -> {
                isLiveSecurityFailure = true
                baseReasons.add(
                    0,
                    RiskReason(
                        id = "live_ssl_error",
                        title = "Invalid HTTPS Security Certificate",
                        description = liveInspection.detail,
                        severity = ReasonSeverity.DANGER
                    )
                )
            }
            is LiveLinkInspectionResult.UnsafeRedirect -> {
                isLiveSecurityFailure = true
                baseReasons.add(
                    0,
                    RiskReason(
                        id = "live_unsafe_redirect",
                        title = "Dangerous Redirect Detected",
                        description = liveInspection.detail,
                        severity = ReasonSeverity.DANGER
                    )
                )
            }
            is LiveLinkInspectionResult.Inspected -> {
                if (liveInspection.tlsVerified) {
                    baseReasons.add(
                        RiskReason(
                            id = "live_tls_verified",
                            title = "HTTPS Certificate Verified",
                            description = "The website presented a valid HTTPS certificate matching its domain name.",
                            severity = ReasonSeverity.INFO
                        )
                    )
                }
            }
            is LiveLinkInspectionResult.TooManyRedirects -> {
                baseReasons.add(
                    RiskReason(
                        id = "live_too_many_redirects",
                        title = "Excessive Redirect Loop",
                        description = "This link bounced through too many different web addresses.",
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }
            is LiveLinkInspectionResult.Unreachable -> {
                baseReasons.add(
                    RiskReason(
                        id = "live_unreachable",
                        title = "Website Could Not Be Reached",
                        description = liveInspection.detail,
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }
            is LiveLinkInspectionResult.TimedOut -> {
                baseReasons.add(
                    RiskReason(
                        id = "live_timeout",
                        title = "Website Timed Out",
                        description = liveInspection.detail,
                        severity = ReasonSeverity.CAUTION
                    )
                )
            }
            LiveLinkInspectionResult.Offline, null -> Unit
        }

        val effectiveUrlResult = redirectTargetResult ?: localResult
        val hasLocalHighRisk = localResult.riskLevel == RiskLevel.HIGH_RISK ||
            redirectTargetResult?.riskLevel == RiskLevel.HIGH_RISK ||
            baseReasons.any { it.severity == ReasonSeverity.DANGER }
        val hasLocalMediumRisk = (redirectTargetResult == null && localResult.riskLevel == RiskLevel.MEDIUM_RISK) ||
            redirectTargetResult?.riskLevel == RiskLevel.MEDIUM_RISK ||
            baseReasons.any { it.severity == ReasonSeverity.CAUTION }

        // Rule 1: DANGEROUS -> DENY access & show Warning screen
        if (isBlockedByAdGuard || isLiveSecurityFailure || hasLocalHighRisk) {
            val filteredReasons = baseReasons.filterNot { it.id == "local_checks_passed" }
            val explanation = when {
                isBlockedByAdGuard ->
                    "Blocked by AdGuard Family Protection DNS (ads, tracker, malware, phishing, or unsafe domain)."
                liveInspection is LiveLinkInspectionResult.SslCertificateError ->
                    "Security certificate check failed: ${liveInspection.detail}"
                liveInspection is LiveLinkInspectionResult.UnsafeRedirect ->
                    "Dangerous redirect blocked: ${liveInspection.detail}"
                else -> effectiveUrlResult.simpleExplanation
            }
            return effectiveUrlResult.copy(
                rawInput = localResult.rawInput,
                riskLevel = RiskLevel.HIGH_RISK,
                decisionClassification = DecisionClassification.DANGEROUS,
                adGuardStatus = agStatus,
                liveInspectionStatus = liveStatus,
                reasons = filteredReasons,
                recommendedAction = "Access denied for your safety. Do not open this website or enter personal details.",
                simpleExplanation = explanation
            )
        }

        val liveFailedOrOffline = liveInspection is LiveLinkInspectionResult.Offline ||
            liveInspection is LiveLinkInspectionResult.Unreachable ||
            liveInspection is LiveLinkInspectionResult.TimedOut ||
            liveInspection is LiveLinkInspectionResult.TooManyRedirects

        val isOffline = liveInspection is LiveLinkInspectionResult.Offline ||
            adGuardResult is AdGuardDnsLookupResult.Offline

        // Rule 2: UNKNOWN or CAUTION when offline, unreachable, or medium-risk signs found
        if (isOffline || liveFailedOrOffline || hasLocalMediumRisk) {
            val resultingRiskLevel = if (hasLocalMediumRisk && !liveFailedOrOffline && !isOffline) {
                RiskLevel.MEDIUM_RISK
            } else {
                RiskLevel.UNKNOWN
            }

            val explanation = when {
                isOffline ->
                    "No internet connection is available to verify this link. It's better to be cautious."
                liveInspection is LiveLinkInspectionResult.Unreachable ->
                    liveInspection.detail
                liveInspection is LiveLinkInspectionResult.TimedOut ->
                    liveInspection.detail
                liveInspection is LiveLinkInspectionResult.TooManyRedirects ->
                    "This link redirected too many times and could not be verified safely."
                hasLocalMediumRisk ->
                    "Caution signs were detected on this link (such as unencrypted HTTP or unusual link structure). Verify you trust the sender before opening."
                else ->
                    "We couldn't verify this link completely. It's better to be cautious."
            }

            return effectiveUrlResult.copy(
                rawInput = localResult.rawInput,
                riskLevel = resultingRiskLevel,
                decisionClassification = DecisionClassification.UNKNOWN,
                adGuardStatus = agStatus,
                liveInspectionStatus = liveStatus,
                reasons = baseReasons.filterNot { it.id == "local_checks_passed" },
                recommendedAction = if (resultingRiskLevel == RiskLevel.MEDIUM_RISK) {
                    "Go back to safety unless you are certain you trust this website."
                } else {
                    "Do not open automatically. Check the address and tap Try Again or Go Back."
                },
                simpleExplanation = explanation
            )
        }

        // Rule 3: SAFE -> Passed on-device, AdGuard DNS, and live TLS/redirect checks
        return effectiveUrlResult.copy(
            rawInput = localResult.rawInput,
            riskLevel = RiskLevel.LOW_RISK,
            decisionClassification = DecisionClassification.SAFE,
            adGuardStatus = agStatus,
            liveInspectionStatus = liveStatus,
            reasons = baseReasons,
            recommendedAction = "This link passed Digital Guard's safety checks. You can safely continue to the website.",
            simpleExplanation = "Passed on-device URL analysis, AdGuard Family DNS, and live HTTPS/redirect verification."
        )
    }

    private fun mapAdGuardStatus(lookup: AdGuardDnsLookupResult): AdGuardStatus {
        return when (lookup) {
            is AdGuardDnsLookupResult.Allowed -> AdGuardStatus.ALLOWED
            is AdGuardDnsLookupResult.Blocked -> AdGuardStatus.BLOCKED
            AdGuardDnsLookupResult.Disabled -> AdGuardStatus.DISABLED
            AdGuardDnsLookupResult.Offline -> AdGuardStatus.OFFLINE
            is AdGuardDnsLookupResult.Error -> AdGuardStatus.UNAVAILABLE
        }
    }

    private fun mapLiveInspectionStatus(
        inspection: LiveLinkInspectionResult?,
        scheme: String
    ): LiveInspectionStatus {
        return when (inspection) {
            is LiveLinkInspectionResult.Inspected -> {
                if (inspection.tlsVerified || scheme == "https") {
                    LiveInspectionStatus.VERIFIED_HTTPS
                } else {
                    LiveInspectionStatus.VERIFIED_HTTP
                }
            }
            is LiveLinkInspectionResult.SslCertificateError -> LiveInspectionStatus.SSL_CERTIFICATE_ERROR
            is LiveLinkInspectionResult.UnsafeRedirect,
            is LiveLinkInspectionResult.TooManyRedirects -> LiveInspectionStatus.UNSAFE_REDIRECT
            is LiveLinkInspectionResult.Unreachable,
            is LiveLinkInspectionResult.TimedOut -> LiveInspectionStatus.UNREACHABLE
            LiveLinkInspectionResult.Offline -> LiveInspectionStatus.OFFLINE
            null -> LiveInspectionStatus.NOT_RUN
        }
    }
}
