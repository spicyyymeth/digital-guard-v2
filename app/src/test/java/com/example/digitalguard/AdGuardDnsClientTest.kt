package com.example.digitalguard

import com.example.digitalguard.data.analyzer.SecurityDecisionEngine
import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.data.remote.AdGuardDnsClient
import com.example.digitalguard.data.remote.AdGuardDnsLookupResult
import com.example.digitalguard.data.repository.ShieldRepository
import com.example.digitalguard.domain.model.AdGuardStatus
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.viewmodel.ShieldViewModel
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class AdGuardDnsClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    private fun buildMockDnsAResponse(host: String, ipBytes: ByteArray): ByteArray {
        val query = AdGuardDnsClient.buildDnsQueryPacket(host)
        val out = ByteArrayOutputStream()
        out.write(query)
        val bytes = out.toByteArray()
        bytes[2] = 0x81.toByte()
        bytes[3] = 0x80.toByte()
        bytes[6] = 0x00
        bytes[7] = 0x01

        val full = ByteArrayOutputStream()
        full.write(bytes)
        full.write(0xC0)
        full.write(0x0C)
        full.write(0x00); full.write(0x01)
        full.write(0x00); full.write(0x01)
        full.write(0x00); full.write(0x00); full.write(0x00); full.write(0x3C)
        full.write(0x00); full.write(0x04)
        full.write(ipBytes)
        return full.toByteArray()
    }

    @Test
    fun parseDnsResponse_detectsZeroIpSinkholeAsBlocked() {
        val blockedPacket = buildMockDnsAResponse("ads.tracker.example", byteArrayOf(0, 0, 0, 0))
        val parsed = AdGuardDnsClient.parseDnsResponsePacket(blockedPacket)
        assertTrue(parsed is AdGuardDnsLookupResult.Blocked)

        val allowedPacket = buildMockDnsAResponse("example.org", byteArrayOf(93, 184.toByte(), 216.toByte(), 34))
        val allowed = AdGuardDnsClient.parseDnsResponsePacket(allowedPacket)
        assertTrue(allowed is AdGuardDnsLookupResult.Allowed)
        assertEquals(listOf("93.184.216.34"), (allowed as AdGuardDnsLookupResult.Allowed).resolvedIps)
    }

    @Test
    fun dohClient_cachesVerdictForRepeatedSubresourceRequests() = runTest {
        val blockedBytes = buildMockDnsAResponse("doubleclick.example", byteArrayOf(0, 0, 0, 0))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/dns-message")
                .setBody(Buffer().write(blockedBytes))
        )

        val client = AdGuardDnsClient(
            dohUrl = server.url("/dns-query").toString(),
            okHttpClient = OkHttpClient.Builder().readTimeout(1, TimeUnit.SECONDS).build(),
            isNetworkAvailable = { true }
        )

        assertTrue(client.isSubresourceHostBlockedSync("doubleclick.example", enabled = true))
        assertTrue(client.isSubresourceHostBlockedSync("doubleclick.example", enabled = true))
        assertEquals(1, server.requestCount)
        assertFalse(client.isSubresourceHostBlockedSync("doubleclick.example", enabled = false))
    }

    @Test
    fun decisionEngine_blocksDomainWhenAdGuardFamilyDnsBlocksIt() {
        val engine = SecurityDecisionEngine()
        val local = UrlAnalyzer().analyze("https://tracker-domain.example")
        val result = engine.decide(
            localResult = local,
            adGuardResult = AdGuardDnsLookupResult.Blocked("Blocked by AdGuard Family DNS")
        )

        assertEquals(DecisionClassification.DANGEROUS, result.decisionClassification)
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(AdGuardStatus.BLOCKED, result.adGuardStatus)
    }

    @Test
    fun viewModel_incrementsAdGuardBlockedCountForBlockedSubresources() {
        val blockedBytes = buildMockDnsAResponse("adserver.example", byteArrayOf(0, 0, 0, 0))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/dns-message")
                .setBody(Buffer().write(blockedBytes))
        )

        val adGuardClient = AdGuardDnsClient(
            dohUrl = server.url("/dns-query").toString(),
            okHttpClient = OkHttpClient.Builder().readTimeout(1, TimeUnit.SECONDS).build(),
            isNetworkAvailable = { true }
        )

        val repo = ShieldRepository(
            urlAnalyzer = UrlAnalyzer(),
            historyDataStore = null,
            adGuardDnsClient = adGuardClient
        )

        val vm = ShieldViewModel(repo)
        assertEquals(0, vm.uiState.value.adGuardBlockedCount)
        assertTrue(vm.shouldBlockWebViewSubresource("https://adserver.example/banner.js"))
        assertEquals(1, vm.uiState.value.adGuardBlockedCount)
    }
}
