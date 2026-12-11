package com.dayspace.app.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.DaySpaceDatabase
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.storage.LocalImageStorage
import com.dayspace.app.domain.model.DailyExpirationHelper
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.Home3SamplePosts
import com.dayspace.app.domain.model.MotivationalQuotes
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.buildMarkdownVaultEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class DaySpaceRepository(private val context: Context) {
    private val db = DaySpaceDatabase.getInstance(context)
    private val imageStorage = LocalImageStorage(context)
    private val journalMutex = Mutex()

    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val journals: Flow<List<DailyJournalEntity>> = db.dailyJournalDao().observeAll()
    val feedPosts: Flow<List<FeedPostEntity>> = db.feedPostDao().observeAll()
    val goals: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val habits: Flow<List<HabitEntity>> = db.habitDao().observeHabits()
    val habitRecords: Flow<List<HabitRecordEntity>> = db.habitDao().observeRecords()
    val calendarEvents: Flow<List<CalendarEventEntity>> = db.calendarEventDao().observeAll()
    val collections: Flow<List<CollectionEntity>> = db.collectionDao().observeCollections()
    val collectionImages: Flow<List<CollectionImageEntity>> = db.collectionDao().observeImages()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeActive()
    val trashedNotes: Flow<List<NoteEntity>> = db.noteDao().observeTrashed()
    val expenses: Flow<List<ExpenseEntity>> = db.expenseDao().observeAll()
    val settings: Flow<AppSettingsEntity> = db.appSettingsDao().observeSettings().map {
        it ?: AppSettingsEntity()
    }

    fun observeJournalByDate(dateKey: String): Flow<List<DailyJournalEntity>> =
        db.dailyJournalDao().observeByDate(dateKey)

    suspend fun getSettingsOnce(): AppSettingsEntity {
        return db.appSettingsDao().getSettingsOnce() ?: AppSettingsEntity().also {
            db.appSettingsDao().upsert(it)
        }
    }

    suspend fun updateSettings(settings: AppSettingsEntity) {
        db.appSettingsDao().upsert(settings)
    }

    // Tasks
    suspend fun seedHomeSpacesIfNeeded() = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("dayspace_ui_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("home_spaces_seeded_v1", false)) return@withContext

        val existing = db.feedPostDao().getAllOnce()
        val now = System.currentTimeMillis()
        if (existing.none { it.spaceId == 2 }) {
            // Seed 30 motivational / Warren Buffett quotes in chronological order
            MotivationalQuotes.quotes.forEachIndexed { idx, quote ->
                val ts = now - (MotivationalQuotes.quotes.size - idx) * 60_000L
                db.feedPostDao().upsert(
                    FeedPostEntity(
                        content = "“${quote.text}”\n\n— ${quote.author}",
                        spaceId = 2,
                        createdAt = ts,
                        updatedAt = ts
                    )
                )
            }
        }
        if (existing.none { it.spaceId == 3 }) {
            db.feedPostDao().upsert(
                FeedPostEntity(
                    content = Home3SamplePosts.sampleMarkdownPost,
                    spaceId = 3,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        prefs.edit().putBoolean("home_spaces_seeded_v1", true).apply()
    }

    suspend fun completeExpiredDailyItems(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ) = withContext(Dispatchers.IO) {
        val dayStartMillis = DailyExpirationHelper.logicalDayStartMillis(nowMillis, zoneId)
        val tasks = db.taskDao().getAllOnce()
        for (task in tasks) {
            if (DailyExpirationHelper.isExpiredSingleDayTask(task, dayStartMillis, zoneId)) {
                db.taskDao().upsert(task.copy(status = TaskStatus.DONE.name, updatedAt = nowMillis))
            }
        }
        val goals = db.goalDao().getAllOnce()
        for (goal in goals) {
            if (DailyExpirationHelper.isExpiredSingleDayGoal(goal, dayStartMillis, zoneId)) {
                db.goalDao().upsert(
                    goal.copy(
                        status = TaskStatus.DONE.name,
                        progressPercent = 100,
                        updatedAt = nowMillis
                    )
                )
            }
        }
    }

    suspend fun upsertTask(task: TaskEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (task.id == 0L) {
            task.copy(createdAt = if (task.createdAt > 0L) task.createdAt else now, updatedAt = now)
        } else {
            task.copy(updatedAt = now)
        }
        return db.taskDao().upsert(target)
    }
    suspend fun deleteTask(task: TaskEntity) = db.taskDao().delete(task)

    suspend fun addTaskFocusMinutes(taskId: Long, addedMinutes: Int) {
        if (addedMinutes <= 0) return
        val existing = db.taskDao().getAllOnce().find { it.id == taskId } ?: return
        upsertTask(existing.copy(focusMinutes = existing.focusMinutes + addedMinutes))
    }

    // Journals
    suspend fun upsertJournal(journal: DailyJournalEntity): Long = journalMutex.withLock {
        val now = System.currentTimeMillis()
        val target = if (journal.id == 0L) {
            journal.copy(createdAt = if (journal.createdAt > 0L) journal.createdAt else now, updatedAt = now)
        } else {
            journal.copy(updatedAt = now)
        }
        db.dailyJournalDao().upsert(target)
    }

    suspend fun deleteJournal(journal: DailyJournalEntity) {
        db.dailyJournalDao().delete(journal)
        cleanupOrphanedStorage()
    }

    suspend fun getJournalByDateOnce(dateKey: String): DailyJournalEntity? =
        db.dailyJournalDao().getByDateOnce(dateKey)

    // Feed Posts
    suspend fun upsertFeedPost(post: FeedPostEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (post.id == 0L) {
            post.copy(createdAt = if (post.createdAt > 0L) post.createdAt else now, updatedAt = now)
        } else {
            post.copy(updatedAt = now)
        }
        return db.feedPostDao().upsert(target)
    }

    suspend fun deleteFeedPost(post: FeedPostEntity) {
        db.feedPostDao().delete(post)
        cleanupOrphanedStorage()
    }

    // Goals
    suspend fun upsertGoal(goal: GoalEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (goal.id == 0L) {
            goal.copy(createdAt = if (goal.createdAt > 0L) goal.createdAt else now, updatedAt = now)
        } else {
            goal.copy(updatedAt = now)
        }
        return db.goalDao().upsert(target)
    }
    suspend fun deleteGoal(goal: GoalEntity) = db.goalDao().delete(goal)

    // Habits
    suspend fun upsertHabit(habit: HabitEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (habit.id == 0L) {
            habit.copy(createdAt = if (habit.createdAt > 0L) habit.createdAt else now)
        } else {
            habit
        }
        return db.habitDao().upsertHabit(target)
    }
    suspend fun deleteHabit(habit: HabitEntity) = db.habitDao().deleteHabit(habit)
    suspend fun toggleHabitRecord(habitId: Long, dateKey: String, isCurrentlyDone: Boolean) {
        if (isCurrentlyDone) {
            db.habitDao().deleteRecord(habitId, dateKey)
        } else {
            db.habitDao().upsertRecord(HabitRecordEntity(habitId = habitId, dateKey = dateKey))
        }
    }

    // Calendar
    suspend fun upsertEvent(event: CalendarEventEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (event.id == 0L) {
            event.copy(createdAt = if (event.createdAt > 0L) event.createdAt else now)
        } else {
            event
        }
        return db.calendarEventDao().upsert(target)
    }
    suspend fun deleteEvent(event: CalendarEventEntity) = db.calendarEventDao().delete(event)

    // Collections & Images
    suspend fun upsertCollection(collection: CollectionEntity): Long = db.collectionDao().upsertCollection(collection)
    suspend fun deleteCollection(collection: CollectionEntity) {
        val allImages = db.collectionDao().getImagesOnce()
        allImages.forEach { img ->
            val extras = img.extraCollectionIds
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
            val allBoards = buildSet {
                img.collectionId?.let { add(it) }
                addAll(extras)
            }
            if (collection.id in allBoards) {
                val remaining = (allBoards - collection.id).sorted()
                if (remaining.isEmpty()) {
                    db.collectionDao().deleteImage(img)
                    imageStorage.deleteFile(img.localFilePath)
                } else {
                    db.collectionDao().upsertImage(
                        img.copy(
                            collectionId = remaining.firstOrNull(),
                            extraCollectionIds = if (remaining.size > 1) remaining.drop(1).joinToString(",") else ""
                        )
                    )
                }
            }
        }
        db.collectionDao().deleteCollection(collection)
    }

    suspend fun importCollectionImage(
        uri: Uri,
        title: String,
        description: String,
        tags: String,
        collectionId: Long?,
        overrideCreatedAt: Long? = null,
        cropSpec: ImageCropSpec? = null
    ): Long? {
        val saved = imageStorage.importFromUri(uri, cropSpec) ?: return null
        return db.collectionDao().upsertImage(
            CollectionImageEntity(
                collectionId = collectionId,
                localFilePath = saved.absolutePath,
                title = title,
                description = description,
                tags = tags,
                aspectRatio = saved.aspectRatio,
                createdAt = overrideCreatedAt ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun importRawImagePath(uri: Uri, cropSpec: ImageCropSpec? = null): String? =
        imageStorage.importFromUri(uri, cropSpec)?.absolutePath

    suspend fun cropExistingRawImage(path: String, cropSpec: ImageCropSpec): String? =
        imageStorage.cropSavedFile(path, cropSpec)?.absolutePath

    data class SubfolderEntry(val docId: String, val name: String)
    data class FolderInspectionResult(
        val treeUri: Uri,
        val rootName: String,
        val subfolders: List<SubfolderEntry>
    )

    suspend fun inspectFolderSubfolders(treeUri: Uri): FolderInspectionResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = resolveFolderDisplayName(treeUri, treeDocId)

        val subfolders = mutableListOf<SubfolderEntry>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1).orEmpty().trim()
                val mime = cursor.getString(2).orEmpty()
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR && name.isNotBlank()) {
                    subfolders.add(SubfolderEntry(docId, name))
                }
            }
        }
        FolderInspectionResult(
            treeUri = treeUri,
            rootName = rootName,
            subfolders = subfolders.sortedBy { it.name.lowercase() }
        )
    }

    suspend fun importSelectedSubfolders(
        treeUri: Uri,
        subfolders: List<SubfolderEntry>
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var boardsCreated = 0
        var totalImported = 0
        subfolders.forEach { folder ->
            val imageUris = collectImageUrisFromDocTree(treeUri, folder.docId)
            if (imageUris.isNotEmpty()) {
                val existingBoard = db.collectionDao().getCollectionsOnce()
                    .find { it.name.equals(folder.name, ignoreCase = true) }
                val boardId = existingBoard?.id ?: upsertCollection(CollectionEntity(name = folder.name))
                val importedResults = imageUris.mapNotNull { imgUri ->
                    imageStorage.importFromUri(imgUri)
                }.sortedBy { it.capturedAtMillis }

                val batchNow = System.currentTimeMillis()
                val total = importedResults.size
                importedResults.forEachIndexed { index, saved ->
                    val batchTimestamp = batchNow - (total - 1 - index).toLong()
                    db.collectionDao().upsertImage(
                        CollectionImageEntity(
                            collectionId = boardId,
                            localFilePath = saved.absolutePath,
                            title = "",
                            description = "",
                            tags = "",
                            aspectRatio = saved.aspectRatio,
                            createdAt = batchTimestamp
                        )
                    )
                }
                if (total > 0) {
                    boardsCreated++
                    totalImported += total
                }
            }
        }
        boardsCreated to totalImported
    }

    private fun resolveFolderDisplayName(treeUri: Uri, treeDocId: String): String {
        val resolver = context.contentResolver
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        var folderName = ""
        resolver.query(
            rootDocUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                folderName = cursor.getString(0).orEmpty().trim()
            }
        }
        if (folderName.isBlank()) {
            folderName = treeUri.lastPathSegment
                ?.substringAfterLast(':')
                ?.substringAfterLast('/')
                ?.ifBlank { "Thư mục ảnh" }
                ?: "Thư mục ảnh"
        }
        return folderName
    }

    private fun collectImageUrisFromDocTree(treeUri: Uri, startDocId: String): List<Uri> {
        val resolver = context.contentResolver
        val imageUris = mutableListOf<Uri>()
        val queue = ArrayDeque<String>()
        queue.add(startDocId)
        val visited = mutableSetOf<String>()

        while (queue.isNotEmpty()) {
            val currentDocId = queue.removeFirst()
            if (!visited.add(currentDocId)) continue
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
            resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1).orEmpty()
                    val mime = cursor.getString(2).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        queue.add(docId)
                    } else if (mime.startsWith("image/") || isImageExtension(name)) {
                        imageUris.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                    }
                }
            }
        }
        return imageUris
    }

    suspend fun importFolderAsBoard(treeUri: Uri): Pair<String, Int> = withContext(Dispatchers.IO) {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderName = resolveFolderDisplayName(treeUri, treeDocId)
        val imageUris = collectImageUrisFromDocTree(treeUri, treeDocId)

        if (imageUris.isEmpty()) {
            return@withContext folderName to 0
        }

        val existingBoard = db.collectionDao().getCollectionsOnce()
            .find { it.name.equals(folderName, ignoreCase = true) }
        val boardId = existingBoard?.id ?: upsertCollection(CollectionEntity(name = folderName))

        val importedResults = imageUris.mapNotNull { imgUri ->
            imageStorage.importFromUri(imgUri)
        }.sortedBy { it.capturedAtMillis }

        val batchNow = System.currentTimeMillis()
        val total = importedResults.size
        importedResults.forEachIndexed { index, saved ->
            val batchTimestamp = batchNow - (total - 1 - index).toLong()
            db.collectionDao().upsertImage(
                CollectionImageEntity(
                    collectionId = boardId,
                    localFilePath = saved.absolutePath,
                    title = "",
                    description = "",
                    tags = "",
                    aspectRatio = saved.aspectRatio,
                    createdAt = batchTimestamp
                )
            )
        }
        folderName to total
    }

    private fun isImageExtension(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
            lower.endsWith(".png") || lower.endsWith(".webp") ||
            lower.endsWith(".heic") || lower.endsWith(".gif")
    }

    suspend fun updateAvatarFromUri(uri: Uri): String? {
        val newResult = imageStorage.importFromUri(uri) ?: return null
        val current = getSettingsOnce()
        val oldPath = current.avatarPath
        updateSettings(current.copy(avatarPath = newResult.absolutePath))
        if (oldPath.isNotBlank() && oldPath != newResult.absolutePath) {
            imageStorage.deleteFile(oldPath)
        }
        return newResult.absolutePath
    }

    suspend fun clearAvatar() {
        val current = getSettingsOnce()
        val oldPath = current.avatarPath
        updateSettings(current.copy(avatarPath = ""))
        if (oldPath.isNotBlank()) {
            imageStorage.deleteFile(oldPath)
        }
    }

    suspend fun cleanupOrphanedStorage(): Int {
        imageStorage.clearCameraCache()
        val referenced = buildSet {
            db.collectionDao().getImagesOnce().forEach { add(it.localFilePath) }
            db.dailyJournalDao().getAllOnce().forEach { j ->
                j.attachedImagePaths.split("|").filter { it.isNotBlank() }.forEach { add(it) }
            }
            db.feedPostDao().getAllOnce().forEach { p ->
                p.imagePaths.split("|").filter { it.isNotBlank() }.forEach { add(it) }
            }
            db.goalDao().getAllOnce().forEach { g ->
                if (!g.imagePath.isNullOrBlank()) add(g.imagePath)
            }
            val avatar = getSettingsOnce().avatarPath
            if (avatar.isNotBlank()) add(avatar)
        }
        return imageStorage.cleanupOrphanFiles(referenced)
    }

    suspend fun updateCollectionImage(image: CollectionImageEntity) {
        db.collectionDao().upsertImage(image)
    }

    suspend fun deleteCollectionImage(image: CollectionImageEntity) {
        db.collectionDao().deleteImage(image)
        imageStorage.deleteFile(image.localFilePath)
    }

    // Notes & Utilities
    suspend fun upsertNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (note.id == 0L) {
            note.copy(createdAt = if (note.createdAt > 0L) note.createdAt else now, updatedAt = now)
        } else {
            note.copy(updatedAt = now)
        }
        return db.noteDao().upsert(target)
    }
    suspend fun moveNoteToTrash(note: NoteEntity) = db.noteDao().upsert(note.copy(isTrashed = true, updatedAt = System.currentTimeMillis()))
    suspend fun restoreNote(note: NoteEntity) = db.noteDao().upsert(note.copy(isTrashed = false, updatedAt = System.currentTimeMillis()))
    suspend fun deleteNotePermanently(note: NoteEntity) = db.noteDao().delete(note)

    // Expenses
    suspend fun upsertExpense(expense: ExpenseEntity): Long {
        val now = System.currentTimeMillis()
        val target = if (expense.id == 0L) {
            expense.copy(createdAt = if (expense.createdAt > 0L) expense.createdAt else now)
        } else {
            expense
        }
        return db.expenseDao().upsert(target)
    }
    suspend fun deleteExpense(expense: ExpenseEntity) = db.expenseDao().delete(expense)

    fun getImageStorageBytes(): Long = imageStorage.calculateStorageBytes()

    private suspend fun clearDatabaseTables() {
        db.taskDao().clearAll()
        db.dailyJournalDao().clearAll()
        db.feedPostDao().clearAll()
        db.goalDao().clearAll()
        db.habitDao().clearAllHabits()
        db.calendarEventDao().clearAll()
        db.collectionDao().clearAllImages()
        db.collectionDao().clearAllCollections()
        db.noteDao().clearAll()
        db.expenseDao().clearAll()
    }

    suspend fun clearAllPersonalData() {
        clearDatabaseTables()
        imageStorage.clearAllImages()
        db.appSettingsDao().upsert(AppSettingsEntity())
    }

    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val tasksArr = JSONArray()
        db.taskDao().getAllOnce().forEach { t ->
            tasksArr.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("startDate", t.startDate ?: JSONObject.NULL)
                put("dueDate", t.dueDate ?: JSONObject.NULL)
                put("priority", t.priority)
                put("status", t.status)
                put("category", t.category)
                put("tags", t.tags)
                put("isImportant", t.isImportant)
                put("reviewRating", t.reviewRating)
                put("reviewComment", t.reviewComment)
                put("focusMinutes", t.focusMinutes)
                put("createdAt", t.createdAt)
            })
        }
        root.put("tasks", tasksArr)

        val journalsArr = JSONArray()
        db.dailyJournalDao().getAllOnce().forEach { j ->
            val fileNames = j.attachedImagePaths.split("|").filter { it.isNotBlank() }.map { File(it).name }
            journalsArr.put(JSONObject().apply {
                put("dateKey", j.dateKey)
                put("completedSummary", j.completedSummary)
                put("achievements", j.achievements)
                put("unfinishedSummary", j.unfinishedSummary)
                put("difficulties", j.difficulties)
                put("lessonsLearned", j.lessonsLearned)
                put("tomorrowGoal1", j.tomorrowGoal1)
                put("tomorrowGoal2", j.tomorrowGoal2)
                put("tomorrowGoal3", j.tomorrowGoal3)
                put("freeNotes", j.freeNotes)
                put("attachedImageFiles", fileNames.joinToString("|"))
                put("rating", j.rating)
                put("createdAt", j.createdAt)
            })
        }
        root.put("journals", journalsArr)

        val feedPostsArr = JSONArray()
        db.feedPostDao().getAllOnce().forEach { p ->
            val fileNames = p.imagePaths.split("|").filter { it.isNotBlank() }.map { File(it).name }
            feedPostsArr.put(JSONObject().apply {
                put("content", p.content)
                put("imageFiles", fileNames.joinToString("|"))
                put("spaceId", p.spaceId)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
            })
        }
        root.put("feedPosts", feedPostsArr)

        val goalsArr = JSONArray()
        db.goalDao().getAllOnce().forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("title", g.title)
                put("description", g.description)
                put("scope", g.scope)
                put("startDate", g.startDate)
                put("endDate", g.endDate ?: JSONObject.NULL)
                put("priority", g.priority)
                put("progressPercent", g.progressPercent)
                put("stepsJson", g.stepsJson)
                put("status", g.status)
                put("imageFile", g.imagePath?.takeIf { it.isNotBlank() }?.let { File(it).name } ?: "")
                put("isStarred", g.isStarred)
                put("createdAt", g.createdAt)
            })
        }
        root.put("goals", goalsArr)

        val habitsArr = JSONArray()
        val habitRecords = db.habitDao().getRecordsOnce().groupBy { it.habitId }
        db.habitDao().getHabitsOnce().forEach { h ->
            val datesArr = JSONArray()
            habitRecords[h.id]?.forEach { r -> if (r.completed) datesArr.put(r.dateKey) }
            habitsArr.put(JSONObject().apply {
                put("title", h.title)
                put("description", h.description)
                put("frequencyDays", h.frequencyDays)
                put("colorHex", h.colorHex)
                put("createdAt", h.createdAt)
                put("completedDates", datesArr)
            })
        }
        root.put("habits", habitsArr)

        val eventsArr = JSONArray()
        db.calendarEventDao().getAllOnce().forEach { ev ->
            eventsArr.put(JSONObject().apply {
                put("title", ev.title)
                put("description", ev.description)
                put("category", ev.category)
                put("startMillis", ev.startMillis)
                put("endMillis", ev.endMillis)
                put("location", ev.location)
                put("colorHex", ev.colorHex)
                put("reminderMinutesBefore", ev.reminderMinutesBefore)
                put("isAllDay", ev.isAllDay)
                put("createdAt", ev.createdAt)
            })
        }
        root.put("calendarEvents", eventsArr)

        val collectionsArr = JSONArray()
        db.collectionDao().getCollectionsOnce().forEach { c ->
            collectionsArr.put(JSONObject().apply {
                put("oldId", c.id)
                put("name", c.name)
                put("description", c.description)
            })
        }
        root.put("collections", collectionsArr)

        val imagesArr = JSONArray()
        db.collectionDao().getImagesOnce().forEach { img ->
            imagesArr.put(JSONObject().apply {
                put("oldCollectionId", img.collectionId ?: JSONObject.NULL)
                put("extraCollectionIds", img.extraCollectionIds)
                put("fileName", File(img.localFilePath).name)
                put("title", img.title)
                put("description", img.description)
                put("tags", img.tags)
                put("aspectRatio", img.aspectRatio.toDouble())
                put("isFavorite", img.isFavorite)
                put("createdAt", img.createdAt)
            })
        }
        root.put("collectionImages", imagesArr)

        val notesArr = JSONArray()
        db.noteDao().getAllOnce().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("noteType", n.noteType)
                put("folderName", n.folderName)
                put("tags", n.tags)
                put("isStarred", n.isStarred)
                put("isTrashed", n.isTrashed)
                put("createdAt", n.createdAt)
            })
        }
        root.put("notes", notesArr)

        val expensesArr = JSONArray()
        db.expenseDao().getAllOnce().forEach { e ->
            expensesArr.put(JSONObject().apply {
                put("title", e.title)
                put("amount", e.amount)
                put("isIncome", e.isIncome)
                put("category", e.category)
                put("note", e.note)
                put("dateMillis", e.dateMillis)
                put("createdAt", e.createdAt)
            })
        }
        root.put("expenses", expensesArr)

        val s = getSettingsOnce()
        root.put("settings", JSONObject().apply {
            put("displayName", s.displayName)
            put("subtitleEmail", s.subtitleEmail)
            put("birthDate", s.birthDate)
            put("avatarFile", s.avatarPath.takeIf { it.isNotBlank() }?.let { File(it).name } ?: "")
            put("language", s.language)
            put("themeMode", s.themeMode)
            put("dailyReminderEnabled", s.dailyReminderEnabled)
            put("dailyReminderHour", s.dailyReminderHour)
            put("dailyReminderMinute", s.dailyReminderMinute)
            put("dailyReminderDays", s.dailyReminderDays)
            put("dailyReminderText", s.dailyReminderText)
            put("morningReminderEnabled", s.morningReminderEnabled)
            put("morningReminderHour", s.morningReminderHour)
            put("morningReminderMinute", s.morningReminderMinute)
            put("homeWidgetsOrder", s.homeWidgetsOrder)
        })

        return root.toString(2)
    }

    suspend fun exportFullBackupToZip(destUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val jsonBytes = exportBackupJson().toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                ZipOutputStream(out).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(jsonBytes)
                    zos.closeEntry()

                    imageStorage.imagesDir.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            zos.putNextEntry(ZipEntry("images/${file.name}"))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }

    suspend fun exportMarkdownVaultToZip(destUri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            val entries = buildMarkdownVaultEntries(
                notes = db.noteDao().getAllOnce(),
                journals = db.dailyJournalDao().getAllOnce(),
                tasks = db.taskDao().getAllOnce()
            )
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                ZipOutputStream(out).use { zos ->
                    entries.forEach { (path, content) ->
                        zos.putNextEntry(ZipEntry(path))
                        zos.write(content.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                    }
                }
            } ?: return@withContext 0
            entries.size
        }.getOrDefault(0)
    }

    suspend fun importFullBackupFromZip(sourceUri: Uri, replaceExisting: Boolean = true): Int = withContext(Dispatchers.IO) {
        var jsonText: String? = null
        val restoredFiles = mutableMapOf<String, String>()
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        if (entry.name == "backup.json") {
                            jsonText = zis.readBytes().toString(Charsets.UTF_8)
                        } else if (entry.name.startsWith("images/")) {
                            val fileName = File(entry.name).name
                            if (fileName.isNotBlank()) {
                                val dest = File(imageStorage.imagesDir, fileName)
                                dest.outputStream().use { zis.copyTo(it) }
                                restoredFiles[fileName] = dest.absolutePath
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        val text = jsonText ?: error("Missing backup.json")
        importBackupJson(text, restoredFiles, replaceExisting)
    }

    suspend fun importBackupJson(
        jsonText: String,
        restoredImageMap: Map<String, String> = emptyMap(),
        replaceExisting: Boolean = false
    ): Int {
        val root = JSONObject(jsonText)
        if (replaceExisting) {
            clearDatabaseTables()
        }
        var importedCount = 0

        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                upsertTask(
                    TaskEntity(
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        startDate = if (obj.isNull("startDate")) null else obj.optLong("startDate"),
                        dueDate = if (obj.isNull("dueDate")) null else obj.optLong("dueDate"),
                        priority = obj.optString("priority", TaskPriority.MEDIUM.name),
                        status = obj.optString("status", TaskStatus.TODO.name),
                        category = obj.optString("category", "Cá nhân"),
                        tags = obj.optString("tags", ""),
                        isImportant = obj.optBoolean("isImportant", false),
                        reviewRating = obj.optInt("reviewRating", 0),
                        reviewComment = obj.optString("reviewComment", ""),
                        focusMinutes = obj.optInt("focusMinutes", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("journals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fileNames = obj.optString("attachedImageFiles", "").split("|").filter { it.isNotBlank() }
                val mappedPaths = fileNames.mapNotNull { restoredImageMap[it] }.joinToString("|")
                upsertJournal(
                    DailyJournalEntity(
                        dateKey = obj.getString("dateKey"),
                        completedSummary = obj.optString("completedSummary", ""),
                        achievements = obj.optString("achievements", ""),
                        unfinishedSummary = obj.optString("unfinishedSummary", ""),
                        difficulties = obj.optString("difficulties", ""),
                        lessonsLearned = obj.optString("lessonsLearned", ""),
                        tomorrowGoal1 = obj.optString("tomorrowGoal1", ""),
                        tomorrowGoal2 = obj.optString("tomorrowGoal2", ""),
                        tomorrowGoal3 = obj.optString("tomorrowGoal3", ""),
                        freeNotes = obj.optString("freeNotes", ""),
                        attachedImagePaths = mappedPaths,
                        rating = obj.optInt("rating", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("feedPosts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fileNames = obj.optString("imageFiles", "").split("|").filter { it.isNotBlank() }
                val mappedPaths = fileNames.mapNotNull { restoredImageMap[it] }.joinToString("|")
                val now = System.currentTimeMillis()
                upsertFeedPost(
                    FeedPostEntity(
                        content = obj.optString("content", ""),
                        imagePaths = mappedPaths,
                        spaceId = obj.optInt("spaceId", 1),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", now)
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("goals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val imageFile = obj.optString("imageFile", "")
                val restoredGoalImage = imageFile.takeIf { it.isNotBlank() }?.let { restoredImageMap[it] }
                upsertGoal(
                    GoalEntity(
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        scope = obj.optString("scope", GoalScope.MONTHLY.name),
                        startDate = obj.optLong("startDate", System.currentTimeMillis()),
                        endDate = if (obj.isNull("endDate")) null else obj.optLong("endDate"),
                        priority = obj.optString("priority", TaskPriority.MEDIUM.name),
                        progressPercent = obj.optInt("progressPercent", 0),
                        stepsJson = obj.optString("stepsJson", "[]"),
                        status = obj.optString("status", TaskStatus.IN_PROGRESS.name),
                        imagePath = restoredGoalImage,
                        isStarred = obj.optBoolean("isStarred", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("habits")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val newHabitId = upsertHabit(
                    HabitEntity(
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        frequencyDays = obj.optString("frequencyDays", "1,2,3,4,5,6,7"),
                        colorHex = obj.optLong("colorHex", 0xFF0F6CBD),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                val dates = obj.optJSONArray("completedDates")
                if (dates != null) {
                    for (j in 0 until dates.length()) {
                        db.habitDao().upsertRecord(HabitRecordEntity(habitId = newHabitId, dateKey = dates.getString(j)))
                    }
                }
                importedCount++
            }
        }

        root.optJSONArray("calendarEvents")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                upsertEvent(
                    CalendarEventEntity(
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        category = obj.optString("category", "Cá nhân"),
                        startMillis = obj.getLong("startMillis"),
                        endMillis = obj.getLong("endMillis"),
                        location = obj.optString("location", ""),
                        colorHex = obj.optLong("colorHex", 0xFF0F6CBD),
                        reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 15),
                        isAllDay = obj.optBoolean("isAllDay", false),
                        createdAt = obj.optLong("createdAt", obj.optLong("startMillis", System.currentTimeMillis()))
                    )
                )
                importedCount++
            }
        }

        val collectionIdMap = mutableMapOf<Long, Long>()
        root.optJSONArray("collections")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val oldId = obj.optLong("oldId", -1L)
                val newId = upsertCollection(
                    CollectionEntity(
                        name = obj.getString("name"),
                        description = obj.optString("description", "")
                    )
                )
                if (oldId > 0) collectionIdMap[oldId] = newId
                importedCount++
            }
        }

        root.optJSONArray("collectionImages")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fileName = obj.optString("fileName", "")
                val path = restoredImageMap[fileName] ?: continue
                val oldColId = if (obj.isNull("oldCollectionId")) null else obj.optLong("oldCollectionId")
                val mappedExtras = obj.optString("extraCollectionIds", "")
                    .split(",")
                    .mapNotNull { it.trim().toLongOrNull()?.let { oldId -> collectionIdMap[oldId] } }
                    .joinToString(",")
                db.collectionDao().upsertImage(
                    CollectionImageEntity(
                        collectionId = oldColId?.let { collectionIdMap[it] },
                        extraCollectionIds = mappedExtras,
                        localFilePath = path,
                        title = obj.optString("title", ""),
                        description = obj.optString("description", ""),
                        tags = obj.optString("tags", ""),
                        aspectRatio = obj.optDouble("aspectRatio", 0.8).toFloat(),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("notes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                upsertNote(
                    NoteEntity(
                        title = obj.getString("title"),
                        content = obj.optString("content", ""),
                        noteType = obj.optString("noteType", "NOTE"),
                        folderName = obj.optString("folderName", "Ghi chú"),
                        tags = obj.optString("tags", ""),
                        isStarred = obj.optBoolean("isStarred", false),
                        isTrashed = obj.optBoolean("isTrashed", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("expenses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                upsertExpense(
                    ExpenseEntity(
                        title = obj.getString("title"),
                        amount = obj.getDouble("amount"),
                        isIncome = obj.optBoolean("isIncome", false),
                        category = obj.optString("category", "Ăn uống"),
                        note = obj.optString("note", ""),
                        dateMillis = obj.optLong("dateMillis", System.currentTimeMillis()),
                        createdAt = obj.optLong("createdAt", obj.optLong("dateMillis", System.currentTimeMillis()))
                    )
                )
                importedCount++
            }
        }

        root.optJSONObject("settings")?.let { s ->
            val cur = getSettingsOnce()
            val avatarFile = s.optString("avatarFile", "")
            val restoredAvatar = avatarFile.takeIf { it.isNotBlank() }?.let { restoredImageMap[it] } ?: cur.avatarPath
            updateSettings(
                cur.copy(
                    displayName = s.optString("displayName", cur.displayName),
                    subtitleEmail = s.optString("subtitleEmail", cur.subtitleEmail),
                    birthDate = s.optString("birthDate", cur.birthDate),
                    avatarPath = restoredAvatar,
                    language = s.optString("language", cur.language),
                    themeMode = s.optString("themeMode", cur.themeMode),
                    dailyReminderEnabled = s.optBoolean("dailyReminderEnabled", cur.dailyReminderEnabled),
                    dailyReminderHour = s.optInt("dailyReminderHour", cur.dailyReminderHour),
                    dailyReminderMinute = s.optInt("dailyReminderMinute", cur.dailyReminderMinute),
                    dailyReminderDays = s.optString("dailyReminderDays", cur.dailyReminderDays),
                    dailyReminderText = s.optString("dailyReminderText", cur.dailyReminderText),
                    morningReminderEnabled = s.optBoolean("morningReminderEnabled", cur.morningReminderEnabled),
                    morningReminderHour = s.optInt("morningReminderHour", cur.morningReminderHour),
                    morningReminderMinute = s.optInt("morningReminderMinute", cur.morningReminderMinute),
                    homeWidgetsOrder = s.optString("homeWidgetsOrder", cur.homeWidgetsOrder)
                )
            )
        }
        return importedCount
    }

    suspend fun seedStarterDataIfRequested() {
        val today = LocalDate.now().toString()
        if (db.taskDao().getAllOnce().isEmpty()) {
            upsertTask(TaskEntity(title = "Hoàn thành kế hoạch tuần", description = "Rà soát các đầu việc ưu tiên cao", priority = TaskPriority.HIGH.name, status = TaskStatus.IN_PROGRESS.name, category = "Công việc", isImportant = true, dueDate = System.currentTimeMillis() + 86_400_000L))
            upsertTask(TaskEntity(title = "Đọc 20 trang sách", description = "Duy trì thói quen đọc mỗi tối", priority = TaskPriority.MEDIUM.name, status = TaskStatus.TODO.name, category = "Phát triển", dueDate = System.currentTimeMillis()))
            upsertTask(TaskEntity(title = "Tập thể dục 30 phút", priority = TaskPriority.MEDIUM.name, status = TaskStatus.DONE.name, category = "Sức khỏe"))
        }
        if (db.goalDao().getAllOnce().isEmpty()) {
            upsertGoal(GoalEntity(title = "Thành thạo Jetpack Compose", description = "Xây dựng ứng dụng Android hoàn chỉnh", scope = GoalScope.MONTHLY.name, progressPercent = 65, isStarred = true))
        }
        if (db.habitDao().getHabitsOnce().isEmpty()) {
            val hId = upsertHabit(HabitEntity(title = "Uống đủ 2L nước", description = "Mỗi ngày"))
            toggleHabitRecord(hId, today, isCurrentlyDone = false)
        }
        if (db.collectionDao().getCollectionsOnce().isEmpty()) {
            upsertCollection(CollectionEntity(name = "Cảm hứng thiết kế", description = "Giao diện tối giản & không gian làm việc"))
            upsertCollection(CollectionEntity(name = "Khoảnh khắc", description = "Ảnh kỷ niệm hằng ngày"))
        }
    }
}
