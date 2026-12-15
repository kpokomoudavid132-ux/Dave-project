package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.NotificationEntity
import com.example.data.local.SyncOperationEntity
import com.example.data.model.NotificationType
import com.example.data.model.SyncStatus
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.formatShortDate
import com.example.ui.theme.*

@Composable
fun NotificationsAndSyncScreen(
    notifications: List<NotificationEntity>,
    syncOperations: List<SyncOperationEntity>,
    isOnline: Boolean,
    forceOfflineTest: Boolean,
    onToggleOfflineTest: () -> Unit,
    onSynchronizeNow: () -> Unit,
    onDiscardConflict: (SyncOperationEntity) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isOnline) MaterialTheme.colorScheme.surface else KpcWarningLight
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isOnline) KpcSuccess else KpcWarning
                            )
                            Column {
                                Text(
                                    text = if (isOnline) "Connexion active" else "Mode hors connexion",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${syncOperations.size} opération(s) en file d'attente",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Switch(
                            checked = forceOfflineTest,
                            onCheckedChange = { onToggleOfflineTest() },
                            modifier = Modifier.testTag("offline_simulation_switch")
                        )
                    }
                    Text(
                        "Les données synchronisées restent consultables hors ligne. Les paiements préparés sans réseau ne sont jamais validés sans confirmation officielle en ligne.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSynchronizeNow,
                        enabled = syncOperations.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("sync_now_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Synchroniser & vérifier maintenant")
                    }
                }
            }
        }

        if (syncOperations.isNotEmpty()) {
            item { SectionTitleRow(title = "File de synchronisation") }
            items(syncOperations, key = { it.id }) { op ->
                val st = SyncStatus.safeValueOf(op.status)
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(op.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text(st.label) })
                        }
                        if (op.conflictReason.isNotBlank()) {
                            Text("Conflit : ${op.conflictReason}", style = MaterialTheme.typography.bodySmall, color = KpcDanger)
                            OutlinedButton(onClick = { onDiscardConflict(op) }) {
                                Text("Supprimer l'opération en conflit")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionTitleRow(
                title = "Centre de notifications (${notifications.count { !it.isRead }} non lues)",
                actionLabel = if (notifications.any { !it.isRead }) "Tout marquer lu" else null,
                onActionClick = onMarkAllRead
            )
        }

        if (notifications.isEmpty()) {
            item {
                Text("Aucune notification pour votre compte.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val type = NotificationType.safeValueOf(notif.type)
                val icon = when (type) {
                    NotificationType.PAIEMENT_CONFIRME -> Icons.Rounded.CheckCircle
                    NotificationType.PAIEMENT_ECHOUE -> Icons.Rounded.Error
                    NotificationType.ECHEANCE -> Icons.Rounded.EventNote
                    NotificationType.BULLETIN -> Icons.Rounded.Grade
                    NotificationType.DOCUMENT -> Icons.Rounded.Description
                    NotificationType.REUNION -> Icons.Rounded.Groups
                    NotificationType.ANNONCE -> Icons.Rounded.Campaign
                }
                ElevatedCard(
                    onClick = { onMarkNotificationRead(notif.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.message, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${type.label} • ${formatShortDate(notif.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
