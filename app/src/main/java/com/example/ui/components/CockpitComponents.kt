package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EngineStatus
import com.example.ui.theme.AmberWave
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoMetricStyle

@Composable
fun LtrMonoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSizeSp: Float = 13.5f,
    fontWeight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = 1,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            style = MonoMetricStyle.copy(
                fontSize = fontSizeSp.sp,
                fontWeight = fontWeight,
            ),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RadarPowerOrb(
    status: EngineStatus,
    bandLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = status == EngineStatus.ACTIVE ||
        status == EngineStatus.DISCOVERING ||
        status == EngineStatus.CONNECTED
    val isBusy = status == EngineStatus.STARTING

    val accent = when (status) {
        EngineStatus.CONNECTED -> EmeraldSignal
        EngineStatus.ACTIVE, EngineStatus.DISCOVERING -> CyanPulse
        EngineStatus.STARTING -> AmberWave
        EngineStatus.ERROR -> CoralAlert
        EngineStatus.IDLE -> CyanPulse
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "orb_scale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val wave1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 1100 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave1",
    )
    val wave2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBusy) 1100 else 2200, delayMillis = if (isBusy) 550 else 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave2",
    )
    val corePulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "corePulse",
    )

    Box(
        modifier = modifier
            .size(216.dp)
            .scale(scale),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.31f
            val maxExtra = size.minDimension * 0.19f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isLive || isBusy) 0.28f else 0.12f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = size.minDimension * 0.5f,
                ),
                radius = size.minDimension * 0.5f,
                center = center,
            )

            // Static calibrated tick ring
            drawCircle(
                color = accent.copy(alpha = if (isLive) 0.35f else 0.16f),
                radius = baseRadius + 14.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            if (isLive || isBusy) {
                listOf(wave1, wave2).forEach { progress ->
                    val r = baseRadius + maxExtra * progress
                    val alpha = (1f - progress).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = r,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            } else {
                drawCircle(
                    color = accent.copy(alpha = 0.08f * corePulse),
                    radius = baseRadius + 24.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        val orbGradient = if (isLive) {
            Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), CockpitCardElevated))
        } else {
            Brush.linearGradient(listOf(CockpitCardElevated, CockpitCard))
        }

        Surface(
            modifier = Modifier
                .size(136.dp)
                .clip(CircleShape)
                .testTag("power_orb_button")
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = accent),
                    onClickLabel = stringResource(R.string.cd_power_button),
                    onClick = onClick,
                ),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isLive || isBusy) 2.5.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(accent, accent.copy(alpha = if (isLive) 0.55f else 0.25f)),
                ),
            ),
            shadowElevation = 12.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(orbGradient),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Rounded.Stop else Icons.Rounded.PowerSettingsNew,
                        contentDescription = stringResource(R.string.cd_power_button),
                        tint = accent,
                        modifier = Modifier.size(38.dp),
                    )
                    Text(
                        text = when (status) {
                            EngineStatus.IDLE -> "تشغيل الشبكة"
                            EngineStatus.STARTING -> "جارٍ البدء"
                            EngineStatus.ACTIVE -> "إيقاف"
                            EngineStatus.DISCOVERING -> "إيقاف البحث"
                            EngineStatus.CONNECTED -> "متصل"
                            EngineStatus.ERROR -> "إعادة المحاولة"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    LtrMonoText(
                        text = bandLabel,
                        color = accent,
                        fontSizeSp = 11f,
                    )
                }
            }
        }
    }
}

@Composable
fun CredentialCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
            )
            Spacer(Modifier.height(2.dp))
            LtrMonoText(
                text = value.ifBlank { "—" },
                color = MaterialTheme.colorScheme.onSurface,
                fontSizeSp = 14f,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            trailingExtra?.invoke()
            IconButton(
                onClick = onCopy,
                enabled = value.isNotBlank(),
                modifier = Modifier.testTag("copy_${label.replace(' ', '_')}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_value),
                    tint = if (value.isNotBlank()) CyanPulse else InkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun BridgeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = CockpitCard,
        border = BorderStroke(1.dp, CockpitOutline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SignalArcGauge(
    signalLevel: Int,
    rssiDbm: Int,
    frequencyMhz: Int,
    modifier: Modifier = Modifier,
) {
    val normalized = (signalLevel / 4f).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = normalized * 240f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "signal_sweep",
    )
    val is5Ghz = frequencyMhz >= 4900
    val arcColor = when {
        signalLevel >= 3 && is5Ghz -> EmeraldSignal
        signalLevel >= 2 -> CyanPulse
        signalLevel == 1 -> AmberWave
        else -> InkMuted
    }

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val inset = strokeWidth / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Track arc
            drawArc(
                color = CockpitOutline,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            // Active sweep arc
            if (animatedSweep > 0f) {
                drawArc(
                    brush = Brush.linearGradient(listOf(CyanPulse, arcColor)),
                    startAngle = 150f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LtrMonoText(
                text = if (rssiDbm > -120) "$rssiDbm dBm" else "N/A",
                color = MaterialTheme.colorScheme.onSurface,
                fontSizeSp = 19f,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    rssiDbm <= -120 -> "غير متصل"
                    is5Ghz -> "نطاق 5GHz"
                    frequencyMhz in 2400..2500 -> "نطاق 2.4GHz"
                    else -> "إشارة Wi-Fi"
                },
                style = MaterialTheme.typography.labelSmall,
                color = arcColor,
            )
            if (frequencyMhz > 0) {
                Spacer(Modifier.height(2.dp))
                LtrMonoText(
                    text = "$frequencyMhz MHz",
                    color = InkSecondary,
                    fontSizeSp = 11f,
                )
            }
        }
    }
}

@Composable
fun LatencySparkline(
    samples: List<Long>,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        if (samples.isEmpty()) return@Canvas
        val maxVal = (samples.maxOrNull() ?: 10L).coerceAtLeast(10L).toFloat()
        val minVal = 0f
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = if (samples.size == 1) 0f else size.width / (samples.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { index, value ->
            val x = if (samples.size == 1) size.width / 2f else index * stepX
            val normalized = ((value - minVal) / range).coerceIn(0f, 1f)
            val y = size.height - 8.dp.toPx() - normalized * (size.height - 18.dp.toPx())
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        if (samples.size > 1) {
            fillPath.lineTo((samples.size - 1) * stepX, size.height)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(CyanPulse.copy(alpha = 0.28f), Color.Transparent),
                ),
            )
            drawPath(
                path = linePath,
                color = CyanPulse,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        samples.forEachIndexed { index, value ->
            val x = if (samples.size == 1) size.width / 2f else index * stepX
            val normalized = ((value - minVal) / range).coerceIn(0f, 1f)
            val y = size.height - 8.dp.toPx() - normalized * (size.height - 18.dp.toPx())
            val dotColor = when {
                value <= 15 -> EmeraldSignal
                value <= 45 -> CyanPulse
                else -> AmberWave
            }
            drawCircle(color = dotColor, radius = 4.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}
