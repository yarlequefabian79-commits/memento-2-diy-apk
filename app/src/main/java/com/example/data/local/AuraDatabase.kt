package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AgendaCategory
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.data.model.ChatMessageEntity
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.data.model.RepeatRule
import kotlinx.coroutines.flow.Flow

class AuraTypeConverters {
    @TypeConverter
    fun fromAlertMode(value: AlertMode): String = value.name

    @TypeConverter
    fun toAlertMode(value: String): AlertMode =
        AlertMode.entries.firstOrNull { it.name == value } ?: AlertMode.NOTIFICATION

    @TypeConverter
    fun fromRepeatRule(value: RepeatRule): String = value.name

    @TypeConverter
    fun toRepeatRule(value: String): RepeatRule =
        RepeatRule.entries.firstOrNull { it.name == value } ?: RepeatRule.NONE

    @TypeConverter
    fun fromCategory(value: AgendaCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): AgendaCategory =
        AgendaCategory.entries.firstOrNull { it.name == value } ?: AgendaCategory.PERSONAL

    @TypeConverter
    fun fromChecklistMode(value: ChecklistMode): String = value.name

    @TypeConverter
    fun toChecklistMode(value: String): ChecklistMode =
        ChecklistMode.entries.firstOrNull { it.name == value } ?: ChecklistMode.CREATIVE
}

@Dao
interface AgendaDao {
    @Query("SELECT * FROM agenda_items ORDER BY triggerAtMillis ASC")
    fun observeAllItems(): Flow<List<AgendaItemEntity>>

    @Query("SELECT * FROM agenda_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): AgendaItemEntity?

    @Query("SELECT * FROM agenda_items WHERE isCompleted = 0 AND isAlarmActive = 1")
    suspend fun getActiveScheduledItems(): List<AgendaItemEntity>

    @Query("SELECT * FROM agenda_items ORDER BY triggerAtMillis ASC")
    suspend fun getAllItemsOnce(): List<AgendaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: AgendaItemEntity): Long

    @Update
    suspend fun updateItem(item: AgendaItemEntity)

    @Query("DELETE FROM agenda_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChecklistDao {
    @Query(
        "SELECT * FROM checklist_tasks " +
            "ORDER BY isCompleted ASC, " +
            "CASE WHEN dueAtMillis IS NULL THEN 1 ELSE 0 END ASC, " +
            "dueAtMillis ASC, isHighPriority DESC, createdAtMillis DESC"
    )
    fun observeAllTasks(): Flow<List<ChecklistTaskEntity>>

    @Query("SELECT * FROM checklist_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): ChecklistTaskEntity?

    @Query("SELECT * FROM checklist_tasks WHERE isCompleted = 0 AND dueAtMillis IS NOT NULL")
    suspend fun getPendingTasksWithDue(): List<ChecklistTaskEntity>

    @Query(
        "SELECT * FROM checklist_tasks " +
            "ORDER BY isCompleted ASC, " +
            "CASE WHEN dueAtMillis IS NULL THEN 1 ELSE 0 END ASC, " +
            "dueAtMillis ASC, isHighPriority DESC, createdAtMillis DESC"
    )
    suspend fun getAllTasksOnce(): List<ChecklistTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: ChecklistTaskEntity): Long

    @Update
    suspend fun updateTask(task: ChecklistTaskEntity)

    @Query("DELETE FROM checklist_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM checklist_tasks WHERE isCompleted = 1")
    suspend fun deleteCompletedTasks()

    @Query("DELETE FROM checklist_tasks WHERE isCompleted = 1 AND mode = :mode")
    suspend fun deleteCompletedTasksByMode(mode: ChecklistMode)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET suggestionApplied = 1 WHERE id = :messageId")
    suspend fun markSuggestionApplied(messageId: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Database(
    entities = [
        AgendaItemEntity::class,
        ChecklistTaskEntity::class,
        ChatMessageEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(AuraTypeConverters::class)
abstract class AuraDatabase : RoomDatabase() {
    abstract fun agendaDao(): AgendaDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: AuraDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `checklist_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `isHighPriority` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `checklist_tasks` ADD COLUMN `dueAtMillis` INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `checklist_tasks` ADD COLUMN `rescheduleCount` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `checklist_tasks` ADD COLUMN `mode` TEXT NOT NULL DEFAULT 'CREATIVE'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `agenda_items` ADD COLUMN `soundUri` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `agenda_items` ADD COLUMN `soundTitle` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AuraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuraDatabase::class.java,
                    "aura_agenda.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
