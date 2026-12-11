package com.dayspace.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        DailyJournalEntity::class,
        FeedPostEntity::class,
        GoalEntity::class,
        HabitEntity::class,
        HabitRecordEntity::class,
        CalendarEventEntity::class,
        CollectionEntity::class,
        CollectionImageEntity::class,
        NoteEntity::class,
        ExpenseEntity::class,
        AppSettingsEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class DaySpaceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun dailyJournalDao(): DailyJournalDao
    abstract fun feedPostDao(): FeedPostDao
    abstract fun goalDao(): GoalDao
    abstract fun habitDao(): HabitDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun collectionDao(): CollectionDao
    abstract fun noteDao(): NoteDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: DaySpaceDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `feed_posts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `imagePaths` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feed_posts_createdAt` ON `feed_posts` (`createdAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_journals_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `completedSummary` TEXT NOT NULL,
                        `achievements` TEXT NOT NULL,
                        `unfinishedSummary` TEXT NOT NULL,
                        `difficulties` TEXT NOT NULL,
                        `lessonsLearned` TEXT NOT NULL,
                        `tomorrowGoal1` TEXT NOT NULL,
                        `tomorrowGoal2` TEXT NOT NULL,
                        `tomorrowGoal3` TEXT NOT NULL,
                        `freeNotes` TEXT NOT NULL,
                        `attachedImagePaths` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `daily_journals_new` (
                        `id`, `dateKey`, `completedSummary`, `achievements`, `unfinishedSummary`,
                        `difficulties`, `lessonsLearned`, `tomorrowGoal1`, `tomorrowGoal2`, `tomorrowGoal3`,
                        `freeNotes`, `attachedImagePaths`, `rating`, `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `dateKey`, `completedSummary`, `achievements`, `unfinishedSummary`,
                        `difficulties`, `lessonsLearned`, `tomorrowGoal1`, `tomorrowGoal2`, `tomorrowGoal3`,
                        `freeNotes`, `attachedImagePaths`, `rating`, `updatedAt`, `updatedAt`
                    FROM `daily_journals`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `daily_journals`")
                db.execSQL("ALTER TABLE `daily_journals_new` RENAME TO `daily_journals`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_journals_dateKey` ON `daily_journals` (`dateKey`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `goals` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `calendar_events` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `calendar_events` SET `createdAt` = `startMillis` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `notes` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `notes` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `expenses` SET `createdAt` = `dateMillis` WHERE `createdAt` = 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `collection_images` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reviewRating` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reviewComment` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `focusMinutes` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feed_posts` ADD COLUMN `spaceId` INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): DaySpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaySpaceDatabase::class.java,
                    "dayspace.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
