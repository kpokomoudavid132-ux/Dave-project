package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.SchoolSettingsEntity
import com.example.data.local.StudentEntity
import com.example.data.local.UserEntity
import com.example.data.model.TransactionStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Calendar

@Composable
fun AccountingScreen(
    currentUser: UserEntity,
    settings: SchoolSettingsEntity,
    students: List<StudentEntity>,
    transactions: List<PaymentTransactionEntity>,
    onDownloadReceipt: (PaymentTransactionEntity, Boolean) -> Unit,
    onAdjustTransaction: (String, TransactionStatus, String) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<String>("TOUS") }
    var selectedClass by remember { mutableStateOf<String>("TOUTES") }
    var periodFilter by remember { mutableStateOf("ANNUEL") } // JOUR, MOIS, ANNUEL
    var txToAdjust by remember { mutableStateOf<PaymentTransactionEntity?>(null) }

    val nowCal = remember { Calendar.getInstance() }
    val startOfDay = remember {
        (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    val startOfMonth = remember {
        (nowCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        }.timeInMillis
    }

    val confirmedTxs = transactions.filter { it.status == TransactionStatus.CONFIRME.name }
    val dailyCollected = confirmedTxs.filter { (it.confirmedAt ?: it.createdAt) >= startOfDay }.sumOf { it.amountGnf }
    val monthlyCollected = confirmedTxs.filter { (it.confirmedAt ?: it.createdAt) >= startOfMonth }.sumOf { it.amountGnf }
    val annualCollected = confirmedTxs.sumOf { it.amountGnf }
    val pendingTotal = transactions.filter { it.status == TransactionStatus.EN_ATTENTE.name }.sumOf { it.amountGnf }
    val totalUnpaid = students.sumOf { it.remainingBalanceGnf }

    val classNames = remember(students) { listOf("TOUTES") + students.map { it.className }.distinct() }

    val filteredTransactions = remember(transactions, searchQuery, selectedStatus, selectedClass, periodFilter) {
        transactions.filter { tx ->
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.reference.lowercase().contains(q) ||
                tx.studentName.lowercase().contains(q) ||
                tx.className.lowercase().contains(q)
            val matchStatus = selectedStatus == "TOUS" || tx.status == selectedStatus
            val matchClass = selectedClass == "TOUTES" || tx.className == selectedClass
            val ts = tx.confirmedAt ?: tx.createdAt
            val matchPeriod = when (periodFilter) {
                "JOUR" -> ts >= startOfDay
                "MOIS" -> ts >= startOfMonth
                else -> true
            }
            matchQuery && matchStatus && matchClass && matchPeriod
        }
    }

    val chartBars = remember(confirmedTxs) {
        confirmedTxs.groupBy { it.className.take(10) }
            .map { (cls, list) -> cls to list.sumOf { it.amountGnf } }
            .take(5)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Espace Comptabilité KPC", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Compte bénéficiaire : ${settings.receivingNumber} • ${currentUser.fullName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onExportCsv,
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricSummaryCard(
                    title = "Encaissé (Jour)",
                    value = formatGnf(dailyCollected),
                    icon = Icons.Rounded.Today,
                    accentColor = KpcSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = "Encaissé (Mois)",
                    value = formatGnf(monthlyCollected),
                    icon = Icons.Rounded.CalendarMonth,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricSummaryCard(
                    title = "Total Annuel",
                    value = formatGnf(annualCollected),
                    icon = Icons.Rounded.AccountBalance,
                    accentColor = KpcGoldRich,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = "Impayés Élèves",
                    value = formatGnf(totalUnpaid),
                    icon = Icons.Rounded.WarningAmber,
                    accentColor = KpcWarning,
                    subtitle = "En attente : ${formatGnf(pendingTotal)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            InteractiveBarChartCard(
                title = "Recettes confirmées par classe",
                subtitle = "Statistiques financières KPC Boké (${settings.activeSchoolYear})",
                bars = chartBars
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Rechercher par référence, élève ou classe...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("accounting_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("JOUR" to "Jour", "MOIS" to "Mois", "ANNUEL" to "Année").forEach { (key, label) ->
                        FilterChip(
                            selected = periodFilter == key,
                            onClick = { periodFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "TOUS" to "Tous statuts",
                            "CONFIRME" to "Confirmés",
                            "EN_ATTENTE" to "En attente",
                            "ECHOUE" to "Échoués",
                            "REMBOURSE" to "Remboursés"
                        )
                    ) { (code, lbl) ->
                        FilterChip(
                            selected = selectedStatus == code,
                            onClick = { selectedStatus = code },
                            label = { Text(lbl) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classNames) { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls) }
                        )
                    }
                }
            }
        }

        item {
            SectionTitleRow(title = "Journal des écritures (${filteredTransactions.size})")
        }

        items(filteredTransactions, key = { it.id }) { tx ->
            TransactionCardItem(
                tx = tx,
                onDownloadPdf = { onDownloadReceipt(tx, false) },
                onPrintPdf = { onDownloadReceipt(tx, true) },
                onAdjustClick = { txToAdjust = tx }
            )
        }
    }

    txToAdjust?.let { tx ->
        var chosenStatus by remember { mutableStateOf(TransactionStatus.safeValueOf(tx.status)) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { txToAdjust = null },
            title = { Text("Régularisation comptable tracée") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Référence : ${tx.reference} • ${formatGnf(tx.amountGnf)}", style = MaterialTheme.typography.titleSmall)
                    if (tx.signatureVerified) {
                        Text(
                            "Note de sécurité : cette transaction comporte une signature opérateur vérifiée. Seul un remboursement justifié ou une supervision Administrateur Principal est permis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KpcWarning
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            TransactionStatus.CONFIRME,
                            TransactionStatus.REMBOURSE,
                            TransactionStatus.ANNULE
                        ).forEach { st ->
                            FilterChip(
                                selected = chosenStatus == st,
                                onClick = { chosenStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Motif officiel obligatoire") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAdjustTransaction(tx.id, chosenStatus, reason)
                    txToAdjust = null
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { txToAdjust = null }) { Text("Annuler") }
            }
        )
    }
}
