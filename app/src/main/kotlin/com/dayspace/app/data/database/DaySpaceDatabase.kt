package com.dayspace.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        DailyJournalEntity::class,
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
    version = 1,
    exportSchema = false
)
abstract class DaySpaceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun dailyJournalDao(): DailyJournalDao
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

        fun getInstance(context: Context): DaySpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaySpaceDatabase::class.java,
                    "dayspace.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
