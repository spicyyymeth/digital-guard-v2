package com.example.digitalguard

import com.example.digitalguard.data.analyzer.SecurityDecisionEngine
import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.data.remote.AdGuardDnsLookupResult
import com.example.digitalguard.data.remote.LiveLinkInspectionResult
import com.example.digitalguard.data.remote.LiveLinkInspector
import com.example.digitalguard.data.repository.ShieldRepository
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.LiveInspectionStatus
import com.example.digitalguard.domain.model.RiskLevel
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class LiveLinkInspectorTest {

    private lateinit var webServer: MockWebServer

    @Before
    fun setup() {
        webServer = MockWebServer()
        webServer.start()
    }

    @After
    fun teardown() {
        webServer.shutdown()
    }

    @Test
    fun cleanHttpsSite_isAllowedWhenAdGuardAndTlsPass() {
        val engine = SecurityDecisionEngine()
        val local = UrlAnalyzer().analyze("https://www.wikipedia.org")

        val result = engine.decide(
            localResult = local,
            adGuardResult = AdGuardDnsLookupResult.Allowed(listOf("198.35.26.96")),
            liveInspection = LiveLinkInspectionResult.Inspected(
                finalUrl = "https://www.wikipedia.org",
                redirectChain = emptyList(),
                tlsVerified = true,
                httpStatusCode = 200
            )
        )

        assertEquals(DecisionClassification.SAFE, result.decisionClassification)
        assertEquals(RiskLevel.LOW_RISK, result.riskLevel)
        assertEquals(LiveInspectionStatus.VERIFIED_HTTPS, result.liveInspectionStatus)
    }

    @Test
    fun sslCertificateFailure_isDeniedAsDangerous() {
        val engine = SecurityDecisionEngine()
        val local = UrlAnalyzer().analyze("https://expired.badssl.com")

        val result = engine.decide(
            localResult = local,
            adGuardResult = AdGuardDnsLookupResult.Allowed(listOf("104.154.89.105")),
            liveInspection = LiveLinkInspectionResult.SslCertificateError(
                url = "https://expired.badssl.com",
                detail = "Certificate expired"
            )
        )

        assertEquals(DecisionClassification.DANGEROUS, result.decisionClassification)
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(LiveInspectionStatus.SSL_CERTIFICATE_ERROR, result.liveInspectionStatus)
    }

    @Test
    fun redirectToDangerousDestination_isUnmaskedAndDenied() = runTest {
        webServer.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", "https://paypal.com.verify-account.xyz/login")
        )

        val inspector = LiveLinkInspector(
            okHttpClient = OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .readTimeout(1, TimeUnit.SECONDS)
                .build(),
            isNetworkAvailable = { true }
        )

        val repo = ShieldRepository(
            urlAnalyzer = UrlAnalyzer(),
            historyDataStore = null,
            adGuardDnsClient = null,
            liveLinkInspector = inspector
        )

        val result = repo.scanUrl(webServer.url("/go").toString())
        assertEquals(DecisionClassification.DANGEROUS, result.decisionClassification)
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertTrue(result.reasons.any { it.id == "unmasked_redirect" })
    }

    @Test
    fun redirectToJavascriptScheme_isBlockedImmediatelyAsUnsafeRedirect() = runTest {
        webServer.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", "javascript:alert(1)")
        )

        val inspector = LiveLinkInspector(
            okHttpClient = OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .readTimeout(1, TimeUnit.SECONDS)
                .build(),
            isNetworkAvailable = { true }
        )

        val result = inspector.inspect(webServer.url("/trap").toString())
        assertTrue(result is LiveLinkInspectionResult.UnsafeRedirect)
    }
}
