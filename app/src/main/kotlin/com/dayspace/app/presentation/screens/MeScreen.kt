package com.dayspace.app.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.dayspace.app.data.notification.DailyNotificationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.R
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.DaySpaceLottieAnimation
import com.dayspace.app.ui.components.DaySpaceMotionSpecs
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.theme.DaySpaceTheme
import com.dayspace.app.ui.theme.OneDriveBlue
import com.dayspace.app.ui.theme.OneDriveErrorRed
import com.dayspace.app.ui.theme.OneDrivePinPadLight
import com.dayspace.app.ui.theme.OneDriveTextPrimaryLight
import com.dayspace.app.ui.theme.OneDriveTextSecondaryLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(
    state: DaySpaceUiState,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onUpdateAvatar: (Uri) -> Unit,
    onClearAvatar: () -> Unit,
    onSeedStarterData: () -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String) -> Unit,
    onExportZipBackup: (Uri) -> Unit,
    onImportZipBackup: (Uri, Boolean) -> Unit,
    onRestoreNote: (NoteEntity) -> Unit,
    onDeleteNotePermanently: (NoteEntity) -> Unit,
    onClearAllData: () -> Unit,
    onCheckUpdate: () -> Unit = {},
    onUpdatePinCode: (String) -> Unit = { pin -> onUpdateSettings { it.copy(pinCode = pin) } },
    onExportMarkdownVault: (Uri) -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showBackupDialog by remember { mutableStateOf(false) }
    var showExportSuccessBanner by remember { mutableStateOf(false) }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportZipBackup(uri)
            showExportSuccessBanner = true
        }
    }

    val createMdVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportMarkdownVault(uri)
            showExportSuccessBanner = true
        }
    }

    var replaceOnRestore by remember { mutableStateOf(true) }
    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportZipBackup(uri, replaceOnRestore) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateAvatar(uri)
        }
    }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showTrashDialog by remember { mutableStateOf(false) }
    var showHomeWidgetsDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showAboutPublisherDialog by remember { mutableStateOf(false) }

    val settings = state.settings
    val isEn = state.isEnglish
    val mbUsed = state.storageBytes / (1024f * 1024f)
    val totalItems = state.tasks.size + state.journals.size + state.feedPosts.size + state.goals.size + state.notes.size + state.collectionImages.size
    val usageRatio = (totalItems / 200f).coerceIn(0.04f, 1f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Profile Header matching OneDrive Me/Account Drawer (Screenshot 1)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val hasAvatar = settings.avatarPath.isNotBlank() && java.io.File(settings.avatarPath).exists()
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasAvatar) {
                            coil3.compose.AsyncImage(
                                model = java.io.File(settings.avatarPath),
                                contentDescription = "Avatar",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = settings.subtitleEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    TextButton(onClick = { showProfileDialog = true }) {
                        Text(if (isEn) "Edit" else "Sửa")
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        // OneDrive-style menu items
        item {
            MeMenuRow(
                icon = Icons.Filled.DeleteOutline,
                title = if (isEn) "Trash (${state.trashedNotes.size})" else "Thùng rác (${state.trashedNotes.size})",
                subtitle = if (isEn) "Restore or permanently delete trashed notes" else "Khôi phục hoặc xóa vĩnh viễn ghi chú đã bỏ",
                onClick = { showTrashDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Notifications,
                title = if (isEn) "Daily reminder (${"%02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)})" else "Nhắc nhở mỗi ngày (${"%02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)})",
                subtitle = if (settings.dailyReminderEnabled) {
                    if (isEn) "Evening wrap-up reminder enabled" else "Đang bật nhắc tổng kết cuối ngày"
                } else {
                    if (isEn) "Disabled" else "Đang tắt"
                },
                onClick = { showReminderDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Tune,
                title = if (isEn) "Customize Home" else "Tùy chỉnh Trang chủ",
                subtitle = if (isEn) "Show or hide sections on Home" else "Bật hoặc ẩn các mục hiển thị trên Trang chủ",
                onClick = { showHomeWidgetsDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Lock,
                title = if (isEn) "Security PIN" else "Mã PIN bảo mật",
                subtitle = if (settings.pinCode.length == 6) {
                    if (isEn) "6-digit PIN lock active" else "Đang bật khóa PIN 6 số"
                } else {
                    if (isEn) "Not set" else "Chưa thiết lập"
                },
                onClick = { showPinDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Backup,
                title = if (isEn) "Backup & Restore" else "Sao lưu & Khôi phục",
                subtitle = if (isEn) "Export or restore data & photos (.ZIP)" else "Xuất hoặc khôi phục dữ liệu & ảnh (.ZIP)",
                onClick = { showBackupDialog = true }
            )
            MeMenuRow(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = if (isEn) "Generate starter sample data" else "Tạo dữ liệu mẫu trải nghiệm",
                subtitle = if (isEn) "Add sample tasks, goals, and habits to try out" else "Thêm nhanh một vài công việc, mục tiêu và thói quen mẫu",
                onClick = onSeedStarterData
            )
            MeMenuRow(
                icon = Icons.Filled.SystemUpdate,
                title = if (isEn) "Check for updates" else "Kiểm tra cập nhật",
                subtitle = if (isEn) "Check for a new Continental DM release online" else "Kiểm tra phiên bản Continental DM mới qua Internet",
                onClick = onCheckUpdate
            )
            MeMenuRow(
                icon = Icons.Filled.Info,
                title = if (isEn) "About the publisher" else "Giới thiệu về nhà phát hành",
                subtitle = if (isEn) "Author info & Continental DM release details" else "Thông tin tác giả & phiên bản Continental DM",
                onClick = { showAboutPublisherDialog = true }
            )
        }

        // Theme & Language inline selectors
        item {
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider, modifier = Modifier.padding(vertical = 8.dp))
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(if (isEn) "Appearance" else "Giao diện", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                com.dayspace.app.ui.components.OneDrivePillStrip(
                    items = AppThemeMode.entries.map { it.name to if (state.isEnglish) it.labelEn else it.labelVi },
                    selectedKey = settings.themeMode,
                    onSelect = { key -> onUpdateSettings { it.copy(themeMode = key) } }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(if (isEn) "Language" else "Ngôn ngữ", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                com.dayspace.app.ui.components.OneDrivePillStrip(
                    items = AppLanguage.entries.map { it.code to it.label },
                    selectedKey = settings.language,
                    onSelect = { key -> onUpdateSettings { it.copy(language = key) } }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEn) "Motion & Animations" else "Hiệu ứng chuyển động",
                                style = MaterialTheme.typography.titleSmall,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                            Text(
                                text = if (state.reduceMotion) {
                                    if (isEn) "Reduced motion active" else "Đang bật chế độ giảm chuyển động"
                                } else {
                                    if (isEn) "Spring physics, blur & confetti active" else "Đang bật hiệu ứng lò xo, kính mờ & pháo giấy"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = !state.reduceMotion,
                        onCheckedChange = { fullMotion -> onToggleReduceMotion(!fullMotion) }
                    )
                }
            }
        }

        // Personal Data Overview Bar (replaces OneDrive Storage Bar in Screenshot 1)
        item {
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider, modifier = Modifier.padding(vertical = 8.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isEn) "Continental DM Data Overview" else "Tổng quan dữ liệu Continental DM",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isEn) {
                        "$totalItems personal items · ${"%.1f".format(mbUsed)} MB local photos"
                    } else {
                        "$totalItems mục cá nhân · ${"%.1f".format(mbUsed)} MB ảnh nội bộ"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                com.dayspace.app.ui.components.OneDriveProgressBar(progress = usageRatio)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showClearConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEn) "Erase all personal data" else "Xóa toàn bộ dữ liệu cá nhân")
                }
            }
        }
    }

    // Profile Dialog
    if (showProfileDialog) {
        var name by remember(settings.displayName) { mutableStateOf(settings.displayName) }
        var email by remember(settings.subtitleEmail) { mutableStateOf(settings.subtitleEmail) }
        var birth by remember(settings.birthDate) { mutableStateOf(settings.birthDate) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(if (isEn) "Profile" else "Thông tin cá nhân") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Choose avatar from gallery" else "Chọn ảnh đại diện từ thư viện")
                    }
                    if (settings.avatarPath.isNotBlank()) {
                        TextButton(
                            onClick = onClearAvatar,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isEn) "Remove current avatar" else "Gỡ ảnh đại diện hiện tại", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isEn) "Display name" else "Tên hiển thị") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(if (isEn) "Email / Bio" else "Email / Ghi chú hồ sơ") }, singleLine = true)
                    OutlinedTextField(value = birth, onValueChange = { birth = it }, label = { Text(if (isEn) "Birthday (optional)" else "Ngày sinh (tùy chọn)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings { it.copy(displayName = name.ifBlank { if (isEn) "Continental DM User" else "Người dùng Continental DM" }, subtitleEmail = email, birthDate = birth) }
                    showProfileDialog = false
                }) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Reminder Settings Dialog
    if (showReminderDialog) {
        var enabled by remember(settings) { mutableStateOf(settings.dailyReminderEnabled) }
        var hour by remember(settings) { mutableIntStateOf(settings.dailyReminderHour) }
        var minute by remember(settings) { mutableIntStateOf(settings.dailyReminderMinute) }
        var text by remember(settings) { mutableStateOf(settings.dailyReminderText) }
        var morningEnabled by remember(settings) { mutableStateOf(settings.morningReminderEnabled) }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text(if (isEn) "Daily Reminder Settings" else "Cấu hình nhắc nhở mỗi ngày") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Evening wrap-up reminder" else "Nhắc tổng kết cuối ngày")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hour.toString(),
                            onValueChange = { hour = it.toIntOrNull()?.coerceIn(0, 23) ?: hour },
                            label = { Text(if (isEn) "Hour (0-23)" else "Giờ (0-23)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minute.toString(),
                            onValueChange = { minute = it.toIntOrNull()?.coerceIn(0, 59) ?: minute },
                            label = { Text(if (isEn) "Minute (0-59)" else "Phút (0-59)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(if (isEn) "Reminder message" else "Nội dung nhắc nhở") },
                        minLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Morning goal reminder (07:30)" else "Nhắc mục tiêu buổi sáng (07:30)")
                        Switch(checked = morningEnabled, onCheckedChange = { morningEnabled = it })
                    }
                    var testStatus by remember { mutableStateOf<String?>(null) }
                    OutlinedButton(
                        onClick = {
                            val sent = DailyNotificationManager.sendTestNotification(context)
                            testStatus = if (sent) {
                                if (isEn) "Test notification sent!" else "Đã gửi thông báo ra thanh thông báo điện thoại!"
                            } else {
                                if (isEn) "Notification permission is not granted. Enable it in Settings." else "Ứng dụng chưa được cấp quyền Thông báo. Hãy bật quyền thông báo trong Cài đặt."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "Send test notification" else "Gửi thông báo thử ngay")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val sent = DailyNotificationManager.sendTestQuoteNotification(context)
                            testStatus = if (sent) {
                                if (isEn) "Quote notification sent! Tap it to open Home 2." else "Đã gửi thông báo Động lực! Chạm vào thông báo để mở Trang chủ 2."
                            } else {
                                if (isEn) "Notification permission is not granted. Enable it in Settings." else "Ứng dụng chưa được cấp quyền Thông báo. Hãy bật quyền thông báo trong Cài đặt."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "Preview quote notification (Home 2)" else "Xem thử thông báo Động lực (Trang 2)")
                    }
                    if (testStatus != null) {
                        Text(
                            text = testStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        TextButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }
                        ) {
                            Text(if (isEn) "Allow notifications in Settings" else "Bật quyền thông báo trong Cài đặt")
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !DailyNotificationManager.canScheduleExactAlarms(context)
                    ) {
                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
                        ) {
                            Text(if (isEn) "Allow Exact Alarms" else "Bật quyền nhắc đúng giờ (Exact Alarm)")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings {
                        it.copy(
                            dailyReminderEnabled = enabled,
                            dailyReminderHour = hour,
                            dailyReminderMinute = minute,
                            dailyReminderText = text,
                            morningReminderEnabled = morningEnabled
                        )
                    }
                    showReminderDialog = false
                }) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // Home Widgets Customization Dialog
    if (showHomeWidgetsDialog) {
        val current = remember(settings.homeWidgetsOrder) {
            settings.homeWidgetsOrder.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        }
        var journalOn by remember { mutableStateOf("JOURNAL" in current) }
        var tasksOn by remember { mutableStateOf("TASKS" in current) }
        var recentOn by remember { mutableStateOf("RECENT" in current) }
        var photosOn by remember { mutableStateOf("PHOTOS" in current) }

        AlertDialog(
            onDismissRequest = { showHomeWidgetsDialog = false },
            title = { Text(if (isEn) "Customize Home" else "Tùy chỉnh Trang chủ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetToggleRow(if (isEn) "Today's journal" else "Tổng kết hôm nay", journalOn) { journalOn = it }
                    WidgetToggleRow(if (isEn) "To-do tasks" else "Việc cần làm", tasksOn) { tasksOn = it }
                    WidgetToggleRow(if (isEn) "Recent activity" else "Hoạt động gần đây", recentOn) { recentOn = it }
                    WidgetToggleRow(if (isEn) "Recent photos" else "Ảnh gần đây", photosOn) { photosOn = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val list = buildList {
                        if (journalOn) add("JOURNAL")
                        if (tasksOn) add("TASKS")
                        if (recentOn) add("RECENT")
                        if (photosOn) add("PHOTOS")
                    }.joinToString(",")
                    onUpdateSettings { it.copy(homeWidgetsOrder = list) }
                    showHomeWidgetsDialog = false
                }) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = { TextButton(onClick = { showHomeWidgetsDialog = false }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // PIN Setup Dialog (Always pure white, with explicit cancel/disable button)
    if (showPinDialog) {
        val hasExistingPin = settings.pinCode.length == 6
        var newPin by remember(settings.pinCode) { mutableStateOf(settings.pinCode) }
        DaySpaceTheme(darkTheme = false) {
            AlertDialog(
                onDismissRequest = { showPinDialog = false },
                containerColor = Color.White,
                titleContentColor = OneDriveTextPrimaryLight,
                textContentColor = OneDriveTextPrimaryLight,
                title = {
                    Text(
                        text = if (hasExistingPin) {
                            if (isEn) "Security PIN (6 digits)" else "Mã PIN bảo mật (6 số)"
                        } else {
                            if (isEn) "Set Security PIN" else "Đặt mã PIN bảo mật"
                        },
                        color = OneDriveTextPrimaryLight
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (hasExistingPin) {
                                if (isEn) {
                                    "6-digit PIN lock is active. Enter a new 6-digit PIN to change it, or tap Remove password below."
                                } else {
                                    "Đang bật khóa PIN 6 số. Nhập 6 chữ số mới để đổi hoặc nhấn Hủy đặt mật khẩu bên dưới."
                                }
                            } else {
                                if (isEn) "Enter 6 digits to lock Continental DM." else "Nhập 6 chữ số để đặt mật khẩu cho Continental DM."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = OneDriveTextSecondaryLight
                        )
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { input ->
                                newPin = input.filter { it.isDigit() }.take(6)
                            },
                            label = {
                                Text(if (isEn) "6-digit PIN" else "Mã PIN gồm 6 chữ số")
                            },
                            supportingText = {
                                Text(
                                    text = "${newPin.length}/6",
                                    color = OneDriveTextSecondaryLight
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = if (newPin.isNotEmpty()) {
                                {
                                    IconButton(onClick = { newPin = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = if (isEn) "Clear" else "Xóa",
                                            tint = OneDriveTextSecondaryLight
                                        )
                                    }
                                }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OneDriveTextPrimaryLight,
                                unfocusedTextColor = OneDriveTextPrimaryLight,
                                focusedBorderColor = OneDriveBlue,
                                unfocusedBorderColor = OneDriveTextSecondaryLight,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedLabelColor = OneDriveBlue,
                                unfocusedLabelColor = OneDriveTextSecondaryLight,
                                cursorColor = OneDriveBlue
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (hasExistingPin) {
                            OutlinedButton(
                                onClick = {
                                    onUpdatePinCode("")
                                    showPinDialog = false
                                },
                                border = BorderStroke(1.dp, OneDriveErrorRed),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = OneDriveErrorRed,
                                    containerColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pin_disable_button")
                            ) {
                                Text(if (isEn) "Remove password" else "Hủy đặt mật khẩu")
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = if (hasExistingPin) {
                            newPin.isEmpty() || newPin.length == 6
                        } else {
                            newPin.length == 6
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OneDriveBlue,
                            contentColor = Color.White
                        ),
                        onClick = {
                            onUpdatePinCode(newPin)
                            showPinDialog = false
                        }
                    ) {
                        Text(
                            if (hasExistingPin && newPin.isEmpty()) {
                                if (isEn) "Remove" else "Hủy mật khẩu"
                            } else {
                                if (isEn) "Save" else "Lưu"
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPinDialog = false }) {
                        Text(
                            text = if (isEn) "Cancel" else "Hủy",
                            color = OneDriveTextSecondaryLight
                        )
                    }
                }
            )
        }
    }

    // Trash Dialog
    if (showTrashDialog) {
        AlertDialog(
            onDismissRequest = { showTrashDialog = false },
            title = { Text(if (isEn) "Trash (${state.trashedNotes.size})" else "Thùng rác (${state.trashedNotes.size})") },
            text = {
                if (state.trashedNotes.isEmpty()) {
                    Text(if (isEn) "Trash is empty." else "Thùng rác đang trống.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.trashedNotes.take(8).forEach { note ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(note.title, modifier = Modifier.weight(1f), maxLines = 1)
                                IconButton(onClick = { onRestoreNote(note) }) {
                                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteNotePermanently(note) }) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTrashDialog = false }) { Text(if (isEn) "Close" else "Đóng") } }
        )
    }

    // Backup & Restore Dialog (Full .ZIP + JSON)
    LaunchedEffect(showBackupDialog) {
        if (!showBackupDialog) {
            showExportSuccessBanner = false
        }
    }
    if (showBackupDialog) {
        var selectedMode by remember { mutableIntStateOf(0) } // 0: Export ZIP, 1: Restore ZIP, 2: MD Vault, 3: JSON
        var backupInput by remember { mutableStateOf("") }

        Dialog(
            onDismissRequest = {
                showBackupDialog = false
                showExportSuccessBanner = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 20.dp)
                    .heightIn(max = 680.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Backup & Restore" else "Sao lưu & Khôi phục",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                            Text(
                                text = if (isEn) "Choose an action below" else "Chọn 1 thao tác bạn muốn thực hiện",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                showBackupDialog = false
                                showExportSuccessBanner = false
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = showExportSuccessBanner,
                            enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DaySpaceTheme.colors.success.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DaySpaceLottieAnimation(
                                    rawRes = R.raw.lottie_success_check,
                                    size = 38.dp,
                                    iterations = 1
                                )
                                Text(
                                    text = if (isEn) "Export started! File saved." else "Đã tạo tệp sao lưu thành công!",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DaySpaceTheme.colors.success
                                )
                            }
                        }

                        val choices = listOf(
                            Triple(
                                "A",
                                if (isEn) "Full Backup (.ZIP + Photos)" else "Sao lưu toàn bộ (.ZIP + Ảnh)",
                                if (isEn) "Save all 11 tables and photos into 1 safe .ZIP file." else "Lưu đủ 11 bảng dữ liệu và toàn bộ ảnh vào 1 tệp .ZIP an toàn."
                            ),
                            Triple(
                                "B",
                                if (isEn) "Restore from .ZIP file" else "Khôi phục từ tệp .ZIP",
                                if (isEn) "Pick a saved .ZIP file to restore your data & photos." else "Chọn tệp .ZIP đã lưu để nạp lại toàn bộ dữ liệu & ảnh."
                            ),
                            Triple(
                                "C",
                                if (isEn) "Export Markdown Vault (.ZIP)" else "Xuất ghi chú Markdown (.ZIP)",
                                if (isEn) "Export notes & journals as .md files for Obsidian or Git." else "Xuất ghi chú & nhật ký sang tệp .md cho Obsidian / Git."
                            ),
                            Triple(
                                "D",
                                if (isEn) "Quick JSON (Text only)" else "Sao lưu / Khôi phục nhanh JSON",
                                if (isEn) "Share text JSON backup or paste JSON below to restore." else "Chia sẻ nhanh văn bản JSON hoặc dán mã JSON để khôi phục."
                            )
                        )

                        choices.forEachIndexed { idx, (letter, title, desc) ->
                            val selected = selectedMode == idx
                            val borderColor = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider
                            val bgColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                            } else {
                                DaySpaceTheme.colors.surfaceSubtle
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(
                                        width = if (selected) 1.5.dp else 0.75.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedMode = idx }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.divider,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                }

                                if (selected && idx == 1) {
                                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { replaceOnRestore = !replaceOnRestore }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isEn) "Replace existing data (avoid duplicates)" else "Thay thế dữ liệu hiện tại (tránh trùng lặp)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Switch(
                                            checked = replaceOnRestore,
                                            onCheckedChange = { replaceOnRestore = it }
                                        )
                                    }
                                }

                                if (selected && idx == 3) {
                                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val json = onExportBackup()
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    putExtra(Intent.EXTRA_TEXT, json)
                                                    type = "application/json"
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(
                                                        sendIntent,
                                                        if (isEn) "Continental DM JSON Backup" else "Sao lưu JSON Continental DM"
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isEn) "Share JSON text" else "Chia sẻ văn bản JSON")
                                    }
                                    OutlinedTextField(
                                        value = backupInput,
                                        onValueChange = { backupInput = it },
                                        label = { Text(if (isEn) "Or paste JSON to restore" else "Hoặc dán mã JSON để khôi phục") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                showBackupDialog = false
                                showExportSuccessBanner = false
                            }
                        ) {
                            Text(if (isEn) "Close" else "Đóng")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            enabled = selectedMode != 3 || backupInput.isNotBlank(),
                            onClick = {
                                when (selectedMode) {
                                    0 -> createZipLauncher.launch("continental_dm_backup_${java.time.LocalDate.now()}.zip")
                                    1 -> {
                                        openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                        showBackupDialog = false
                                    }
                                    2 -> createMdVaultLauncher.launch("continental_dm_markdown_vault_${java.time.LocalDate.now()}.zip")
                                    3 -> {
                                        onImportBackup(backupInput)
                                        showBackupDialog = false
                                    }
                                }
                            }
                        ) {
                            Text(
                                when (selectedMode) {
                                    0 -> if (isEn) "Save .ZIP" else "Lưu tệp .ZIP"
                                    1 -> if (isEn) "Pick .ZIP" else "Chọn tệp .ZIP"
                                    2 -> if (isEn) "Export MD" else "Xuất Markdown"
                                    else -> if (isEn) "Restore JSON" else "Khôi phục JSON"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Clear Data Confirmation Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text(if (isEn) "Erase all data?" else "Xóa toàn bộ dữ liệu?") },
            text = {
                Text(
                    if (isEn) {
                        "This permanently deletes all tasks, journals, photos, goals, notes, and expenses stored on this device."
                    } else {
                        "Hành động này sẽ xóa vĩnh viễn toàn bộ công việc, nhật ký, ảnh, mục tiêu, ghi chú và chi tiêu trên máy."
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onClearAllData()
                        showClearConfirmDialog = false
                    }
                ) { Text(if (isEn) "Erase all" else "Xóa tất cả") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmDialog = false }) { Text(if (isEn) "Cancel" else "Hủy") } }
        )
    }

    // About Publisher Dialog (OneDrive clean Fluent 2 style)
    if (showAboutPublisherDialog) {
        AlertDialog(
            onDismissRequest = { showAboutPublisherDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NM",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "NGUYEN DUC MANH",
                            style = MaterialTheme.typography.titleMedium,
                            color = DaySpaceTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "04092005",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    Text(
                        text = "Người đứng sau những đêm thức trắng cùng Continental DM — chuyên biến cà phê thành tính năng, biến deadline thành động lực và tin rằng một ngày gọn gàng bắt đầu từ việc tick xong vài đầu việc nhỏ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = "Continental DM · Personal Life Manager",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAboutPublisherDialog = false }) {
                    Text(if (isEn) "Close" else "Đóng")
                }
            }
        )
    }
}

@Composable
private fun MeMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.985f)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = DaySpaceTheme.colors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun WidgetToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal const val PIN_DIGIT_HOLD_INITIAL_DELAY_MS = 300L
internal const val PIN_DIGIT_HOLD_REPEAT_INTERVAL_MS = 180L
internal const val PIN_DELETE_HOLD_INITIAL_DELAY_MS = 320L
internal const val PIN_DELETE_HOLD_REPEAT_INTERVAL_MS = 140L

internal fun computeHoldRepeatCount(
    holdDurationMillis: Long,
    initialDelayMillis: Long = PIN_DIGIT_HOLD_INITIAL_DELAY_MS,
    intervalMillis: Long = PIN_DIGIT_HOLD_REPEAT_INTERVAL_MS,
    remainingSlots: Int = 6
): Int {
    if (remainingSlots <= 0 || initialDelayMillis <= 0L || intervalMillis <= 0L) return 0
    val clampedDuration = holdDurationMillis.coerceAtLeast(0L)
    if (clampedDuration < initialDelayMillis) return 1
    return (2 + ((clampedDuration - initialDelayMillis) / intervalMillis).toInt())
        .coerceAtMost(remainingSlots)
}

private val PIN_KEYPAD_ROWS = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("", "0", "DEL")
)

/**
 * 1:1 OneDrive PIN Lock Screen (forced pure-white light theme regardless of dark mode)
 */
@Composable
fun OneDrivePinLockScreen(
    expectedPin: String,
    onUnlocked: () -> Unit,
    isEnglish: Boolean = false
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isUnlocking by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val dotsShakeX = remember { Animatable(0f) }

    LaunchedEffect(entered, expectedPin) {
        if (entered.length == 6 && !isUnlocking) {
            if (entered == expectedPin) {
                isUnlocking = true
                // Allow the 6th filled dot to render cleanly for one frame before fade-out.
                delay(60L)
                onUnlocked()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                errorMsg = if (isEnglish) "Incorrect PIN, please try again" else "Mã PIN không đúng, vui lòng thử lại"
                if (!reduceMotion) {
                    dotsShakeX.snapTo(0f)
                    dotsShakeX.animateTo(
                        targetValue = 0f,
                        animationSpec = keyframes {
                            durationMillis = 260
                            -22f at 45
                            20f at 95
                            -14f at 145
                            10f at 195
                            -4f at 230
                        }
                    )
                } else {
                    delay(180L)
                }
                entered = ""
            }
        }
    }

    fun appendDigit(d: String): Boolean {
        if (isUnlocking || entered.length >= 6) return false
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = entered + d
        entered = next
        return next.length < 6
    }

    fun deleteLastDigit(): Boolean {
        if (isUnlocking || entered.isEmpty()) return false
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = entered.dropLast(1)
        entered = next
        return next.isNotEmpty()
    }

    DaySpaceTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .testTag("pin_lock_screen")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (isEnglish) "Enter PIN" else "Nhập mã PIN",
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OneDriveTextPrimaryLight
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isEnglish) {
                        "Enter your PIN to access Continental DM"
                    } else {
                        "Nhập mã PIN của bạn để truy cập ứng dụng Continental DM"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OneDriveTextSecondaryLight
                )
                Spacer(modifier = Modifier.height(28.dp))

                // 6 circle PIN indicators with spring pop and wrong-PIN shake
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.graphicsLayer { translationX = dotsShakeX.value }
                ) {
                    repeat(6) { idx ->
                        val filled = idx < entered.length
                        val dotScale by animateFloatAsState(
                            targetValue = if (filled) 1.12f else 1f,
                            animationSpec = if (reduceMotion) tween(0) else DaySpaceMotionSpecs.BouncySpring,
                            label = "pinDotScale_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(if (filled) OneDriveBlue else Color.White)
                                .border(
                                    1.5.dp,
                                    if (filled) OneDriveBlue else OneDriveTextSecondaryLight,
                                    CircleShape
                                )
                        )
                    }
                }

                // Fixed-height slot prevents keypad layout jumps when an error appears
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = OneDriveErrorRed
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PIN_KEYPAD_ROWS.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(modifier = Modifier.size(72.dp))
                                    "DEL" -> PinKeypadButton(
                                        testTag = "pin_key_DEL",
                                        initialDelayMillis = PIN_DELETE_HOLD_INITIAL_DELAY_MS,
                                        repeatIntervalMillis = PIN_DELETE_HOLD_REPEAT_INTERVAL_MS,
                                        onTrigger = { deleteLastDigit() }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Backspace",
                                            tint = OneDriveTextPrimaryLight
                                        )
                                    }
                                    else -> PinKeypadButton(
                                        testTag = "pin_key_$key",
                                        initialDelayMillis = PIN_DIGIT_HOLD_INITIAL_DELAY_MS,
                                        repeatIntervalMillis = PIN_DIGIT_HOLD_REPEAT_INTERVAL_MS,
                                        onTrigger = { appendDigit(key) }
                                    ) {
                                        Text(
                                            text = key,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = OneDriveTextPrimaryLight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeypadButton(
    testTag: String,
    initialDelayMillis: Long,
    repeatIntervalMillis: Long,
    onTrigger: () -> Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val latestOnTrigger by rememberUpdatedState(onTrigger)

    Box(
        modifier = Modifier
            .size(72.dp)
            .bouncyPress(0.90f)
            .clip(CircleShape)
            .background(OneDrivePinPadLight)
            .indication(interactionSource, LocalIndication.current)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    latestOnTrigger()
                    true
                }
            }
            .pointerInput(testTag, initialDelayMillis, repeatIntervalMillis) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    val shouldContinue = latestOnTrigger()
                    val repeatJob = if (shouldContinue && initialDelayMillis > 0L && repeatIntervalMillis > 0L) {
                        scope.launch {
                            delay(initialDelayMillis)
                            while (latestOnTrigger()) {
                                delay(repeatIntervalMillis)
                            }
                        }
                    } else null
                    var released = false
                    try {
                        released = waitForUpOrCancellation() != null
                    } finally {
                        repeatJob?.cancel()
                        interactionSource.tryEmit(
                            if (released) PressInteraction.Release(press)
                            else PressInteraction.Cancel(press)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}
