package com.example.digitalguard.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.NavySurfaceVariant
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.SafeGreenText
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.ShieldBlueContainer
import com.example.digitalguard.ui.theme.TextSecondary

@Composable
fun ScanningScreen(
    urlBeingChecked: String,
    activeStage: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shieldPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )

    val stages = listOf(
        "Checking website address & typosquatting...",
        "Verifying AdGuard DNS & HTTPS certificate...",
        "Finalizing safety decision..."
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(156.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .scale(pulseScale)
                    .background(
                        color = ShieldBlue.copy(alpha = haloAlpha),
                        shape = CircleShape
                    )
            )
            CircularProgressIndicator(
                modifier = Modifier.size(128.dp),
                color = ShieldBlue,
                trackColor = NavySurfaceVariant,
                strokeWidth = 5.dp
            )
            Surface(
                modifier = Modifier.size(94.dp),
                shape = CircleShape,
                color = ShieldBlueContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ShieldIcons.Shield,
                        contentDescription = "Scanning Shield",
                        tint = ShieldBlue,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Checking Link Safety",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Please wait while Digital Guard checks this link.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = ShieldIcons.Link,
                    contentDescription = null,
                    tint = ShieldBlue,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = shortenUrlForDisplay(urlBeingChecked),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = NavySurface),
            border = BorderStroke(1.dp, NavyBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                stages.forEachIndexed { index, label ->
                    val isDone = index < activeStage
                    val isCurrent = index == activeStage
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isDone -> SafeGreenText
                            isCurrent -> MaterialTheme.colorScheme.onSurface
                            else -> TextSecondary.copy(alpha = 0.6f)
                        },
                        animationSpec = tween(300),
                        label = "stageTextColor_$index"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedContent(
                            targetState = when {
                                isDone -> 2
                                isCurrent -> 1
                                else -> 0
                            },
                            label = "stageIcon_$index"
                        ) { state ->
                            when (state) {
                                2 -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = SafeGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                                1 -> CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = ShieldBlue,
                                    strokeWidth = 3.dp
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .padding(4.dp)
                                        .background(Color.Gray.copy(alpha = 0.4f), CircleShape)
                                )
                            }
                        }

                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

internal fun shortenUrlForDisplay(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    val withoutQuery = trimmed.substringBefore('?').substringBefore('#')
    if (withoutQuery.length <= 44) return withoutQuery
    val withoutScheme = withoutQuery.removePrefix("https://").removePrefix("http://")
    val host = withoutScheme.substringBefore('/')
    val rest = withoutScheme.substringAfter('/', "")
    return if (rest.isBlank()) {
        host.take(44) + "..."
    } else {
        val shortRest = if (rest.length > 14) "${rest.take(14)}..." else rest
        "$host/$shortRest"
    }
}
