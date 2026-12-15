package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.OrderStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Calendar
import java.util.UUID

private enum class AdminSubTab(val label: String) {
    OVERVIEW("Vue globale"),
    STUDENTS("Élèves"),
    CLASSES("Classes & Tarifs"),
    STAFF("Personnel"),
    COMMS("Annonces & Docs")
}

@Composable
fun AdminManagementScreen(
    currentUser: UserEntity,
    settings: SchoolSettingsEntity,
    users: List<UserEntity>,
    students: List<StudentEntity>,
    classrooms: List<ClassroomEntity>,
    staffMembers: List<StaffMemberEntity>,
    transactions: List<PaymentTransactionEntity>,
    orders: List<StoreOrderEntity>,
    announcements: List<AnnouncementEntity>,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onSaveStudent: (StudentEntity) -> Unit,
    onSaveClassroom: (ClassroomEntity) -> Unit,
    onSaveStaff: (StaffMemberEntity) -> Unit,
    onPublishAnnouncement: (String, String, String, String) -> Unit,
    onValidateOrder: (StoreOrderEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(AdminSubTab.OVERVIEW) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var classToEdit by remember { mutableStateOf<ClassroomEntity?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var showAddAnnouncementDialog by remember { mutableStateOf(false) }

    val role = UserRole.safeValueOf(currentUser.role)
    val parentCount = users.count { it.role == UserRole.PARENT.name }
    val confirmedTxs = transactions.filter { it.status == TransactionStatus.CONFIRME.name }
    val totalReceipts = confirmedTxs.sumOf { it.amountGnf }
    val pendingReceipts = transactions.filter { it.status == TransactionStatus.EN_ATTENTE.name }.sumOf { it.amountGnf }
    val unpaidTotal = students.sumOf { it.remainingBalanceGnf }
    val activeOrders = orders.count { it.status == OrderStatus.EN_VALIDATION_ADMIN.name || it.status == OrderStatus.EN_ATTENTE_PAIEMENT.name }
    val docsSold = orders.count { it.itemsSummary.contains("Certificat") || it.itemsSummary.contains("Attestation") || it.itemsSummary.contains("Bulletin") }

    val startOfDay = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    val todayPayments = confirmedTxs.filter { (it.confirmedAt ?: it.createdAt) >= startOfDay }.sumOf { it.amountGnf }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = AdminSubTab.entries.indexOf(selectedSubTab),
            edgePadding = 12.dp
        ) {
            AdminSubTab.entries.forEach { tab ->
                Tab(
                    selected = selectedSubTab == tab,
                    onClick = { selectedSubTab = tab },
                    text = { Text(tab.label) },
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedSubTab) {
                AdminSubTab.OVERVIEW -> {
                    item {
                        InstitutionalHeroBanner(
                            settings = settings,
                            title = "Tableau de Bord Administratif",
                            subtitle = "${currentUser.fullName} • ${role.label}",
                            isOnline = isOnline,
                            pendingSyncCount = pendingSyncCount
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricSummaryCard("Élèves", "${students.size}", Icons.Rounded.Groups, modifier = Modifier.weight(1f))
                            MetricSummaryCard("Parents", "$parentCount", Icons.Rounded.FamilyRestroom, modifier = Modifier.weight(1f))
                            MetricSummaryCard("Classes", "${classrooms.size}", Icons.Rounded.Class, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricSummaryCard("Enseignants", "${staffMembers.size}", Icons.Rounded.School, modifier = Modifier.weight(1f))
                            MetricSummaryCard("Commandes", "$activeOrders en cours", Icons.Rounded.ShoppingBag, modifier = Modifier.weight(1f))
                            MetricSummaryCard("Docs vendus", "$docsSold", Icons.Rounded.Description, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricSummaryCard(
                                title = "Total Recettes",
                                value = formatGnf(totalReceipts),
                                icon = Icons.Rounded.TrendingUp,
                                accentColor = KpcSuccess,
                                subtitle = "Aujourd'hui : ${formatGnf(todayPayments)}",
                                modifier = Modifier.weight(1f)
                            )
                            MetricSummaryCard(
                                title = "Impayés & Attente",
                                value = formatGnf(unpaidTotal),
                                icon = Icons.Rounded.PendingActions,
                                accentColor = KpcWarning,
                                subtitle = "Attente : ${formatGnf(pendingReceipts)}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        val levelStats = students.groupBy { it.levelName }
                            .map { (lvl, list) -> lvl to list.sumOf { it.amountPaidGnf } }
                        InteractiveBarChartCard(
                            title = "Suivi financier par cycle",
                            subtitle = "Encaissements Primaire / Collège / Lycée",
                            bars = levelStats
                        )
                    }
                }

                AdminSubTab.STUDENTS -> {
                    item {
                        SectionTitleRow(
                            title = "Gestion des élèves (${students.size})",
                            actionLabel = if (role.canManageSchool) "+ Inscrire" else null,
                            onActionClick = { showAddStudentDialog = true }
                        )
                    }
                    items(students, key = { it.id }) { stu ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(stu.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text("${stu.matricule} • ${stu.className} (${stu.enrollmentStatus})", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Payé : ${formatGnf(stu.amountPaidGnf)} / ${formatGnf(stu.tuitionTotalGnf)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (stu.remainingBalanceGnf == 0L) KpcSuccess else KpcWarning
                                    )
                                }
                            }
                        }
                    }
                }

                AdminSubTab.CLASSES -> {
                    item {
                        SectionTitleRow(title = "Classes, niveaux & tarifs (${settings.activeSchoolYear})")
                    }
                    items(classrooms, key = { it.id }) { cls ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(cls.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${cls.level} • Titulaire : ${cls.teacherName}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (role.canModifyFees) {
                                        FilledTonalButton(onClick = { classToEdit = cls }) {
                                            Text("Tarifs")
                                        }
                                    }
                                }
                                Text(
                                    "Scolarité : ${formatGnf(cls.tuitionAnnualGnf)} • Inscription : ${formatGnf(cls.registrationFeeGnf)} • Mensualité : ${formatGnf(cls.monthlyInstallmentGnf)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                AdminSubTab.STAFF -> {
                    item {
                        SectionTitleRow(
                            title = "Enseignants & Personnel (${staffMembers.size})",
                            actionLabel = if (role.canManageSchool) "+ Ajouter" else null,
                            onActionClick = { showAddStaffDialog = true }
                        )
                    }
                    items(staffMembers, key = { it.id }) { st ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(st.fullName, style = MaterialTheme.typography.titleMedium)
                                Text("${st.roleTitle} • ${st.departmentOrSubject}", style = MaterialTheme.typography.bodySmall)
                                Text("Classe : ${st.assignedClass} • Tél : ${st.phone}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                AdminSubTab.COMMS -> {
                    item {
                        SectionTitleRow(
                            title = "Validation des documents & commandes",
                        )
                    }
                    val pendingValidation = orders.filter { it.status == OrderStatus.EN_VALIDATION_ADMIN.name }
                    if (pendingValidation.isEmpty()) {
                        item {
                            Text("Aucun document administratif en attente de validation.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(pendingValidation, key = { it.id }) { ord ->
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${ord.orderNumber} • ${ord.studentName}", style = MaterialTheme.typography.titleMedium)
                                    Text(ord.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                                    Text("Montant : ${formatGnf(ord.totalGnf)} • Réf : ${ord.paymentReference}", style = MaterialTheme.typography.labelSmall)
                                    if (role.canValidateStoreDocuments) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onValidateOrder(ord, true) }, modifier = Modifier.weight(1f)) {
                                                Text("Valider délivrance")
                                            }
                                            OutlinedButton(onClick = { onValidateOrder(ord, false) }, modifier = Modifier.weight(1f)) {
                                                Text("Refuser")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionTitleRow(
                            title = "Annonces officielles (${announcements.size})",
                            actionLabel = if (role.canManageSchool) "+ Publier" else null,
                            onActionClick = { showAddAnnouncementDialog = true }
                        )
                    }
                    items(announcements, key = { it.id }) { ann ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                Text(ann.content, style = MaterialTheme.typography.bodySmall)
                                Text("${ann.category} • ${formatShortDate(ann.createdAt)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStudentDialog && classrooms.isNotEmpty()) {
        var firstName by remember { mutableStateOf("") }
        var lastName by remember { mutableStateOf("") }
        var birthDate by remember { mutableStateOf("01/01/2012") }
        var selectedClass by remember { mutableStateOf(classrooms.first()) }
        var parentId by remember { mutableStateOf(users.firstOrNull { it.role == UserRole.PARENT.name }?.id ?: "") }

        AlertDialog(
            onDismissRequest = { showAddStudentDialog = false },
            title = { Text("Inscrire un nouvel élève") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Prénom") })
                    OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Nom") })
                    OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("Date de naissance") })
                    Text("Classe :", style = MaterialTheme.typography.labelMedium)
                    classrooms.forEach { cls ->
                        FilterChip(
                            selected = selectedClass.id == cls.id,
                            onClick = { selectedClass = cls },
                            label = { Text("${cls.name} (${formatGnf(cls.tuitionAnnualGnf)})") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = firstName.isNotBlank() && lastName.isNotBlank(),
                    onClick = {
                        val suffix = UUID.randomUUID().toString().take(4).uppercase()
                        onSaveStudent(
                            StudentEntity(
                                id = "stu_${UUID.randomUUID().toString().take(8)}",
                                matricule = "KPC-BK-26-$suffix",
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                gender = "M",
                                birthDate = birthDate.trim(),
                                classId = selectedClass.id,
                                className = selectedClass.name,
                                levelName = selectedClass.level,
                                schoolYear = settings.activeSchoolYear,
                                parentId = parentId,
                                tuitionTotalGnf = selectedClass.tuitionAnnualGnf,
                                amountPaidGnf = 0L,
                                enrollmentStatus = "Inscrit"
                            )
                        )
                        showAddStudentDialog = false
                    }
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showAddStudentDialog = false }) { Text("Annuler") } }
        )
    }

    classToEdit?.let { cls ->
        var tuitionText by remember { mutableStateOf(cls.tuitionAnnualGnf.toString()) }
        var regText by remember { mutableStateOf(cls.registrationFeeGnf.toString()) }
        var monthlyText by remember { mutableStateOf(cls.monthlyInstallmentGnf.toString()) }

        AlertDialog(
            onDismissRequest = { classToEdit = null },
            title = { Text("Tarifs • ${cls.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tuitionText,
                        onValueChange = { tuitionText = it.filter(Char::isDigit) },
                        label = { Text("Scolarité annuelle (GNF)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = regText,
                        onValueChange = { regText = it.filter(Char::isDigit) },
                        label = { Text("Frais d'inscription (GNF)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = monthlyText,
                        onValueChange = { monthlyText = it.filter(Char::isDigit) },
                        label = { Text("Mensualité indicative (GNF)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveClassroom(
                        cls.copy(
                            tuitionAnnualGnf = tuitionText.toLongOrNull() ?: cls.tuitionAnnualGnf,
                            registrationFeeGnf = regText.toLongOrNull() ?: cls.registrationFeeGnf,
                            monthlyInstallmentGnf = monthlyText.toLongOrNull() ?: cls.monthlyInstallmentGnf
                        )
                    )
                    classToEdit = null
                }) { Text("Mettre à jour") }
            },
            dismissButton = { TextButton(onClick = { classToEdit = null }) { Text("Annuler") } }
        )
    }

    if (showAddStaffDialog) {
        var name by remember { mutableStateOf("") }
        var roleTitle by remember { mutableStateOf("Enseignant") }
        var subject by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var assignedClass by remember { mutableStateOf(classrooms.firstOrNull()?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showAddStaffDialog = false },
            title = { Text("Nouveau membre du personnel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom complet") })
                    OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Fonction") })
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Matière / Service") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") })
                    OutlinedTextField(value = assignedClass, onValueChange = { assignedClass = it }, label = { Text("Classe affectée") })
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onSaveStaff(
                        StaffMemberEntity(
                            id = "st_${UUID.randomUUID().toString().take(8)}",
                            fullName = name.trim(),
                            roleTitle = roleTitle.trim(),
                            departmentOrSubject = subject.trim(),
                            phone = phone.trim(),
                            email = "",
                            assignedClass = assignedClass.trim()
                        )
                    )
                    showAddStaffDialog = false
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showAddStaffDialog = false }) { Text("Annuler") } }
        )
    }

    if (showAddAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Direction") }
        AlertDialog(
            onDismissRequest = { showAddAnnouncementDialog = false },
            title = { Text("Publier une annonce officielle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titre de l'annonce") })
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Message aux parents") },
                        minLines = 3
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Direction", "Réunion", "Échéance", "Pédagogie").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank() && content.isNotBlank(), onClick = {
                    onPublishAnnouncement(title, content, category, "Tous les parents")
                    showAddAnnouncementDialog = false
                }) { Text("Publier") }
            },
            dismissButton = { TextButton(onClick = { showAddAnnouncementDialog = false }) { Text("Annuler") } }
        )
    }
}
