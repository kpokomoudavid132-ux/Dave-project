package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.export.BackupAndReportManager
import com.example.data.export.PdfReceiptGenerator
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.payment.GatewayExecutionResult
import com.example.data.payment.PaymentGatewayRegistry
import com.example.data.payment.PaymentRequest
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.File
import java.util.UUID

private val Context.sessionDataStore by preferencesDataStore(name = "kpc_session_prefs")

class KpcRepository(private val context: Context) {

    private val db = KpcDatabase.getInstance(context)
    private val dao = db.kpcDao()
    private val gatewayRegistry = PaymentGatewayRegistry()
    val pdfGenerator = PdfReceiptGenerator(context)

    private object PrefKeys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    }

    suspend fun ensureSeeded() {
        KpcSeeder.seedIfEmpty(dao)
    }

    val activeUserIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[PrefKeys.ACTIVE_USER_ID]
    }

    suspend fun getUserById(userId: String): UserEntity? = dao.findUserById(userId)

    // --- Streams ---
    val settingsFlow: Flow<SchoolSettingsEntity> = dao.observeSettings().map { it ?: SchoolSettingsEntity() }
    val usersFlow: Flow<List<UserEntity>> = dao.observeUsers()
    val schoolYearsFlow: Flow<List<SchoolYearEntity>> = dao.observeSchoolYears()
    val classroomsFlow: Flow<List<ClassroomEntity>> = dao.observeClassrooms()
    val staffFlow: Flow<List<StaffMemberEntity>> = dao.observeStaffMembers()
    val allStudentsFlow: Flow<List<StudentEntity>> = dao.observeAllStudents()
    val allTransactionsFlow: Flow<List<PaymentTransactionEntity>> = dao.observeAllTransactions()
    val allGradeReportsFlow: Flow<List<GradeReportEntity>> = dao.observeAllGradeReports()
    val productsFlow: Flow<List<StoreProductEntity>> = dao.observeStoreProducts()
    val allOrdersFlow: Flow<List<StoreOrderEntity>> = dao.observeAllOrders()
    val announcementsFlow: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val syncOperationsFlow: Flow<List<SyncOperationEntity>> = dao.observeSyncOperations()

    fun studentsForParentFlow(parentId: String): Flow<List<StudentEntity>> =
        dao.observeStudentsForParent(parentId)

    fun transactionsForParentFlow(parentId: String): Flow<List<PaymentTransactionEntity>> =
        dao.observeTransactionsForParent(parentId)

    fun gradeReportsForParentFlow(parentId: String): Flow<List<GradeReportEntity>> =
        dao.observePublishedReportsForParent(parentId)

    fun ordersForParentFlow(parentId: String): Flow<List<StoreOrderEntity>> =
        dao.observeOrdersForParent(parentId)

    fun notificationsForUserFlow(userId: String): Flow<List<NotificationEntity>> =
        dao.observeNotificationsForUser(userId)

    // --- Authentication ---
    suspend fun login(identifier: String, password: String): Result<UserEntity> {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Veuillez saisir votre identifiant et votre mot de passe."))
        }
        val user = dao.findUserByIdentifier(cleanId)
            ?: return Result.failure(IllegalArgumentException("Aucun compte trouvé avec cet e-mail ou téléphone."))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("Ce compte a été désactivé par l'administration."))
        }
        if (!PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Mot de passe incorrect."))
        }
        context.sessionDataStore.edit { it[PrefKeys.ACTIVE_USER_ID] = user.id }
        logAction(user, "CONNEXION", "Session", "Connexion réussie sur appareil Android.")
        return Result.success(user)
    }

    suspend fun quickDemoLogin(userId: String): Result<UserEntity> {
        val user = dao.findUserById(userId)
            ?: return Result.failure(IllegalStateException("Compte démo introuvable."))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("Compte désactivé."))
        }
        context.sessionDataStore.edit { it[PrefKeys.ACTIVE_USER_ID] = user.id }
        logAction(user, "CONNEXION_DEMO", "Session", "Ouverture de session démonstration (${user.role}).")
        return Result.success(user)
    }

    suspend fun registerParentAccount(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Result<UserEntity> {
        if (fullName.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Nom complet requis (3 caractères min.)."))
        }
        if (email.trim().isBlank() || !email.contains("@")) {
            return Result.failure(IllegalArgumentException("Adresse e-mail invalide."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Le mot de passe doit contenir au moins 6 caractères."))
        }
        if (dao.findUserByIdentifier(email.trim()) != null || (phone.isNotBlank() && dao.findUserByIdentifier(phone.trim()) != null)) {
            return Result.failure(IllegalArgumentException("Un compte existe déjà avec cet e-mail ou numéro."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val user = UserEntity(
            id = "u_${UUID.randomUUID().toString().take(10)}",
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = hash,
            passwordSalt = salt,
            role = UserRole.PARENT.name,
            isActive = true,
            isDemoAccount = false
        )
        dao.upsertUser(user)
        context.sessionDataStore.edit { it[PrefKeys.ACTIVE_USER_ID] = user.id }
        logAction(user, "INSCRIPTION_PARENT", "Utilisateur", "Création du compte parent ${user.fullName}.")
        return Result.success(user)
    }

    suspend fun resetPasswordByIdentity(identifier: String, newPassword: String): Result<String> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Le nouveau mot de passe doit faire au moins 6 caractères."))
        }
        val user = dao.findUserByIdentifier(identifier.trim())
            ?: return Result.failure(IllegalArgumentException("Compte introuvable pour $identifier."))
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        dao.upsertUser(user.copy(passwordHash = hash, passwordSalt = salt))
        logAction(user, "REINITIALISATION_MDP", "Sécurité", "Réinitialisation du mot de passe pour ${user.email}.")
        return Result.success("Mot de passe mis à jour pour ${user.fullName}.")
    }

    suspend fun logout() {
        context.sessionDataStore.edit { it.remove(PrefKeys.ACTIVE_USER_ID) }
    }

    // --- Parent-Child Linking ---
    suspend fun linkStudentByMatricule(parent: UserEntity, matricule: String): Result<StudentEntity> {
        val student = dao.findStudentByMatricule(matricule.trim().uppercase())
            ?: return Result.failure(IllegalArgumentException("Aucun élève trouvé avec le matricule $matricule."))
        if (student.parentId.isNotBlank() && student.parentId != parent.id && !student.parentId.startsWith("unassigned")) {
            return Result.failure(IllegalStateException("Cet élève est déjà rattaché à un autre dossier parent. Contactez le secrétariat."))
        }
        val updated = student.copy(parentId = parent.id)
        dao.upsertStudent(updated)
        logAction(parent, "ASSOCIATION_ENFANT", "Élève ${student.matricule}", "Association au parent ${parent.fullName}.")
        return Result.success(updated)
    }

    // --- Electronic Payments ---
    suspend fun initiatePayment(
        actor: UserEntity,
        studentId: String,
        amountGnf: Long,
        feeType: PaymentFeeType,
        provider: PaymentProvider,
        payerPhone: String,
        note: String,
        isOnline: Boolean,
        simulatedOutcome: TransactionStatus = TransactionStatus.CONFIRME
    ): Result<PaymentTransactionEntity> {
        if (amountGnf < 1000L) {
            return Result.failure(IllegalArgumentException("Le montant minimum est de 1 000 GNF."))
        }
        val student = dao.findStudentById(studentId)
            ?: return Result.failure(IllegalArgumentException("Élève introuvable."))
        if (UserRole.safeValueOf(actor.role) == UserRole.PARENT && student.parentId != actor.id) {
            return Result.failure(SecurityException("Accès refusé : cet élève n'appartient pas à votre foyer."))
        }

        val settings = dao.getSettings() ?: SchoolSettingsEntity()
        val env = PaymentEnvironment.safeValueOf(settings.paymentEnvironment)

        // Double-payment protection (2 minutes window)
        val duplicate = dao.findRecentDuplicateTransaction(
            studentId = studentId,
            amountGnf = amountGnf,
            feeType = feeType.name,
            sinceTimestamp = System.currentTimeMillis() - 120_000L
        )
        if (duplicate != null) {
            return Result.failure(
                IllegalStateException(
                    "Protection anti-doublon : une transaction identique (${duplicate.reference}) vient déjà d'être enregistrée."
                )
            )
        }

        val refPrefix = if (env == PaymentEnvironment.TEST_DEMO) "KPC-DEMO" else "KPC-PAY"
        val reference = "$refPrefix-${UUID.randomUUID().toString().take(8).uppercase()}"

        // Offline preparation rule: NEVER mark offline payments as succeeded!
        if (!isOnline) {
            val offlineTx = PaymentTransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(10)}",
                reference = reference,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                parentId = student.parentId,
                feeType = feeType.name,
                amountGnf = amountGnf,
                provider = provider.name,
                payerPhone = payerPhone.trim(),
                receivingNumber = settings.receivingNumber,
                environment = env.name,
                status = TransactionStatus.EN_ATTENTE.name,
                signatureVerified = false,
                isOfflinePrepared = true,
                syncStatus = SyncStatus.EN_ATTENTE_SYNC.name,
                note = note.ifBlank { "Préparé hors connexion — confirmation en ligne requise" }
            )
            dao.upsertTransaction(offlineTx)
            dao.upsertSyncOperation(
                SyncOperationEntity(
                    id = "sync_${UUID.randomUUID().toString().take(8)}",
                    userId = actor.id,
                    operationType = "PAYMENT_SUBMIT",
                    title = "Paiement hors ligne ${reference} (${amountGnf} GNF)",
                    payloadJson = JSONObject().apply {
                        put("txId", offlineTx.id)
                        put("reference", reference)
                        put("studentId", student.id)
                        put("amountGnf", amountGnf)
                    }.toString(),
                    status = SyncStatus.EN_ATTENTE_SYNC.name
                )
            )
            logAction(actor, "PAIEMENT_PREPARE_HORS_LIGNE", reference, "Opération mise en file d'attente sans confirmation.")
            return Result.success(offlineTx)
        }

        val adapter = gatewayRegistry.adapterFor(provider)
        val gatewayResult = adapter.execute(
            PaymentRequest(
                reference = reference,
                studentId = student.id,
                studentName = student.fullName,
                amountGnf = amountGnf,
                feeType = feeType,
                provider = provider,
                payerPhone = payerPhone.trim(),
                receivingNumber = settings.receivingNumber,
                environment = env,
                simulatedOutcome = simulatedOutcome
            ),
            settings = settings
        )

        if (gatewayResult is GatewayExecutionResult.ConfigurationRequired) {
            return Result.failure(IllegalStateException(gatewayResult.message))
        }

        val now = System.currentTimeMillis()
        val tx = when (gatewayResult) {
            is GatewayExecutionResult.Verified -> PaymentTransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(10)}",
                reference = reference,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                parentId = student.parentId,
                feeType = feeType.name,
                amountGnf = amountGnf,
                provider = provider.name,
                payerPhone = payerPhone.trim(),
                receivingNumber = settings.receivingNumber,
                environment = env.name,
                status = TransactionStatus.CONFIRME.name,
                providerReceiptId = gatewayResult.providerReceiptId,
                signatureVerified = gatewayResult.signatureVerified,
                note = note.ifBlank { gatewayResult.message },
                createdAt = now,
                confirmedAt = now
            )

            is GatewayExecutionResult.PendingConfirmation -> PaymentTransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(10)}",
                reference = reference,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                parentId = student.parentId,
                feeType = feeType.name,
                amountGnf = amountGnf,
                provider = provider.name,
                payerPhone = payerPhone.trim(),
                receivingNumber = settings.receivingNumber,
                environment = env.name,
                status = TransactionStatus.EN_ATTENTE.name,
                providerReceiptId = gatewayResult.providerReceiptId,
                signatureVerified = false,
                note = note.ifBlank { gatewayResult.message },
                createdAt = now
            )

            is GatewayExecutionResult.FailedOrCancelled -> PaymentTransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(10)}",
                reference = reference,
                studentId = student.id,
                studentName = student.fullName,
                className = student.className,
                parentId = student.parentId,
                feeType = feeType.name,
                amountGnf = amountGnf,
                provider = provider.name,
                payerPhone = payerPhone.trim(),
                receivingNumber = settings.receivingNumber,
                environment = env.name,
                status = gatewayResult.status.name,
                signatureVerified = false,
                note = gatewayResult.message,
                createdAt = now
            )

            is GatewayExecutionResult.ConfigurationRequired -> unreachable()
        }

        val creditStudent = tx.status == TransactionStatus.CONFIRME.name &&
            feeType != PaymentFeeType.FOURNITURES &&
            feeType != PaymentFeeType.DOCUMENTS

        val notif = NotificationEntity(
            id = "not_${UUID.randomUUID().toString().take(10)}",
            userId = student.parentId,
            title = if (tx.status == TransactionStatus.CONFIRME.name) "Paiement confirmé ($reference)"
            else if (tx.status == TransactionStatus.EN_ATTENTE.name) "Paiement en attente ($reference)"
            else "Paiement non abouti ($reference)",
            message = "${pdfGenerator.formatGnf(amountGnf)} • ${student.fullName} • ${provider.label}",
            type = if (tx.status == TransactionStatus.CONFIRME.name) NotificationType.PAIEMENT_CONFIRME.name
            else NotificationType.PAIEMENT_ECHOUE.name,
            relatedRef = reference
        )

        val log = AuditLogEntity(
            id = "log_${UUID.randomUUID().toString().take(10)}",
            actorId = actor.id,
            actorName = actor.fullName,
            actorRole = actor.role,
            action = "PAIEMENT_${tx.status}",
            targetEntity = reference,
            details = "${student.fullName} • ${amountGnf} GNF • ${provider.shortCode} • ${env.badgeText}"
        )

        dao.confirmTransactionAndCreditStudent(
            tx = tx,
            creditTuition = creditStudent,
            notification = notif,
            auditLog = log
        )
        return Result.success(tx)
    }

    suspend fun authorizeCashOrRefundAdjustment(
        actor: UserEntity,
        txId: String,
        newStatus: TransactionStatus,
        justification: String
    ): Result<Unit> {
        val role = UserRole.safeValueOf(actor.role)
        if (!role.canAccessAccounting) {
            return Result.failure(SecurityException("Seule la Comptabilité ou l'Administration peut effectuer une régularisation."))
        }
        val tx = dao.findTransactionById(txId)
            ?: return Result.failure(IllegalArgumentException("Transaction introuvable."))
        if (justification.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Une justification comptable détaillée est obligatoire."))
        }
        // Accountants cannot arbitrarily falsify verified electronic confirmations
        if (tx.signatureVerified && tx.status == TransactionStatus.CONFIRME.name &&
            newStatus != TransactionStatus.REMBOURSE && role != UserRole.ADMIN_PRINCIPAL
        ) {
            return Result.failure(
                SecurityException("Impossible de modifier une confirmation officielle signée par l'opérateur. Seul un remboursement tracé est autorisé.")
            )
        }

        val updatedTx = tx.copy(
            status = newStatus.name,
            confirmedAt = if (newStatus == TransactionStatus.CONFIRME) System.currentTimeMillis() else tx.confirmedAt,
            note = "${tx.note} | Régularisation (${actor.fullName}): $justification".trim(' ', '|')
        )
        val delta = when {
            tx.status != TransactionStatus.CONFIRME.name && newStatus == TransactionStatus.CONFIRME -> tx.amountGnf
            tx.status == TransactionStatus.CONFIRME.name && newStatus == TransactionStatus.REMBOURSE -> -tx.amountGnf
            else -> 0L
        }
        dao.upsertTransaction(updatedTx)
        if (delta != 0L) {
            dao.incrementStudentPaidAmount(tx.studentId, delta)
        }
        logAction(actor, "REGULARISATION_FINANCIERE", tx.reference, "Statut -> ${newStatus.label} : $justification")
        return Result.success(Unit)
    }

    suspend fun generateAndShareReceipt(tx: PaymentTransactionEntity): Result<File> {
        return try {
            val student = dao.findStudentById(tx.studentId)
            val settings = dao.getSettings() ?: SchoolSettingsEntity()
            val file = pdfGenerator.generateReceiptPdf(tx, student, settings)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Store Orders ---
    suspend fun checkoutStoreCart(
        actor: UserEntity,
        student: StudentEntity,
        cart: Map<StoreProductEntity, Int>,
        provider: PaymentProvider,
        payerPhone: String,
        isOnline: Boolean
    ): Result<StoreOrderEntity> {
        if (cart.isEmpty()) return Result.failure(IllegalArgumentException("Votre panier est vide."))
        val total = cart.entries.sumOf { (p, qty) -> p.priceGnf * qty }
        val requiresValidation = cart.keys.any { it.requiresAdminValidation }
        val hasDigital = cart.keys.any { it.isDigitalDownload }
        val hasPhysical = cart.keys.any { !it.isDigitalDownload }
        val feeType = if (hasPhysical && !hasDigital) PaymentFeeType.FOURNITURES else PaymentFeeType.DOCUMENTS

        val txResult = initiatePayment(
            actor = actor,
            studentId = student.id,
            amountGnf = total,
            feeType = feeType,
            provider = provider,
            payerPhone = payerPhone,
            note = "Commande boutique (${cart.keys.joinToString { it.name }})",
            isOnline = isOnline
        )
        val tx = txResult.getOrElse { return Result.failure(it) }

        val orderStatus = when {
            tx.status != TransactionStatus.CONFIRME.name -> OrderStatus.EN_ATTENTE_PAIEMENT
            requiresValidation -> OrderStatus.EN_VALIDATION_ADMIN
            hasDigital -> OrderStatus.TELECHARGEABLE
            else -> OrderStatus.PRET_RETRAIT
        }

        val order = StoreOrderEntity(
            id = "ord_${UUID.randomUUID().toString().take(10)}",
            orderNumber = "CMD-${UUID.randomUUID().toString().take(6).uppercase()}",
            parentId = student.parentId,
            studentId = student.id,
            studentName = student.fullName,
            itemsSummary = cart.entries.joinToString(" • ") { "${it.value}x ${it.key.name}" },
            totalGnf = total,
            paymentReference = tx.reference,
            status = orderStatus.name,
            requiresValidation = requiresValidation,
            downloadReady = hasDigital && !requiresValidation && tx.status == TransactionStatus.CONFIRME.name
        )
        dao.upsertOrder(order)
        if (tx.status == TransactionStatus.CONFIRME.name) {
            cart.forEach { (product, qty) ->
                if (!product.isDigitalDownload) {
                    dao.decrementProductStock(product.id, qty)
                }
            }
        }
        logAction(actor, "COMMANDE_BOUTIQUE", order.orderNumber, "${order.itemsSummary} (${total} GNF)")
        return Result.success(order)
    }

    suspend fun validateStoreOrder(actor: UserEntity, order: StoreOrderEntity, approve: Boolean): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canValidateStoreDocuments) {
            return Result.failure(SecurityException("Permission insuffisante pour valider une délivrance."))
        }
        val newStatus = if (approve) {
            if (order.itemsSummary.contains("Certificat") || order.itemsSummary.contains("Attestation") || order.itemsSummary.contains("Bulletin"))
                OrderStatus.TELECHARGEABLE
            else OrderStatus.PRET_RETRAIT
        } else OrderStatus.ANNULE

        dao.upsertOrder(
            order.copy(
                status = newStatus.name,
                validatedBy = actor.fullName,
                downloadReady = approve && newStatus == OrderStatus.TELECHARGEABLE
            )
        )
        dao.insertNotification(
            NotificationEntity(
                id = "not_${UUID.randomUUID().toString().take(10)}",
                userId = order.parentId,
                title = if (approve) "Commande ${order.orderNumber} validée" else "Commande ${order.orderNumber} refusée",
                message = if (approve) "Votre document/article pour ${order.studentName} est prêt." else "Contactez le secrétariat.",
                type = NotificationType.DOCUMENT.name,
                relatedRef = order.orderNumber
            )
        )
        logAction(actor, "VALIDATION_COMMANDE", order.orderNumber, "Décision : ${newStatus.label}")
        return Result.success(Unit)
    }

    // --- Admin & School Management ---
    suspend fun saveStudent(actor: UserEntity, student: StudentEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageSchool) {
            return Result.failure(SecurityException("Accès réservé à la Direction / Secrétariat."))
        }
        dao.upsertStudent(student)
        logAction(actor, "ENREGISTREMENT_ELEVE", student.matricule, "${student.fullName} (${student.className})")
        return Result.success(Unit)
    }

    suspend fun saveClassroom(actor: UserEntity, classroom: ClassroomEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canModifyFees) {
            return Result.failure(SecurityException("Seule la Direction ou l'Admin Principal peut modifier les classes et tarifs."))
        }
        dao.upsertClassroom(classroom)
        logAction(actor, "MAJ_CLASSE_TARIF", classroom.name, "Scolarité annuelle : ${classroom.tuitionAnnualGnf} GNF")
        return Result.success(Unit)
    }

    suspend fun publishAnnouncement(
        actor: UserEntity,
        title: String,
        content: String,
        category: String,
        targetAudience: String
    ): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageSchool) {
            return Result.failure(SecurityException("Accès refusé."))
        }
        val ann = AnnouncementEntity(
            id = "ann_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            content = content.trim(),
            category = category,
            authorName = "${actor.fullName} (${UserRole.safeValueOf(actor.role).label})",
            targetAudience = targetAudience
        )
        dao.upsertAnnouncement(ann)
        dao.insertNotification(
            NotificationEntity(
                id = "not_${UUID.randomUUID().toString().take(10)}",
                userId = "ALL",
                title = title.trim(),
                message = content.trim().take(120),
                type = if (category == "Réunion") NotificationType.REUNION.name else NotificationType.ANNONCE.name
            )
        )
        logAction(actor, "PUBLICATION_ANNONCE", ann.id, title)
        return Result.success(Unit)
    }

    suspend fun saveStaffMember(actor: UserEntity, staff: StaffMemberEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageSchool) return Result.failure(SecurityException("Accès refusé."))
        dao.upsertStaffMember(staff)
        logAction(actor, "MAJ_PERSONNEL", staff.fullName, staff.roleTitle)
        return Result.success(Unit)
    }

    suspend fun saveStoreProduct(actor: UserEntity, product: StoreProductEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageSchool && !UserRole.safeValueOf(actor.role).canAccessAccounting) {
            return Result.failure(SecurityException("Accès refusé."))
        }
        dao.upsertStoreProduct(product)
        logAction(actor, "MAJ_PRODUIT_BOUTIQUE", product.name, "${product.priceGnf} GNF")
        return Result.success(Unit)
    }

    // --- Users & Security (Admin Principal) ---
    suspend fun createOrUpdateStaffUser(
        actor: UserEntity,
        fullName: String,
        email: String,
        phone: String,
        role: UserRole,
        password: String
    ): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Réservé à l'Administrateur Principal."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val user = UserEntity(
            id = "u_${UUID.randomUUID().toString().take(10)}",
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = hash,
            passwordSalt = salt,
            role = role.name,
            isActive = true,
            isDemoAccount = false
        )
        dao.upsertUser(user)
        logAction(actor, "CREATION_UTILISATEUR", user.email, "Rôle attribué : ${role.label}")
        return Result.success(Unit)
    }

    suspend fun toggleUserActive(actor: UserEntity, target: UserEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Réservé à l'Administrateur Principal."))
        }
        if (target.id == actor.id) {
            return Result.failure(IllegalStateException("Vous ne pouvez pas désactiver votre propre compte actif."))
        }
        dao.upsertUser(target.copy(isActive = !target.isActive))
        logAction(actor, "STATUT_UTILISATEUR", target.email, if (!target.isActive) "Activé" else "Désactivé")
        return Result.success(Unit)
    }

    suspend fun changeUserRole(actor: UserEntity, target: UserEntity, newRole: UserRole): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Réservé à l'Administrateur Principal."))
        }
        dao.upsertUser(target.copy(role = newRole.name))
        logAction(actor, "MODIFICATION_ROLE", target.email, "Nouveau rôle : ${newRole.label}")
        return Result.success(Unit)
    }

    // --- Settings, Offline Sync & Backups ---
    suspend fun updateSettings(actor: UserEntity, updated: SchoolSettingsEntity): Result<Unit> {
        val role = UserRole.safeValueOf(actor.role)
        if (!role.canConfigureFinancialSettings && !role.canManageUsersAndBackups) {
            return Result.failure(SecurityException("Droits insuffisants pour modifier la configuration."))
        }
        dao.upsertSettings(updated)
        logAction(actor, "MAJ_PARAMETRES", "Configuration", "Environnement=${updated.paymentEnvironment}, Numéro=${updated.receivingNumber}")
        return Result.success(Unit)
    }

    suspend fun updateThemePreference(pref: ThemePreference) {
        val current = dao.getSettings() ?: SchoolSettingsEntity()
        dao.upsertSettings(current.copy(themePreference = pref.name))
    }

    suspend fun markNotificationRead(id: String) = dao.markNotificationRead(id)
    suspend fun markAllNotificationsRead(userId: String) = dao.markAllNotificationsRead(userId)

    suspend fun synchronizeOfflineOperations(actor: UserEntity, isOnline: Boolean): Result<String> {
        if (!isOnline) {
            return Result.failure(IllegalStateException("Connexion Internet requise pour synchroniser et vérifier les paiements auprès du prestataire."))
        }
        val ops = dao.observeSyncOperations().first()
        if (ops.isEmpty()) return Result.success("Aucune opération en attente de synchronisation.")
        var syncedCount = 0
        var conflictCount = 0
        val settings = dao.getSettings() ?: SchoolSettingsEntity()

        ops.forEach { op ->
            if (op.operationType == "PAYMENT_SUBMIT") {
                val json = JSONObject(op.payloadJson)
                val txId = json.optString("txId")
                val tx = dao.findTransactionById(txId)
                if (tx == null) {
                    dao.upsertSyncOperation(op.copy(status = SyncStatus.CONFLIT.name, conflictReason = "Transaction locale introuvable."))
                    conflictCount++
                } else {
                    val provider = PaymentProvider.safeValueOf(tx.provider)
                    val env = PaymentEnvironment.safeValueOf(settings.paymentEnvironment)
                    val result = gatewayRegistry.adapterFor(provider).execute(
                        PaymentRequest(
                            reference = tx.reference,
                            studentId = tx.studentId,
                            studentName = tx.studentName,
                            amountGnf = tx.amountGnf,
                            feeType = PaymentFeeType.safeValueOf(tx.feeType),
                            provider = provider,
                            payerPhone = tx.payerPhone,
                            receivingNumber = settings.receivingNumber,
                            environment = env
                        ),
                        settings
                    )
                    when (result) {
                        is GatewayExecutionResult.Verified -> {
                            val updatedTx = tx.copy(
                                status = TransactionStatus.CONFIRME.name,
                                providerReceiptId = result.providerReceiptId,
                                signatureVerified = result.signatureVerified,
                                syncStatus = SyncStatus.SYNCHRONISE.name,
                                confirmedAt = System.currentTimeMillis(),
                                note = "${tx.note} • Synchronisé et vérifié"
                            )
                            dao.confirmTransactionAndCreditStudent(
                                tx = updatedTx,
                                creditTuition = true,
                                notification = NotificationEntity(
                                    id = "not_${UUID.randomUUID().toString().take(8)}",
                                    userId = tx.parentId,
                                    title = "Paiement synchronisé (${tx.reference})",
                                    message = "${pdfGenerator.formatGnf(tx.amountGnf)} confirmé pour ${tx.studentName}.",
                                    type = NotificationType.PAIEMENT_CONFIRME.name
                                ),
                                auditLog = AuditLogEntity(
                                    id = "log_${UUID.randomUUID().toString().take(8)}",
                                    actorId = actor.id,
                                    actorName = actor.fullName,
                                    actorRole = actor.role,
                                    action = "SYNC_PAIEMENT",
                                    targetEntity = tx.reference,
                                    details = "Synchronisation et confirmation réussie."
                                )
                            )
                            dao.deleteSyncOperation(op.id)
                            syncedCount++
                        }
                        is GatewayExecutionResult.ConfigurationRequired -> {
                            dao.upsertSyncOperation(op.copy(status = SyncStatus.CONFLIT.name, conflictReason = result.message))
                            conflictCount++
                        }
                        else -> {
                            dao.upsertSyncOperation(op.copy(status = SyncStatus.CONFLIT.name, conflictReason = "Échec de vérification opérateur."))
                            conflictCount++
                        }
                    }
                }
            }
        }
        return Result.success("$syncedCount opération(s) synchronisée(s), $conflictCount conflit(s).")
    }

    suspend fun resolveSyncConflictDiscard(op: SyncOperationEntity) {
        dao.deleteSyncOperation(op.id)
    }

    suspend fun exportFullBackupJson(actor: UserEntity): Result<String> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Seul l'Administrateur Principal peut exporter la sauvegarde complète."))
        }
        val payload = com.example.data.export.BackupPayload(
            settings = dao.getSettings(),
            users = dao.getAllUsersOnce(),
            schoolYears = dao.getAllSchoolYearsOnce(),
            classrooms = dao.getAllClassroomsOnce(),
            staff = dao.getAllStaffOnce(),
            students = dao.getAllStudentsOnce(),
            gradeReports = dao.getAllGradeReportsOnce(),
            transactions = dao.getAllTransactionsOnce(),
            products = dao.getAllProductsOnce(),
            orders = dao.getAllOrdersOnce(),
            announcements = dao.getAllAnnouncementsOnce()
        )
        val json = BackupAndReportManager.serializeBackupJson(payload)
        val s = dao.getSettings() ?: SchoolSettingsEntity()
        dao.upsertSettings(s.copy(lastBackupAt = System.currentTimeMillis()))
        logAction(actor, "EXPORT_SAUVEGARDE", "Base complète", "Export JSON généré avec succès.")
        return Result.success(json)
    }

    suspend fun restoreFromBackupJson(actor: UserEntity, jsonText: String): Result<String> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Seul l'Administrateur Principal peut restaurer une sauvegarde."))
        }
        return try {
            val payload = BackupAndReportManager.parseBackupJson(jsonText)
            if (payload.users.isNotEmpty()) dao.upsertUsers(payload.users)
            if (payload.schoolYears.isNotEmpty()) dao.upsertSchoolYears(payload.schoolYears)
            if (payload.classrooms.isNotEmpty()) dao.upsertClassrooms(payload.classrooms)
            if (payload.staff.isNotEmpty()) dao.upsertStaffMembers(payload.staff)
            if (payload.students.isNotEmpty()) dao.upsertStudents(payload.students)
            if (payload.transactions.isNotEmpty()) dao.upsertTransactions(payload.transactions)
            if (payload.products.isNotEmpty()) dao.upsertStoreProducts(payload.products)
            if (payload.orders.isNotEmpty()) dao.upsertOrders(payload.orders)
            if (payload.announcements.isNotEmpty()) dao.upsertAnnouncements(payload.announcements)
            logAction(actor, "RESTAURATION_SAUVEGARDE", "Base complète", "${payload.students.size} élèves et ${payload.transactions.size} paiements restaurés.")
            Result.success("Restauration réussie : ${payload.students.size} élèves, ${payload.transactions.size} paiements.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportAccountingCsvReport(actor: UserEntity): Result<String> {
        if (!UserRole.safeValueOf(actor.role).canAccessAccounting) {
            return Result.failure(SecurityException("Accès réservé à la Comptabilité."))
        }
        val txs = dao.getAllTransactionsOnce()
        logAction(actor, "EXPORT_CSV_COMPTABLE", "Rapport financier", "${txs.size} écritures exportées.")
        return Result.success(BackupAndReportManager.buildTransactionsCsv(txs))
    }

    suspend fun purgeDemoData(actor: UserEntity): Result<Unit> {
        if (!UserRole.safeValueOf(actor.role).canManageUsersAndBackups) {
            return Result.failure(SecurityException("Réservé à l'Administrateur Principal."))
        }
        dao.clearDemoTransactions()
        val s = dao.getSettings() ?: SchoolSettingsEntity()
        dao.upsertSettings(s.copy(demoDataLoaded = false))
        logAction(actor, "PURGE_DONNEES_DEMO", "Environnement", "Transactions de démonstration supprimées.")
        return Result.success(Unit)
    }

    private suspend fun logAction(
        actor: UserEntity,
        action: String,
        target: String,
        details: String
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().take(10)}",
                actorId = actor.id,
                actorName = actor.fullName,
                actorRole = actor.role,
                action = action,
                targetEntity = target,
                details = details
            )
        )
    }

    private fun unreachable(): Nothing = error("Unreachable state")
}
