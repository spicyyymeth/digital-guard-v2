package com.example.digitalguard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.ui.theme.CautionAmber
import com.example.digitalguard.ui.theme.CautionAmberContainer
import com.example.digitalguard.ui.theme.CautionAmberText
import com.example.digitalguard.ui.theme.DangerRed
import com.example.digitalguard.ui.theme.DangerRedContainer
import com.example.digitalguard.ui.theme.DangerRedText
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.SafeGreenContainer
import com.example.digitalguard.ui.theme.SafeGreenText
import com.example.digitalguard.ui.theme.UnknownSlate
import com.example.digitalguard.ui.theme.UnknownSlateContainer
import com.example.digitalguard.ui.theme.UnknownSlateText

data class RiskVisualStyle(
    val accent: Color,
    val container: Color,
    val textColor: Color,
    val icon: ImageVector
)

fun riskVisualStyle(level: RiskLevel): RiskVisualStyle {
    return when (level) {
        RiskLevel.LOW_RISK -> RiskVisualStyle(
            accent = SafeGreen,
            container = SafeGreenContainer,
            textColor = SafeGreenText,
            icon = ShieldIcons.ShieldCheck
        )
        RiskLevel.MEDIUM_RISK -> RiskVisualStyle(
            accent = CautionAmber,
            container = CautionAmberContainer,
            textColor = CautionAmberText,
            icon = ShieldIcons.ShieldAlert
        )
        RiskLevel.HIGH_RISK -> RiskVisualStyle(
            accent = DangerRed,
            container = DangerRedContainer,
            textColor = DangerRedText,
            icon = ShieldIcons.ShieldDanger
        )
        RiskLevel.UNKNOWN -> RiskVisualStyle(
            accent = UnknownSlate,
            container = UnknownSlateContainer,
            textColor = UnknownSlateText,
            icon = Icons.Rounded.Info
        )
    }
}

@Composable
fun RiskBadgePill(
    riskLevel: RiskLevel,
    modifier: Modifier = Modifier
) {
    val style = riskVisualStyle(riskLevel)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = style.container,
        border = BorderStroke(1.dp, style.accent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = riskLevel.shortBadge,
                style = MaterialTheme.typography.labelMedium,
                color = style.textColor
            )
        }
    }
}

@Composable
fun RiskCard(
    riskLevel: RiskLevel,
    title: String,
    subtitle: String,
    timestampLabel: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = riskVisualStyle(riskLevel)
    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
    )
    val border = BorderStroke(1.dp, style.accent.copy(alpha = 0.45f))

    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = style.container,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = riskLevel.displayTitle,
                    tint = style.accent,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = riskLevel.shortBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textColor
                    )
                    if (!timestampLabel.isNullOrBlank()) {
                        Text(
                            text = "• $timestampLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = cardColors,
            border = border
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = cardColors,
            border = border
        ) {
            content()
        }
    }
}
