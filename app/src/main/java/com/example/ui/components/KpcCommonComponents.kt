package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SchoolSettingsEntity
import com.example.data.model.PaymentEnvironment
import com.example.data.model.TransactionStatus
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatGnf(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${nf.format(amount)} GNF"
}

fun formatShortDate(millis: Long?): String {
    if (millis == null) return "—"
    return SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.FRANCE).format(Date(millis))
}

@Composable
fun KpcLogoAvatar(
    logoUri: String,
    modifier: Modifier = Modifier,
    sizeDp: Int = 46
) {
    Surface(
        modifier = modifier.size(sizeDp.dp),
        shape = CircleShape,
        color = KpcNavyDeep,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, KpcGoldAccent)
    ) {
        if (logoUri.isNotBlank()) {
            AsyncImage(
                model = logoUri,
                contentDescription = "Logo officiel KPC",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_kpc_crest),
                contentDescription = "Blason officiel Groupe Scolaire KPC",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }
    }
}

@Composable
fun InstitutionalHeroBanner(
    settings: SchoolSettingsEntity,
    title: String,
    subtitle: String,
    isOnline: Boolean,
    pendingSyncCount: Int,
    modifier: Modifier = Modifier
) {
    val env = PaymentEnvironment.safeValueOf(settings.paymentEnvironment)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = KpcNavyPrimary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_kpc_hero_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                KpcNavyDeep.copy(alpha = 0.94f),
                                KpcNavyPrimary.copy(alpha = 0.80f),
                                KpcNavyPrimary.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpcLogoAvatar(logoUri = settings.logoUri, sizeDp = 50)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            color = KpcGoldBright
                        )
                        Text(
                            text = settings.schoolName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${settings.motto} • Boké, Guinée",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                HorizontalDivider(color = KpcGoldAccent.copy(alpha = 0.35f))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (env == PaymentEnvironment.TEST_DEMO) KpcGoldContainer else KpcSuccessLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = env.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (env == PaymentEnvironment.TEST_DEMO) KpcGoldContainerDark else Color(0xFF065F46),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = if (isOnline) Color.White.copy(alpha = 0.16f) else KpcWarningLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isOnline) KpcGoldBright else KpcWarning,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOnline) "En ligne" else "Hors ligne ($pendingSyncCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOnline) Color.White else KpcWarning
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    ElevatedCard(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TransactionStatusBadge(statusRaw: String) {
    val status = TransactionStatus.safeValueOf(statusRaw)
    val (bg, fg) = when (status) {
        TransactionStatus.CONFIRME -> KpcSuccessLight to KpcSuccess
        TransactionStatus.EN_ATTENTE -> KpcWarningLight to KpcWarning
        TransactionStatus.REMBOURSE -> KpcNavySoft to KpcNavyPrimary
        TransactionStatus.ECHOUE, TransactionStatus.ANNULE -> KpcDangerLight to KpcDanger
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun InteractiveBarChartCard(
    title: String,
    subtitle: String,
    bars: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = KpcGoldAccent
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (bars.isEmpty()) {
                Text("Aucune donnée financière disponible.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    val count = bars.size
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.52f).coerceAtMost(48.dp.toPx())
                    val topPad = 12.dp.toPx()
                    val usableHeight = size.height - topPad - 8.dp.toPx()

                    for (i in 0..3) {
                        val y = topPad + usableHeight * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    bars.forEachIndexed { index, (_, value) ->
                        val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                        val barH = usableHeight * ratio
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        val top = topPad + (usableHeight - barH)
                        drawRoundRect(
                            color = if (index == bars.lastIndex) goldColor else primaryColor,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    bars.forEach { (label, value) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${value / 1000}k",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitleRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel)
            }
        }
    }
}
