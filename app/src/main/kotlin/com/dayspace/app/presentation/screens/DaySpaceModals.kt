package com.dayspace.app.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Tag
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.dayspace.app.R
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.usage.ChatGptImportResult
import com.dayspace.app.data.usage.ChatGptShareImporter
import com.dayspace.app.domain.model.CustomGestureLetter
import com.dayspace.app.domain.model.CustomHomeSpace
import com.dayspace.app.domain.model.CustomSpacePurpose
import com.dayspace.app.domain.model.DevTemplate
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.SearchEntityScope
import com.dayspace.app.domain.model.SearchStatusScope
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.containsExternalLink
import com.dayspace.app.domain.model.matchesSearchTags
import com.dayspace.app.domain.model.matchesSearchTerms
import com.dayspace.app.domain.model.parseSearchQuery
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceLottieAnimation
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.FeedMediaLayoutStyle
import com.dayspace.app.ui.components.FeedMediaRenderer
import com.dayspace.app.ui.components.OneDriveFileRow
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.components.decodeFeedMediaPaths
import com.dayspace.app.ui.components.encodeFeedMediaPaths
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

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
    onImportImage: (Uri, String, String, String, Long?, ImageCropSpec?) -> Unit,
    onImportMultipleImages: (List<Uri>, Long?) -> Unit = { _, _ -> },
    onImportFolderAsBoard: (Uri) -> Unit = {},
    onImportCroppedRawImage: suspend (Uri, ImageCropSpec?) -> String? = { uri, _ -> onImportRawImage(uri) },
    onCropSavedRawImage: suspend (String, ImageCropSpec) -> String? = { _, _ -> null }
) {
    val initialDialog = remember(state.selectedTab, state.openFolder, state.activeHomePage, state.customSpaces) {
        if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
            val custom = state.customSpaces.find { it.spaceId == state.activeHomePage }
            when (custom?.purpose) {
                CustomSpacePurpose.TASKS -> CreateActionType.TASK
                CustomSpacePurpose.NOTES -> CreateActionType.NOTE
                else -> CreateActionType.POST
            }
        } else if (state.selectedTab == MainTab.FILES) {
            when (state.openFolder) {
                UtilityFolderType.TASKS -> CreateActionType.TASK
                UtilityFolderType.GOALS -> CreateActionType.GOAL
                UtilityFolderType.EXPENSES -> CreateActionType.EXPENSE
                UtilityFolderType.NOTES,
                UtilityFolderType.SHOPPING,
                UtilityFolderType.REMINDERS,
                UtilityFolderType.DOCUMENTS,
                UtilityFolderType.CODE_SNIPPETS,
                UtilityFolderType.DEV_TOOLS -> CreateActionType.NOTE
                UtilityFolderType.JOURNALS -> CreateActionType.JOURNAL
                UtilityFolderType.SCREEN_TIME,
                null -> null
            }
        } else {
            null
        }
    }

    var activeDialog by remember(state.selectedTab, state.openFolder, state.activeHomePage) { mutableStateOf(initialDialog) }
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

    val isEn = state.isEnglish

    if (activeDialog == null) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 26.dp)
            ) {
                val sheetTitle = when (state.selectedTab) {
                    MainTab.PLANS -> if (isEn) "Add to Plans" else "Thêm vào Kế hoạch"
                    MainTab.PHOTOS -> if (isEn) "Add to Gallery" else "Thêm vào Bộ sưu tập"
                    MainTab.FILES -> if (isEn) "Add to My Space" else "Thêm vào Không gian"
                    else -> if (isEn) "Create in Continental DM" else "Tạo mới trong Continental DM"
                }
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                Spacer(modifier = Modifier.height(6.dp))

                when (state.selectedTab) {
                    MainTab.PLANS -> {
                        CreatePickerRow(
                            icon = Icons.Filled.Flag,
                            title = if (isEn) "New Goal" else "Tạo mục tiêu mới",
                            subtitle = if (isEn) "Break into actionable steps" else "Chia nhỏ thành từng bước dễ thực hiện",
                            staggerIndex = 0
                        ) { activeDialog = CreateActionType.GOAL }
                        CreatePickerRow(
                            icon = Icons.Filled.Repeat,
                            title = if (isEn) "Daily Habit" else "Thói quen hằng ngày",
                            subtitle = if (isEn) "Build streaks with 1-tap check-in" else "Theo dõi chuỗi check-in mỗi ngày",
                            staggerIndex = 1
                        ) { activeDialog = CreateActionType.HABIT }
                        CreatePickerRow(
                            icon = Icons.Filled.Event,
                            title = if (isEn) "Schedule Event" else "Thêm sự kiện / Lịch hẹn",
                            subtitle = if (isEn) "Pin to calendar & timeline" else "Hiển thị trên lịch Tháng và dòng thời gian",
                            staggerIndex = 2
                        ) { activeDialog = CreateActionType.EVENT }
                        CreatePickerRow(
                            icon = Icons.Filled.TaskAlt,
                            title = if (isEn) "New Task" else "Công việc mới",
                            subtitle = if (isEn) "Quick to-do with deadline & priority" else "Đầu việc có hạn chót và mức ưu tiên",
                            staggerIndex = 3
                        ) { activeDialog = CreateActionType.TASK }
                    }
                    MainTab.PHOTOS -> {
                        CreatePickerRow(
                            icon = Icons.Filled.AddPhotoAlternate,
                            title = if (isEn) "Import Multiple Photos" else "Chọn nhiều ảnh từ thư viện",
                            subtitle = if (isEn) "Batch upload straight to Gallery" else "Thêm nhanh hàng loạt ảnh vào Bộ sưu tập",
                            staggerIndex = 0
                        ) {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        CreatePickerRow(
                            icon = Icons.Filled.AddPhotoAlternate,
                            title = if (isEn) "Single Photo with Caption" else "Chọn 1 ảnh (kèm chú thích & thẻ)",
                            subtitle = if (isEn) "Organize into a Board with tags" else "Gắn vào Bảng riêng và thêm #tag",
                            staggerIndex = 1
                        ) {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        CreatePickerRow(
                            icon = Icons.Filled.CameraAlt,
                            title = if (isEn) "Take Photo" else "Chụp ảnh mới bằng Camera",
                            subtitle = if (isEn) "Capture & save directly" else "Chụp nhanh và lưu vào Bộ sưu tập",
                            staggerIndex = 2
                        ) {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) launchCamera()
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                        CreatePickerRow(
                            icon = Icons.Filled.CreateNewFolder,
                            title = if (isEn) "Import Folder as Board" else "Tải thư mục ảnh thành Bảng",
                            subtitle = if (isEn) "Auto-create Boards from folders" else "Tự động phân bảng theo từng thư mục con",
                            staggerIndex = 3
                        ) {
                            folderPicker.launch(null)
                        }
                    }
                    MainTab.FILES -> {
                        CreatePickerRow(
                            icon = Icons.Filled.TaskAlt,
                            title = if (isEn) "New Task" else "Công việc mới",
                            subtitle = if (isEn) "Set priority, deadline & category" else "Đặt ưu tiên, hạn hoàn thành và danh mục",
                            staggerIndex = 0
                        ) { activeDialog = CreateActionType.TASK }
                        CreatePickerRow(
                            icon = Icons.Filled.Book,
                            title = if (isEn) "Write Today's Journal" else "Viết nhật ký hôm nay",
                            subtitle = if (isEn) "Capture thoughts & highlights" else "Ghi lại cảm nhận và thành tựu trong ngày",
                            staggerIndex = 1
                        ) {
                            onDismiss()
                            onOpenJournalToday()
                        }
                        CreatePickerRow(
                            icon = Icons.Filled.Description,
                            title = if (isEn) "Note / List / Reminder" else "Ghi chú / Mua sắm / Việc cần nhớ",
                            subtitle = if (isEn) "Clean distraction-free note editor" else "Soạn ghi chú nhanh hoặc danh sách cần nhớ",
                            staggerIndex = 2
                        ) { activeDialog = CreateActionType.NOTE }
                        CreatePickerRow(
                            icon = Icons.Filled.AttachMoney,
                            title = if (isEn) "Expense / Income" else "Ghi nhận thu / chi",
                            subtitle = if (isEn) "Track spending clearly" else "Theo dõi khoản thu và chi tiêu cá nhân",
                            staggerIndex = 3
                        ) { activeDialog = CreateActionType.EXPENSE }
                    }
                    else -> {
                        CreatePickerRow(
                            icon = Icons.Filled.EditNote,
                            title = if (isEn) "New Post" else "Đăng tin mới",
                            subtitle = if (isEn) "Share status, thoughts & photos to Home" else "Chia sẻ trạng thái, cảm nghĩ & ảnh lên Trang chủ",
                            staggerIndex = 0
                        ) { activeDialog = CreateActionType.POST }
                        CreatePickerRow(
                            icon = Icons.Filled.TaskAlt,
                            title = if (isEn) "New Task" else "Công việc mới",
                            subtitle = if (isEn) "Create to-do with deadline & priority" else "Tạo nhanh đầu việc cần làm hôm nay",
                            staggerIndex = 1
                        ) { activeDialog = CreateActionType.TASK }
                        CreatePickerRow(
                            icon = Icons.Filled.Book,
                            title = if (isEn) "Write Journal" else "Viết nhật ký mới",
                            subtitle = if (isEn) "Reflect on today's moments" else "Lưu lại nhật ký và bài học hôm nay",
                            staggerIndex = 2
                        ) {
                            onDismiss()
                            onOpenJournalToday()
                        }
                        CreatePickerRow(
                            icon = Icons.Filled.Description,
                            title = if (isEn) "Quick Note" else "Ghi chú nhanh",
                            subtitle = if (isEn) "Notes, shopping list or reminder" else "Ghi chú, mua sắm hoặc việc cần nhớ",
                            staggerIndex = 3
                        ) { activeDialog = CreateActionType.NOTE }
                        CreatePickerRow(
                            icon = Icons.Filled.AttachMoney,
                            title = if (isEn) "Expense / Income" else "Ghi nhận thu / chi",
                            subtitle = if (isEn) "Log a personal transaction" else "Cập nhật nhanh số dư chi tiêu",
                            staggerIndex = 4
                        ) { activeDialog = CreateActionType.EXPENSE }
                        CreatePickerRow(
                            icon = Icons.Filled.Flag,
                            title = if (isEn) "Create Goal" else "Tạo mục tiêu",
                            subtitle = if (isEn) "Plan a daily or long-term target" else "Thiết lập kế hoạch ngày hoặc dài hạn",
                            staggerIndex = 5
                        ) { activeDialog = CreateActionType.GOAL }
                        CreatePickerRow(
                            icon = Icons.Filled.AddPhotoAlternate,
                            title = if (isEn) "Add Photo to Gallery" else "Thêm ảnh vào Bộ sưu tập",
                            subtitle = if (isEn) "Pin with title, caption & board" else "Chọn ảnh, đặt chú thích và gắn vào Bảng",
                            staggerIndex = 6
                        ) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                }
            }
        }
    }

    when (activeDialog) {
        CreateActionType.POST -> {
            val activeCustom = state.customSpaces.find { it.spaceId == state.activeHomePage }
            FeedPostComposerDialog(
                initialPost = null,
                isEnglish = isEn,
                displayName = state.settings.displayName,
                avatarPath = state.settings.avatarPath,
                enableMarkdownTools = state.activeHomePage == 3 || activeCustom?.purpose == CustomSpacePurpose.MARKDOWN_ONLY,
                onImportImage = { uri -> onImportRawImage(uri) },
                onImportCroppedImage = onImportCroppedRawImage,
                onCropSavedFile = onCropSavedRawImage,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
                onSave = { post ->
                    onSaveFeedPost(post)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.TASK -> {
            TaskComposerSheet(
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
                onSave = { task ->
                    onSaveTask(task)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.GOAL -> {
            PlanGoalEditorDialog(
                initialGoal = null,
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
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
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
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
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
                onSave = { event ->
                    onSaveEvent(event)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.NOTE -> {
            NoteComposerSheet(
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
                onSave = { note ->
                    onSaveNote(note)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.EXPENSE -> {
            ExpenseComposerSheet(
                isEnglish = isEn,
                onDismiss = {
                    activeDialog = null
                    if (state.selectedTab == MainTab.HOME && state.activeHomePage > 1) {
                        onDismiss()
                    }
                },
                onSave = { expense ->
                    onSaveExpense(expense)
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.PHOTO -> {
            PhotoComposerSheet(
                pendingPhotoUri = pendingPhotoUri,
                collections = state.collections,
                isEnglish = isEn,
                onDismiss = {
                    pendingPhotoUri = null
                    activeDialog = null
                },
                onSave = { title, desc, tags, colId, cropSpec ->
                    pendingPhotoUri?.let { uri ->
                        onImportImage(uri, title, desc, tags, colId, cropSpec)
                    }
                    pendingPhotoUri = null
                    activeDialog = null
                    onDismiss()
                }
            )
        }

        CreateActionType.JOURNAL, null -> {}
    }
}

@Composable
private fun CreatePickerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    staggerIndex: Int = 0,
    onClick: () -> Unit
) {
    StaggeredItemReveal(index = staggerIndex) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bouncyPress(pressedScale = 0.97f)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposerSheetShell(
    title: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    bottomDock: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            // Instagram / Facebook / Threads Top Action Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.textPrimary
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (actionEnabled) {
                        DaySpaceTheme.colors.textPrimary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = actionEnabled, onClick = onConfirm)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (actionEnabled) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            DaySpaceTheme.colors.textSecondary.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                content = content
            )

            if (bottomDock != null) {
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    bottomDock()
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun EditorialBorderlessField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Box(modifier = modifier.fillMaxWidth()) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = textStyle,
                color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.55f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = textStyle.copy(color = DaySpaceTheme.colors.textPrimary),
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(DaySpaceTheme.colors.textPrimary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ComposerSelectPill(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.surfaceSubtle,
        modifier = Modifier
            .border(
                width = 0.75.dp,
                color = if (selected) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.divider,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.surface else DaySpaceTheme.colors.textPrimary
            )
        }
    }
}

@Composable
private fun ComposerAvatarRow(
    displayName: String,
    avatarPath: String,
    badgeLabel: String
) {
    val cleanName = displayName.ifBlank { "Continental DM" }
    val initials = cleanName
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.takeIf { ch -> ch.isLetterOrDigit() }?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "CD" }
    val hasAvatar = avatarPath.isNotBlank() && File(avatarPath).exists()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(DaySpaceTheme.colors.textPrimary),
            contentAlignment = Alignment.Center
        ) {
            if (hasAvatar) {
                AsyncImage(
                    model = File(avatarPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = cleanName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun FeedPostComposerDialog(
    initialPost: FeedPostEntity?,
    isEnglish: Boolean,
    onImportImage: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (FeedPostEntity) -> Unit,
    displayName: String = "",
    avatarPath: String = "",
    enableMarkdownTools: Boolean = false,
    onImportCroppedImage: suspend (Uri, ImageCropSpec?) -> String? = { uri, _ -> onImportImage(uri) },
    onCropSavedFile: suspend (String, ImageCropSpec) -> String? = { _, _ -> null }
) {
    val context = LocalContext.current
    val decodedInitial = remember(initialPost?.id, initialPost?.imagePaths) {
        decodeFeedMediaPaths(initialPost?.imagePaths.orEmpty())
    }
    var content by remember(initialPost?.id) { mutableStateOf(initialPost?.content ?: "") }
    var imagePaths by remember(initialPost?.id) { mutableStateOf(decodedInitial.paths) }
    var mediaLayout by remember(initialPost?.id) { mutableStateOf(decodedInitial.layout) }
    var isImporting by remember { mutableStateOf(false) }
    var pendingCropUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var recroppingPath by remember { mutableStateOf<String?>(null) }
    var chatGptImportStatus by remember { mutableStateOf<String?>(null) }
    var isImportingChatGpt by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingCropUris = uris
        }
    }

    val mdFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { mdText ->
                if (mdText.isNotBlank()) {
                    content = if (content.isBlank()) mdText else "$content\n\n$mdText"
                }
            }
        }
    }

    val headerTitle = when {
        initialPost != null && isEnglish -> "Edit post"
        initialPost != null -> "Chỉnh sửa bài đăng"
        isEnglish -> "New post"
        else -> "Tạo bài viết mới"
    }
    val ctaLabel = when {
        initialPost != null && isEnglish -> "Save"
        initialPost != null -> "Lưu"
        isEnglish -> "Post"
        else -> "Đăng"
    }

    ComposerSheetShell(
        title = headerTitle,
        actionLabel = ctaLabel,
        actionEnabled = !isImporting && (content.isNotBlank() || imagePaths.isNotEmpty()),
        onDismiss = { if (!isImporting) onDismiss() },
        onConfirm = {
            val base = initialPost ?: FeedPostEntity()
            onSave(
                base.copy(
                    content = content.trim(),
                    imagePaths = encodeFeedMediaPaths(imagePaths, mediaLayout)
                )
            )
        },
        bottomDock = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DaySpaceTheme.colors.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Add to your post" else "Thêm vào bài viết",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (enableMarkdownTools) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { mdFilePicker.launch(arrayOf("text/markdown", "text/plain", "*/*")) }
                            ) {
                                Text(
                                    text = ".md",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        val template = "\nYou said: \nChatGPT said: "
                                        content = if (content.isBlank()) template.trimStart() else "$content$template"
                                    }
                            ) {
                                Text(
                                    text = "ChatGPT",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = DaySpaceTheme.colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            val detectedShareUrl = remember(content) { ChatGptShareImporter.extractShareUrl(content) }
                            if (detectedShareUrl != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !isImportingChatGpt) {
                                            isImportingChatGpt = true
                                            chatGptImportStatus = null
                                            scope.launch {
                                                when (val res = ChatGptShareImporter.tryImportShareLink(detectedShareUrl)) {
                                                    is ChatGptImportResult.Success -> {
                                                        content = "$content\n\n${res.formattedMarkdown}"
                                                        chatGptImportStatus = null
                                                    }
                                                    is ChatGptImportResult.Rejected -> {
                                                        chatGptImportStatus = if (isEnglish) res.reasonEn else res.reasonVi
                                                    }
                                                }
                                                isImportingChatGpt = false
                                            }
                                        }
                                ) {
                                    Text(
                                        text = if (isImportingChatGpt) {
                                            if (isEnglish) "Checking..." else "Đang thử..."
                                        } else {
                                            if (isEnglish) "Read link" else "Đọc link"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isImporting) {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = DaySpaceTheme.colors.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isImporting && isEnglish -> "Loading..."
                                    isImporting -> "Đang tải..."
                                    imagePaths.isNotEmpty() && isEnglish -> "Add photos (${imagePaths.size})"
                                    imagePaths.isNotEmpty() -> "Thêm ảnh (${imagePaths.size})"
                                    isEnglish -> "Photos"
                                    else -> "Chọn ảnh"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                        }
                    }
                    }
                }
            }
        }
    ) {
        ComposerAvatarRow(
            displayName = displayName.ifBlank { if (isEnglish) "You" else "Bạn" },
            avatarPath = avatarPath,
            badgeLabel = if (enableMarkdownTools) {
                if (isEnglish) "3 Modes: AI Link · Code MD · .md File" else "3 chế độ: Link AI · Code MD · File .md"
            } else {
                if (isEnglish) "Personal feed · Private" else "Bảng tin cá nhân · Riêng tư"
            }
        )
        if (enableMarkdownTools) {
            var selectedMode by remember { mutableIntStateOf(0) }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to (if (isEnglish) "1. ChatGPT / Gemini" else "1. Link ChatGPT / Gemini"),
                    1 to (if (isEnglish) "2. Code Markdown" else "2. Code Markdown"),
                    2 to (if (isEnglish) "3. File .md" else "3. File Markdown")
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            when (selectedMode) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val tpl = "You said: \nChatGPT said: "
                            content = if (content.isBlank()) tpl else "$content\n\n$tpl"
                        }) {
                            Text(if (isEnglish) "Insert AI Q&A" else "Chèn mẫu hỏi đáp AI")
                        }
                        val detectedShareUrl = remember(content) { ChatGptShareImporter.extractShareUrl(content) }
                        if (detectedShareUrl != null) {
                            Button(
                                enabled = !isImportingChatGpt,
                                onClick = {
                                    isImportingChatGpt = true
                                    chatGptImportStatus = null
                                    scope.launch {
                                        when (val res = ChatGptShareImporter.tryImportShareLink(detectedShareUrl)) {
                                            is ChatGptImportResult.Success -> {
                                                content = "$content\n\n${res.formattedMarkdown}"
                                                chatGptImportStatus = null
                                            }
                                            is ChatGptImportResult.Rejected -> {
                                                chatGptImportStatus = if (isEnglish) res.reasonEn else res.reasonVi
                                            }
                                        }
                                        isImportingChatGpt = false
                                    }
                                }
                            ) {
                                Text(
                                    if (isImportingChatGpt) {
                                        if (isEnglish) "Checking..." else "Đang đọc..."
                                    } else {
                                        if (isEnglish) "Read AI Link" else "Đọc link AI"
                                    }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val snippet = "\n```kotlin\n// code\n```\n"
                            content = if (content.isBlank()) snippet.trimStart() else "$content$snippet"
                        }) {
                            Text("```Code```")
                        }
                        OutlinedButton(onClick = {
                            val tbl = "\n| Cột 1 | Cột 2 |\n|---|---|\n| A | B |\n"
                            content = if (content.isBlank()) tbl.trimStart() else "$content$tbl"
                        }) {
                            Text(if (isEnglish) "Table" else "Bảng MD")
                        }
                    }
                }
                2 -> {
                    Button(onClick = { mdFilePicker.launch(arrayOf("text/markdown", "text/plain", "*/*")) }) {
                        Text(if (isEnglish) "Choose .md file" else "Chọn file .md từ máy")
                    }
                }
            }
        }
        chatGptImportStatus?.let { rejectionMsg ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = rejectionMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        EditorialBorderlessField(
            value = content,
            onValueChange = { content = it },
            placeholder = if (isEnglish) "What's on your mind?" else "Bạn đang nghĩ gì thế?",
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                lineHeight = 25.sp
            ),
            modifier = Modifier.heightIn(min = 100.dp)
        )

        if (imagePaths.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            if (imagePaths.size >= 2) {
                Text(
                    text = if (isEnglish) "Display layout" else "Kiểu hiển thị nhiều ảnh",
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FeedMediaLayoutStyle.entries, key = { it.id }) { style ->
                        ComposerSelectPill(
                            label = if (isEnglish) style.labelEn else style.labelVi,
                            selected = mediaLayout == style,
                            onClick = { mediaLayout = style }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Live interactive preview matching how the post renders on Home
            FeedMediaRenderer(
                paths = imagePaths,
                layout = mediaLayout,
                onImageClick = { idx ->
                    imagePaths.getOrNull(idx)?.let { recroppingPath = it }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Per-photo quick crop / remove strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(imagePaths, key = { idx, p -> "thumb_${idx}_$p" }) { idx, path ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle,
                        modifier = Modifier.border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isEnglish) "Photo ${idx + 1}" else "Ảnh ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Filled.Crop,
                                contentDescription = if (isEnglish) "Crop" else "Cắt vùng",
                                tint = DaySpaceTheme.colors.textPrimary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .clickable { recroppingPath = path }
                            )
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isEnglish) "Remove" else "Bỏ",
                                tint = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .clickable { imagePaths = imagePaths - path }
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingCropUris.isNotEmpty()) {
        MultiPhotoCropSheet(
            uris = pendingCropUris,
            isEnglish = isEnglish,
            isBusy = isImporting,
            onDismiss = { if (!isImporting) pendingCropUris = emptyList() },
            onConfirmAll = { specsByIndex ->
                val urisSnapshot = pendingCropUris
                scope.launch {
                    isImporting = true
                    val imported = urisSnapshot.mapIndexedNotNull { idx, uri ->
                        onImportCroppedImage(uri, specsByIndex[idx])
                    }
                    if (imported.isNotEmpty()) {
                        imagePaths = imagePaths + imported
                        if (imagePaths.size >= 2 && initialPost == null) {
                            mediaLayout = FeedMediaLayoutStyle.STAGGERED
                        }
                    }
                    isImporting = false
                    pendingCropUris = emptyList()
                }
            }
        )
    }

    recroppingPath?.let { targetPath ->
        SingleFileCropSheet(
            imagePath = targetPath,
            isEnglish = isEnglish,
            isBusy = isImporting,
            onDismiss = { if (!isImporting) recroppingPath = null },
            onConfirmCrop = { spec ->
                scope.launch {
                    isImporting = true
                    val newPath = onCropSavedFile(targetPath, spec)
                    if (!newPath.isNullOrBlank()) {
                        imagePaths = imagePaths.map { if (it == targetPath) newPath else it }
                    }
                    isImporting = false
                    recroppingPath = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskComposerSheet(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (isEnglish) "Personal" else "Cá nhân") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM.name) }
    var isImportant by remember { mutableStateOf(false) }
    var deadlineKey by remember { mutableStateOf("TODAY") } // TODAY, TOMORROW, WEEKEND, NONE
    var showCustomCategory by remember { mutableStateOf(false) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val resolvedDueMillis: Long? = remember(deadlineKey, today) {
        when (deadlineKey) {
            "TODAY" -> today.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
            "TOMORROW" -> today.plusDays(1).atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
            "WEEKEND" -> {
                val daysUntilSat = ((DayOfWeek.SATURDAY.value - today.dayOfWeek.value) + 7) % 7
                today.plusDays(daysUntilSat.toLong().coerceAtLeast(1L)).atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
            }
            else -> null
        }
    }

    ComposerSheetShell(
        title = if (isEnglish) "New Task" else "Công việc mới",
        actionLabel = if (isEnglish) "Create" else "Tạo việc",
        actionEnabled = title.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                TaskEntity(
                    title = title.trim(),
                    description = desc.trim(),
                    category = category.trim().ifBlank { if (isEnglish) "Personal" else "Cá nhân" },
                    priority = priority,
                    dueDate = resolvedDueMillis,
                    isImportant = isImportant
                )
            )
        }
    ) {
        EditorialBorderlessField(
            value = title,
            onValueChange = { title = it },
            placeholder = if (isEnglish) "What needs to be done?" else "Bạn cần hoàn thành việc gì?",
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            ),
            singleLine = false
        )

        Spacer(modifier = Modifier.height(10.dp))

        EditorialBorderlessField(
            value = desc,
            onValueChange = { desc = it },
            placeholder = if (isEnglish) "Add notes, steps, or context..." else "Thêm mô tả, chi tiết hoặc ghi chú nhanh...",
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                lineHeight = 21.sp
            ),
            modifier = Modifier.heightIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        Spacer(modifier = Modifier.height(14.dp))

        // Deadline pills
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp), tint = DaySpaceTheme.colors.textSecondary)
            Text(
                text = if (isEnglish) "Deadline" else "Hạn hoàn thành",
                style = MaterialTheme.typography.labelMedium,
                color = DaySpaceTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "TODAY" to (if (isEnglish) "Today" else "Hôm nay"),
                "TOMORROW" to (if (isEnglish) "Tomorrow" else "Ngày mai"),
                "WEEKEND" to (if (isEnglish) "This weekend" else "Cuối tuần"),
                "NONE" to (if (isEnglish) "No deadline" else "Không hạn")
            ).forEach { (key, label) ->
                ComposerSelectPill(
                    label = label,
                    selected = deadlineKey == key,
                    onClick = { deadlineKey = key }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Priority & Star Importance
        Text(
            text = if (isEnglish) "Priority & Importance" else "Mức ưu tiên & Quan trọng",
            style = MaterialTheme.typography.labelMedium,
            color = DaySpaceTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TaskPriority.entries.forEach { p ->
                val dot = when (p) {
                    TaskPriority.HIGH -> Color(0xFFD13438)
                    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primary
                    TaskPriority.LOW -> DaySpaceTheme.colors.textSecondary
                }
                ComposerSelectPill(
                    label = if (isEnglish) p.labelEn else p.labelVi,
                    selected = priority == p.name,
                    dotColor = dot,
                    onClick = { priority = p.name }
                )
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isImportant) Color(0xFFFFF4CE) else DaySpaceTheme.colors.surfaceSubtle,
                modifier = Modifier
                    .border(
                        width = 0.75.dp,
                        color = if (isImportant) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.divider,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { isImportant = !isImportant }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isImportant) Icons.Filled.Star else Icons.Filled.StarOutline,
                        contentDescription = null,
                        tint = if (isImportant) Color(0xFFD97706) else DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isEnglish) "Important" else "Quan trọng",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isImportant) FontWeight.SemiBold else FontWeight.Medium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Category quick pills
        Text(
            text = if (isEnglish) "Category" else "Danh mục",
            style = MaterialTheme.typography.labelMedium,
            color = DaySpaceTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        val presets = if (isEnglish) {
            listOf("Personal", "Work", "Study", "Health")
        } else {
            listOf("Cá nhân", "Công việc", "Học tập", "Sức khỏe")
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                ComposerSelectPill(
                    label = preset,
                    selected = !showCustomCategory && category == preset,
                    onClick = {
                        showCustomCategory = false
                        category = preset
                    }
                )
            }
            ComposerSelectPill(
                label = if (isEnglish) "+ Custom" else "+ Khác",
                selected = showCustomCategory,
                onClick = { showCustomCategory = !showCustomCategory }
            )
        }
        if (showCustomCategory) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(if (isEnglish) "Custom category" else "Nhập danh mục riêng") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteComposerSheet(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var noteType by remember { mutableStateOf("NOTE") }
    var tags by remember { mutableStateOf("") }

    ComposerSheetShell(
        title = if (isEnglish) "New Note" else "Ghi chú & Tiện ích",
        actionLabel = if (isEnglish) "Save" else "Lưu",
        actionEnabled = title.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            val folder = when (noteType) {
                "SHOPPING" -> "Danh sách mua sắm"
                "REMINDER" -> "Việc cần nhớ"
                "DOCUMENT" -> "Tài liệu cá nhân"
                "SNIPPET" -> "Code Snippets"
                else -> "Ghi chú"
            }
            onSave(
                NoteEntity(
                    title = title.trim(),
                    content = content.trim(),
                    noteType = noteType,
                    folderName = folder,
                    tags = tags.trim()
                )
            )
        }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "NOTE" to (if (isEnglish) "Note" else "Ghi chú"),
                "SNIPPET" to "Code Snippet",
                "SHOPPING" to (if (isEnglish) "Shopping" else "Mua sắm"),
                "REMINDER" to (if (isEnglish) "Reminder" else "Việc cần nhớ"),
                "DOCUMENT" to (if (isEnglish) "Document" else "Tài liệu")
            ).forEach { (k, label) ->
                ComposerSelectPill(
                    label = label,
                    selected = noteType == k,
                    onClick = { noteType = k }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DevTemplate.entries.forEach { tpl ->
                FilterChip(
                    selected = false,
                    onClick = {
                        noteType = tpl.defaultNoteType
                        if (title.isBlank()) title = tpl.titleSuggestion(isEnglish)
                        content = tpl.bodyTemplate(isEnglish)
                        if (tags.isBlank()) tags = tpl.defaultTags
                    },
                    label = { Text(if (isEnglish) tpl.labelEn else tpl.labelVi) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        EditorialBorderlessField(
            value = title,
            onValueChange = { title = it },
            placeholder = if (isEnglish) "Title..." else "Tiêu đề...",
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        EditorialBorderlessField(
            value = content,
            onValueChange = { content = it },
            placeholder = if (isEnglish) "Write notes or ```kotlin code..." else "Viết ghi chú hoặc khối ```kotlin code...",
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = if (noteType == "SNIPPET") FontFamily.Monospace else FontFamily.Default,
                fontSize = if (noteType == "SNIPPET") 13.5.sp else 15.sp,
                lineHeight = 22.sp
            ),
            modifier = Modifier.heightIn(min = 120.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = DaySpaceTheme.colors.textSecondary)
            EditorialBorderlessField(
                value = tags,
                onValueChange = { tags = it },
                placeholder = if (isEnglish) "Tags (e.g. #work, #ideas)" else "Thẻ gắn nhanh (vd: #hoctap, #muasam)",
                textStyle = MaterialTheme.typography.bodyMedium,
                singleLine = true
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseComposerSheet(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (isEnglish) "Food" else "Ăn uống") }
    var isIncome by remember { mutableStateOf(false) }

    val parsedAmount = amountText.replace(",", ".").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }

    ComposerSheetShell(
        title = if (isEnglish) "New Transaction" else "Ghi nhận thu / chi",
        actionLabel = if (isEnglish) "Save" else "Lưu",
        actionEnabled = title.isNotBlank() && parsedAmount != null,
        onDismiss = onDismiss,
        onConfirm = {
            if (parsedAmount != null) {
                onSave(
                    ExpenseEntity(
                        title = title.trim(),
                        amount = parsedAmount,
                        isIncome = isIncome,
                        category = category.trim()
                    )
                )
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ComposerSelectPill(
                label = if (isEnglish) "Expense" else "Chi tiêu",
                selected = !isIncome,
                dotColor = MaterialTheme.colorScheme.error,
                onClick = { isIncome = false }
            )
            ComposerSelectPill(
                label = if (isEnglish) "Income" else "Thu nhập",
                selected = isIncome,
                dotColor = DaySpaceTheme.colors.success,
                onClick = { isIncome = true }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            EditorialBorderlessField(
                value = amountText,
                onValueChange = { amountText = it },
                placeholder = "0",
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "VNĐ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        Spacer(modifier = Modifier.height(12.dp))

        EditorialBorderlessField(
            value = title,
            onValueChange = { title = it },
            placeholder = if (isEnglish) "Transaction title (e.g. Coffee, Salary...)" else "Tên khoản (vd: Cà phê sáng, Tiền lương...)",
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isEnglish) "Category" else "Danh mục",
            style = MaterialTheme.typography.labelMedium,
            color = DaySpaceTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        val presets = if (isIncome) {
            if (isEnglish) listOf("Salary", "Bonus", "Freelance", "Other")
            else listOf("Lương", "Thưởng", "Làm thêm", "Khác")
        } else {
            if (isEnglish) listOf("Food", "Transport", "Shopping", "Bills")
            else listOf("Ăn uống", "Di chuyển", "Mua sắm", "Hóa đơn")
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                ComposerSelectPill(
                    label = preset,
                    selected = category == preset,
                    onClick = { category = preset }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoComposerSheet(
    pendingPhotoUri: Uri?,
    collections: List<com.dayspace.app.data.database.CollectionEntity>,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, tags: String, collectionId: Long?, cropSpec: ImageCropSpec?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var selectedColId by remember { mutableStateOf<Long?>(collections.firstOrNull()?.id) }
    var cropSpec by remember(pendingPhotoUri) { mutableStateOf(ImageCropSpec()) }

    ComposerSheetShell(
        title = if (isEnglish) "Save to Gallery" else "Chọn vùng ảnh & Lưu",
        actionLabel = if (isEnglish) "Save" else "Lưu ảnh",
        actionEnabled = pendingPhotoUri != null,
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                title.trim(),
                desc.trim(),
                tags.trim(),
                selectedColId,
                if (cropSpec.isIdentity) null else cropSpec
            )
        }
    ) {
        if (pendingPhotoUri != null) {
            ImageCropEditorBlock(
                imageModel = pendingPhotoUri,
                cropSpec = cropSpec,
                isEnglish = isEnglish,
                onCropChange = { cropSpec = it }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        EditorialBorderlessField(
            value = title,
            onValueChange = { title = it },
            placeholder = if (isEnglish) "Photo title..." else "Tiêu đề ảnh...",
            textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        EditorialBorderlessField(
            value = desc,
            onValueChange = { desc = it },
            placeholder = if (isEnglish) "Write a caption..." else "Viết chú thích cho bức ảnh...",
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.heightIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = DaySpaceTheme.colors.textSecondary)
            EditorialBorderlessField(
                value = tags,
                onValueChange = { tags = it },
                placeholder = if (isEnglish) "Tags (#travel, #mood...)" else "Thẻ (#kyniem, #camhung...)",
                textStyle = MaterialTheme.typography.bodyMedium,
                singleLine = true
            )
        }

        if (collections.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isEnglish) "Board" else "Lưu vào Bảng",
                style = MaterialTheme.typography.labelMedium,
                color = DaySpaceTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                collections.forEach { col ->
                    ComposerSelectPill(
                        label = col.name,
                        selected = selectedColId == col.id,
                        onClick = { selectedColId = col.id }
                    )
                }
            }
        }
    }
}

private data class CropAspectOption(
    val ratio: Float?,
    val labelVi: String,
    val labelEn: String
)

private val CROP_ASPECT_OPTIONS = listOf(
    CropAspectOption(null, "Gốc", "Original"),
    CropAspectOption(1f, "1:1", "1:1"),
    CropAspectOption(0.8f, "4:5", "4:5"),
    CropAspectOption(16f / 9f, "16:9", "16:9")
)

@Composable
private fun ImageCropEditorBlock(
    imageModel: Any,
    cropSpec: ImageCropSpec,
    isEnglish: Boolean,
    onCropChange: (ImageCropSpec) -> Unit
) {
    var srcRatio by remember(imageModel) { mutableFloatStateOf(1f) }
    val frameRatio = (cropSpec.aspectRatio ?: srcRatio).coerceIn(0.62f, 1.85f)
    val density = LocalDensity.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141414)),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .padding(10.dp)
                    .aspectRatio(frameRatio)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                    .pointerInput(frameRatio, srcRatio) {
                        detectTransformGestures { _, pan, zoomDelta, _ ->
                            val nextZoom = (cropSpec.zoom * zoomDelta).coerceIn(1f, 4f)
                            val boxW = size.width.toFloat().coerceAtLeast(1f)
                            val boxH = size.height.toFloat().coerceAtLeast(1f)
                            val baseW = if (srcRatio > frameRatio) boxH * srcRatio else boxW
                            val baseH = if (srcRatio > frameRatio) boxH else boxW / srcRatio
                            val slackX = max(12f, (baseW * nextZoom - boxW) / 2f)
                            val slackY = max(12f, (baseH * nextZoom - boxH) / 2f)
                            val nextPanX = (cropSpec.panXFraction + pan.x / slackX).coerceIn(-1f, 1f)
                            val nextPanY = (cropSpec.panYFraction + pan.y / slackY).coerceIn(-1f, 1f)
                            onCropChange(
                                cropSpec.copy(
                                    panXFraction = nextPanX,
                                    panYFraction = nextPanY,
                                    zoom = nextZoom
                                )
                            )
                        }
                    }
            ) {
                val boxWPx = with(density) { maxWidth.toPx() }
                val boxHPx = with(density) { maxHeight.toPx() }
                val baseImgW = if (srcRatio > frameRatio) boxHPx * srcRatio else boxWPx
                val baseImgH = if (srcRatio > frameRatio) boxHPx else boxWPx / srcRatio
                val zoomScale = cropSpec.zoom.coerceIn(1f, 4f)
                val coverRatioX = (baseImgW / boxWPx.coerceAtLeast(1f))
                val coverRatioY = (baseImgH / boxHPx.coerceAtLeast(1f))
                val slackX = max(0f, (baseImgW * zoomScale - boxWPx) / 2f)
                val slackY = max(0f, (baseImgH * zoomScale - boxHPx) / 2f)

                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    onSuccess = { state ->
                        val s = state.painter.intrinsicSize
                        if (s.width > 0f && s.height > 0f) {
                            srcRatio = s.width / s.height
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = coverRatioX * zoomScale
                            scaleY = coverRatioY * zoomScale
                            translationX = cropSpec.panXFraction * slackX
                            translationY = cropSpec.panYFraction * slackY
                        }
                )

                // Rule of thirds grid overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineColor = Color.White.copy(alpha = 0.34f)
                    val stroke = 0.75.dp.toPx()
                    for (i in 1..2) {
                        val x = size.width * (i / 3f)
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                        val y = size.height * (i / 3f)
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (isEnglish) "Drag or pinch to adjust frame" else "Kéo hoặc chụm 2 ngón để chọn vùng ảnh",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CROP_ASPECT_OPTIONS.forEach { opt ->
                    val isSelected = if (opt.ratio == null) {
                        cropSpec.aspectRatio == null
                    } else {
                        cropSpec.aspectRatio != null && kotlin.math.abs(cropSpec.aspectRatio - opt.ratio) < 0.02f
                    }
                    ComposerSelectPill(
                        label = if (isEnglish) opt.labelEn else opt.labelVi,
                        selected = isSelected,
                        onClick = {
                            onCropChange(
                                ImageCropSpec(
                                    aspectRatio = opt.ratio,
                                    panXFraction = 0f,
                                    panYFraction = 0f,
                                    zoom = 1f
                                )
                            )
                        }
                    )
                }
            }

            if (!cropSpec.isIdentity) {
                IconButton(
                    onClick = { onCropChange(ImageCropSpec()) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = if (isEnglish) "Reset crop" else "Đặt lại",
                        tint = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiPhotoCropSheet(
    uris: List<Uri>,
    isEnglish: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmAll: (Map<Int, ImageCropSpec>) -> Unit
) {
    var selectedIdx by remember(uris) { mutableIntStateOf(0) }
    val specs = remember(uris) { mutableStateMapOf<Int, ImageCropSpec>() }
    val activeSpec = specs[selectedIdx] ?: ImageCropSpec()

    ComposerSheetShell(
        title = if (uris.size > 1) {
            if (isEnglish) "Frame photos (${selectedIdx + 1}/${uris.size})" else "Chọn vùng ảnh (${selectedIdx + 1}/${uris.size})"
        } else {
            if (isEnglish) "Adjust frame" else "Chọn vùng ảnh hiển thị"
        },
        actionLabel = when {
            isBusy && isEnglish -> "Saving..."
            isBusy -> "Đang lưu..."
            uris.size > 1 && isEnglish -> "Apply (${uris.size})"
            uris.size > 1 -> "Xong (${uris.size})"
            isEnglish -> "Done"
            else -> "Xong"
        },
        actionEnabled = !isBusy,
        onDismiss = onDismiss,
        onConfirm = { onConfirmAll(specs.toMap()) }
    ) {
        if (uris.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(uris, key = { idx, uri -> "${idx}_$uri" }) { idx, uri ->
                    val isCurrent = idx == selectedIdx
                    val isEdited = specs[idx]?.isIdentity == false
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isCurrent) 2.dp else 0.75.dp,
                                color = if (isCurrent) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.divider,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedIdx = idx }
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isEdited) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(DaySpaceTheme.colors.success)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        ImageCropEditorBlock(
            imageModel = uris[selectedIdx],
            cropSpec = activeSpec,
            isEnglish = isEnglish,
            onCropChange = { specs[selectedIdx] = it }
        )
    }
}

@Composable
private fun SingleFileCropSheet(
    imagePath: String,
    isEnglish: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmCrop: (ImageCropSpec) -> Unit
) {
    var spec by remember(imagePath) { mutableStateOf(ImageCropSpec()) }

    ComposerSheetShell(
        title = if (isEnglish) "Re-frame photo" else "Chọn lại vùng ảnh hiển thị",
        actionLabel = if (isBusy) (if (isEnglish) "Cropping..." else "Đang cắt...") else (if (isEnglish) "Apply" else "Áp dụng"),
        actionEnabled = !isBusy && !spec.isIdentity,
        onDismiss = onDismiss,
        onConfirm = { onConfirmCrop(spec) }
    ) {
        ImageCropEditorBlock(
            imageModel = File(imagePath),
            cropSpec = spec,
            isEnglish = isEnglish,
            onCropChange = { spec = it }
        )
    }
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
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isEn) "Command Palette & Global Search" else "Tìm kiếm & Lệnh lọc nhanh (Command Palette)",
                            style = MaterialTheme.typography.titleSmall,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        DaySpaceLottieAnimation(
                            rawRes = R.raw.lottie_empty_space,
                            size = 74.dp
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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("@code", "@task is:todo", "@link", "@journal", "is:starred", "#bug").forEach { cmd ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onQueryChange("$cmd ") },
                                    label = { Text(cmd, fontFamily = FontFamily.Monospace) }
                                )
                            }
                        }
                    }
                }
            } else {
                val parsed = parseSearchQuery(q)
                val includePosts = parsed.scope == null || parsed.scope == SearchEntityScope.POST || parsed.scope == SearchEntityScope.LINK
                val includeTasks = parsed.scope == null || parsed.scope == SearchEntityScope.TASK || parsed.scope == SearchEntityScope.LINK
                val includeJournals = parsed.scope == null || parsed.scope == SearchEntityScope.JOURNAL || parsed.scope == SearchEntityScope.LINK
                val includeNotes = parsed.scope == null || parsed.scope == SearchEntityScope.NOTE || parsed.scope == SearchEntityScope.CODE || parsed.scope == SearchEntityScope.LINK
                val includeGoals = parsed.scope == null || parsed.scope == SearchEntityScope.GOAL
                val includeExpenses = parsed.scope == null || parsed.scope == SearchEntityScope.EXPENSE
                val includePhotos = parsed.scope == null || parsed.scope == SearchEntityScope.PHOTO

                val matchedPosts = if (!includePosts || parsed.status != null || parsed.onlyStarred) emptyList() else {
                    state.feedPosts.filter { post ->
                        (parsed.scope != SearchEntityScope.LINK || containsExternalLink(post.content)) &&
                            matchesSearchTerms(post.content, parsed.freeTerms) &&
                            matchesSearchTags("", post.content, parsed.tags)
                    }
                }
                val matchedTasks = if (!includeTasks) emptyList() else {
                    state.tasks.filter { t ->
                        val statusOk = when (parsed.status) {
                            SearchStatusScope.TODO -> t.status != TaskStatus.DONE.name && t.status != TaskStatus.FAILED.name
                            SearchStatusScope.DONE -> t.status == TaskStatus.DONE.name
                            SearchStatusScope.FAILED -> t.status == TaskStatus.FAILED.name
                            null -> true
                        }
                        val starOk = !parsed.onlyStarred || t.isImportant
                        val linkOk = parsed.scope != SearchEntityScope.LINK || containsExternalLink(t.description) || containsExternalLink(t.title)
                        val hay = "${t.title} ${t.category} ${t.description} ${t.tags}"
                        statusOk && starOk && linkOk &&
                            matchesSearchTerms(hay, parsed.freeTerms) &&
                            matchesSearchTags(t.tags, hay, parsed.tags)
                    }
                }
                val matchedJournals = if (!includeJournals || parsed.status != null) emptyList() else {
                    state.journals.filter { j ->
                        val starOk = !parsed.onlyStarred || j.rating >= 4
                        val hay = "${j.dateKey} ${j.completedSummary} ${j.freeNotes} ${j.lessonsLearned} ${j.tomorrowGoal1}"
                        val linkOk = parsed.scope != SearchEntityScope.LINK || containsExternalLink(hay)
                        starOk && linkOk &&
                            matchesSearchTerms(hay, parsed.freeTerms) &&
                            matchesSearchTags("", hay, parsed.tags)
                    }
                }
                val matchedNotes = if (!includeNotes || parsed.status != null) emptyList() else {
                    state.notes.filter { n ->
                        val codeOk = parsed.scope != SearchEntityScope.CODE || n.noteType == "SNIPPET" || n.content.contains("```")
                        val starOk = !parsed.onlyStarred || n.isStarred
                        val hay = "${n.title} ${n.content} ${n.tags} ${n.folderName}"
                        val linkOk = parsed.scope != SearchEntityScope.LINK || containsExternalLink(hay)
                        codeOk && starOk && linkOk &&
                            matchesSearchTerms(hay, parsed.freeTerms) &&
                            matchesSearchTags(n.tags, hay, parsed.tags)
                    }
                }
                val matchedGoals = if (!includeGoals) emptyList() else {
                    state.goals.filter { g ->
                        val statusOk = when (parsed.status) {
                            SearchStatusScope.DONE -> g.status == TaskStatus.DONE.name || g.progressPercent >= 100
                            SearchStatusScope.TODO -> g.status != TaskStatus.DONE.name && g.progressPercent < 100
                            SearchStatusScope.FAILED -> g.status == TaskStatus.FAILED.name
                            null -> true
                        }
                        val starOk = !parsed.onlyStarred || g.isStarred
                        val hay = "${g.title} ${g.description}"
                        statusOk && starOk &&
                            matchesSearchTerms(hay, parsed.freeTerms) &&
                            matchesSearchTags("", hay, parsed.tags)
                    }
                }
                val matchedExpenses = if (!includeExpenses || parsed.status != null || parsed.onlyStarred || parsed.tags.isNotEmpty()) emptyList() else {
                    state.expenses.filter { e ->
                        matchesSearchTerms("${e.title} ${e.category} ${e.note}", parsed.freeTerms)
                    }
                }
                val matchedImages = if (!includePhotos || parsed.status != null) emptyList() else {
                    state.collectionImages.filter { img ->
                        val starOk = !parsed.onlyStarred || img.isFavorite || img.isPinned
                        val hay = "${img.title} ${img.tags} ${img.description}"
                        starOk &&
                            matchesSearchTerms(hay, parsed.freeTerms) &&
                            matchesSearchTags(img.tags, hay, parsed.tags)
                    }
                }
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
                        "SNIPPET" -> UtilityFolderType.CODE_SNIPPETS
                        else -> UtilityFolderType.NOTES
                    }
                    OneDriveFileRow(
                        title = n.title,
                        subtitle = n.folderName,
                        icon = if (n.noteType == "SNIPPET") Icons.Filled.Code else Icons.Filled.Description,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomHomeSpaceDesignerDialog(
    usedLetters: Set<CustomGestureLetter>,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, purpose: CustomSpacePurpose, letter: CustomGestureLetter) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedPurpose by remember { mutableStateOf(CustomSpacePurpose.FEED_ONLY) }
    val availableLetters = CustomGestureLetter.entries.filter { it !in usedLetters }
        .ifEmpty { CustomGestureLetter.entries }
    var selectedLetter by remember { mutableStateOf(availableLetters.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEnglish) "Design Custom Space" else "Tự thiết kế trang riêng",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEnglish) "Space name" else "Tên trang của bạn") },
                    placeholder = { Text(if (isEnglish) "e.g. Quick Ideas" else "VD: Ý tưởng nhanh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (isEnglish) "What is this space for?" else "Trang này bạn để làm gì?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomSpacePurpose.entries.forEach { purpose ->
                        FilterChip(
                            selected = selectedPurpose == purpose,
                            onClick = { selectedPurpose = purpose },
                            label = { Text(if (isEnglish) purpose.labelEn else purpose.labelVi) }
                        )
                    }
                }

                Text(
                    text = if (isEnglish) "Draw which letter to launch?" else "Chọn chữ cái vẽ để khởi động:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableLetters.forEach { letter ->
                        FilterChip(
                            selected = selectedLetter == letter,
                            onClick = { selectedLetter = letter },
                            label = { Text(letter.letter, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name.trim(), selectedPurpose, selectedLetter) }
            ) {
                Text(if (isEnglish) "Create & Open" else "Tạo & Mở ngay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Hủy")
            }
        }
    )
}
