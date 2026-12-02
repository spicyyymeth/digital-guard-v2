package com.example.digitalguard.domain.model

enum class DecisionClassification {
    SAFE,
    DANGEROUS,
    UNKNOWN
}

enum class RiskLevel(val displayTitle: String, val shortBadge: String) {
    LOW_RISK(
        displayTitle = "Safe to Access",
        shortBadge = "SAFE"
    ),
    MEDIUM_RISK(
        displayTitle = "Suspicious — Use Caution",
        shortBadge = "CAUTION"
    ),
    HIGH_RISK(
        displayTitle = "Access Denied — Dangerous Link",
        shortBadge = "DANGEROUS"
    ),
    UNKNOWN(
        displayTitle = "Unable to Verify",
        shortBadge = "UNKNOWN"
    )
}

enum class AdGuardStatus(val label: String, val detail: String) {
    ALLOWED(
        label = "AdGuard Family DNS: Allowed",
        detail = "AdGuard Family DNS (https://family.adguard-dns.com/dns-query) did not block this domain."
    ),
    BLOCKED(
        label = "AdGuard Family DNS: Blocked",
        detail = "AdGuard Family Protection DNS blocked this domain (ads, tracker, malware, phishing, or restricted content)."
    ),
    DISABLED(
        label = "AdGuard Family DNS: Turned Off",
        detail = "Built-in AdGuard DNS protection is currently disabled in Settings."
    ),
    OFFLINE(
        label = "AdGuard Family DNS: Offline",
        detail = "No internet connection was available for AdGuard DNS verification."
    ),
    UNAVAILABLE(
        label = "AdGuard Family DNS: Unchecked",
        detail = "Could not complete the AdGuard DNS query for this domain."
    )
}

enum class LiveInspectionStatus(val label: String, val detail: String) {
    VERIFIED_HTTPS(
        label = "Live TLS & Redirect Check: Passed",
        detail = "Verified the live HTTPS security certificate and confirmed no dangerous redirects before loading."
    ),
    VERIFIED_HTTP(
        label = "Live Redirect Check: Passed (HTTP)",
        detail = "Checked live redirects, though this site uses unencrypted HTTP."
    ),
    SSL_CERTIFICATE_ERROR(
        label = "HTTPS Certificate Check: Failed",
        detail = "The website's security certificate is invalid, expired, or does not match its domain."
    ),
    UNSAFE_REDIRECT(
        label = "Live Redirect Check: Dangerous Redirect",
        detail = "This link redirects to a suspicious or unsafe destination."
    ),
    UNREACHABLE(
        label = "Live Check: Website Unreachable",
        detail = "Could not connect to this website or resolve its domain."
    ),
    OFFLINE(
        label = "Live Check: Offline",
        detail = "No internet connection was available for live certificate and redirect checks."
    ),
    NOT_RUN(
        label = "Live Check: Skipped",
        detail = "Live connection was skipped because local checks already blocked this link."
    )
}

enum class ReasonSeverity {
    INFO,
    CAUTION,
    DANGER,
    CONFIRMED_THREAT
}

enum class ScanSource(val label: String) {
    MANUAL("Entered in App"),
    EXTERNAL_LINK("Opened from Another App"),
    BROWSER_NAVIGATION("Browser Link"),
    REDIRECT("Website Redirect")
}

data class RiskReason(
    val id: String,
    val title: String,
    val description: String,
    val severity: ReasonSeverity,
    val isConfirmedThreat: Boolean = false
)

data class RiskResult(
    val rawInput: String,
    val normalizedUrl: String,
    val host: String,
    val scheme: String,
    val riskLevel: RiskLevel,
    val decisionClassification: DecisionClassification = when (riskLevel) {
        RiskLevel.LOW_RISK -> DecisionClassification.SAFE
        RiskLevel.HIGH_RISK -> DecisionClassification.DANGEROUS
        RiskLevel.MEDIUM_RISK, RiskLevel.UNKNOWN -> DecisionClassification.UNKNOWN
    },
    val adGuardStatus: AdGuardStatus = AdGuardStatus.DISABLED,
    val liveInspectionStatus: LiveInspectionStatus = LiveInspectionStatus.NOT_RUN,
    val reasons: List<RiskReason>,
    val recommendedAction: String,
    val simpleExplanation: String,
    val isValidForBrowsing: Boolean,
    val scannedAtMillis: Long = System.currentTimeMillis(),
    val source: ScanSource = ScanSource.MANUAL
)
