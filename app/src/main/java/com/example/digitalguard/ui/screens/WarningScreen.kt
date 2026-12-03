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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.digitalguard.domain.model.ReasonSeverity
import com.example.digitalguard.domain.model.RiskResult
import com.example.digitalguard.ui.components.RiskBadgePill
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.theme.DangerRed
import com.example.digitalguard.ui.theme.DangerRedContainer
import com.example.digitalguard.ui.theme.DangerRedText
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.TextSecondary

@Composable
fun WarningScreen(
    result: RiskResult,
    onGoBackToSafety: () -> Unit,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .background(DangerRedContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ShieldIcons.ShieldDanger,
                    contentDescription = "Danger Warning Shield",
                    tint = DangerRed,
                    modifier = Modifier.size(72.dp)
                )
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Dangerous Website Detected",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DangerRedText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Warning! Suspicious Website — this link may be trying to steal your personal information.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                RiskBadgePill(riskLevel = result.riskLevel)
            }
        }

        // Blocked Domain & URL Card (non-clickable so user cannot open accidentally)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRedContainer),
                border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (result.host.isNotBlank()) {
                        Text(
                            text = "Suspicious Domain",
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerRedText
                        )
                        Text(
                            text = result.host,
                            style = MaterialTheme.typography.titleLarge,
                            color = DangerRedText
                        )
                    }
                    Text(
                        text = "Blocked Web Address",
                        style = MaterialTheme.typography.labelMedium,
                        color = DangerRedText
                    )
                    Text(
                        text = result.normalizedUrl.ifBlank { result.rawInput },
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRedText.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "Digital Guard stopped this website before it could load.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRedText
                    )
                }
            }
        }

        // Reasons Section
        item {
            Text(
                text = "Why this link was flagged",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(
            items = result.reasons.filter { it.severity != ReasonSeverity.INFO },
            key = { it.id }
        ) { reason ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavySurface),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = reason.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DangerRedText
                    )
                    Text(
                        text = reason.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Recommended Action Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = ShieldIcons.Shield,
                        contentDescription = null,
                        tint = ShieldBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Recommended Action",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = result.recommendedAction,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Prominent "Go Back to Safety" button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onGoBackToSafety,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShieldBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Go Back to Safety",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = onViewDetails) {
                Text(
                    text = "View Details",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }
    }
}
