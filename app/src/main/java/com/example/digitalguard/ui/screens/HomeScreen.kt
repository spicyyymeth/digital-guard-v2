package com.example.digitalguard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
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
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ShieldHeader(
                isProtectionActive = true,
                onSettingsClick = onOpenSettings
            )
        }

        // Safety Browser Hero + Address Bar
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, NavyBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SafeGreenContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = SafeGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Safety Browser",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SafeGreenText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NavySurfaceVariant
                        ) {
                            Text(
                                text = if (uiState.adGuardEnabled) "AdGuard DNS On" else "AdGuard Off",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = "Browse & Check Links Safely",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Digital Guard's main job is checking links you tap in other apps before they open. You can also paste or type any web address below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    AddressBar(
                        value = uiState.urlInput,
                        onValueChange = onUrlInputChange,
                        onSubmit = onScanClick,
                        placeholderText = "Enter or paste a link to check & browse..."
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
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShieldBlue,
                            contentColor = Color.White
                        )
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Checking Link Safety...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Check & Open Safely",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // External App Link Protection Status Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isDefaultBrowser) SafeGreenContainer else NavySurface
                ),
                border = BorderStroke(
                    1.dp,
                    if (uiState.isDefaultBrowser) SafeGreen.copy(alpha = 0.45f) else NavyBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (uiState.isDefaultBrowser) {
                                "Checking Links from Other Apps: ON"
                            } else {
                                "Enable Automatic Link Checking"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.isDefaultBrowser) SafeGreenText else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = if (uiState.isDefaultBrowser) {
                            "Links you tap in WhatsApp, SMS, or email are automatically routed here and scanned before loading."
                        } else {
                            "Set Digital Guard as your default browser so links tapped in WhatsApp, SMS, or email are checked automatically."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isDefaultBrowser) SafeGreenText.copy(alpha = 0.9f) else TextSecondary
                    )

                    if (!uiState.isDefaultBrowser) {
                        Button(
                            onClick = onRequestDefaultBrowser,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShieldBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Set as Default Safety Browser",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // How It Works Strip
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavySurface),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    SafetyStepBadge(
                        step = "1",
                        label = "Tap link in\nany app",
                        modifier = Modifier.weight(1f)
                    )
                    SafetyStepBadge(
                        step = "2",
                        label = "Shield scans\nfor threats",
                        modifier = Modifier.weight(1f)
                    )
                    SafetyStepBadge(
                        step = "3",
                        label = "Safe opens,\nrisks block",
                        modifier = Modifier.weight(1f)
                    )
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

        // Recent Checked Links Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Checked Links",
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
                    colors = CardDefaults.cardColors(containerColor = NavySurface),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Text(
                        text = "No links checked yet. Tap a link in WhatsApp, SMS, or email — or paste one above — to inspect it safely.",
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
    }
}

@Composable
private fun SafetyStepBadge(
    step: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(ShieldBlueContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelMedium,
                color = ShieldBlue
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

internal fun formatTimestamp(millis: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(millis))
}
