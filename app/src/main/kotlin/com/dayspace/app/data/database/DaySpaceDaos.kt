package com.dayspace.app.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isImportant DESC, updatedAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<TaskEntity>

    @Upsert
    suspend fun upsert(task: TaskEntity): Long

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface DailyJournalDao {
    @Query("SELECT * FROM daily_journals ORDER BY dateKey DESC, createdAt DESC")
    fun observeAll(): Flow<List<DailyJournalEntity>>

    @Query("SELECT * FROM daily_journals WHERE dateKey = :dateKey ORDER BY createdAt DESC")
    fun observeByDate(dateKey: String): Flow<List<DailyJournalEntity>>

    @Query("SELECT * FROM daily_journals WHERE dateKey = :dateKey ORDER BY createdAt DESC LIMIT 1")
    suspend fun getByDateOnce(dateKey: String): DailyJournalEntity?

    @Query("SELECT * FROM daily_journals ORDER BY dateKey DESC, createdAt DESC")
    suspend fun getAllOnce(): List<DailyJournalEntity>

    @Upsert
    suspend fun upsert(journal: DailyJournalEntity): Long

    @Delete
    suspend fun delete(journal: DailyJournalEntity)

    @Query("DELETE FROM daily_journals")
    suspend fun clearAll()
}

@Dao
interface FeedPostDao {
    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FeedPostEntity>>

    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<FeedPostEntity>

    @Upsert
    suspend fun upsert(post: FeedPostEntity): Long

    @Delete
    suspend fun delete(post: FeedPostEntity)

    @Query("DELETE FROM feed_posts")
    suspend fun clearAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY isStarred DESC, updatedAt DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<GoalEntity>

    @Upsert
    suspend fun upsert(goal: GoalEntity): Long

    @Delete
    suspend fun delete(goal: GoalEntity)

    @Query("DELETE FROM goals")
    suspend fun clearAll()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_records ORDER BY dateKey DESC")
    fun observeRecords(): Flow<List<HabitRecordEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_records")
    suspend fun getRecordsOnce(): List<HabitRecordEntity>

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Upsert
    suspend fun upsertRecord(record: HabitRecordEntity): Long

    @Query("DELETE FROM habit_records WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteRecord(habitId: Long, dateKey: String)

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY startMillis ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY startMillis ASC")
    suspend fun getAllOnce(): List<CalendarEventEntity>

    @Upsert
    suspend fun upsert(event: CalendarEventEntity): Long

    @Delete
    suspend fun delete(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events")
    suspend fun clearAll()
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collection_images ORDER BY createdAt DESC")
    fun observeImages(): Flow<List<CollectionImageEntity>>

    @Query("SELECT * FROM collections")
    suspend fun getCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collection_images")
    suspend fun getImagesOnce(): List<CollectionImageEntity>

    @Upsert
    suspend fun upsertCollection(collection: CollectionEntity): Long

    @Delete
    suspend fun deleteCollection(collection: CollectionEntity)

    @Upsert
    suspend fun upsertImage(image: CollectionImageEntity): Long

    @Delete
    suspend fun deleteImage(image: CollectionImageEntity)

    @Query("DELETE FROM collections")
    suspend fun clearAllCollections()

    @Query("DELETE FROM collection_images")
    suspend fun clearAllImages()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isStarred DESC, updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashed(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllOnce(): List<NoteEntity>

    @Upsert
    suspend fun upsert(note: NoteEntity): Long

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Upsert
    suspend fun upsert(expense: ExpenseEntity): Long

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Upsert
    suspend fun upsert(settings: AppSettingsEntity)
}
