package com.example.digitalguard

import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.data.remote.AdGuardDnsClient
import com.example.digitalguard.data.repository.ShieldRepository
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.viewmodel.AppScreen
import com.example.digitalguard.viewmodel.ShieldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShieldViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(isOnline: Boolean = true): ShieldViewModel {
        val repo = ShieldRepository(
            urlAnalyzer = UrlAnalyzer(),
            historyDataStore = null,
            adGuardDnsClient = AdGuardDnsClient(
                ioDispatcher = testDispatcher,
                isNetworkAvailable = { false } // offline DNS skips real network in unit tests
            )
        )
        val offlineRepo = if (isOnline) {
            ShieldRepository(
                urlAnalyzer = UrlAnalyzer(),
                historyDataStore = null,
                adGuardDnsClient = null,
                liveLinkInspector = null
            )
        } else {
            repo
        }
        return ShieldViewModel(offlineRepo)
    }

    @Test
    fun externalHighRiskLink_routesToWarningWithoutAutoLoadingBrowser() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.handleExternalIntentUrl("https://paypal.com.verify-user.xyz/login")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(AppScreen.WARNING, state.currentScreen)
        assertEquals(RiskLevel.HIGH_RISK, state.currentScanResult?.riskLevel)
        assertEquals(DecisionClassification.DANGEROUS, state.currentScanResult?.decisionClassification)
        assertTrue(state.launchedFromExternalIntent)
        assertNull(state.activeBrowserUrl)
    }

    @Test
    fun safeExternalLink_automaticallyOpensInBrowser() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.handleExternalIntentUrl("https://www.wikipedia.org/wiki/Phishing")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(AppScreen.BROWSER, state.currentScreen)
        assertEquals(DecisionClassification.SAFE, state.currentScanResult?.decisionClassification)
        assertEquals("https://www.wikipedia.org/wiki/Phishing", state.activeBrowserUrl)
        assertTrue(vm.isUrlApprovedForCurrentBrowserSession("https://www.wikipedia.org/wiki/Phishing"))
        assertTrue(vm.isUrlApprovedForCurrentBrowserSession("https://wikipedia.org/"))
        assertFalse(vm.isUrlApprovedForCurrentBrowserSession("https://evil-phishing.xyz/login"))
    }

    @Test
    fun offlineConnection_routesToUnknownAndDoesNotAutoOpen() = runTest(testDispatcher) {
        val vm = createViewModel(isOnline = false)
        vm.handleExternalIntentUrl("https://www.wikipedia.org")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(AppScreen.SCAN_RESULT, state.currentScreen)
        assertEquals(RiskLevel.UNKNOWN, state.currentScanResult?.riskLevel)
        assertEquals(DecisionClassification.UNKNOWN, state.currentScanResult?.decisionClassification)
        assertNull(state.activeBrowserUrl)
        assertFalse(vm.isUrlApprovedForCurrentBrowserSession("https://www.wikipedia.org"))
    }

    @Test
    fun redirectToDangerousDestination_isRecheckedAndBlocked() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.handleExternalIntentUrl("https://www.wikipedia.org")
        advanceUntilIdle()
        assertEquals(AppScreen.BROWSER, vm.uiState.value.currentScreen)

        vm.onWebViewNavigationIntercepted(
            targetUrl = "https://192.168.0.10/bank-login",
            isRedirect = true
        )
        advanceUntilIdle()

        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)
        assertEquals(RiskLevel.HIGH_RISK, vm.uiState.value.currentScanResult?.riskLevel)
        assertNull(vm.uiState.value.activeBrowserUrl)
    }

    @Test
    fun multipleIncomingLinks_processesLatestAndDeduplicatesImmediateRepeat() = runTest(testDispatcher) {
        val vm = createViewModel()

        vm.handleExternalIntentUrl("https://www.wikipedia.org", nowMs = 1000L)
        vm.handleExternalIntentUrl("https://www.wikipedia.org", nowMs = 1200L)
        advanceUntilIdle()
        assertEquals(AppScreen.BROWSER, vm.uiState.value.currentScreen)

        vm.handleExternalIntentUrl("https://paypal-verify-login.xyz/auth", nowMs = 1500L)
        advanceUntilIdle()
        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)
    }

    @Test
    fun sslError_navigatesToWarningAndClearsActiveBrowserUrl() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.onWebViewSslError("https://expired.badssl.com", "Certificate expired")

        val state = vm.uiState.value
        assertEquals(AppScreen.WARNING, state.currentScreen)
        assertEquals(RiskLevel.HIGH_RISK, state.currentScanResult?.riskLevel)
        assertNull(state.activeBrowserUrl)
    }

    @Test
    fun navigateBack_fromSecurityReportInBrowser_returnsToBrowser() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.handleExternalIntentUrl("https://www.wikipedia.org/wiki/Phishing")
        advanceUntilIdle()
        assertEquals(AppScreen.BROWSER, vm.uiState.value.currentScreen)

        vm.openCurrentPageScanReport()
        assertEquals(AppScreen.SCAN_RESULT, vm.uiState.value.currentScreen)

        val handled = vm.navigateBack()
        assertTrue(handled)
        assertEquals(AppScreen.BROWSER, vm.uiState.value.currentScreen)
        assertEquals("https://www.wikipedia.org/wiki/Phishing", vm.uiState.value.activeBrowserUrl)
    }

    @Test
    fun navigateBack_fromViewDetailsOnWarning_returnsToWarningThenOrigin() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.onUrlInputChanged("https://paypal.com.verify-user.xyz/login")
        vm.scanEnteredUrl()
        advanceUntilIdle()
        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)

        vm.openScanDetailsFromWarning()
        assertEquals(AppScreen.SCAN_RESULT, vm.uiState.value.currentScreen)

        assertTrue(vm.navigateBack())
        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)

        assertTrue(vm.navigateBack())
        assertEquals(AppScreen.HOME, vm.uiState.value.currentScreen)
    }

    @Test
    fun navigateBack_fromExternalIntentRoot_returnsFalseToExitToOriginatingApp() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.handleExternalIntentUrl("https://paypal.com.verify-user.xyz/login")
        advanceUntilIdle()
        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)

        vm.openScanDetailsFromWarning()
        assertEquals(AppScreen.SCAN_RESULT, vm.uiState.value.currentScreen)

        // First back returns to Warning
        assertTrue(vm.navigateBack())
        assertEquals(AppScreen.WARNING, vm.uiState.value.currentScreen)

        // Second back at root of external intent returns false so Activity finishes
        assertFalse(vm.navigateBack())
    }
}
