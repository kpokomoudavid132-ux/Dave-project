package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.repository.KpcRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

data class AuthUiState(
    val isInitialized: Boolean = false,
    val currentUser: UserEntity? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class KpcViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    val repository = KpcRepository(application.applicationContext)

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _lastGeneratedPdf = MutableSharedFlow<Pair<File, Boolean>>(extraBufferCapacity = 4)
    val lastGeneratedPdf: SharedFlow<Pair<File, Boolean>> = _lastGeneratedPdf.asSharedFlow()

    private val _pendingExportJson = MutableStateFlow<String?>(null)
    val pendingExportJson: StateFlow<String?> = _pendingExportJson.asStateFlow()

    private val _pendingExportCsv = MutableStateFlow<String?>(null)
    val pendingExportCsv: StateFlow<String?> = _pendingExportCsv.asStateFlow()

    private val _systemOnline = MutableStateFlow(checkCurrentlyOnline(application))
    private val _forceOfflineTest = MutableStateFlow(false)
    val forceOfflineTest: StateFlow<Boolean> = _forceOfflineTest.asStateFlow()

    val isOnline: StateFlow<Boolean> = combine(_systemOnline, _forceOfflineTest) { sys, forced ->
        sys && !forced
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _cart = MutableStateFlow<Map<StoreProductEntity, Int>>(emptyMap())
    val cart: StateFlow<Map<StoreProductEntity, Int>> = _cart.asStateFlow()

    val settings: StateFlow<SchoolSettingsEntity> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SchoolSettingsEntity())

    val users: StateFlow<List<UserEntity>> = repository.usersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schoolYears: StateFlow<List<SchoolYearEntity>> = repository.schoolYearsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classrooms: StateFlow<List<ClassroomEntity>> = repository.classroomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffMembers: StateFlow<List<StaffMemberEntity>> = repository.staffFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<StoreProductEntity>> = repository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncOperations: StateFlow<List<SyncOperationEntity>> = repository.syncOperationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val currentUserFlow: Flow<UserEntity?> = authState.map { it.currentUser }.distinctUntilChanged()

    val visibleStudents: StateFlow<List<StudentEntity>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else if (UserRole.safeValueOf(user.role) == UserRole.PARENT) repository.studentsForParentFlow(user.id)
            else repository.allStudentsFlow
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleTransactions: StateFlow<List<PaymentTransactionEntity>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else if (UserRole.safeValueOf(user.role) == UserRole.PARENT) repository.transactionsForParentFlow(user.id)
            else repository.allTransactionsFlow
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleGradeReports: StateFlow<List<GradeReportEntity>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else if (UserRole.safeValueOf(user.role) == UserRole.PARENT) repository.gradeReportsForParentFlow(user.id)
            else repository.allGradeReportsFlow
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleOrders: StateFlow<List<StoreOrderEntity>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else if (UserRole.safeValueOf(user.role) == UserRole.PARENT) repository.ordersForParentFlow(user.id)
            else repository.allOrdersFlow
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else repository.notificationsForUserFlow(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        registerNetworkCallback(application)
        viewModelScope.launch {
            repository.ensureSeeded()
            val savedUid = repository.activeUserIdFlow.first()
            val savedUser = if (!savedUid.isNullOrBlank()) repository.getUserById(savedUid) else null
            _authState.update {
                it.copy(
                    isInitialized = true,
                    currentUser = if (savedUser?.isActive == true) savedUser else null
                )
            }
        }
    }

    private fun checkCurrentlyOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun registerNetworkCallback(context: Context) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _systemOnline.value = true
                }
                override fun onLost(network: Network) {
                    _systemOnline.value = false
                }
            })
        } catch (_: Exception) {
        }
    }

    fun toggleForceOfflineTest() {
        _forceOfflineTest.value = !_forceOfflineTest.value
        val msg = if (_forceOfflineTest.value) {
            "Mode hors connexion activé pour test de synchronisation."
        } else {
            "Mode en ligne rétabli."
        }
        _feedbackMessage.tryEmit(msg)
    }

    fun clearAuthMessages() {
        _authState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.login(identifier, password).fold(
                onSuccess = { user ->
                    _authState.update { it.copy(isLoading = false, currentUser = user) }
                },
                onFailure = { err ->
                    _authState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun quickDemoLogin(userId: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.quickDemoLogin(userId).fold(
                onSuccess = { user ->
                    _authState.update { it.copy(isLoading = false, currentUser = user) }
                },
                onFailure = { err ->
                    _authState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun registerParent(fullName: String, email: String, phone: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.registerParentAccount(fullName, email, phone, password).fold(
                onSuccess = { user ->
                    _authState.update { it.copy(isLoading = false, currentUser = user) }
                },
                onFailure = { err ->
                    _authState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun resetPassword(identifier: String, newPassword: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.resetPasswordByIdentity(identifier, newPassword).fold(
                onSuccess = { msg ->
                    _authState.update { it.copy(isLoading = false, infoMessage = msg) }
                },
                onFailure = { err ->
                    _authState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _cart.value = emptyMap()
            _authState.update { it.copy(currentUser = null, errorMessage = null, infoMessage = null) }
        }
    }

    fun linkChildByMatricule(matricule: String) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.linkStudentByMatricule(user, matricule).fold(
                onSuccess = { stu ->
                    _feedbackMessage.tryEmit("Élève ${stu.fullName} associé à votre espace parent.")
                },
                onFailure = { err ->
                    _feedbackMessage.tryEmit(err.message ?: "Impossible d'associer l'élève.")
                }
            )
        }
    }

    fun submitPayment(
        studentId: String,
        amountGnf: Long,
        feeType: PaymentFeeType,
        provider: PaymentProvider,
        payerPhone: String,
        note: String,
        simulatedOutcome: TransactionStatus = TransactionStatus.CONFIRME,
        onComplete: (PaymentTransactionEntity?) -> Unit = {}
    ) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.initiatePayment(
                actor = user,
                studentId = studentId,
                amountGnf = amountGnf,
                feeType = feeType,
                provider = provider,
                payerPhone = payerPhone,
                note = note,
                isOnline = isOnline.value,
                simulatedOutcome = simulatedOutcome
            ).fold(
                onSuccess = { tx ->
                    val statusLabel = TransactionStatus.safeValueOf(tx.status).label
                    _feedbackMessage.tryEmit("Opération ${tx.reference} : $statusLabel")
                    onComplete(tx)
                },
                onFailure = { err ->
                    _feedbackMessage.tryEmit(err.message ?: "Erreur de paiement.")
                    onComplete(null)
                }
            )
        }
    }

    fun adjustTransaction(txId: String, newStatus: TransactionStatus, justification: String) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.authorizeCashOrRefundAdjustment(user, txId, newStatus, justification).fold(
                onSuccess = { _feedbackMessage.tryEmit("Régularisation enregistrée et journalisée.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Action refusée.") }
            )
        }
    }

    fun generateReceiptPdf(tx: PaymentTransactionEntity, printImmediately: Boolean = false) {
        viewModelScope.launch {
            repository.generateAndShareReceipt(tx).fold(
                onSuccess = { file -> _lastGeneratedPdf.tryEmit(file to printImmediately) },
                onFailure = { err -> _feedbackMessage.tryEmit("Erreur PDF : ${err.localizedMessage}") }
            )
        }
    }

    // --- Cart & Store ---
    fun addToCart(product: StoreProductEntity) {
        if (!product.isAvailable || (!product.isDigitalDownload && product.stockQty <= 0)) {
            _feedbackMessage.tryEmit("Article momentanément indisponible.")
            return
        }
        val current = _cart.value.toMutableMap()
        val qty = (current[product] ?: 0) + 1
        if (!product.isDigitalDownload && qty > product.stockQty) {
            _feedbackMessage.tryEmit("Stock maximum atteint (${product.stockQty}).")
            return
        }
        current[product] = qty
        _cart.value = current
        _feedbackMessage.tryEmit("${product.name} ajouté au panier.")
    }

    fun updateCartQuantity(product: StoreProductEntity, delta: Int) {
        val current = _cart.value.toMutableMap()
        val next = (current[product] ?: 0) + delta
        if (next <= 0) current.remove(product) else current[product] = next
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun checkoutCart(
        student: StudentEntity,
        provider: PaymentProvider,
        payerPhone: String,
        onResult: (StoreOrderEntity?) -> Unit
    ) {
        val user = _authState.value.currentUser ?: return
        val currentCart = _cart.value
        viewModelScope.launch {
            repository.checkoutStoreCart(user, student, currentCart, provider, payerPhone, isOnline.value).fold(
                onSuccess = { order ->
                    _cart.value = emptyMap()
                    _feedbackMessage.tryEmit("Commande ${order.orderNumber} enregistrée (${OrderStatus.safeValueOf(order.status).label}).")
                    onResult(order)
                },
                onFailure = { err ->
                    _feedbackMessage.tryEmit(err.message ?: "Échec de la commande.")
                    onResult(null)
                }
            )
        }
    }

    fun validateOrder(order: StoreOrderEntity, approve: Boolean) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.validateStoreOrder(user, order, approve).fold(
                onSuccess = { _feedbackMessage.tryEmit("Commande ${order.orderNumber} mise à jour.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    // --- Admin & School ---
    fun saveStudent(student: StudentEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.saveStudent(user, student).fold(
                onSuccess = { _feedbackMessage.tryEmit("Dossier élève ${student.fullName} enregistré.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun saveClassroom(classroom: ClassroomEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.saveClassroom(user, classroom).fold(
                onSuccess = { _feedbackMessage.tryEmit("Classe ${classroom.name} mise à jour.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun saveStaffMember(staff: StaffMemberEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.saveStaffMember(user, staff).fold(
                onSuccess = { _feedbackMessage.tryEmit("Personnel ${staff.fullName} enregistré.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun publishAnnouncement(title: String, content: String, category: String, target: String) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.publishAnnouncement(user, title, content, category, target).fold(
                onSuccess = { _feedbackMessage.tryEmit("Annonce diffusée aux familles.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun saveStoreProduct(product: StoreProductEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.saveStoreProduct(user, product).fold(
                onSuccess = { _feedbackMessage.tryEmit("Article ${product.name} enregistré.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    // --- Users, Settings, Sync & Backups ---
    fun createStaffUser(fullName: String, email: String, phone: String, role: UserRole, password: String) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.createOrUpdateStaffUser(user, fullName, email, phone, role, password).fold(
                onSuccess = { _feedbackMessage.tryEmit("Compte ${role.label} créé.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun toggleUserActive(target: UserEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.toggleUserActive(user, target).fold(
                onSuccess = { _feedbackMessage.tryEmit("Statut du compte mis à jour.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun changeUserRole(target: UserEntity, newRole: UserRole) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.changeUserRole(user, target, newRole).fold(
                onSuccess = { _feedbackMessage.tryEmit("Rôle de ${target.fullName} modifié.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun updateSettings(updated: SchoolSettingsEntity) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.updateSettings(user, updated).fold(
                onSuccess = { _feedbackMessage.tryEmit("Paramètres enregistrés.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun updateThemePreference(pref: ThemePreference) {
        viewModelScope.launch {
            repository.updateThemePreference(pref)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val uid = _authState.value.currentUser?.id ?: return
        viewModelScope.launch { repository.markAllNotificationsRead(uid) }
    }

    fun synchronizeOfflineQueue() {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.synchronizeOfflineOperations(user, isOnline.value).fold(
                onSuccess = { msg -> _feedbackMessage.tryEmit(msg) },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur de synchronisation.") }
            )
        }
    }

    fun discardSyncConflict(op: SyncOperationEntity) {
        viewModelScope.launch {
            repository.resolveSyncConflictDiscard(op)
            _feedbackMessage.tryEmit("Conflit résolu et retiré de la file.")
        }
    }

    fun prepareBackupExport() {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.exportFullBackupJson(user).fold(
                onSuccess = { json -> _pendingExportJson.value = json },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Export refusé.") }
            )
        }
    }

    fun clearPendingExportJson() {
        _pendingExportJson.value = null
    }

    fun prepareCsvExport() {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.exportAccountingCsvReport(user).fold(
                onSuccess = { csv -> _pendingExportCsv.value = csv },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Export CSV refusé.") }
            )
        }
    }

    fun clearPendingExportCsv() {
        _pendingExportCsv.value = null
    }

    fun restoreBackupJson(jsonText: String) {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.restoreFromBackupJson(user, jsonText).fold(
                onSuccess = { msg -> _feedbackMessage.tryEmit(msg) },
                onFailure = { err -> _feedbackMessage.tryEmit("Restauration invalide : ${err.localizedMessage}") }
            )
        }
    }

    fun purgeDemoData() {
        val user = _authState.value.currentUser ?: return
        viewModelScope.launch {
            repository.purgeDemoData(user).fold(
                onSuccess = { _feedbackMessage.tryEmit("Données de démonstration purgées.") },
                onFailure = { err -> _feedbackMessage.tryEmit(err.message ?: "Erreur.") }
            )
        }
    }

    fun notifyMessage(msg: String) {
        _feedbackMessage.tryEmit(msg)
    }
}
