package com.dayspace.app.domain.model

import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.ui.components.extractTextLinks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ContributionDayCell(
    val date: LocalDate,
    val count: Int,
    val level: Int
)

data class ContributionSummary(
    val cells: List<ContributionDayCell>,
    val totalContributions: Int,
    val activeDays: Int,
    val currentStreak: Int,
    val totalFocusMinutes: Int
)

enum class DevTemplate(
    val labelVi: String,
    val labelEn: String,
    val defaultNoteType: String,
    val defaultTags: String
) {
    BUG_POSTMORTEM(
        labelVi = "Bug Postmortem",
        labelEn = "Bug Postmortem",
        defaultNoteType = "DOCUMENT",
        defaultTags = "#bug #postmortem"
    ),
    PR_CHECKLIST(
        labelVi = "PR / Release",
        labelEn = "PR / Release",
        defaultNoteType = "NOTE",
        defaultTags = "#release #checklist"
    ),
    TECH_NOTE(
        labelVi = "Code & Tech Note",
        labelEn = "Code & Tech Note",
        defaultNoteType = "SNIPPET",
        defaultTags = "#kotlin #snippet"
    ),
    ADR_DECISION(
        labelVi = "Kiến trúc (ADR)",
        labelEn = "ADR Decision",
        defaultNoteType = "DOCUMENT",
        defaultTags = "#architecture #adr"
    );

    fun titleSuggestion(isEnglish: Boolean): String = when (this) {
        BUG_POSTMORTEM -> if (isEnglish) "Postmortem: [Issue Title]" else "Phân tích lỗi: [Tên sự cố]"
        PR_CHECKLIST -> if (isEnglish) "Release Checklist v1.x" else "Checklist phát hành v1.x"
        TECH_NOTE -> if (isEnglish) "Useful Code Snippet" else "Code Snippet mẫu"
        ADR_DECISION -> if (isEnglish) "ADR: Architecture Decision" else "ADR: Quyết định kiến trúc"
    }

    fun bodyTemplate(isEnglish: Boolean): String = when (this) {
        BUG_POSTMORTEM -> if (isEnglish) {
            """
            ### 1. Symptom / Impact
            - 
            
            ### 2. Root Cause
            - 
            
            ### 3. Fix Applied
            ```kotlin
            // Paste key fix or command
            ```
            
            ### 4. Prevention
            - [ ] Add regression test
            """.trimIndent()
        } else {
            """
            ### 1. Hiện tượng & Ảnh hưởng
            - 
            
            ### 2. Nguyên nhân gốc (Root Cause)
            - 
            
            ### 3. Cách đã xử lý
            ```kotlin
            // Dán đoạn code hoặc lệnh đã sửa
            ```
            
            ### 4. Phòng tránh tái diễn
            - [ ] Thêm unit/UI test kiểm chứng
            """.trimIndent()
        }
        PR_CHECKLIST -> if (isEnglish) {
            """
            - [ ] Unit tests & lint pass
            - [ ] Edge cases & null/empty states checked
            - [ ] Database migration tested (if schema changed)
            - [ ] Version bumped & changelog updated
            """.trimIndent()
        } else {
            """
            - [ ] Đã chạy Unit Test & kiểm tra cảnh báo build
            - [ ] Đã test các trường hợp biên (rỗng, lỗi mạng, dark mode)
            - [ ] Đã kiểm tra Migration Room (nếu có sửa DB)
            - [ ] Đã tăng versionCode & cập nhật changelog
            """.trimIndent()
        }
        TECH_NOTE -> if (isEnglish) {
            """
            Short summary of when to use this snippet:
            
            ```kotlin
            fun example() {
                println("Hello Continental DM Dev")
            }
            ```
            """.trimIndent()
        } else {
            """
            Mô tả ngắn ngữ cảnh sử dụng:
            
            ```kotlin
            fun example() {
                println("Hello Continental DM Dev")
            }
            ```
            """.trimIndent()
        }
        ADR_DECISION -> if (isEnglish) {
            """
            ### Context
            - 
            
            ### Decision
            - 
            
            ### Trade-offs & Consequences
            - Pros: 
            - Cons: 
            """.trimIndent()
        } else {
            """
            ### Bối cảnh (Context)
            - 
            
            ### Quyết định lựa chọn
            - 
            
            ### Đánh đổi & Hệ quả
            - Ưu điểm: 
            - Nhược điểm: 
            """.trimIndent()
        }
    }
}

enum class SearchEntityScope {
    TASK,
    NOTE,
    CODE,
    JOURNAL,
    POST,
    GOAL,
    EXPENSE,
    PHOTO,
    LINK
}

enum class SearchStatusScope {
    TODO,
    DONE,
    FAILED
}

data class ParsedSearchQuery(
    val rawQuery: String,
    val freeTerms: List<String>,
    val scope: SearchEntityScope?,
    val tags: List<String>,
    val status: SearchStatusScope?,
    val onlyStarred: Boolean
) {
    val hasCommandFilters: Boolean
        get() = scope != null || tags.isNotEmpty() || status != null || onlyStarred
}

fun parseSearchQuery(raw: String): ParsedSearchQuery {
    val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    var scope: SearchEntityScope? = null
    var status: SearchStatusScope? = null
    var onlyStarred = false
    val tags = mutableListOf<String>()
    val freeTerms = mutableListOf<String>()

    tokens.forEach { token ->
        val lower = token.lowercase()
        when (lower) {
            "@task", "@tasks" -> scope = SearchEntityScope.TASK
            "@note", "@notes" -> scope = SearchEntityScope.NOTE
            "@code", "@snippet", "@snippets" -> scope = SearchEntityScope.CODE
            "@journal", "@journals" -> scope = SearchEntityScope.JOURNAL
            "@post", "@posts", "@feed" -> scope = SearchEntityScope.POST
            "@goal", "@goals" -> scope = SearchEntityScope.GOAL
            "@expense", "@expenses" -> scope = SearchEntityScope.EXPENSE
            "@photo", "@photos" -> scope = SearchEntityScope.PHOTO
            "@link", "@links" -> scope = SearchEntityScope.LINK
            "is:todo", "is:pending" -> status = SearchStatusScope.TODO
            "is:done", "is:completed" -> status = SearchStatusScope.DONE
            "is:failed", "is:fail" -> status = SearchStatusScope.FAILED
            "is:starred", "is:important" -> onlyStarred = true
            else -> {
                if (lower.startsWith("#") && lower.length > 1) {
                    tags += lower.removePrefix("#")
                } else {
                    freeTerms += token
                }
            }
        }
    }

    return ParsedSearchQuery(
        rawQuery = raw.trim(),
        freeTerms = freeTerms,
        scope = scope,
        tags = tags,
        status = status,
        onlyStarred = onlyStarred
    )
}

fun matchesSearchTerms(haystack: String, terms: List<String>): Boolean {
    if (terms.isEmpty()) return true
    return terms.all { term -> haystack.contains(term, ignoreCase = true) }
}

fun matchesSearchTags(tagsField: String, extraText: String, requiredTags: List<String>): Boolean {
    if (requiredTags.isEmpty()) return true
    return requiredTags.all { tag ->
        tagsField.contains(tag, ignoreCase = true) ||
            extraText.contains("#$tag", ignoreCase = true)
    }
}

fun buildDailyStandupMarkdown(
    dateKey: String,
    tasks: List<TaskEntity>,
    journals: List<DailyJournalEntity>,
    isEnglish: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val targetDate = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now(zoneId) }
    val yesterday = targetDate.minusDays(1)
    val startOfYesterday = yesterday.atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endOfTarget = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

    val doneTasks = tasks.filter {
        it.status == TaskStatus.DONE.name && it.updatedAt in startOfYesterday..endOfTarget
    }
    val todayTasks = tasks.filter {
        it.status == TaskStatus.IN_PROGRESS.name || it.status == TaskStatus.TODO.name
    }.sortedWith(
        compareByDescending<TaskEntity> { it.status == TaskStatus.IN_PROGRESS.name }
            .thenByDescending { it.isImportant }
    ).take(6)
    val failedTasks = tasks.filter {
        it.status == TaskStatus.FAILED.name && it.updatedAt in startOfYesterday..endOfTarget
    }

    val latestJournal = journals.filter { it.dateKey == dateKey || it.dateKey == yesterday.toString() }
        .maxByOrNull { it.updatedAt }

    val doneLines = buildList {
        doneTasks.forEach { t ->
            val focusSuffix = if (t.focusMinutes > 0) " (${t.focusMinutes}m Deep Work)" else ""
            add("- [x] ${t.title}$focusSuffix")
        }
        latestJournal?.completedSummary?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach {
            add("- $it")
        }
        latestJournal?.achievements?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach {
            add("- $it")
        }
    }.distinct()

    val todayLines = buildList {
        todayTasks.forEach { t ->
            val prefix = if (t.status == TaskStatus.IN_PROGRESS.name) "[WIP] " else "[ ] "
            add("- $prefix${t.title}")
        }
        listOfNotNull(
            latestJournal?.tomorrowGoal1,
            latestJournal?.tomorrowGoal2,
            latestJournal?.tomorrowGoal3
        ).map { it.trim() }.filter { it.isNotBlank() }.forEach {
            add("- $it")
        }
    }.distinct()

    val blockerLines = buildList {
        failedTasks.forEach { add("- ${it.title}") }
        latestJournal?.difficulties?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach {
            add("- $it")
        }
        latestJournal?.unfinishedSummary?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach {
            add("- $it")
        }
    }.distinct()

    return buildString {
        appendLine(if (isEnglish) "### Daily Standup — $dateKey" else "### Daily Standup — $dateKey")
        appendLine()
        appendLine(if (isEnglish) "**Yesterday / Completed:**" else "**Đã làm / Hoàn thành:**")
        if (doneLines.isEmpty()) {
            appendLine(if (isEnglish) "- No completed tasks logged yet" else "- Chưa ghi nhận công việc hoàn thành")
        } else {
            doneLines.forEach { appendLine(it) }
        }
        appendLine()
        appendLine(if (isEnglish) "**Today / Focus:**" else "**Hôm nay / Trọng tâm:**")
        if (todayLines.isEmpty()) {
            appendLine(if (isEnglish) "- Plan today's tasks in Continental DM" else "- Lên danh sách công việc trong Continental DM")
        } else {
            todayLines.forEach { appendLine(it) }
        }
        appendLine()
        appendLine(if (isEnglish) "**Blockers:**" else "**Khó khăn / Vướng mắc:**")
        if (blockerLines.isEmpty()) {
            appendLine(if (isEnglish) "- None" else "- Không có")
        } else {
            blockerLines.forEach { appendLine(it) }
        }
    }.trim()
}

fun buildContributionSummary(
    tasks: List<TaskEntity>,
    journals: List<DailyJournalEntity>,
    habitRecords: List<HabitRecordEntity>,
    feedPosts: List<FeedPostEntity>,
    notes: List<NoteEntity>,
    weeks: Int = 12,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault()
): ContributionSummary {
    val totalDays = (weeks.coerceIn(4, 24)) * 7
    val startDate = today.minusDays(totalDays.toLong() - 1L)
    val counts = HashMap<LocalDate, Int>()

    fun increment(date: LocalDate?, weight: Int = 1) {
        if (date == null || date.isBefore(startDate) || date.isAfter(today)) return
        counts[date] = (counts[date] ?: 0) + weight
    }

    fun millisToDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    tasks.forEach { task ->
        if (task.status == TaskStatus.DONE.name) {
            increment(millisToDate(task.updatedAt), 1)
        }
        if (task.focusMinutes >= 20) {
            increment(millisToDate(task.updatedAt), 1)
        }
    }
    journals.forEach { j ->
        val parsed = runCatching { LocalDate.parse(j.dateKey) }.getOrNull() ?: millisToDate(j.createdAt)
        increment(parsed, 1)
    }
    habitRecords.forEach { rec ->
        if (rec.completed) {
            val parsed = runCatching { LocalDate.parse(rec.dateKey) }.getOrNull()
            increment(parsed, 1)
        }
    }
    feedPosts.forEach { post ->
        increment(millisToDate(post.createdAt), 1)
    }
    notes.forEach { note ->
        if (!note.isTrashed) {
            increment(millisToDate(note.updatedAt), 1)
        }
    }

    val cells = (0 until totalDays).map { offset ->
        val date = startDate.plusDays(offset.toLong())
        val count = counts[date] ?: 0
        val level = when {
            count <= 0 -> 0
            count == 1 -> 1
            count in 2..3 -> 2
            count in 4..5 -> 3
            else -> 4
        }
        ContributionDayCell(date = date, count = count, level = level)
    }

    var streak = 0
    var cursor = today
    if ((counts[cursor] ?: 0) == 0) {
        cursor = today.minusDays(1)
    }
    while (!cursor.isBefore(startDate) && (counts[cursor] ?: 0) > 0) {
        streak++
        cursor = cursor.minusDays(1)
    }

    return ContributionSummary(
        cells = cells,
        totalContributions = cells.sumOf { it.count },
        activeDays = cells.count { it.count > 0 },
        currentStreak = streak,
        totalFocusMinutes = tasks.sumOf { it.focusMinutes.coerceAtLeast(0) }
    )
}

fun buildMarkdownVaultEntries(
    notes: List<NoteEntity>,
    journals: List<DailyJournalEntity>,
    tasks: List<TaskEntity>,
    zoneId: ZoneId = ZoneId.systemDefault()
): Map<String, String> {
    val entries = linkedMapOf<String, String>()
    val usedPaths = mutableSetOf<String>()
    val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun uniquePath(folder: String, rawTitle: String, id: Long): String {
        val slug = rawTitle.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "item-$id" }
            .take(48)
        var candidate = "$folder/$slug.md"
        if (!usedPaths.add(candidate)) {
            candidate = "$folder/$slug-$id.md"
            usedPaths.add(candidate)
        }
        return candidate
    }

    notes.filter { !it.isTrashed }.forEach { note ->
        val folder = when (note.noteType) {
            "SNIPPET" -> "snippets"
            "DOCUMENT" -> "documents"
            "REMINDER" -> "reminders"
            "SHOPPING" -> "shopping"
            else -> "notes"
        }
        val path = uniquePath(folder, note.title, note.id)
        val createdDate = Instant.ofEpochMilli(note.createdAt).atZone(zoneId).format(isoFmt)
        val tagList = note.tags.split(Regex("[,\\s]+")).map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }
        entries[path] = buildString {
            appendLine("---")
            appendLine("title: \"${note.title.replace("\"", "\\\"")}\"")
            appendLine("type: ${note.noteType}")
            appendLine("created: $createdDate")
            appendLine("starred: ${note.isStarred}")
            if (tagList.isNotEmpty()) {
                appendLine("tags: [${tagList.joinToString(", ")}]")
            }
            appendLine("---")
            appendLine()
            appendLine("# ${note.title}")
            appendLine()
            appendLine(note.content)
        }
    }

    journals.sortedByDescending { it.dateKey }.forEach { journal ->
        val path = uniquePath("journals", journal.dateKey, journal.id)
        entries[path] = buildString {
            appendLine("---")
            appendLine("date: ${journal.dateKey}")
            appendLine("rating: ${journal.rating}")
            appendLine("---")
            appendLine()
            appendLine("# Journal ${journal.dateKey}")
            appendLine()
            val body = journal.freeNotes.ifBlank {
                listOf(journal.completedSummary, journal.achievements)
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
            }
            if (body.isNotBlank()) {
                appendLine(body)
                appendLine()
            }
            if (journal.lessonsLearned.isNotBlank()) {
                appendLine("## Lessons Learned")
                appendLine(journal.lessonsLearned)
                appendLine()
            }
            if (journal.tomorrowGoal1.isNotBlank()) {
                appendLine("## Next Focus")
                appendLine("- ${journal.tomorrowGoal1}")
            }
        }
    }

    if (tasks.isNotEmpty()) {
        entries["tasks/tasks-summary.md"] = buildString {
            appendLine("# Continental DM Tasks")
            appendLine()
            tasks.forEach { t ->
                val check = if (t.status == TaskStatus.DONE.name) "x" else " "
                val focus = if (t.focusMinutes > 0) " · ${t.focusMinutes}m focus" else ""
                appendLine("- [$check] **${t.title}** (`${t.status}` · ${t.category}$focus)")
                if (t.description.isNotBlank()) {
                    appendLine("  > ${t.description.replace("\n", " ")}")
                }
            }
        }
    }

    return entries
}

fun containsExternalLink(text: String): Boolean = extractTextLinks(text).isNotEmpty()
