package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String,
    val isActive: Boolean = true,
    val isDemoAccount: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_years")
data class SchoolYearEntity(
    @PrimaryKey val id: String,
    val label: String,
    val isActive: Boolean = false,
    val startDate: String,
    val endDate: String
)

@Entity(tableName = "classrooms")
data class ClassroomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val level: String,
    val schoolYear: String,
    val tuitionAnnualGnf: Long,
    val registrationFeeGnf: Long,
    val monthlyInstallmentGnf: Long,
    val extraFeesGnf: Long,
    val teacherName: String
)

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val roleTitle: String,
    val departmentOrSubject: String,
    val phone: String,
    val email: String,
    val assignedClass: String,
    val isActive: Boolean = true
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val matricule: String,
    val firstName: String,
    val lastName: String,
    val gender: String,
    val birthDate: String,
    val classId: String,
    val className: String,
    val levelName: String,
    val schoolYear: String,
    val parentId: String,
    val tuitionTotalGnf: Long,
    val amountPaidGnf: Long,
    val enrollmentStatus: String,
    val syncStatus: String = "SYNCHRONISE"
) {
    val fullName: String get() = "$firstName $lastName"
    val remainingBalanceGnf: Long get() = (tuitionTotalGnf - amountPaidGnf).coerceAtLeast(0L)
}

@Entity(tableName = "grade_reports")
data class GradeReportEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val term: String,
    val schoolYear: String,
    val average: Double,
    val rank: Int,
    val classSize: Int,
    val mention: String,
    val subjectsSummary: String,
    val isPublished: Boolean = true,
    val publishedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payment_transactions")
data class PaymentTransactionEntity(
    @PrimaryKey val id: String,
    val reference: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val parentId: String,
    val feeType: String,
    val amountGnf: Long,
    val provider: String,
    val payerPhone: String,
    val receivingNumber: String,
    val environment: String,
    val status: String,
    val providerReceiptId: String = "",
    val signatureVerified: Boolean = false,
    val isOfflinePrepared: Boolean = false,
    val syncStatus: String = "SYNCHRONISE",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null
)

@Entity(tableName = "store_products")
data class StoreProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String,
    val priceGnf: Long,
    val stockQty: Int,
    val isAvailable: Boolean = true,
    val requiresAdminValidation: Boolean = false,
    val isDigitalDownload: Boolean = false,
    val iconKey: String = "book"
)

@Entity(tableName = "store_orders")
data class StoreOrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: String,
    val parentId: String,
    val studentId: String,
    val studentName: String,
    val itemsSummary: String,
    val totalGnf: Long,
    val paymentReference: String,
    val status: String,
    val requiresValidation: Boolean = false,
    val validatedBy: String = "",
    val downloadReady: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String,
    val authorName: String,
    val targetAudience: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val type: String,
    val isRead: Boolean = false,
    val relatedRef: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorId: String,
    val actorName: String,
    val actorRole: String,
    val action: String,
    val targetEntity: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_operations")
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val operationType: String,
    val title: String,
    val payloadJson: String,
    val status: String,
    val conflictReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_settings")
data class SchoolSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val schoolName: String = "GROUPE SCOLAIRE KERFALA PERSON CAMARA",
    val shortName: String = "KPC CONNECT",
    val motto: String = "Rigueur – Efficacité – Réussite",
    val address: String = "Quartier Khougnèwady, Boké, République de Guinée",
    val contactPhone: String = "+224 622 00 11 22",
    val contactEmail: String = "direction@kpc-boke.edu.gn",
    val activeSchoolYear: String = "2025-2026",
    val currency: String = "GNF",
    val logoUri: String = "",
    val receivingNumber: String = "611928352",
    val beneficiaryName: String = "Comptabilité du Groupe Scolaire Kerfala Person Camara",
    val merchantOperator: String = "Orange Money Guinée",
    val merchantVerificationStatus: String = "EN_VERIFICATION",
    val merchantAccountCode: String = "",
    val orangeMoneyEnabled: Boolean = true,
    val mtnMomoEnabled: Boolean = true,
    val otherMobileMoneyEnabled: Boolean = true,
    val cashDeskEnabled: Boolean = true,
    val paymentEnvironment: String = "TEST_DEMO",
    val transactionFeePercent: Double = 0.0,
    val receiptFooterNote: String = "Reçu officiel généré par KPC CONNECT – Tout paiement confirmé est vérifié électroniquement.",
    val productionGatewayUrl: String = "",
    val themePreference: String = "SYSTEM",
    val language: String = "Français",
    val notificationsEnabled: Boolean = true,
    val sessionTimeoutMinutes: Int = 30,
    val lastBackupAt: Long? = null,
    val demoDataLoaded: Boolean = true
)
