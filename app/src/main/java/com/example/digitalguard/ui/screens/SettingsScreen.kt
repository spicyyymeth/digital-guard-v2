package com.example.digitalguard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.digitalguard.data.remote.AdGuardDnsClient
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.theme.CautionAmberText
import com.example.digitalguard.ui.theme.DangerRed
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.SafeGreenText
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.TextSecondary
import com.example.digitalguard.util.DefaultBrowserHelper
import com.example.digitalguard.viewmodel.ShieldUiState

@Composable
fun SettingsScreen(
    uiState: ShieldUiState,
    onBack: () -> Unit,
    onRequestBrowserRole: () -> Unit,
    onOpenDefaultAppsSettings: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onToggleAdGuard: (Boolean) -> Unit,
    onToggleAutoOpenLowRisk: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavySurface,
            title = {
                Text("Clear Scan History?", style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Text(
                    text = "This will remove all saved link scan records from this device.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Clear History")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Default Browser Setup Guidance
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isDefaultBrowser) Icons.Rounded.CheckCircle else ShieldIcons.Globe,
                                contentDescription = null,
                                tint = if (uiState.isDefaultBrowser) SafeGreen else ShieldBlue
                            )
                            Text(
                                text = "Default Browser Setup",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = if (uiState.isDefaultBrowser) {
                                "Digital Guard Shield is currently set as your default browser."
                            } else {
                                "Set Digital Guard as your default browser so links tapped in WhatsApp, SMS, and email are checked automatically before opening."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (uiState.isDefaultBrowser) SafeGreenText else TextSecondary
                        )

                        if (!uiState.isDefaultBrowser) {
                            if (DefaultBrowserHelper.canRequestBrowserRole()) {
                                Button(
                                    onClick = onRequestBrowserRole,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ShieldBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Set as Default Browser",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                Text(
                                    text = "On Android 8 & 9:\n" +
                                        "1. Tap 'Open Default Apps Settings' below.\n" +
                                        "2. Tap 'Browser app'.\n" +
                                        "3. Choose 'Digital Guard Shield'.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenDefaultAppsSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NavyBorder)
                            ) {
                                Text(
                                    text = "Open Default Apps Settings",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Safe Browsing Status
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = ShieldIcons.Shield,
                                contentDescription = null,
                                tint = ShieldBlue
                            )
                            Text(
                                text = "Safe Browsing Status",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = "Active Layers: On-Device Brand & URL Analyzer + AdGuard Family DNS + Live TLS & Redirect Check + Android WebView Safe Browsing",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SafeGreenText
                        )

                        Text(
                            text = "Internet Status: ${if (uiState.isOnline) "Connected" else "Offline"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Built-in AdGuard Family DNS Protection
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Built-in AdGuard Family DNS",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Blocks ads, trackers, phishing domains, and adult content inside Digital Guard using AdGuard DNS-over-HTTPS.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = uiState.adGuardEnabled,
                                onCheckedChange = onToggleAdGuard
                            )
                        }

                        Text(
                            text = "DoH: ${AdGuardDnsClient.ADGUARD_FAMILY_DOH_URL}\n" +
                                "DoT / Private DNS: ${AdGuardDnsClient.ADGUARD_FAMILY_DOT_HOST}\n" +
                                "IPv4: ${AdGuardDnsClient.ADGUARD_FAMILY_IPV4.joinToString(", ")}\n" +
                                "IPv6: ${AdGuardDnsClient.ADGUARD_FAMILY_IPV6.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        OutlinedButton(
                            onClick = onOpenNetworkSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text(
                                text = "System Private DNS Settings",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Browsing Preference
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Auto-open Low-Risk Links",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "When off, Digital Guard always shows the Scan Results page before loading any website.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = uiState.autoOpenLowRisk,
                            onCheckedChange = onToggleAutoOpenLowRisk
                        )
                    }
                }
            }

            // Protection Information
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ShieldBlue
                            )
                            Text(
                                text = "Protection Information",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "• Checks links for IP-only addresses, lookalike characters (Punycode), '@' tricks, misleading subdomains, URL shorteners, and unencrypted HTTP connections.\n" +
                                "• Rechecks redirects inside the Digital Guard browser before loading the new destination.\n" +
                                "• Never bypasses invalid HTTPS security certificates.\n" +
                                "• Limitation: Android apps that open links inside their own built-in browser (such as Chrome or social media in-app viewers) bypass the default browser unless you choose 'Open in Browser'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Clear Scan History
            item {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    enabled = uiState.scanHistory.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = if (uiState.scanHistory.isNotEmpty()) DangerRed else TextSecondary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Clear Scan History (${uiState.scanHistory.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.scanHistory.isNotEmpty()) DangerRed else TextSecondary
                    )
                }
            }

            // About Digital Guard
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "About Digital Guard Shield",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Version 1.0 • Built to help older adults and everyday users inspect links safely before opening them.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
