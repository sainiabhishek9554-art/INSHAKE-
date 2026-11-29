package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AssistantConfigEntity
import com.example.data.model.CommandHistoryEntity
import com.example.data.model.PromptCacheEntity
import com.example.data.model.SessionDataEntity
import com.example.data.model.SystemConfigCacheEntity
import com.example.data.model.UserPreferencesEntity
import com.example.data.model.ChatMessage
import com.example.data.model.DiagnosticLog
import com.example.data.model.LearnedVocabulary
import com.example.data.model.MemoryItem
import com.example.data.model.PersonalScheduleItem
import com.example.data.model.ProjectEntity
import com.example.data.model.ProjectMemoryEntity
import com.example.data.model.ReminderAlarmItem
import com.example.data.model.SavedCoderProjectEntity
import com.example.data.model.SocialAuditLogEntity
import com.example.data.model.TraveledPathRecord
import com.example.data.model.WorkspaceFileEntity

/**
 * Main Room Database providing a thread-safe central access point for all entity DAOs
 * with type conversion support and migration configuration.
 */
@Database(
    entities = [
        ChatMessage::class,
        MemoryItem::class,
        LearnedVocabulary::class,
        TraveledPathRecord::class,
        PersonalScheduleItem::class,
        DiagnosticLog::class,
        ReminderAlarmItem::class,
        ProjectEntity::class,
        WorkspaceFileEntity::class,
        SavedCoderProjectEntity::class,
        ProjectMemoryEntity::class,
        AssistantConfigEntity::class,
        PromptCacheEntity::class,
        SystemConfigCacheEntity::class,
        UserPreferencesEntity::class,
        CommandHistoryEntity::class,
        SessionDataEntity::class,
        SocialAuditLogEntity::class,
        com.example.data.model.MaxCallLogEntity::class,
        com.example.data.model.MaxActionAuditLogEntity::class,
        com.example.data.model.AiCouncilProposal::class
    ],
    version = 19,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun traveledPathDao(): TraveledPathDao
    abstract fun personalScheduleDao(): PersonalScheduleDao
    abstract fun diagnosticLogDao(): DiagnosticLogDao
    abstract fun reminderAlarmDao(): ReminderAlarmDao
    abstract fun projectDao(): ProjectDao
    abstract fun workspaceFileDao(): WorkspaceFileDao
    abstract fun savedCoderProjectDao(): SavedCoderProjectDao
    abstract fun projectMemoryDao(): ProjectMemoryDao
    abstract fun assistantConfigDao(): AssistantConfigDao
    abstract fun promptCacheDao(): PromptCacheDao
    abstract fun systemConfigCacheDao(): SystemConfigCacheDao
    abstract fun userPreferencesDao(): UserPreferencesDao
    abstract fun commandHistoryDao(): CommandHistoryDao
    abstract fun sessionDataDao(): SessionDataDao
    abstract fun socialAuditLogDao(): SocialAuditLogDao
    abstract fun maxCallLogDao(): MaxCallLogDao
    abstract fun maxActionAuditDao(): MaxActionAuditDao
    abstract fun aiCouncilDao(): AiCouncilDao

    companion object {
        private const val DATABASE_NAME = "inshake_ai_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun safeMigrateTo18(db: SupportSQLiteDatabase) {
            try {
                db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `explainabilityReason` TEXT DEFAULT NULL")
            } catch (_: Throwable) {}
            try {
                db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `userFeedback` INTEGER NOT NULL DEFAULT 0")
            } catch (_: Throwable) {}
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `max_call_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `callerName` TEXT NOT NULL,
                        `phoneNumber` TEXT NOT NULL,
                        `callType` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `smartSmsSent` TEXT,
                        `summaryOutcome` TEXT NOT NULL,
                        `audioTranscription` TEXT
                    )
                """.trimIndent())
            } catch (_: Throwable) {}
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `max_action_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `toolName` TEXT NOT NULL,
                        `argumentsJson` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `resultOutput` TEXT NOT NULL,
                        `isSuccess` INTEGER NOT NULL,
                        `isConfirmed` INTEGER NOT NULL,
                        `riskLevel` TEXT NOT NULL,
                        `isTainted` INTEGER NOT NULL,
                        `isUndone` INTEGER NOT NULL,
                        `undoActionTag` TEXT,
                        `explainabilityReason` TEXT NOT NULL DEFAULT 'Executed based on direct user voice command.'
                    )
                """.trimIndent())
            } catch (_: Throwable) {}
            try {
                db.execSQL("ALTER TABLE `max_action_audit_logs` ADD COLUMN `explainabilityReason` TEXT NOT NULL DEFAULT 'Executed based on direct user voice command.'")
            } catch (_: Throwable) {}
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                safeMigrateTo18(db)
            }
        }

        val MIGRATION_16_18 = object : Migration(16, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                safeMigrateTo18(db)
            }
        }

        val MIGRATION_15_18 = object : Migration(15, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                safeMigrateTo18(db)
            }
        }

        val MIGRATION_1_18 = object : Migration(1, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                safeMigrateTo18(db)
            }
        }

        /**
         * Returns the singleton AppDatabase instance. Uses double-checked locking
         * and resilient error recovery to ensure the app never crashes during database open.
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                try {
                    buildDatabase(context).also { INSTANCE = it }
                } catch (e: Throwable) {
                    android.util.Log.e("AppDatabase", "Database initialization encountered critical error. Recreating database safely.", e)
                    try {
                        context.applicationContext.deleteDatabase(DATABASE_NAME)
                    } catch (_: Throwable) {}
                    buildDatabase(context).also { INSTANCE = it }
                }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            val db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
            .addMigrations(MIGRATION_17_18, MIGRATION_16_18, MIGRATION_15_18, MIGRATION_1_18)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

            // Eagerly verify schema to catch any mismatch immediately and trigger safe recovery
            try {
                db.openHelper.writableDatabase
            } catch (t: Throwable) {
                android.util.Log.w("AppDatabase", "Schema mismatch on writableDatabase open. Resetting database cleanly.", t)
                try { db.close() } catch (_: Throwable) {}
                context.applicationContext.deleteDatabase(DATABASE_NAME)
                return Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build().apply {
                    openHelper.writableDatabase
                }
            }
            return db
        }
    }
}
