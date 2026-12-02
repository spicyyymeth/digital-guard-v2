package com.example.digitalguard.domain.model

data class ScanRecord(
    val id: String,
    val url: String,
    val host: String,
    val riskLevel: RiskLevel,
    val adGuardStatus: AdGuardStatus = AdGuardStatus.ALLOWED,
    val liveInspectionStatus: LiveInspectionStatus = LiveInspectionStatus.NOT_RUN,
    val summary: String,
    val reasons: List<String>,
    val recommendedAction: String,
    val timestampMillis: Long,
    val source: ScanSource = ScanSource.MANUAL
)

fun RiskResult.toScanRecord(id: String): ScanRecord {
    return ScanRecord(
        id = id,
        url = normalizedUrl.ifBlank { rawInput },
        host = host,
        riskLevel = riskLevel,
        adGuardStatus = adGuardStatus,
        liveInspectionStatus = liveInspectionStatus,
        summary = simpleExplanation,
        reasons = reasons.map { "${it.title}: ${it.description}" },
        recommendedAction = recommendedAction,
        timestampMillis = scannedAtMillis,
        source = source
    )
}
