package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ParentDashboardScreen(
    currentUser: UserEntity,
    settings: SchoolSettingsEntity,
    students: List<StudentEntity>,
    transactions: List<PaymentTransactionEntity>,
    gradeReports: List<GradeReportEntity>,
    announcements: List<AnnouncementEntity>,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onLinkChild: (String) -> Unit,
    onOpenPaySheet: (StudentEntity?) -> Unit,
    onDownloadReceipt: (PaymentTransactionEntity, Boolean) -> Unit,
    onNavigateToStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLinkDialog by remember { mutableStateOf(false) }
    var selectedReport by remember { mutableStateOf<GradeReportEntity?>(null) }

    val totalTuition = students.sumOf { it.tuitionTotalGnf }
    val totalPaid = students.sumOf { it.amountPaidGnf }
    val totalRemaining = students.sumOf { it.remainingBalanceGnf }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            InstitutionalHeroBanner(
                settings = settings,
                title = "Bienvenue, ${currentUser.fullName}",
                subtitle = "Espace Parent isolé • ${students.size} enfant(s) rattaché(s)",
                isOnline = isOnline,
                pendingSyncCount = pendingSyncCount
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricSummaryCard(
                    title = "Déjà payé",
                    value = formatGnf(totalPaid),
                    icon = Icons.Rounded.Verified,
                    accentColor = KpcSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = "Solde restant",
                    value = formatGnf(totalRemaining),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = if (totalRemaining > 0) KpcWarning else KpcSuccess,
                    subtitle = "Total : ${formatGnf(totalTuition)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onOpenPaySheet(students.firstOrNull()) },
                    enabled = students.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("parent_pay_button")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Payer frais", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNavigateToStore,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("parent_store_shortcut")
                ) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Boutique", maxLines = 1)
                }
            }
        }

        item {
            SectionTitleRow(
                title = "Mes enfants scolarisés",
                actionLabel = "Associer matricule",
                onActionClick = { showLinkDialog = true }
            )
        }

        if (students.isEmpty()) {
            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Aucun enfant associé à votre compte", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Utilisez le bouton « Associer matricule » avec le code remis par le secrétariat KPC (ex: KPC-BK-26-001).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(students, key = { it.id }) { student ->
                val progress = if (student.tuitionTotalGnf > 0) {
                    (student.amountPaidGnf.toFloat() / student.tuitionTotalGnf.toFloat()).coerceIn(0f, 1f)
                } else 1f
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${student.className} • ${student.levelName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Matricule : ${student.matricule} • ${student.enrollmentStatus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FilledTonalButton(
                                onClick = { onOpenPaySheet(student) },
                                modifier = Modifier.testTag("pay_child_${student.id}")
                            ) {
                                Text("Régler")
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = if (student.remainingBalanceGnf == 0L) KpcSuccess else KpcGoldAccent
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Payé : ${formatGnf(student.amountPaidGnf)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KpcSuccess
                            )
                            Text(
                                "Reste : ${formatGnf(student.remainingBalanceGnf)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (student.remainingBalanceGnf > 0) KpcWarning else KpcSuccess
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitleRow(title = "Bulletins & résultats scolaires")
        }

        if (gradeReports.isEmpty()) {
            item {
                Text(
                    "Aucun bulletin publié pour vos enfants pour le moment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(gradeReports, key = { it.id }) { report ->
                val stuName = students.firstOrNull { it.id == report.studentId }?.fullName ?: "Élève"
                ElevatedCard(
                    onClick = { selectedReport = report },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("$stuName • ${report.term}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Rang ${report.rank}e / ${report.classSize} • Mention ${report.mention}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = KpcGoldContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${String.format("%.2f", report.average)}/20",
                                style = MaterialTheme.typography.titleMedium,
                                color = KpcGoldContainerDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitleRow(title = "Annonces de la Direction")
        }

        items(announcements.take(4), key = { it.id }) { ann ->
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(onClick = {}, label = { Text(ann.category) })
                        Text(formatShortDate(ann.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(ann.title, style = MaterialTheme.typography.titleMedium)
                    Text(ann.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Par ${ann.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            SectionTitleRow(title = "Historique des transactions & reçus PDF")
        }

        items(transactions, key = { it.id }) { tx ->
            TransactionCardItem(
                tx = tx,
                onDownloadPdf = { onDownloadReceipt(tx, false) },
                onPrintPdf = { onDownloadReceipt(tx, true) }
            )
        }
    }

    if (showLinkDialog) {
        var matriculeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Associer un enfant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Entrez le matricule officiel de l'élève attribué par le secrétariat KPC :", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = matriculeInput,
                        onValueChange = { matriculeInput = it },
                        label = { Text("Matricule (ex: KPC-BK-26-001)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLinkChild(matriculeInput)
                    showLinkDialog = false
                }) { Text("Associer") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Annuler") }
            }
        )
    }

    selectedReport?.let { rep ->
        val stuName = students.firstOrNull { it.id == rep.studentId }?.fullName ?: "Élève"
        AlertDialog(
            onDismissRequest = { selectedReport = null },
            title = { Text("Bulletin • $stuName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${rep.term} (${rep.schoolYear})", style = MaterialTheme.typography.titleSmall)
                    Text("Moyenne générale : ${String.format("%.2f", rep.average)} / 20", style = MaterialTheme.typography.titleMedium, color = KpcSuccess)
                    Text("Classement : ${rep.rank}e sur ${rep.classSize} élèves • Mention : ${rep.mention}", style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider()
                    Text("Détail des matières :", style = MaterialTheme.typography.labelLarge)
                    Text(rep.subjectsSummary, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = { selectedReport = null }) { Text("Fermer") }
            }
        )
    }
}

@Composable
fun TransactionCardItem(
    tx: PaymentTransactionEntity,
    onDownloadPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onAdjustClick: (() -> Unit)? = null
) {
    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tx.studentName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${PaymentFeeType.safeValueOf(tx.feeType).label} • ${tx.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TransactionStatusBadge(tx.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatGnf(tx.amountGnf),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = tx.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${PaymentProvider.safeValueOf(tx.provider).label} • Bénéficiaire : ${tx.receivingNumber} • ${PaymentEnvironment.safeValueOf(tx.environment).badgeText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (tx.note.isNotBlank()) {
                Text(tx.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatShortDate(tx.confirmedAt ?: tx.createdAt), style = MaterialTheme.typography.labelSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDownloadPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reçu PDF", maxLines = 1)
                }
                OutlinedButton(onClick = onPrintPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Imprimer", maxLines = 1)
                }
                if (onAdjustClick != null) {
                    FilledTonalButton(onClick = onAdjustClick) {
                        Text("Régulariser")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentCheckoutModal(
    students: List<StudentEntity>,
    initialStudent: StudentEntity?,
    settings: SchoolSettingsEntity,
    isOnline: Boolean,
    onDismiss: () -> Unit,
    onSubmitPayment: (
        studentId: String,
        amountGnf: Long,
        feeType: PaymentFeeType,
        provider: PaymentProvider,
        payerPhone: String,
        note: String,
        simulatedOutcome: TransactionStatus
    ) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(initialStudent ?: students.firstOrNull()) }
    var feeType by remember { mutableStateOf(PaymentFeeType.SCOLARITE_MENSUALITE) }
    var amountText by remember { mutableStateOf("250000") }
    var provider by remember { mutableStateOf(PaymentProvider.ORANGE_MONEY_GN) }
    var payerPhone by remember { mutableStateOf("622") }
    var note by remember { mutableStateOf("") }
    var simulatedOutcome by remember { mutableStateOf(TransactionStatus.CONFIRME) }

    val env = PaymentEnvironment.safeValueOf(settings.paymentEnvironment)
    val merchantStatus = MerchantVerificationStatus.safeValueOf(settings.merchantVerificationStatus)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Paiement Scolaire Électronique", style = MaterialTheme.typography.headlineSmall)

            // Beneficiary & Environment transparency banner
            Surface(
                color = if (env == PaymentEnvironment.TEST_DEMO) KpcGoldContainer else KpcNavySoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = env.badgeText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (env == PaymentEnvironment.TEST_DEMO) KpcGoldContainerDark else KpcNavyPrimary
                    )
                    Text(
                        text = "Bénéficiaire : ${settings.beneficiaryName}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Numéro de réception : ${settings.receivingNumber} • Statut : ${merchantStatus.label}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (!isOnline) {
                        Text(
                            text = "Vous êtes hors ligne : l'opération sera préparée localement sans être marquée confirmée jusqu'à synchronisation en ligne.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KpcWarning
                        )
                    }
                }
            }

            // Student selector
            Text("1. Sélectionner l'élève", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                students.forEach { stu ->
                    FilterChip(
                        selected = selectedStudent?.id == stu.id,
                        onClick = { selectedStudent = stu },
                        label = { Text(stu.firstName, maxLines = 1) }
                    )
                }
            }

            // Fee type
            Text("2. Type de frais", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    PaymentFeeType.SCOLARITE_MENSUALITE,
                    PaymentFeeType.SCOLARITE_PARTIELLE,
                    PaymentFeeType.SCOLARITE_COMPLETE,
                    PaymentFeeType.INSCRIPTION
                ).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { type ->
                            FilterChip(
                                selected = feeType == type,
                                onClick = {
                                    feeType = type
                                    if (type == PaymentFeeType.SCOLARITE_COMPLETE && selectedStudent != null) {
                                        amountText = selectedStudent!!.remainingBalanceGnf.coerceAtLeast(1000L).toString()
                                    }
                                },
                                label = { Text(type.label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit) },
                label = { Text("3. Montant en GNF") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
            )

            Text("4. Moyen de paiement (Guinée)", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentProvider.entries.forEach { p ->
                    val enabled = when (p) {
                        PaymentProvider.ORANGE_MONEY_GN -> settings.orangeMoneyEnabled
                        PaymentProvider.MTN_MOMO_GN -> settings.mtnMomoEnabled
                        PaymentProvider.OTHER_MOBILE_MONEY -> settings.otherMobileMoneyEnabled
                        PaymentProvider.CASH_DESK -> settings.cashDeskEnabled
                    }
                    if (enabled) {
                        FilterChip(
                            selected = provider == p,
                            onClick = { provider = p },
                            label = { Text(p.label) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (provider != PaymentProvider.CASH_DESK) {
                OutlinedTextField(
                    value = payerPhone,
                    onValueChange = { payerPhone = it },
                    label = { Text("Numéro Mobile Money du payeur") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (env == PaymentEnvironment.TEST_DEMO && isOnline) {
                Text("Scénario de test prestataire (Mode Démo uniquement)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TransactionStatus.CONFIRME to "Confirmé",
                        TransactionStatus.EN_ATTENTE to "En attente",
                        TransactionStatus.ECHOUE to "Échoué",
                        TransactionStatus.ANNULE to "Annulé"
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = simulatedOutcome == st,
                            onClick = { simulatedOutcome = st },
                            label = { Text(lbl, maxLines = 1) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Motif / Remarque (optionnel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val stu = selectedStudent ?: return@Button
                    val amt = amountText.toLongOrNull() ?: 0L
                    onSubmitPayment(stu.id, amt, feeType, provider, payerPhone, note, simulatedOutcome)
                    onDismiss()
                },
                enabled = selectedStudent != null && (amountText.toLongOrNull() ?: 0L) >= 1000L,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("payment_confirm_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isOnline) "Confirmer le paiement" else "Préparer hors connexion")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
