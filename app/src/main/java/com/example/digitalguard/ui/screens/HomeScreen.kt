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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.digitalguard.domain.model.ScanRecord
import com.example.digitalguard.ui.components.AddressBar
import com.example.digitalguard.ui.components.RiskCard
import com.example.digitalguard.ui.components.ShieldHeader
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.theme.CautionAmber
import com.example.digitalguard.ui.theme.CautionAmberContainer
import com.example.digitalguard.ui.theme.CautionAmberText
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.NavySurfaceVariant
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.SafeGreenContainer
import com.example.digitalguard.ui.theme.SafeGreenText
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.ShieldBlueContainer
import com.example.digitalguard.ui.theme.TextSecondary
import com.example.digitalguard.viewmodel.ShieldUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
    uiState: ShieldUiState,
    onUrlInputChange: (String) -> Unit,
    onScanClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestDefaultBrowser: () -> Unit,
    onOpenHistoryRecord: (ScanRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ShieldHeader(
                isProtectionActive = true,
                onSettingsClick = onOpenSettings
            )
        }

        // Protection Status Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isDefaultBrowser) SafeGreenContainer else ShieldBlueContainer
                ),
                border = BorderStroke(
                    1.dp,
                    if (uiState.isDefaultBrowser) SafeGreen.copy(alpha = 0.5f) else ShieldBlue.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isDefaultBrowser) Icons.Rounded.CheckCircle else ShieldIcons.Shield,
                            contentDescription = null,
                            tint = if (uiState.isDefaultBrowser) SafeGreen else ShieldBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (uiState.isDefaultBrowser) {
                                "Automatic Link Protection Active"
                            } else {
                                "Set Digital Guard as Default Browser"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.isDefaultBrowser) SafeGreenText else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = if (uiState.isDefaultBrowser) {
                            "When you tap links in WhatsApp, SMS, or email, Digital Guard checks them before loading the page."
                        } else {
                            "To automatically check links you tap in WhatsApp, SMS, or email, set Digital Guard Shield as your default browser."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!uiState.isDefaultBrowser) {
                        OutlinedButton(
                            onClick = onRequestDefaultBrowser,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, ShieldBlue),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "Set as Default Browser",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        if (!uiState.isOnline) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CautionAmberContainer,
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = CautionAmber
                        )
                        Text(
                            text = "No internet connection. On-device URL checks still work, but online Safe Browsing checks cannot run.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CautionAmberText
                        )
                    }
                }
            }
        }

        // URL Input + Scan Button Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavySurface),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Check a Website Link",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    AddressBar(
                        value = uiState.urlInput,
                        onValueChange = onUrlInputChange,
                        onSubmit = onScanClick
                    )

                    if (!uiState.statusBannerMessage.isNullOrBlank()) {
                        Text(
                            text = uiState.statusBannerMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CautionAmberText
                        )
                    }

                    Button(
                        onClick = onScanClick,
                        enabled = !uiState.isScanning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShieldBlue,
                            contentColor = Color.White
                        )
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "Checking Link Safety...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Scan Link",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Recent Scan History Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Scan History",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (uiState.scanHistory.isNotEmpty()) {
                    Text(
                        text = "${uiState.scanHistory.size} saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (uiState.scanHistory.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySurfaceVariant)
                ) {
                    Text(
                        text = "No links scanned yet. Paste a link above or tap a link from WhatsApp, SMS, or email to inspect it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(
                items = uiState.scanHistory.take(10),
                key = { it.id }
            ) { record ->
                RiskCard(
                    riskLevel = record.riskLevel,
                    title = record.host.ifBlank { record.url },
                    subtitle = record.url,
                    timestampLabel = formatTimestamp(record.timestampMillis),
                    onClick = { onOpenHistoryRecord(record) }
                )
            }
        }

        // Protection Info Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavySurface),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = ShieldBlue
                        )
                        Text(
                            text = "Good to Know",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "• Digital Guard inspects web links before opening them in the browser.\n" +
                            "• Even with a clean check, never share bank PINs, passwords, or OTPs unless you are sure of the sender.\n" +
                            "• Links opened inside another app's built-in viewer (such as Chrome or social media in-app browsers) are controlled by that app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

internal fun formatTimestamp(millis: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(millis))
}
