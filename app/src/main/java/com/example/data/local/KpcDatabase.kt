package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        SchoolYearEntity::class,
        ClassroomEntity::class,
        StaffMemberEntity::class,
        StudentEntity::class,
        GradeReportEntity::class,
        PaymentTransactionEntity::class,
        StoreProductEntity::class,
        StoreOrderEntity::class,
        AnnouncementEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        SyncOperationEntity::class,
        SchoolSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KpcDatabase : RoomDatabase() {
    abstract fun kpcDao(): KpcDao

    companion object {
        @Volatile
        private var INSTANCE: KpcDatabase? = null

        fun getInstance(context: Context): KpcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KpcDatabase::class.java,
                    "kpc_connect_boke.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
