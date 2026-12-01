package com.dayspace.app.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import java.io.File

enum class CreateActionType {
    POST, TASK, JOURNAL, PHOTO, GOAL, HABIT, EVENT, NOTE, EXPENSE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OneDriveCreateFabSheet(
    state: DaySpaceUiState,
    onDismiss: () -> Unit,
    onOpenJournalToday: () -> Unit,
    onSaveFeedPost: (FeedPostEntity) -> Unit = {},
    onImportRawImage: suspend (Uri) -> String? = { null },
    onSaveTask: (TaskEntity) -> Unit,
    onSaveGoal: (GoalEntity) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onSaveEvent: (CalendarEventEntity) -> Unit,
    onSaveNote: (NoteEntity) -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onImportImage: (Uri, String, String, String, Long?) -> Unit,
    onImportMultipleImages: (List<Uri>, Long?) -> Unit = { _, _ -> },
    onImportFolderAsBoard: (Uri) -> Unit = {}
) {
    val initialDialog = remember(state.selectedTab, state.openFolder) {
        if (state.selectedTab == MainTab.FILES) {
            when (state.openFolder) {
                UtilityFolderType.TASKS -> CreateActionType.TASK
                UtilityFolderType.GOALS -> CreateActionType.GOAL
                UtilityFolderType.EXPENSES -> CreateActionType.EXPENSE
                UtilityFolderType.NOTES,
                UtilityFolderType.SHOPPING,
                UtilityFolderType.REMINDERS,
                UtilityFolderType.DOCUMENTS -> CreateActionType.NOTE
                UtilityFolderType.JOURNALS -> CreateActionType.JOURNAL
                null -> null
            }
        } else {
            null
        }
    }

    var activeDialog by remember(state.selectedTab, state.openFolder) { mutableStateOf(initialDialog) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current

    if (activeDialog == CreateActionType.JOURNAL) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            onDismiss()
            onOpenJournalToday()
        }
        return
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
            activeDialog = CreateActionType.PHOTO
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportMultipleImages(uris, null)
            onDismiss()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onImportFolderAsBoard(treeUri)
            onDismiss()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraTempUri
        if (success && uri != null) {
            pendingPhotoUri = uri
            activeDialog = CreateActionType.PHOTO
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val cacheDir = File(context.cacheDir, "camera_cache").apply { mkdirs() }
            val file = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
    }

    if (activeDialog == null) {
        ModalBottomSheet(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                val sheetTitle = when (state.selectedTab) {
                    MainTab.PLANS -> if (state.isEnglish) "Add to Plans" else "Thêm vào Kế hoạch"
                    MainTab.PHOTOS -> if (state.isEnglish) "Add to Gallery" else "Thêm vào Bộ sưu tập"
                    MainTab.FILES -> if (state.isEnglish) "Add to My Space" else "Thêm vào Không gian"
                    else -> if (state.isEnglish) "Quick create" else "Tạo nhanh trong DaySpace"
                }
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                when (state.selectedTab) {
                    MainTab.PLANS -> {
                        SheetActionRow(Icons.Filled.Flag, "Tạo mục tiêu") { activeDialog = CreateActionType.GOAL }
                        SheetActionRow(Icons.Filled.Repeat, "Tạo thói quen hằng ngày") { activeDialog = CreateActionType.HABIT }
                        SheetActionRow(Icons.Filled.Event, "Thêm sự kiện / Lịch") { activeDialog = CreateActionType.EVENT }
                        SheetActionRow(Icons.Filled.TaskAlt, "Công việc cần làm") { activeDialog = CreateActionType.TASK }
                    }
                    MainTab.PHOTOS -> {
                        SheetActionRow(Icons.Filled.AddPhotoAlternate, "Chọn nhiều ảnh từ thư viện") {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        SheetActionRow(Icons.Filled.AddPhotoAlternate, "Chọn 1 ảnh (kèm tiêu đề & thẻ)") {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        SheetActionRow(Icons.Filled.CameraAlt, "Chụp ảnh mới bằng Camera") {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) launchCamera()
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                        SheetActionRow(Icons.Filled.CreateNewFolder, "Tải thư mục ảnh thành Bảng") {
                            folderPicker.launch(null)
                        }
                    }
                    MainTab.FILES -> {
                        SheetActionRow(Icons.Filled.TaskAlt, "Công việc mới") { activeDialog = CreateActionType.TASK }
                        SheetActionRow(Icons.Filled.Book, "Viết nhật ký hôm nay") {
                            onDismiss()
                            onOpenJournalToday()
                        }
                        SheetActionRow(Icons.Filled.Description, "Ghi chú / Mua sắm / Việc cần nhớ") {
                            activeDialog = CreateActionType.NOTE
                        }
                        SheetActionRow(Icons.Filled.AttachMoney, "Ghi nhận thu / chi") { activeDialog = CreateActionType.EXPENSE }
                    }
                    else -> {
                        SheetActionRow(Icons.Filled.EditNote, if (state.isEnglish) "New feed post" else "Đăng tin mới") {
                            activeDialog = CreateActionType.POST
                        }
                        SheetActionRow(Icons.Filled.Book, if (state.isEnglish) "Write new journal" else "Viết nhật ký mới") {
                            onDismiss()
                            onOpenJournalToday()
                        }
                        SheetActionRow(Icons.Filled.TaskAlt, if (state.isEnglish) "New task" else "Công việc mới") {
                            activeDialog = CreateActionType.TASK
                        }
                        SheetActionRow(Icons.Filled.Description, if (state.isEnglish) "Quick note" else "Ghi chú nhanh") {
                            activeDialog = CreateActionType.NOTE
                        }
                        SheetActionRow(Icons.Filled.AttachMoney, if (state.isEnglish) "Expense / Income" else "Ghi nhận thu / chi") {
                            activeDialog = CreateActionType.EXPENSE
                        }
                        SheetActionRow(Icons.Filled.Flag, if (state.isEnglish) "Create goal" else "Tạo mục tiêu") {
                            activeDialog = CreateActionType.GOAL
                        }
                        SheetActionRow(Icons.Filled.AddPhotoAlternate, if (state.isEnglish) "Add photo to Gallery" else "Thêm ảnh vào Bộ sưu tập") {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                }
            }
        }
    }

    when (activeDialog) {
        CreateActionType.POST -> {
            FeedPostComposerDialog(
                initialPost = null,
                isEnglish = state.isEnglish,
                onImportImage = onImportRawImage,
                onDismiss = { activeDialog = null },
                onSave = { post ->
                    onSaveFeedPost(post)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.TASK -> {
            var title by remember { mutableStateOf("") }
            var desc by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("Cá nhân") }
            var priority by remember { mutableStateOf(TaskPriority.MEDIUM.name) }
            var isImportant by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Công việc mới") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, singleLine = true)
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Mô tả") }, minLines = 2)
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Danh mục") }, singleLine = true)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TaskPriority.entries.forEach { p ->
                                FilterChip(selected = priority == p.name, onClick = { priority = p.name }, label = { Text(p.labelVi) })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Đánh dấu quan trọng")
                            Switch(checked = isImportant, onCheckedChange = { isImportant = it })
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSaveTask(TaskEntity(title = title.trim(), description = desc.trim(), category = category.trim(), priority = priority, isImportant = isImportant))
                            activeDialog = null
                            onDismiss()
                        }
                    ) { Text("Tạo") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Hủy") } }
            )
        }

        CreateActionType.GOAL -> {
            PlanGoalEditorDialog(
                initialGoal = null,
                isEnglish = state.isEnglish,
                onDismiss = { activeDialog = null },
                onSave = { goal ->
                    onSaveGoal(goal)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.HABIT -> {
            HabitEditorDialog(
                initialHabit = null,
                isEnglish = state.isEnglish,
                onDismiss = { activeDialog = null },
                onSave = { habit ->
                    onSaveHabit(habit)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.EVENT -> {
            CalendarEventEditorDialog(
                initialEvent = null,
                isEnglish = state.isEnglish,
                onDismiss = { activeDialog = null },
                onSave = { event ->
                    onSaveEvent(event)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.NOTE -> {
            var title by remember { mutableStateOf("") }
            var content by remember { mutableStateOf("") }
            var noteType by remember { mutableStateOf("NOTE") }
            var tags by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Tạo tiện ích / Ghi chú") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NOTE" to "Ghi chú", "SHOPPING" to "Mua sắm", "REMINDER" to "Việc cần nhớ", "DOCUMENT" to "Tài liệu").forEach { (k, label) ->
                                FilterChip(selected = noteType == k, onClick = { noteType = k }, label = { Text(label) })
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, singleLine = true)
                        OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Nội dung") }, minLines = 3)
                        OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Thẻ (tag)") }, singleLine = true)
                    }
                },
                confirmButton = {
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            val folder = when (noteType) {
                                "SHOPPING" -> "Danh sách mua sắm"
                                "REMINDER" -> "Việc cần nhớ"
                                "DOCUMENT" -> "Tài liệu cá nhân"
                                else -> "Ghi chú"
                            }
                            onSaveNote(NoteEntity(title = title.trim(), content = content.trim(), noteType = noteType, folderName = folder, tags = tags.trim()))
                            activeDialog = null
                            onDismiss()
                        }
                    ) { Text("Lưu") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Hủy") } }
            )
        }

        CreateActionType.EXPENSE -> {
            var title by remember { mutableStateOf("") }
            var amountText by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("Ăn uống") }
            var isIncome by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Ghi nhận thu / chi") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("Chi tiêu") })
                            FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("Thu nhập") })
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên khoản") }, singleLine = true)
                        OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Số tiền (VNĐ)") }, singleLine = true)
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Danh mục") }, singleLine = true)
                    }
                },
                confirmButton = {
                    val parsedAmount = amountText.replace(",", ".").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                    Button(
                        enabled = title.isNotBlank() && parsedAmount != null,
                        onClick = {
                            if (parsedAmount != null) {
                                onSaveExpense(ExpenseEntity(title = title.trim(), amount = parsedAmount, isIncome = isIncome, category = category.trim()))
                            }
                            activeDialog = null
                            onDismiss()
                        }
                    ) { Text("Lưu") }
                },
                dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("Hủy") } }
            )
        }

        CreateActionType.PHOTO -> {
            var title by remember { mutableStateOf("") }
            var desc by remember { mutableStateOf("") }
            var tags by remember { mutableStateOf("") }
            var selectedColId by remember { mutableStateOf<Long?>(state.collections.firstOrNull()?.id) }

            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Lưu ảnh vào Bộ sưu tập") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề ảnh") }, singleLine = true)
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Chú thích") }, minLines = 2)
                        OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Thẻ (#tag)") }, singleLine = true)
                        if (state.collections.isNotEmpty()) {
                            Text("Chọn bộ sưu tập:", style = MaterialTheme.typography.bodySmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.collections.forEach { col ->
                                    FilterChip(
                                        selected = selectedColId == col.id,
                                        onClick = { selectedColId = col.id },
                                        label = { Text(col.name) }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        pendingPhotoUri?.let { uri ->
                            onImportImage(uri, title.trim(), desc.trim(), tags.trim(), selectedColId)
                        }
                        pendingPhotoUri = null
                        activeDialog = null
                        onDismiss()
                    }) { Text("Lưu ảnh") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        pendingPhotoUri = null
                        activeDialog = null
                    }) { Text("Hủy") }
                }
            )
        }

        CreateActionType.JOURNAL, null -> {}
    }
}

@Composable
fun FeedPostComposerDialog(
    initialPost: FeedPostEntity?,
    isEnglish: Boolean,
    onImportImage: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (FeedPostEntity) -> Unit
) {
    var content by remember(initialPost?.id) { mutableStateOf(initialPost?.content ?: "") }
    var imagePaths by remember(initialPost?.id) {
        mutableStateOf(
            initialPost?.imagePaths
                ?.split("|")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }
    var isImporting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImporting = true
                val imported = uris.mapNotNull { onImportImage(it) }
                if (imported.isNotEmpty()) {
                    imagePaths = imagePaths + imported
                }
                isImporting = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = {
            Text(
                when {
                    initialPost != null && isEnglish -> "Edit post"
                    initialPost != null -> "Sửa bài đăng"
                    isEnglish -> "New post"
                    else -> "Đăng tin mới"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = {
                        Text(if (isEnglish) "Write something..." else "Chia sẻ nội dung bài đăng...")
                    },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Photos (${imagePaths.size})" else "Ảnh đính kèm (${imagePaths.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    TextButton(
                        enabled = !isImporting,
                        onClick = {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isImporting) (if (isEnglish) "Loading..." else "Đang tải...")
                            else (if (isEnglish) "Add photos" else "Chọn ảnh")
                        )
                    }
                }
                if (imagePaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(imagePaths, key = { it }) { path ->
                            Box(modifier = Modifier.size(76.dp)) {
                                DaySpaceSafeImage(
                                    path = path,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                IconButton(
                                    onClick = { imagePaths = imagePaths - path },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(22.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            CircleShape
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isImporting && (content.isNotBlank() || imagePaths.isNotEmpty()),
                onClick = {
                    val base = initialPost ?: FeedPostEntity()
                    onSave(
                        base.copy(
                            content = content.trim(),
                            imagePaths = imagePaths.joinToString("|")
                        )
                    )
                }
            ) {
                Text(
                    if (initialPost != null) (if (isEnglish) "Save" else "Lưu")
                    else (if (isEnglish) "Post" else "Đăng tin")
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isImporting, onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Hủy")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchOverlay(
    state: DaySpaceUiState,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit,
    onOpenFolder: (UtilityFolderType) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit = {},
    onSaveTask: (TaskEntity) -> Unit = {},
    onSaveGoal: (GoalEntity) -> Unit = {},
    onSaveNote: (NoteEntity) -> Unit = {},
    onSaveExpense: (ExpenseEntity) -> Unit = {}
) {
    val isEn = state.isEnglish
    val q = state.searchQuery.trim()
    var inspectingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var inspectingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var inspectingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var inspectingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var inspectingImagePath by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isEn) "Close search" else "Đóng tìm kiếm")
            }
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(if (isEn) "Search tasks, journals, notes, photos..." else "Tìm công việc, nhật ký, ghi chú, ảnh...")
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = if (isEn) "Clear" else "Xóa")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            if (q.isEmpty()) {
                item(key = "search_empty_hint") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "Search across your entire DaySpace" else "Tìm kiếm toàn bộ dữ liệu DaySpace",
                            style = MaterialTheme.typography.titleSmall,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEn) {
                                "${state.tasks.size} tasks · ${state.journals.size} journals · ${state.goals.size} goals · ${state.notes.size} notes · ${state.collectionImages.size} photos"
                            } else {
                                "${state.tasks.size} công việc · ${state.journals.size} nhật ký · ${state.goals.size} mục tiêu · ${state.notes.size} ghi chú · ${state.collectionImages.size} ảnh"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
            } else {
                val matchedPosts = state.feedPosts.filter { it.content.contains(q, true) }
                val matchedTasks = state.tasks.filter { it.title.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true) }
                val matchedJournals = state.journals.filter {
                    it.dateKey.contains(q, true) || it.completedSummary.contains(q, true) || it.freeNotes.contains(q, true) || it.tomorrowGoal1.contains(q, true)
                }
                val matchedNotes = state.notes.filter { it.title.contains(q, true) || it.content.contains(q, true) || it.tags.contains(q, true) }
                val matchedGoals = state.goals.filter { it.title.contains(q, true) || it.description.contains(q, true) }
                val matchedExpenses = state.expenses.filter { it.title.contains(q, true) || it.category.contains(q, true) }
                val matchedImages = state.collectionImages.filter { it.title.contains(q, true) || it.tags.contains(q, true) || it.description.contains(q, true) }
                val totalMatches = matchedPosts.size + matchedTasks.size + matchedJournals.size +
                    matchedNotes.size + matchedGoals.size + matchedExpenses.size + matchedImages.size

                if (totalMatches == 0) {
                    item(key = "search_no_match") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isEn) "No results found for \"$q\"" else "Không tìm thấy kết quả cho \"$q\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }
                } else {
                    item(key = "search_summary") {
                        Text(
                            text = if (isEn) "$totalMatches result(s)" else "$totalMatches kết quả phù hợp",
                            style = MaterialTheme.typography.labelMedium,
                            color = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                items(matchedPosts, key = { "sq_p_${it.id}" }) { p ->
                    OneDriveFileRow(
                        title = p.content.ifBlank { if (isEn) "Photo post" else "Bài đăng ảnh" },
                        subtitle = if (isEn) "Home feed post" else "Bài đăng Trang chủ",
                        icon = Icons.Filled.EditNote,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onClose()
                            onSelectTab(MainTab.HOME)
                        },
                        onMoreClick = {
                            onClose()
                            onSelectTab(MainTab.HOME)
                        }
                    )
                }
                items(matchedTasks, key = { "sq_t_${it.id}" }) { t ->
                    val statusLabel = if (t.status == TaskStatus.DONE.name) {
                        if (isEn) "Done" else "Đã xong"
                    } else {
                        if (isEn) "To do" else "Chưa xong"
                    }
                    OneDriveFileRow(
                        title = t.title,
                        subtitle = if (isEn) "Task · ${t.category} · $statusLabel" else "Công việc · ${t.category} · $statusLabel",
                        icon = Icons.Filled.TaskAlt,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { inspectingTask = t },
                        onMoreClick = {
                            onClose()
                            onOpenFolder(UtilityFolderType.TASKS)
                        }
                    )
                }
                items(matchedJournals, key = { "sq_j_${it.id}" }) { j ->
                    OneDriveFileRow(
                        title = if (isEn) "Journal ${j.dateKey}" else "Nhật ký ${j.dateKey}",
                        subtitle = j.completedSummary.ifBlank { j.freeNotes },
                        icon = Icons.Filled.Book,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onClose()
                            onOpenJournal(j)
                        },
                        onMoreClick = {
                            onClose()
                            onOpenJournal(j)
                        }
                    )
                }
                items(matchedNotes, key = { "sq_n_${it.id}" }) { n ->
                    val folder = when (n.noteType) {
                        "SHOPPING" -> UtilityFolderType.SHOPPING
                        "REMINDER" -> UtilityFolderType.REMINDERS
                        "DOCUMENT" -> UtilityFolderType.DOCUMENTS
                        else -> UtilityFolderType.NOTES
                    }
                    OneDriveFileRow(
                        title = n.title,
                        subtitle = n.folderName,
                        icon = Icons.Filled.Description,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { inspectingNote = n },
                        onMoreClick = {
                            onClose()
                            onOpenFolder(folder)
                        }
                    )
                }
                items(matchedGoals, key = { "sq_g_${it.id}" }) { g ->
                    OneDriveFileRow(
                        title = g.title,
                        subtitle = if (isEn) "Goal · ${g.progressPercent}%" else "Mục tiêu · ${g.progressPercent}%",
                        icon = Icons.Filled.Flag,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { inspectingGoal = g },
                        onMoreClick = {
                            onClose()
                            onSelectTab(MainTab.PLANS)
                        }
                    )
                }
                items(matchedExpenses, key = { "sq_e_${it.id}" }) { e ->
                    OneDriveFileRow(
                        title = e.title,
                        subtitle = "${e.category} · ${if (e.isIncome) "+" else "-"}${e.amount.toLong()}đ",
                        icon = Icons.Filled.AttachMoney,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { inspectingExpense = e },
                        onMoreClick = {
                            onClose()
                            onOpenFolder(UtilityFolderType.EXPENSES)
                        }
                    )
                }
                items(matchedImages, key = { "sq_i_${it.id}" }) { img ->
                    OneDriveFileRow(
                        title = img.title.ifBlank { if (isEn) "Image" else "Hình ảnh" },
                        subtitle = img.tags.ifBlank { if (isEn) "Gallery" else "Bộ sưu tập" },
                        icon = Icons.Filled.AddPhotoAlternate,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            inspectingImagePath = img.localFilePath to img.title.ifBlank { if (isEn) "Gallery Photo" else "Ảnh trong Bộ sưu tập" }
                        },
                        onMoreClick = {
                            onClose()
                            onSelectTab(MainTab.PHOTOS)
                        }
                    )
                }
            }
        }
    }

    inspectingTask?.let { task ->
        var title by remember(task.id) { mutableStateOf(task.title) }
        var desc by remember(task.id) { mutableStateOf(task.description) }
        var isDone by remember(task.id) { mutableStateOf(task.status == TaskStatus.DONE.name) }
        AlertDialog(
            onDismissRequest = { inspectingTask = null },
            title = { Text(if (isEn) "Task Details" else "Chi tiết công việc") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEn) "Title" else "Tiêu đề") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isEn) "Notes" else "Mô tả") },
                        minLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Completed" else "Đã hoàn thành")
                        Switch(
                            checked = isDone,
                            onCheckedChange = { checked ->
                                isDone = checked
                                onToggleTaskDone(task)
                            }
                        )
                    }
                    TextButton(onClick = {
                        inspectingTask = null
                        onClose()
                        onOpenFolder(UtilityFolderType.TASKS)
                    }) {
                        Text(if (isEn) "Open in Workspace" else "Mở trong Không gian")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveTask(
                            task.copy(
                                title = title.trim(),
                                description = desc.trim(),
                                status = if (isDone) TaskStatus.DONE.name else TaskStatus.TODO.name
                            )
                        )
                        inspectingTask = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingTask = null }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }

    inspectingNote?.let { note ->
        var title by remember(note.id) { mutableStateOf(note.title) }
        var content by remember(note.id) { mutableStateOf(note.content) }
        val folder = when (note.noteType) {
            "SHOPPING" -> UtilityFolderType.SHOPPING
            "REMINDER" -> UtilityFolderType.REMINDERS
            "DOCUMENT" -> UtilityFolderType.DOCUMENTS
            else -> UtilityFolderType.NOTES
        }
        AlertDialog(
            onDismissRequest = { inspectingNote = null },
            title = { Text(if (isEn) "Edit Note" else "Chi tiết ghi chú") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEn) "Title" else "Tiêu đề") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text(if (isEn) "Content" else "Nội dung") },
                        minLines = 3
                    )
                    TextButton(onClick = {
                        inspectingNote = null
                        onClose()
                        onOpenFolder(folder)
                    }) {
                        Text(if (isEn) "Open folder" else "Mở thư mục")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveNote(note.copy(title = title.trim(), content = content.trim()))
                        inspectingNote = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingNote = null }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }

    inspectingGoal?.let { goal ->
        PlanGoalEditorDialog(
            initialGoal = goal,
            isEnglish = isEn,
            onDismiss = { inspectingGoal = null },
            onSave = { updated ->
                onSaveGoal(updated)
                inspectingGoal = null
            }
        )
    }

    inspectingExpense?.let { exp ->
        var title by remember(exp.id) { mutableStateOf(exp.title) }
        var amountText by remember(exp.id) {
            mutableStateOf(if (exp.amount % 1.0 == 0.0) exp.amount.toLong().toString() else exp.amount.toString())
        }
        AlertDialog(
            onDismissRequest = { inspectingExpense = null },
            title = { Text(if (isEn) "Transaction" else "Chi tiết giao dịch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEn) "Item" else "Tên khoản") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(if (isEn) "Amount" else "Số tiền") },
                        singleLine = true
                    )
                    TextButton(onClick = {
                        inspectingExpense = null
                        onClose()
                        onOpenFolder(UtilityFolderType.EXPENSES)
                    }) {
                        Text(if (isEn) "Open Expenses" else "Mở sổ Chi tiêu")
                    }
                }
            },
            confirmButton = {
                val parsed = amountText.replace(",", ".").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                Button(
                    enabled = title.isNotBlank() && parsed != null,
                    onClick = {
                        if (parsed != null) {
                            onSaveExpense(exp.copy(title = title.trim(), amount = parsed))
                        }
                        inspectingExpense = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingExpense = null }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }

    inspectingImagePath?.let { (path, title) ->
        AlertDialog(
            onDismissRequest = { inspectingImagePath = null },
            title = { Text(title) },
            text = {
                DaySpaceSafeImage(
                    path = path,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                Button(onClick = {
                    inspectingImagePath = null
                    onClose()
                    onSelectTab(MainTab.PHOTOS)
                }) { Text(if (isEn) "Open Gallery" else "Mở Bộ sưu tập") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingImagePath = null }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }
}
