package com.example.digitalguard

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.digitalguard.data.analyzer.UrlAnalyzer
import com.example.digitalguard.data.local.ScanHistoryDataStore
import com.example.digitalguard.data.remote.AdGuardDnsClient
import com.example.digitalguard.data.remote.LiveLinkInspector
import com.example.digitalguard.data.repository.ShieldRepository
import com.example.digitalguard.ui.screens.BrowserScreen
import com.example.digitalguard.ui.screens.HomeScreen
import com.example.digitalguard.ui.screens.ScanResultScreen
import com.example.digitalguard.ui.screens.ScanningScreen
import com.example.digitalguard.ui.screens.SettingsScreen
import com.example.digitalguard.ui.screens.WarningScreen
import com.example.digitalguard.ui.theme.DigitalGuardTheme
import com.example.digitalguard.util.DefaultBrowserHelper
import com.example.digitalguard.viewmodel.AppScreen
import com.example.digitalguard.viewmodel.ShieldViewModel
import com.example.digitalguard.viewmodel.ShieldViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: ShieldViewModel

    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || DefaultBrowserHelper.isDefaultBrowser(this)) {
            refreshEnvironment()
        } else {
            refreshEnvironment()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )

        val appContext = applicationContext
        val repository = ShieldRepository(
            urlAnalyzer = UrlAnalyzer(),
            adGuardDnsClient = AdGuardDnsClient(
                isNetworkAvailable = { DefaultBrowserHelper.isNetworkAvailable(appContext) }
            ),
            liveLinkInspector = LiveLinkInspector(
                isNetworkAvailable = { DefaultBrowserHelper.isNetworkAvailable(appContext) }
            ),
            historyDataStore = ScanHistoryDataStore(appContext)
        )

        viewModel = ViewModelProvider(
            this,
            ShieldViewModelFactory(repository)
        )[ShieldViewModel::class.java]

        refreshEnvironment()
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            DigitalGuardTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Prompt for Android 10+ default browser role at most once automatically
                LaunchedEffect(
                    uiState.isDefaultBrowser,
                    uiState.hasPromptedDefaultBrowser,
                    uiState.currentScreen
                ) {
                    if (!uiState.isDefaultBrowser &&
                        !uiState.hasPromptedDefaultBrowser &&
                        uiState.currentScreen == AppScreen.HOME &&
                        DefaultBrowserHelper.canRequestBrowserRole()
                    ) {
                        viewModel.markDefaultBrowserPrompted()
                        requestBrowserRole()
                    }
                }

                // Back button handling: route back to the previous screen/event,
                // or return to the originating app if opened via ACTION_VIEW at the root.
                BackHandler(
                    enabled = uiState.currentScreen == AppScreen.SETTINGS ||
                        uiState.currentScreen == AppScreen.SCANNING ||
                        uiState.currentScreen == AppScreen.SCAN_RESULT ||
                        uiState.currentScreen == AppScreen.WARNING
                ) {
                    if (!viewModel.navigateBack()) {
                        finish()
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)

                    when (uiState.currentScreen) {
                        AppScreen.HOME -> {
                            HomeScreen(
                                uiState = uiState,
                                onUrlInputChange = viewModel::onUrlInputChanged,
                                onScanClick = viewModel::scanEnteredUrl,
                                onOpenSettings = viewModel::openSettings,
                                onRequestDefaultBrowser = { requestDefaultBrowserFlow() },
                                onOpenHistoryRecord = viewModel::openHistoryRecord,
                                modifier = contentModifier
                            )
                        }

                        AppScreen.SCANNING -> {
                            ScanningScreen(
                                urlBeingChecked = uiState.scanningUrl,
                                activeStage = uiState.scanningStage,
                                modifier = contentModifier
                            )
                        }

                        AppScreen.WARNING -> {
                            val result = uiState.currentScanResult
                            if (result != null) {
                                WarningScreen(
                                    result = result,
                                    onGoBackToSafety = {
                                        if (!viewModel.navigateBack()) {
                                            finish()
                                        }
                                    },
                                    onViewDetails = viewModel::openScanDetailsFromWarning,
                                    modifier = contentModifier
                                )
                            } else {
                                LaunchedEffect(Unit) { viewModel.navigateHome() }
                            }
                        }

                        AppScreen.SCAN_RESULT -> {
                            val result = uiState.currentScanResult
                            if (result != null) {
                                ScanResultScreen(
                                    result = result,
                                    onOpenInBrowser = viewModel::proceedToBrowserFromResult,
                                    onRetryScan = viewModel::retryCurrentScan,
                                    onGoBackToSafety = {
                                        if (!viewModel.navigateBack()) {
                                            finish()
                                        }
                                    },
                                    modifier = contentModifier
                                )
                            } else {
                                LaunchedEffect(Unit) { viewModel.navigateHome() }
                            }
                        }

                        AppScreen.BROWSER -> {
                            val activeUrl = uiState.activeBrowserUrl
                            if (!activeUrl.isNullOrBlank()) {
                                BrowserScreen(
                                    activeUrl = activeUrl,
                                    currentRiskLevel = uiState.currentScanResult?.riskLevel
                                        ?: com.example.digitalguard.domain.model.RiskLevel.UNKNOWN,
                                    adGuardEnabled = uiState.adGuardEnabled,
                                    adGuardBlockedCount = uiState.adGuardBlockedCount,
                                    browserError = uiState.browserError,
                                    isUrlApproved = viewModel::isUrlApprovedForCurrentBrowserSession,
                                    shouldBlockSubresource = viewModel::shouldBlockWebViewSubresource,
                                    onAddressSubmitted = { url -> viewModel.scanAndRoute(url) },
                                    onNavigationIntercepted = viewModel::onWebViewNavigationIntercepted,
                                    onBlockedScheme = viewModel::onWebViewBlockedScheme,
                                    onSafeBrowsingThreat = viewModel::onWebViewSafeBrowsingThreat,
                                    onSslError = viewModel::onWebViewSslError,
                                    onLoadError = viewModel::onBrowserLoadError,
                                    onClearError = viewModel::clearBrowserError,
                                    onOpenSecurityReport = viewModel::openCurrentPageScanReport,
                                    onNavigateBack = {
                                        if (!viewModel.navigateBack()) {
                                            finish()
                                        }
                                    },
                                    onNavigateHome = viewModel::navigateHome,
                                    modifier = contentModifier
                                )
                            } else {
                                LaunchedEffect(Unit) { viewModel.navigateHome() }
                            }
                        }

                        AppScreen.SETTINGS -> {
                            SettingsScreen(
                                uiState = uiState,
                                onBack = {
                                    if (!viewModel.navigateBack()) {
                                        viewModel.navigateHome()
                                    }
                                },
                                onRequestBrowserRole = { requestDefaultBrowserFlow() },
                                onOpenDefaultAppsSettings = { openDefaultAppsSettings() },
                                onOpenNetworkSettings = { openNetworkSettings() },
                                onToggleAdGuard = viewModel::setAdGuardEnabled,
                                onToggleAutoOpenLowRisk = viewModel::setAutoOpenLowRisk,
                                onClearHistory = viewModel::clearHistory,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshEnvironment()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val incomingUrl = intent.dataString ?: return
        if (incomingUrl.isNotBlank()) {
            viewModel.handleExternalIntentUrl(incomingUrl)
        }
    }

    private fun refreshEnvironment() {
        viewModel.updateEnvironmentStatus(
            isDefaultBrowser = DefaultBrowserHelper.isDefaultBrowser(this),
            isOnline = DefaultBrowserHelper.isNetworkAvailable(this)
        )
    }

    private fun requestDefaultBrowserFlow() {
        if (DefaultBrowserHelper.canRequestBrowserRole()) {
            requestBrowserRole()
        } else {
            openDefaultAppsSettings()
        }
    }

    private fun requestBrowserRole() {
        val roleIntent = DefaultBrowserHelper.createBrowserRoleRequestIntent(this)
        if (roleIntent != null) {
            viewModel.markDefaultBrowserPrompted()
            roleRequestLauncher.launch(roleIntent)
        } else {
            openDefaultAppsSettings()
        }
    }

    private fun openDefaultAppsSettings() {
        runCatching {
            startActivity(DefaultBrowserHelper.createDefaultAppsSettingsIntent(this))
        }
    }

    private fun openNetworkSettings() {
        runCatching {
            startActivity(DefaultBrowserHelper.createNetworkSettingsIntent(this))
        }
    }
}
