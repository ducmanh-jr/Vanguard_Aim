package com.dayspace.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dayspace.app.data.repository.DaySpaceRepository
import com.dayspace.app.data.storage.LocalImageStorage
import java.io.File
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.DaySpaceDatabase
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.TaskStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaySpaceDatabaseCrudTest {
    private lateinit var db: DaySpaceDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DaySpaceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun taskCrud_insertUpdateDelete_worksAccurately() = runBlocking {
        val id = db.taskDao().upsert(TaskEntity(title = "Task 1"))
        val inserted = db.taskDao().getAllOnce().first { it.id == id }
        assertEquals("Task 1", inserted.title)

        db.taskDao().upsert(inserted.copy(title = "Task 1 Updated", status = TaskStatus.DONE.name))
        val updated = db.taskDao().getAllOnce().first { it.id == id }
        assertEquals("Task 1 Updated", updated.title)
        assertEquals(TaskStatus.DONE.name, updated.status)

        db.taskDao().delete(updated)
        assertTrue(db.taskDao().getAllOnce().none { it.id == id })
    }

    @Test
    fun habitUpsert_preservesHabitRecordsWithoutCascadeDelete() = runBlocking {
        val habitId = db.habitDao().upsertHabit(HabitEntity(title = "Drink Water"))
        db.habitDao().upsertRecord(HabitRecordEntity(habitId = habitId, dateKey = "2026-12-01"))

        val existingHabit = db.habitDao().getHabitsOnce().first { it.id == habitId }
        db.habitDao().upsertHabit(existingHabit.copy(title = "Drink 2L Water"))

        val records = db.habitDao().getRecordsOnce().filter { it.habitId == habitId }
        assertEquals(1, records.size)
        assertEquals("2026-12-01", records.first().dateKey)
    }

    @Test
    fun collectionUpsert_preservesImagesWithoutNullingCollectionId() = runBlocking {
        val colId = db.collectionDao().upsertCollection(CollectionEntity(name = "Travel"))
        db.collectionDao().upsertImage(CollectionImageEntity(collectionId = colId, localFilePath = "/tmp/a.jpg", title = "Beach"))

        val existingCol = db.collectionDao().getCollectionsOnce().first { it.id == colId }
        db.collectionDao().upsertCollection(existingCol.copy(name = "Summer Travel"))

        val images = db.collectionDao().getImagesOnce()
        assertEquals(1, images.size)
        assertEquals(colId, images.first().collectionId)
    }

    @Test
    fun journalGoalsEventsNotesExpenses_crudWorks() = runBlocking {
        db.dailyJournalDao().upsert(DailyJournalEntity(dateKey = "2026-12-01", completedSummary = "Done A"))
        val j = db.dailyJournalDao().getByDateOnce("2026-12-01")!!
        db.dailyJournalDao().upsert(j.copy(completedSummary = "Done B"))
        assertEquals("Done B", db.dailyJournalDao().getByDateOnce("2026-12-01")?.completedSummary)
        db.dailyJournalDao().delete(j)
        assertEquals(0, db.dailyJournalDao().getAllOnce().size)

        val gId = db.goalDao().upsert(GoalEntity(title = "Goal A", progressPercent = 20))
        val g = db.goalDao().getAllOnce().first { it.id == gId }
        db.goalDao().upsert(g.copy(progressPercent = 80))
        assertEquals(80, db.goalDao().getAllOnce().first { it.id == gId }.progressPercent)
        db.goalDao().delete(g)
        assertTrue(db.goalDao().getAllOnce().isEmpty())

        val eId = db.calendarEventDao().upsert(CalendarEventEntity(title = "Meeting", startMillis = 1000L, endMillis = 2000L))
        val ev = db.calendarEventDao().getAllOnce().first { it.id == eId }
        db.calendarEventDao().upsert(ev.copy(title = "Updated Meeting"))
        assertEquals("Updated Meeting", db.calendarEventDao().getAllOnce().first { it.id == eId }.title)
        db.calendarEventDao().delete(ev)
        assertTrue(db.calendarEventDao().getAllOnce().isEmpty())

        val nId = db.noteDao().upsert(NoteEntity(title = "Note 1"))
        val n = db.noteDao().getAllOnce().first { it.id == nId }
        db.noteDao().upsert(n.copy(isTrashed = true))
        assertTrue(db.noteDao().getAllOnce().first { it.id == nId }.isTrashed)
        db.noteDao().delete(n)
        assertTrue(db.noteDao().getAllOnce().isEmpty())

        val expId = db.expenseDao().upsert(ExpenseEntity(title = "Coffee", amount = 35000.0))
        val exp = db.expenseDao().getAllOnce().first { it.id == expId }
        db.expenseDao().upsert(exp.copy(amount = 40000.0))
        assertEquals(40000.0, db.expenseDao().getAllOnce().first { it.id == expId }.amount, 0.01)
        db.expenseDao().delete(exp)
        assertTrue(db.expenseDao().getAllOnce().isEmpty())
    }

    @Test
    fun avatarUpdateAndClear_deletesOldAvatarAndOrphanFiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DaySpaceRepository(context)
        repo.clearAllPersonalData()

        // Create two test bitmap files in cache
        val tmp1 = File(context.cacheDir, "test_avatar_1.jpg")
        val tmp2 = File(context.cacheDir, "test_avatar_2.jpg")
        val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        tmp1.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        tmp2.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bmp.recycle()

        val path1 = repo.updateAvatarFromUri(Uri.fromFile(tmp1))!!
        assertTrue("First avatar file must exist", File(path1).exists())

        val path2 = repo.updateAvatarFromUri(Uri.fromFile(tmp2))!!
        assertTrue("Second avatar file must exist", File(path2).exists())
        assertTrue("Old avatar file must be deleted when replaced", !File(path1).exists())

        // Create an orphan file in dayspace_images and verify cleanupOrphanedStorage deletes it
        val storage = LocalImageStorage(context)
        val orphan = File(storage.imagesDir, "orphan_junk.jpg").apply { writeText("junk") }
        val deletedCount = repo.cleanupOrphanedStorage()
        assertTrue("At least 1 orphan file should be deleted", deletedCount >= 1)
        assertTrue("Orphan file must be deleted", !orphan.exists())
        assertTrue("Active avatar must remain", File(path2).exists())

        // Clear avatar and verify file is deleted
        repo.clearAvatar()
        assertTrue("Cleared avatar file must be deleted", !File(path2).exists())
        assertEquals("", repo.getSettingsOnce().avatarPath)

        tmp1.delete()
        tmp2.delete()
        repo.clearAllPersonalData()
    }

    @Test
    fun migration2To3_backfillsCreatedAtFromExistingTimestamps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE `calendar_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `startMillis` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val sdb = helper.writableDatabase
            sdb.execSQL("INSERT INTO `goals` (`id`, `title`, `updatedAt`) VALUES (1, 'Legacy Goal', 111000)")
            sdb.execSQL("INSERT INTO `calendar_events` (`id`, `title`, `startMillis`) VALUES (2, 'Legacy Event', 222000)")
            sdb.execSQL("INSERT INTO `notes` (`id`, `title`, `updatedAt`) VALUES (3, 'Legacy Note', 333000)")
            sdb.execSQL("INSERT INTO `expenses` (`id`, `title`, `dateMillis`) VALUES (4, 'Legacy Expense', 444000)")

            DaySpaceDatabase.MIGRATION_2_3.migrate(sdb)

            sdb.query("SELECT `createdAt` FROM `goals` WHERE `id` = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(111_000L, c.getLong(0))
            }
            sdb.query("SELECT `createdAt` FROM `calendar_events` WHERE `id` = 2").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(222_000L, c.getLong(0))
            }
            sdb.query("SELECT `createdAt` FROM `notes` WHERE `id` = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(333_000L, c.getLong(0))
            }
            sdb.query("SELECT `createdAt` FROM `expenses` WHERE `id` = 4").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(444_000L, c.getLong(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
