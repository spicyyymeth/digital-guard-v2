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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.digitalguard.domain.model.AdGuardStatus
import com.example.digitalguard.domain.model.DecisionClassification
import com.example.digitalguard.domain.model.LiveInspectionStatus
import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.domain.model.RiskResult
import com.example.digitalguard.ui.components.RiskBadgePill
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.components.riskVisualStyle
import com.example.digitalguard.ui.theme.CautionAmber
import com.example.digitalguard.ui.theme.CautionAmberText
import com.example.digitalguard.ui.theme.DangerRedText
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.TextSecondary

@Composable
fun ScanResultScreen(
    result: RiskResult,
    onOpenInBrowser: () -> Unit,
    onRetryScan: () -> Unit,
    onGoBackToSafety: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = riskVisualStyle(result.riskLevel)
    var showRiskProceedDialog by remember { mutableStateOf(false) }

    if (showRiskProceedDialog) {
        AlertDialog(
            onDismissRequest = { showRiskProceedDialog = false },
            containerColor = NavySurface,
            title = {
                Text(
                    text = "Are you sure you want to open this site?",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "Digital Guard detected warning signs on this website. Never enter passwords, bank details, or personal codes if you continue.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onGoBackToSafety,
                    colors = ButtonDefaults.buttonColors(containerColor = ShieldBlue)
                ) {
                    Text("Go Back to Safety")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRiskProceedDialog = false
                        onOpenInBrowser()
                    }
                ) {
                    Text(
                        text = "Open Anyway",
                        color = TextSecondary
                    )
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onGoBackToSafety,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Scan Results",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Classification & Simple Explanation Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = style.container),
                    border = BorderStroke(1.5.dp, style.accent.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = style.accent,
                                modifier = Modifier.size(42.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                RiskBadgePill(riskLevel = result.riskLevel)
                                val titleText = when {
                                    result.decisionClassification == DecisionClassification.SAFE ->
                                        "Safe to Access"
                                    result.riskLevel == RiskLevel.UNKNOWN ->
                                        "Unable to Verify This Link"
                                    result.riskLevel == RiskLevel.HIGH_RISK ->
                                        "Access Denied — Dangerous Link"
                                    else -> result.riskLevel.displayTitle
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = style.textColor
                                )
                            }
                        }

                        Text(
                            text = result.simpleExplanation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val displayHost = result.host.ifBlank { result.normalizedUrl.ifBlank { result.rawInput } }
                        if (displayHost.isNotBlank()) {
                            Text(
                                text = displayHost,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Minimal Findings: only show actual warnings or caution signs (no "Checked using HTTPS" / AdGuard / URL Checked boxes)
            val significantReasons = result.reasons.filter {
                it.severity != ReasonSeverity.INFO && it.id != "assumed_https"
            }

            if (significantReasons.isNotEmpty()) {
                items(
                    items = significantReasons,
                    key = { it.id }
                ) { reason ->
                    val reasonColor = when (reason.severity) {
                        ReasonSeverity.CONFIRMED_THREAT, ReasonSeverity.DANGER -> DangerRedText
                        ReasonSeverity.CAUTION -> CautionAmberText
                        ReasonSeverity.INFO -> MaterialTheme.colorScheme.onSurface
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NavySurface),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = reason.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = reasonColor
                            )
                            Text(
                                text = reason.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Action Buttons (Safe defaults!)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (result.riskLevel == RiskLevel.LOW_RISK && result.isValidForBrowsing) {
                        Button(
                            onClick = onOpenInBrowser,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafeGreen,
                                contentColor = Color(0xFF042214)
                            )
                        ) {
                            Icon(
                                imageVector = ShieldIcons.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Continue to Website",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onGoBackToSafety,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text(
                                text = "Go Back",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else if (result.riskLevel == RiskLevel.UNKNOWN) {
                        if (result.rawInput.isNotBlank()) {
                            Button(
                                onClick = onRetryScan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShieldBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Try Again",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onGoBackToSafety,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text(
                                text = "Go Back",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        Button(
                            onClick = onGoBackToSafety,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShieldBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = ShieldIcons.ShieldCheck,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "Go Back to Safety",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        val canOfferCautionProceed = result.isValidForBrowsing &&
                            result.adGuardStatus != AdGuardStatus.BLOCKED &&
                            result.liveInspectionStatus != LiveInspectionStatus.SSL_CERTIFICATE_ERROR

                        if (canOfferCautionProceed && result.riskLevel == RiskLevel.MEDIUM_RISK) {
                            OutlinedButton(
                                onClick = onOpenInBrowser,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Open Anyway (Use Caution)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CautionAmberText
                                )
                            }
                        } else if (canOfferCautionProceed && result.riskLevel == RiskLevel.HIGH_RISK) {
                            TextButton(
                                onClick = { showRiskProceedDialog = true },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = "Ignore warning and open anyway (Not Recommended)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
