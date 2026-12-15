package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KpcDao {
    // --- Users ---
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR phone = :identifier LIMIT 1")
    suspend fun findUserByIdentifier(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)

    // --- School Years ---
    @Query("SELECT * FROM school_years ORDER BY label DESC")
    fun observeSchoolYears(): Flow<List<SchoolYearEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolYear(year: SchoolYearEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolYears(years: List<SchoolYearEntity>)

    // --- Classrooms ---
    @Query("SELECT * FROM classrooms ORDER BY level, name")
    fun observeClassrooms(): Flow<List<ClassroomEntity>>

    @Query("SELECT * FROM classrooms WHERE id = :classId LIMIT 1")
    suspend fun findClassroomById(classId: String): ClassroomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassroom(classroom: ClassroomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassrooms(classrooms: List<ClassroomEntity>)

    // --- Staff ---
    @Query("SELECT * FROM staff_members ORDER BY fullName")
    fun observeStaffMembers(): Flow<List<StaffMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffMember(staff: StaffMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffMembers(staff: List<StaffMemberEntity>)

    // --- Students ---
    @Query("SELECT * FROM students ORDER BY lastName, firstName")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE parentId = :parentId ORDER BY lastName, firstName")
    fun observeStudentsForParent(parentId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
    suspend fun findStudentById(studentId: String): StudentEntity?

    @Query("SELECT * FROM students WHERE matricule = :matricule LIMIT 1")
    suspend fun findStudentByMatricule(matricule: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Query("UPDATE students SET amountPaidGnf = amountPaidGnf + :deltaGnf WHERE id = :studentId")
    suspend fun incrementStudentPaidAmount(studentId: String, deltaGnf: Long)

    // --- Grade Reports ---
    @Query("SELECT * FROM grade_reports ORDER BY publishedAt DESC")
    fun observeAllGradeReports(): Flow<List<GradeReportEntity>>

    @Query(
        "SELECT g.* FROM grade_reports g INNER JOIN students s ON g.studentId = s.id " +
            "WHERE s.parentId = :parentId AND g.isPublished = 1 ORDER BY g.publishedAt DESC"
    )
    fun observePublishedReportsForParent(parentId: String): Flow<List<GradeReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGradeReport(report: GradeReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGradeReports(reports: List<GradeReportEntity>)

    // --- Payments ---
    @Query("SELECT * FROM payment_transactions ORDER BY createdAt DESC")
    fun observeAllTransactions(): Flow<List<PaymentTransactionEntity>>

    @Query("SELECT * FROM payment_transactions WHERE parentId = :parentId ORDER BY createdAt DESC")
    fun observeTransactionsForParent(parentId: String): Flow<List<PaymentTransactionEntity>>

    @Query(
        "SELECT * FROM payment_transactions WHERE studentId = :studentId AND amountGnf = :amountGnf " +
            "AND feeType = :feeType AND status IN ('EN_ATTENTE', 'CONFIRME') AND createdAt >= :sinceTimestamp LIMIT 1"
    )
    suspend fun findRecentDuplicateTransaction(
        studentId: String,
        amountGnf: Long,
        feeType: String,
        sinceTimestamp: Long
    ): PaymentTransactionEntity?

    @Query("SELECT * FROM payment_transactions WHERE id = :txId LIMIT 1")
    suspend fun findTransactionById(txId: String): PaymentTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: PaymentTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(txs: List<PaymentTransactionEntity>)

    @Transaction
    suspend fun confirmTransactionAndCreditStudent(
        tx: PaymentTransactionEntity,
        creditTuition: Boolean,
        notification: NotificationEntity?,
        auditLog: AuditLogEntity
    ) {
        upsertTransaction(tx)
        if (creditTuition) {
            incrementStudentPaidAmount(tx.studentId, tx.amountGnf)
        }
        if (notification != null) {
            insertNotification(notification)
        }
        insertAuditLog(auditLog)
    }

    // --- Store ---
    @Query("SELECT * FROM store_products ORDER BY category, name")
    fun observeStoreProducts(): Flow<List<StoreProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoreProduct(product: StoreProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoreProducts(products: List<StoreProductEntity>)

    @Query("UPDATE store_products SET stockQty = MAX(0, stockQty - :qty) WHERE id = :productId AND stockQty >= 0")
    suspend fun decrementProductStock(productId: String, qty: Int)

    @Query("SELECT * FROM store_orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<StoreOrderEntity>>

    @Query("SELECT * FROM store_orders WHERE parentId = :parentId ORDER BY createdAt DESC")
    fun observeOrdersForParent(parentId: String): Flow<List<StoreOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: StoreOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<StoreOrderEntity>)

    // --- Announcements & Notifications ---
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncement(announcement: AnnouncementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(announcements: List<AnnouncementEntity>)

    @Query("SELECT * FROM notifications WHERE userId = :userId OR userId = 'ALL' ORDER BY createdAt DESC")
    fun observeNotificationsForUser(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId OR userId = 'ALL'")
    suspend fun markAllNotificationsRead(userId: String)

    // --- Audit Logs ---
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    // --- Sync Queue ---
    @Query("SELECT * FROM sync_operations ORDER BY createdAt DESC")
    fun observeSyncOperations(): Flow<List<SyncOperationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncOperation(op: SyncOperationEntity)

    @Query("DELETE FROM sync_operations WHERE id = :id")
    suspend fun deleteSyncOperation(id: String)

    // --- Settings ---
    @Query("SELECT * FROM school_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<SchoolSettingsEntity?>

    @Query("SELECT * FROM school_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): SchoolSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SchoolSettingsEntity)

    // --- Snapshot Reads for Backup / Export ---
    @Query("SELECT * FROM users")
    suspend fun getAllUsersOnce(): List<UserEntity>

    @Query("SELECT * FROM school_years")
    suspend fun getAllSchoolYearsOnce(): List<SchoolYearEntity>

    @Query("SELECT * FROM classrooms")
    suspend fun getAllClassroomsOnce(): List<ClassroomEntity>

    @Query("SELECT * FROM staff_members")
    suspend fun getAllStaffOnce(): List<StaffMemberEntity>

    @Query("SELECT * FROM students")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Query("SELECT * FROM grade_reports")
    suspend fun getAllGradeReportsOnce(): List<GradeReportEntity>

    @Query("SELECT * FROM payment_transactions")
    suspend fun getAllTransactionsOnce(): List<PaymentTransactionEntity>

    @Query("SELECT * FROM store_products")
    suspend fun getAllProductsOnce(): List<StoreProductEntity>

    @Query("SELECT * FROM store_orders")
    suspend fun getAllOrdersOnce(): List<StoreOrderEntity>

    @Query("SELECT * FROM announcements")
    suspend fun getAllAnnouncementsOnce(): List<AnnouncementEntity>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogsOnce(): List<AuditLogEntity>

    @Query("DELETE FROM users WHERE isDemoAccount = 1")
    suspend fun clearDemoUsers()

    @Query("DELETE FROM payment_transactions WHERE environment = 'TEST_DEMO'")
    suspend fun clearDemoTransactions()
}
