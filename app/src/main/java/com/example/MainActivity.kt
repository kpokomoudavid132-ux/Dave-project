package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.StudentEntity
import com.example.data.local.UserEntity
import com.example.data.model.ThemePreference
import com.example.data.model.UserRole
import com.example.ui.components.KpcLogoAvatar
import com.example.ui.screens.*
import com.example.ui.theme.KpcConnectTheme
import com.example.ui.viewmodel.KpcViewModel
import java.io.BufferedReader
import java.io.InputStreamReader

private enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("dashboard", "Accueil", Icons.Rounded.Dashboard),
    ACCOUNTING("accounting", "Compta", Icons.Rounded.AccountBalance),
    STORE("store", "Boutique", Icons.Rounded.ShoppingBag),
    ALERTS("alerts", "Alertes", Icons.Rounded.Notifications),
    SETTINGS("settings", "Paramètres", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: KpcViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val themePref = ThemePreference.safeValueOf(settings.themePreference)
            val darkTheme = when (themePref) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            KpcConnectTheme(darkTheme = darkTheme) {
                KpcRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun KpcRootApp(viewModel: KpcViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.lastGeneratedPdf.collect { (file, printNow) ->
            if (printNow) {
                viewModel.repository.pdfGenerator.printPdf(context, file)
            } else {
                viewModel.repository.pdfGenerator.sharePdf(file)
            }
        }
    }

    val pendingJson by viewModel.pendingExportJson.collectAsStateWithLifecycle()
    val createBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingJson
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                viewModel.notifyMessage("Sauvegarde JSON enregistrée avec succès.")
            } catch (e: Exception) {
                viewModel.notifyMessage("Erreur d'écriture sauvegarde : ${e.localizedMessage}")
            }
        }
        viewModel.clearPendingExportJson()
    }

    LaunchedEffect(pendingJson) {
        if (pendingJson != null) {
            createBackupLauncher.launch("KPC_CONNECT_Sauvegarde.json")
        }
    }

    val pendingCsv by viewModel.pendingExportCsv.collectAsStateWithLifecycle()
    val createCsvLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsv
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                viewModel.notifyMessage("Rapport comptable CSV exporté avec succès.")
            } catch (e: Exception) {
                viewModel.notifyMessage("Erreur d'export CSV : ${e.localizedMessage}")
            }
        }
        viewModel.clearPendingExportCsv()
    }

    LaunchedEffect(pendingCsv) {
        if (pendingCsv != null) {
            createCsvLauncher.launch("KPC_CONNECT_Rapport_Comptable.csv")
        }
    }

    val restoreBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input)).readText()
                }
                if (!text.isNullOrBlank()) {
                    viewModel.restoreBackupJson(text)
                }
            } catch (e: Exception) {
                viewModel.notifyMessage("Impossible de lire la sauvegarde : ${e.localizedMessage}")
            }
        }
    }

    val logoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.updateSettings(settings.copy(logoUri = uri.toString()))
        }
    }

    if (!authState.isInitialized) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val activeUser = authState.currentUser
    if (activeUser == null) {
        AuthScreen(
            authState = authState,
            settings = settings,
            onLogin = viewModel::login,
            onRegisterParent = viewModel::registerParent,
            onResetPassword = viewModel::resetPassword,
            onQuickDemoLogin = viewModel::quickDemoLogin,
            onClearMessages = viewModel::clearAuthMessages
        )
    } else {
        key(activeUser.id) {
            AuthenticatedShell(
                currentUser = activeUser,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onPickLogo = {
                    logoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onImportBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    currentUser: UserEntity,
    viewModel: KpcViewModel,
    snackbarHostState: SnackbarHostState,
    onPickLogo: () -> Unit,
    onImportBackup: () -> Unit
) {
    val navController = rememberNavController()
    val role = UserRole.safeValueOf(currentUser.role)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val students by viewModel.visibleStudents.collectAsStateWithLifecycle()
    val transactions by viewModel.visibleTransactions.collectAsStateWithLifecycle()
    val gradeReports by viewModel.visibleGradeReports.collectAsStateWithLifecycle()
    val orders by viewModel.visibleOrders.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val schoolYears by viewModel.schoolYears.collectAsStateWithLifecycle()
    val classrooms by viewModel.classrooms.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val syncOperations by viewModel.syncOperations.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val forceOfflineTest by viewModel.forceOfflineTest.collectAsStateWithLifecycle()

    var payModalStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showPayModal by remember { mutableStateOf(false) }

    val destinations = remember(role) {
        buildList {
            add(AppDestination.HOME)
            if (role.canAccessAccounting) add(AppDestination.ACCOUNTING)
            add(AppDestination.STORE)
            add(AppDestination.ALERTS)
            add(AppDestination.SETTINGS)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.HOME.route
    val unreadCount = notifications.count { !it.isRead } + syncOperations.size

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpcLogoAvatar(logoUri = settings.logoUri, sizeDp = 34)
                            Column {
                                Text("KPC CONNECT", style = MaterialTheme.typography.titleMedium)
                                Text(role.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.logout() }, modifier = Modifier.testTag("topbar_logout_button")) {
                            Icon(Icons.Rounded.Logout, contentDescription = "Déconnexion")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    if (dest == AppDestination.ALERTS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(dest.icon, contentDescription = dest.label)
                                        }
                                    } else {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    if (dest == AppDestination.ALERTS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(dest.icon, contentDescription = dest.label)
                                        }
                                    } else {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.HOME.route,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(AppDestination.HOME.route) {
                        if (role == UserRole.PARENT) {
                            ParentDashboardScreen(
                                currentUser = currentUser,
                                settings = settings,
                                students = students,
                                transactions = transactions,
                                gradeReports = gradeReports,
                                announcements = announcements,
                                isOnline = isOnline,
                                pendingSyncCount = syncOperations.size,
                                onLinkChild = viewModel::linkChildByMatricule,
                                onOpenPaySheet = { stu ->
                                    payModalStudent = stu
                                    showPayModal = true
                                },
                                onDownloadReceipt = viewModel::generateReceiptPdf,
                                onNavigateToStore = { navigateTo(AppDestination.STORE) }
                            )
                        } else {
                            AdminManagementScreen(
                                currentUser = currentUser,
                                settings = settings,
                                users = users,
                                students = students,
                                classrooms = classrooms,
                                staffMembers = staffMembers,
                                transactions = transactions,
                                orders = orders,
                                announcements = announcements,
                                isOnline = isOnline,
                                pendingSyncCount = syncOperations.size,
                                onSaveStudent = viewModel::saveStudent,
                                onSaveClassroom = viewModel::saveClassroom,
                                onSaveStaff = viewModel::saveStaffMember,
                                onPublishAnnouncement = viewModel::publishAnnouncement,
                                onValidateOrder = viewModel::validateOrder
                            )
                        }
                    }

                    composable(AppDestination.ACCOUNTING.route) {
                        AccountingScreen(
                            currentUser = currentUser,
                            settings = settings,
                            students = students,
                            transactions = transactions,
                            onDownloadReceipt = viewModel::generateReceiptPdf,
                            onAdjustTransaction = viewModel::adjustTransaction,
                            onExportCsv = viewModel::prepareCsvExport
                        )
                    }

                    composable(AppDestination.STORE.route) {
                        StoreScreen(
                            settings = settings,
                            products = products,
                            orders = orders,
                            students = students,
                            cart = cart,
                            isOnline = isOnline,
                            onAddToCart = viewModel::addToCart,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onClearCart = viewModel::clearCart,
                            onCheckoutCart = viewModel::checkoutCart,
                            onDownloadDigitalOrder = { ord ->
                                val matchingTx = transactions.firstOrNull { it.reference == ord.paymentReference }
                                if (matchingTx != null) {
                                    viewModel.generateReceiptPdf(matchingTx, false)
                                } else {
                                    viewModel.notifyMessage("Document ${ord.orderNumber} prêt : attestation numérique générée.")
                                }
                            }
                        )
                    }

                    composable(AppDestination.ALERTS.route) {
                        NotificationsAndSyncScreen(
                            notifications = notifications,
                            syncOperations = syncOperations,
                            isOnline = isOnline,
                            forceOfflineTest = forceOfflineTest,
                            onToggleOfflineTest = viewModel::toggleForceOfflineTest,
                            onSynchronizeNow = viewModel::synchronizeOfflineQueue,
                            onDiscardConflict = viewModel::discardSyncConflict,
                            onMarkNotificationRead = viewModel::markNotificationRead,
                            onMarkAllRead = viewModel::markAllNotificationsRead
                        )
                    }

                    composable(AppDestination.SETTINGS.route) {
                        SettingsScreen(
                            currentUser = currentUser,
                            settings = settings,
                            users = users,
                            schoolYears = schoolYears,
                            classrooms = classrooms,
                            auditLogs = auditLogs,
                            onPickLogo = onPickLogo,
                            onSaveSettings = viewModel::updateSettings,
                            onChangeTheme = viewModel::updateThemePreference,
                            onCreateStaffUser = viewModel::createStaffUser,
                            onToggleUserActive = viewModel::toggleUserActive,
                            onChangeUserRole = viewModel::changeUserRole,
                            onExportBackupJson = viewModel::prepareBackupExport,
                            onImportBackupJson = onImportBackup,
                            onPurgeDemoData = viewModel::purgeDemoData,
                            onLogout = viewModel::logout
                        )
                    }
                }
            }
        }
    }

    if (showPayModal) {
        PaymentCheckoutModal(
            students = students,
            initialStudent = payModalStudent,
            settings = settings,
            isOnline = isOnline,
            onDismiss = { showPayModal = false },
            onSubmitPayment = { stuId, amt, feeType, provider, phone, note, outcome ->
                viewModel.submitPayment(stuId, amt, feeType, provider, phone, note, outcome)
            }
        )
    }
}
