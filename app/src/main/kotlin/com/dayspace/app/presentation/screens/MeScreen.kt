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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Backup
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.theme.DaySpaceTheme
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) onExportZipBackup(uri) }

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
    var showBackupDialog by remember { mutableStateOf(false) }
    var showHomeWidgetsDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showAboutPublisherDialog by remember { mutableStateOf(false) }

    val settings = state.settings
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
                        Text("Sửa")
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        // OneDrive-style menu items
        item {
            MeMenuRow(
                icon = Icons.Filled.DeleteOutline,
                title = "Thùng rác (${state.trashedNotes.size})",
                subtitle = "Khôi phục hoặc xóa vĩnh viễn ghi chú đã bỏ",
                onClick = { showTrashDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Notifications,
                title = "Nhắc nhở mỗi ngày (${"%02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)})",
                subtitle = if (settings.dailyReminderEnabled) "Đang bật nhắc tổng kết cuối ngày" else "Đang tắt",
                onClick = { showReminderDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Tune,
                title = "Tùy chỉnh Trang chủ",
                subtitle = "Bật hoặc ẩn các mục hiển thị trên Trang chủ",
                onClick = { showHomeWidgetsDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Lock,
                title = "Mã PIN bảo mật",
                subtitle = if (settings.pinCode.length == 6) "Đang bật khóa PIN 6 số" else "Chưa thiết lập",
                onClick = { showPinDialog = true }
            )
            MeMenuRow(
                icon = Icons.Filled.Backup,
                title = "Sao lưu & Khôi phục",
                subtitle = "Xuất hoặc khôi phục dữ liệu & ảnh (.ZIP)",
                onClick = { showBackupDialog = true }
            )
            MeMenuRow(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = "Tạo dữ liệu mẫu trải nghiệm",
                subtitle = "Thêm nhanh một vài công việc, mục tiêu và thói quen mẫu",
                onClick = onSeedStarterData
            )
            MeMenuRow(
                icon = Icons.Filled.SystemUpdate,
                title = "Kiểm tra cập nhật",
                subtitle = "Kiểm tra phiên bản DaySpace mới qua Internet",
                onClick = onCheckUpdate
            )
            MeMenuRow(
                icon = Icons.Filled.Info,
                title = "Giới thiệu về nhà phát hành",
                subtitle = "Thông tin tác giả & phiên bản DaySpace",
                onClick = { showAboutPublisherDialog = true }
            )
        }

        // Theme & Language inline selectors
        item {
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider, modifier = Modifier.padding(vertical = 8.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Giao diện", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                com.dayspace.app.ui.components.OneDrivePillStrip(
                    items = AppThemeMode.entries.map { it.name to if (state.isEnglish) it.labelEn else it.labelVi },
                    selectedKey = settings.themeMode,
                    onSelect = { key -> onUpdateSettings { it.copy(themeMode = key) } },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = DaySpaceTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Ngôn ngữ", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                com.dayspace.app.ui.components.OneDrivePillStrip(
                    items = AppLanguage.entries.map { it.code to it.label },
                    selectedKey = settings.language,
                    onSelect = { key -> onUpdateSettings { it.copy(language = key) } }
                )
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
                        text = "Tổng quan dữ liệu DaySpace",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$totalItems mục cá nhân · ${"%.1f".format(mbUsed)} MB ảnh nội bộ",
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
                    Text("Xóa toàn bộ dữ liệu cá nhân")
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
            title = { Text("Thông tin cá nhân") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Chọn ảnh đại diện từ thư viện")
                    }
                    if (settings.avatarPath.isNotBlank()) {
                        TextButton(
                            onClick = onClearAvatar,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Gỡ ảnh đại diện hiện tại", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên hiển thị") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email / Ghi chú hồ sơ") }, singleLine = true)
                    OutlinedTextField(value = birth, onValueChange = { birth = it }, label = { Text("Ngày sinh (tùy chọn)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings { it.copy(displayName = name.ifBlank { "Người dùng DaySpace" }, subtitleEmail = email, birthDate = birth) }
                    showProfileDialog = false
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Hủy") } }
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
            title = { Text("Cấu hình nhắc nhở mỗi ngày") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nhắc tổng kết cuối ngày")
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
                            label = { Text("Giờ (0-23)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minute.toString(),
                            onValueChange = { minute = it.toIntOrNull()?.coerceIn(0, 59) ?: minute },
                            label = { Text("Phút (0-59)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Nội dung nhắc nhở") },
                        minLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nhắc mục tiêu buổi sáng (07:30)")
                        Switch(checked = morningEnabled, onCheckedChange = { morningEnabled = it })
                    }
                    var testStatus by remember { mutableStateOf<String?>(null) }
                    OutlinedButton(
                        onClick = {
                            val sent = DailyNotificationManager.sendTestNotification(context)
                            testStatus = if (sent) {
                                "Đã gửi thông báo ra thanh thông báo điện thoại!"
                            } else {
                                "Ứng dụng chưa được cấp quyền Thông báo. Hãy bật quyền thông báo trong Cài đặt."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gửi thông báo thử ngay")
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
                            Text("Bật quyền thông báo trong Cài đặt")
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
                            Text("Bật quyền nhắc đúng giờ (Exact Alarm)")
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
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Hủy") } }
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
            title = { Text("Tùy chỉnh Trang chủ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetToggleRow("Tổng kết hôm nay", journalOn) { journalOn = it }
                    WidgetToggleRow("Việc cần làm", tasksOn) { tasksOn = it }
                    WidgetToggleRow("Hoạt động gần đây", recentOn) { recentOn = it }
                    WidgetToggleRow("Ảnh gần đây", photosOn) { photosOn = it }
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
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showHomeWidgetsDialog = false }) { Text("Hủy") } }
        )
    }

    // PIN Setup Dialog
    if (showPinDialog) {
        var newPin by remember { mutableStateOf(settings.pinCode) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Mã PIN bảo mật (6 số)") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) newPin = it },
                    label = { Text("Nhập 6 chữ số (để trống để tắt)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.isEmpty() || newPin.length == 6,
                    onClick = {
                        onUpdateSettings { it.copy(pinCode = newPin) }
                        showPinDialog = false
                    }
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Hủy") } }
        )
    }

    // Trash Dialog
    if (showTrashDialog) {
        AlertDialog(
            onDismissRequest = { showTrashDialog = false },
            title = { Text("Thùng rác (${state.trashedNotes.size})") },
            text = {
                if (state.trashedNotes.isEmpty()) {
                    Text("Thùng rác đang trống.")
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
            confirmButton = { TextButton(onClick = { showTrashDialog = false }) { Text("Đóng") } }
        )
    }

    // Backup & Restore Dialog (Full .ZIP + JSON)
    if (showBackupDialog) {
        var backupInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Sao lưu & Khôi phục toàn phần") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val name = "dayspace_backup_${java.time.LocalDate.now()}.zip"
                            createZipLauncher.launch(name)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lưu tệp .ZIP (11 bảng + Ảnh)")
                    }
                    OutlinedButton(
                        onClick = {
                            openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                            showBackupDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Khôi phục từ tệp .ZIP")
                    }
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
                            text = "Thay thế dữ liệu hiện tại (tránh trùng lặp)",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(
                            checked = replaceOnRestore,
                            onCheckedChange = { replaceOnRestore = it }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackup()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    type = "application/json"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Sao lưu JSON DaySpace"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Chia sẻ nhanh JSON (chỉ chữ)")
                    }
                    OutlinedTextField(
                        value = backupInput,
                        onValueChange = { backupInput = it },
                        label = { Text("Hoặc dán JSON để khôi phục") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = backupInput.isNotBlank(),
                    onClick = {
                        onImportBackup(backupInput)
                        showBackupDialog = false
                    }
                ) { Text("Khôi phục") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Đóng") } }
        )
    }

    // Clear Data Confirmation Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Xóa toàn bộ dữ liệu?") },
            text = { Text("Hành động này sẽ xóa vĩnh viễn toàn bộ công việc, nhật ký, ảnh, mục tiêu, ghi chú và chi tiêu trên máy.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onClearAllData()
                        showClearConfirmDialog = false
                    }
                ) { Text("Xóa tất cả") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirmDialog = false }) { Text("Hủy") } }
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
                        text = "Người đứng sau những đêm thức trắng cùng DaySpace — chuyên biến cà phê thành tính năng, biến deadline thành động lực và tin rằng một ngày gọn gàng bắt đầu từ việc tick xong vài đầu việc nhỏ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = "DaySpace · Phiên bản 1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAboutPublisherDialog = false }) {
                    Text("Đóng")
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

/**
 * 1:1 OneDrive PIN Lock Screen (matching Screenshot 3 in phong cách/)
 */
@Composable
fun OneDrivePinLockScreen(
    expectedPin: String,
    onUnlocked: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    fun appendDigit(d: String) {
        if (entered.length >= 6) return
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = entered + d
        entered = next
        if (next.length == 6) {
            if (next == expectedPin) {
                onUnlocked()
            } else {
                errorMsg = "Mã PIN không đúng, vui lòng thử lại"
                entered = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Nhập mã PIN",
            style = MaterialTheme.typography.titleLarge,
            fontSize = 22.sp,
            color = DaySpaceTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Nhập mã PIN của bạn để truy cập ứng dụng DaySpace",
            style = MaterialTheme.typography.bodySmall,
            color = DaySpaceTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(28.dp))

        // 6 circle PIN indicators
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(6) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background)
                        .border(1.5.dp, if (filled) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary, CircleShape)
                )
            }
        }

        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(36.dp))

        // Numeric keypad matching Screenshot 3
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(72.dp))
                            "DEL" -> Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(DaySpaceTheme.colors.pinPad)
                                    .clickable { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = DaySpaceTheme.colors.textPrimary)
                            }
                            else -> Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(DaySpaceTheme.colors.pinPad)
                                    .clickable { appendDigit(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = key, fontSize = 22.sp, fontWeight = FontWeight.Medium, color = DaySpaceTheme.colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
