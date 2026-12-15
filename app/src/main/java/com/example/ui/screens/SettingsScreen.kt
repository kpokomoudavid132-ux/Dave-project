package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.local.*
import com.example.data.model.*
import com.example.ui.components.KpcLogoAvatar
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.formatShortDate
import com.example.ui.theme.*

private enum class SettingsSection(val label: String) {
    GENERAL("A. Général"),
    FINANCE("B. Finances"),
    USERS("C. Utilisateurs"),
    SCHOOL("D. Scolaire"),
    APPEARANCE("E. Apparence"),
    SECURITY("F. Sécurité & Sauvegarde")
}

@Composable
fun SettingsScreen(
    currentUser: UserEntity,
    settings: SchoolSettingsEntity,
    users: List<UserEntity>,
    schoolYears: List<SchoolYearEntity>,
    classrooms: List<ClassroomEntity>,
    auditLogs: List<AuditLogEntity>,
    onPickLogo: () -> Unit,
    onSaveSettings: (SchoolSettingsEntity) -> Unit,
    onChangeTheme: (ThemePreference) -> Unit,
    onCreateStaffUser: (String, String, String, UserRole, String) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onChangeUserRole: (UserEntity, UserRole) -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupJson: () -> Unit,
    onPurgeDemoData: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = UserRole.safeValueOf(currentUser.role)
    val availableSections = remember(role) {
        when (role) {
            UserRole.ADMIN_PRINCIPAL -> SettingsSection.entries
            UserRole.COMPTABILITE -> listOf(SettingsSection.GENERAL, SettingsSection.FINANCE, SettingsSection.APPEARANCE)
            UserRole.DIRECTION -> listOf(SettingsSection.GENERAL, SettingsSection.SCHOOL, SettingsSection.APPEARANCE)
            else -> listOf(SettingsSection.GENERAL, SettingsSection.APPEARANCE)
        }
    }
    var selectedSection by remember(availableSections) { mutableStateOf(availableSections.first()) }
    var showCreateUserDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = availableSections.indexOf(selectedSection).coerceAtLeast(0),
            edgePadding = 12.dp
        ) {
            availableSections.forEach { sec ->
                Tab(
                    selected = selectedSection == sec,
                    onClick = { selectedSection = sec },
                    text = { Text(sec.label) },
                    modifier = Modifier.testTag("settings_tab_${sec.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedSection) {
                SettingsSection.GENERAL -> {
                    item {
                        var schoolName by remember(settings) { mutableStateOf(settings.schoolName) }
                        var address by remember(settings) { mutableStateOf(settings.address) }
                        var phone by remember(settings) { mutableStateOf(settings.contactPhone) }
                        var email by remember(settings) { mutableStateOf(settings.contactEmail) }
                        var activeYear by remember(settings) { mutableStateOf(settings.activeSchoolYear) }

                        ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    KpcLogoAvatar(logoUri = settings.logoUri, sizeDp = 56)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Logo officiel de l'établissement", style = MaterialTheme.typography.titleMedium)
                                        Text("Affiché dans les en-têtes et reçus PDF", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (role.canManageUsersAndBackups || role == UserRole.DIRECTION) {
                                        FilledTonalButton(onClick = onPickLogo) {
                                            Text("Changer")
                                        }
                                    }
                                }
                                OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("Nom de l'école") }, enabled = role.canManageUsersAndBackups, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse (Boké, Guinée)") }, enabled = role.canManageUsersAndBackups, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone officiel") }, enabled = role.canManageUsersAndBackups, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail institutionnel") }, enabled = role.canManageUsersAndBackups, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = activeYear, onValueChange = { activeYear = it }, label = { Text("Année scolaire active") }, enabled = role.canManageUsersAndBackups, modifier = Modifier.fillMaxWidth())
                                Text("Devise officielle : ${settings.currency} (Franc Guinéen)", style = MaterialTheme.typography.labelLarge)
                                if (role.canManageUsersAndBackups) {
                                    Button(
                                        onClick = {
                                            onSaveSettings(
                                                settings.copy(
                                                    schoolName = schoolName,
                                                    address = address,
                                                    contactPhone = phone,
                                                    contactEmail = email,
                                                    activeSchoolYear = activeYear
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Enregistrer les infos générales") }
                                }
                            }
                        }
                    }
                }

                SettingsSection.FINANCE -> {
                    item {
                        var receivingNumber by remember(settings) { mutableStateOf(settings.receivingNumber) }
                        var beneficiaryName by remember(settings) { mutableStateOf(settings.beneficiaryName) }
                        var merchantOperator by remember(settings) { mutableStateOf(settings.merchantOperator) }
                        var merchantStatus by remember(settings) { mutableStateOf(MerchantVerificationStatus.safeValueOf(settings.merchantVerificationStatus)) }
                        var merchantCode by remember(settings) { mutableStateOf(settings.merchantAccountCode) }
                        var env by remember(settings) { mutableStateOf(PaymentEnvironment.safeValueOf(settings.paymentEnvironment)) }
                        var gatewayUrl by remember(settings) { mutableStateOf(settings.productionGatewayUrl) }
                        var omEnabled by remember(settings) { mutableStateOf(settings.orangeMoneyEnabled) }
                        var mtnEnabled by remember(settings) { mutableStateOf(settings.mtnMomoEnabled) }
                        var otherEnabled by remember(settings) { mutableStateOf(settings.otherMobileMoneyEnabled) }
                        var cashEnabled by remember(settings) { mutableStateOf(settings.cashDeskEnabled) }
                        var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooterNote) }

                        ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Compte de réception comptable KPC", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(
                                    value = receivingNumber,
                                    onValueChange = { receivingNumber = it },
                                    label = { Text("Numéro de réception souhaité") },
                                    supportingText = { Text("Par défaut : 611928352 (Guinée)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = beneficiaryName,
                                    onValueChange = { beneficiaryName = it },
                                    label = { Text("Nom du bénéficiaire") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = merchantOperator,
                                    onValueChange = { merchantOperator = it },
                                    label = { Text("Opérateur principal") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Statut de vérification marchande :", style = MaterialTheme.typography.labelLarge)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MerchantVerificationStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = merchantStatus == st,
                                            onClick = { merchantStatus = st },
                                            label = { Text(st.label) }
                                        )
                                    }
                                }

                                HorizontalDivider()
                                Text("Environnement de paiement :", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PaymentEnvironment.entries.forEach { e ->
                                        FilterChip(
                                            selected = env == e,
                                            onClick = { env = e },
                                            label = { Text(e.label) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = merchantCode,
                                    onValueChange = { merchantCode = it },
                                    label = { Text("Code / ID Marchand public (non secret)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = gatewayUrl,
                                    onValueChange = { gatewayUrl = it },
                                    label = { Text("URL HTTPS du serveur backend de paiement") },
                                    supportingText = { Text("Les clés API secrètes doivent rester sur le serveur backend uniquement.") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Opérateurs autorisés :", style = MaterialTheme.typography.labelLarge)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Orange Money Guinée")
                                    Switch(checked = omEnabled, onCheckedChange = { omEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("MTN Mobile Money")
                                    Switch(checked = mtnEnabled, onCheckedChange = { mtnEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Autres solutions Mobile Money")
                                    Switch(checked = otherEnabled, onCheckedChange = { otherEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Guichet Comptabilité KPC")
                                    Switch(checked = cashEnabled, onCheckedChange = { cashEnabled = it })
                                }

                                OutlinedTextField(
                                    value = receiptFooter,
                                    onValueChange = { receiptFooter = it },
                                    label = { Text("Mention pied de page des reçus PDF") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        onSaveSettings(
                                            settings.copy(
                                                receivingNumber = receivingNumber.trim(),
                                                beneficiaryName = beneficiaryName.trim(),
                                                merchantOperator = merchantOperator.trim(),
                                                merchantVerificationStatus = merchantStatus.name,
                                                merchantAccountCode = merchantCode.trim(),
                                                paymentEnvironment = env.name,
                                                productionGatewayUrl = gatewayUrl.trim(),
                                                orangeMoneyEnabled = omEnabled,
                                                mtnMomoEnabled = mtnEnabled,
                                                otherMobileMoneyEnabled = otherEnabled,
                                                cashDeskEnabled = cashEnabled,
                                                receiptFooterNote = receiptFooter.trim()
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("save_financial_settings_button")
                                ) { Text("Enregistrer la configuration financière") }
                            }
                        }
                    }
                }

                SettingsSection.USERS -> {
                    item {
                        SectionTitleRow(
                            title = "Gestion des comptes & rôles (${users.size})",
                            actionLabel = "+ Nouveau compte",
                            onActionClick = { showCreateUserDialog = true }
                        )
                    }
                    items(users, key = { it.id }) { u ->
                        val uRole = UserRole.safeValueOf(u.role)
                        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text("${u.email} • ${u.phone}", style = MaterialTheme.typography.bodySmall)
                                        Text(uRole.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Switch(
                                        checked = u.isActive,
                                        onCheckedChange = { onToggleUserActive(u) }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(UserRole.PARENT, UserRole.SECRETARIAT, UserRole.COMPTABILITE, UserRole.DIRECTION).forEach { candidate ->
                                        FilterChip(
                                            selected = uRole == candidate,
                                            onClick = { onChangeUserRole(u, candidate) },
                                            label = { Text(candidate.label.take(8)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.SCHOOL -> {
                    item { SectionTitleRow(title = "Années scolaires & structure") }
                    items(schoolYears, key = { it.id }) { yr ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Année ${yr.label} (${yr.startDate} - ${yr.endDate})", style = MaterialTheme.typography.titleSmall)
                                Text(if (yr.isActive) "Active" else "Archivée", style = MaterialTheme.typography.labelSmall, color = KpcSuccess)
                            }
                        }
                    }
                    item { SectionTitleRow(title = "Grille des tarifs (${classrooms.size} classes)") }
                    items(classrooms, key = { it.id }) { cls ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("${cls.name} (${cls.level})", style = MaterialTheme.typography.titleSmall)
                                Text("Scolarité : ${cls.tuitionAnnualGnf} GNF • Inscription : ${cls.registrationFeeGnf} GNF", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                SettingsSection.APPEARANCE -> {
                    item {
                        val currentTheme = ThemePreference.safeValueOf(settings.themePreference)
                        ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Thème et apparence", style = MaterialTheme.typography.titleLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ThemePreference.entries.forEach { pref ->
                                        FilterChip(
                                            selected = currentTheme == pref,
                                            onClick = { onChangeTheme(pref) },
                                            label = { Text(pref.label) },
                                            modifier = Modifier.weight(1f).testTag("theme_${pref.name.lowercase()}")
                                        )
                                    }
                                }
                                Text("Session active : ${currentUser.fullName} (${role.label})", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = onLogout,
                                    modifier = Modifier.fillMaxWidth().testTag("logout_button")
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Se déconnecter de KPC CONNECT")
                                }
                            }
                        }
                    }
                }

                SettingsSection.SECURITY -> {
                    item {
                        ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Sauvegarde & Restauration sécurisée", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Dernière sauvegarde : ${formatShortDate(settings.lastBackupAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onExportBackupJson,
                                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                                    ) {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sauvegarder JSON")
                                    }
                                    OutlinedButton(
                                        onClick = onImportBackupJson,
                                        modifier = Modifier.weight(1f).testTag("restore_backup_button")
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restaurer")
                                    }
                                }
                                if (settings.demoDataLoaded) {
                                    OutlinedButton(
                                        onClick = onPurgeDemoData,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Purger les transactions de démonstration")
                                    }
                                }
                            }
                        }
                    }

                    item { SectionTitleRow(title = "Journal d'audit & sécurité (${auditLogs.size})") }
                    items(auditLogs.take(30), key = { it.id }) { log ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${log.action} • ${log.targetEntity}", style = MaterialTheme.typography.titleSmall)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text("${log.actorName} • ${formatShortDate(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateUserDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var chosenRole by remember { mutableStateOf(UserRole.COMPTABILITE) }

        AlertDialog(
            onDismissRequest = { showCreateUserDialog = false },
            title = { Text("Créer un compte utilisateur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom complet") })
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") })
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Mot de passe initial") })
                    Text("Rôle :", style = MaterialTheme.typography.labelMedium)
                    UserRole.entries.forEach { r ->
                        FilterChip(selected = chosenRole == r, onClick = { chosenRole = r }, label = { Text(r.label) })
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank() && email.isNotBlank() && pass.length >= 6, onClick = {
                    onCreateStaffUser(name, email, phone, chosenRole, pass)
                    showCreateUserDialog = false
                }) { Text("Créer") }
            },
            dismissButton = { TextButton(onClick = { showCreateUserDialog = false }) { Text("Annuler") } }
        )
    }
}
