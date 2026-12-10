package com.dayspace.app.presentation.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.domain.model.DevToolboxEngine
import com.dayspace.app.ui.components.CodeBlockCard
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.theme.DaySpaceTheme

private enum class DevToolTab(val labelVi: String, val labelEn: String) {
    JSON("JSON", "JSON"),
    JWT("JWT", "JWT"),
    CODEC("Base64 / URL", "Base64 / URL"),
    EPOCH("Timestamp", "Timestamp"),
    REGEX("Regex", "Regex"),
    GENERATOR("UUID / Hash", "UUID / Hash")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevToolboxContent(
    isEnglish: Boolean,
    onSaveAsSnippet: (title: String, content: String, tags: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTool by remember { mutableStateOf(DevToolTab.JSON) }

    fun copyText(value: String, msgVi: String = "Đã sao chép", msgEn: String = "Copied") {
        if (value.isBlank()) return
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, if (isEnglish) msgEn else msgVi, Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DevToolTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTool == tab,
                        onClick = { selectedTool = tab },
                        label = { Text(if (isEnglish) tab.labelEn else tab.labelVi) }
                    )
                }
            }
        }

        item {
            val reduceMotion = LocalReduceMotion.current
            AnimatedContent(
                targetState = selectedTool,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                    }
                },
                label = "devToolTabTransition"
            ) { tab ->
                when (tab) {
                    DevToolTab.JSON -> JsonToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) },
                        onSaveSnippet = { code ->
                            onSaveAsSnippet(
                                if (isEnglish) "JSON Payload" else "JSON Payload đã format",
                                "```json\n$code\n```",
                                "#json #api"
                            )
                        }
                    )

                    DevToolTab.JWT -> JwtToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) }
                    )

                    DevToolTab.CODEC -> CodecToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) }
                    )

                    DevToolTab.EPOCH -> EpochToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) }
                    )

                    DevToolTab.REGEX -> RegexToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) },
                        onSaveSnippet = { pattern ->
                            onSaveAsSnippet(
                                "Regex: $pattern",
                                "```regex\n$pattern\n```",
                                "#regex"
                            )
                        }
                    )

                    DevToolTab.GENERATOR -> GeneratorToolSection(
                        isEnglish = isEnglish,
                        onCopy = { copyText(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun JsonToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit,
    onSaveSnippet: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isEnglish) "Offline JSON Formatter & Validator" else "Format & Kiểm tra JSON (100% Offline)",
            style = MaterialTheme.typography.titleSmall,
            color = DaySpaceTheme.colors.textPrimary
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(if (isEnglish) "Paste raw JSON" else "Dán chuỗi JSON thô") },
            minLines = 4,
            maxLines = 8,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    DevToolboxEngine.formatJson(input, 2)
                        .onSuccess { formatted ->
                            output = formatted
                            errorText = null
                        }
                        .onFailure { err ->
                            errorText = err.message ?: "JSON không hợp lệ"
                        }
                },
                enabled = input.isNotBlank()
            ) { Text(if (isEnglish) "Format (2sp)" else "Format đẹp") }

            OutlinedButton(
                onClick = {
                    DevToolboxEngine.minifyJson(input)
                        .onSuccess { min ->
                            output = min
                            errorText = null
                        }
                        .onFailure { err ->
                            errorText = err.message ?: "JSON không hợp lệ"
                        }
                },
                enabled = input.isNotBlank()
            ) { Text("Minify") }

            TextButton(
                onClick = {
                    input = ""
                    output = ""
                    errorText = null
                }
            ) { Text(if (isEnglish) "Clear" else "Xóa") }
        }

        val reduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = errorText != null,
            enter = if (reduceMotion) fadeIn(tween(0)) else expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = if (reduceMotion) fadeOut(tween(0)) else shrinkVertically(tween(150)) + fadeOut(tween(120))
        ) {
            errorText?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = output.isNotBlank(),
            enter = if (reduceMotion) fadeIn(tween(0)) else expandVertically(tween(220)) + fadeIn(tween(200)),
            exit = if (reduceMotion) fadeOut(tween(0)) else shrinkVertically(tween(160)) + fadeOut(tween(140))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CodeBlockCard(language = "json", code = output, isEnglish = isEnglish)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopy(output) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Copy" else "Sao chép")
                    }
                    OutlinedButton(onClick = { onSaveSnippet(output) }) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnglish) "Save Snippet" else "Lưu Snippet")
                    }
                }
            }
        }
    }
}

@Composable
private fun JwtToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    val decodedResult = remember(tokenInput) {
        if (tokenInput.isBlank()) null else DevToolboxEngine.decodeJwt(tokenInput)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isEnglish) "Offline JWT Inspector" else "Giải mã JWT Token (Không gửi ra ngoài)",
            style = MaterialTheme.typography.titleSmall,
            color = DaySpaceTheme.colors.textPrimary
        )
        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            label = { Text("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...") },
            minLines = 3,
            maxLines = 6,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp),
            modifier = Modifier.fillMaxWidth()
        )
        if (tokenInput.isNotBlank()) {
            TextButton(onClick = { tokenInput = "" }) {
                Text(if (isEnglish) "Clear" else "Xóa")
            }
        }

        decodedResult?.onSuccess { jwt ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DaySpaceTheme.colors.surfaceSubtle,
                border = BorderStroke(0.75.dp, DaySpaceTheme.colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEnglish) jwt.statusLabelEn else jwt.statusLabelVi,
                        style = MaterialTheme.typography.labelLarge,
                        color = when (jwt.isExpired) {
                            true -> MaterialTheme.colorScheme.error
                            false -> DaySpaceTheme.colors.success
                            null -> DaySpaceTheme.colors.textSecondary
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                    jwt.subject?.let {
                        Text(
                            text = "sub: $it",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
            }
            Text("HEADER", style = MaterialTheme.typography.labelMedium, color = DaySpaceTheme.colors.textSecondary)
            CodeBlockCard(language = "json", code = jwt.headerJson, isEnglish = isEnglish)
            Text("PAYLOAD", style = MaterialTheme.typography.labelMedium, color = DaySpaceTheme.colors.textSecondary)
            CodeBlockCard(language = "json", code = jwt.payloadJson, isEnglish = isEnglish)
            OutlinedButton(onClick = { onCopy(jwt.payloadJson) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEnglish) "Copy Payload" else "Sao chép Payload")
            }
        }?.onFailure { err ->
            Text(
                text = err.message ?: "JWT không hợp lệ",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun CodecToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Base64 & URL Encode / Decode",
            style = MaterialTheme.typography.titleSmall,
            color = DaySpaceTheme.colors.textPrimary
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(if (isEnglish) "Input text" else "Nhập chuỗi cần chuyển đổi") },
            minLines = 3,
            maxLines = 6,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    output = DevToolboxEngine.encodeBase64(input)
                    errorMsg = null
                },
                enabled = input.isNotEmpty()
            ) { Text("Base64 Enc") }
            OutlinedButton(
                onClick = {
                    DevToolboxEngine.decodeBase64(input)
                        .onSuccess { output = it; errorMsg = null }
                        .onFailure { errorMsg = it.message ?: "Base64 không hợp lệ" }
                },
                enabled = input.isNotEmpty()
            ) { Text("Base64 Dec") }
            Button(
                onClick = {
                    output = DevToolboxEngine.encodeUrl(input)
                    errorMsg = null
                },
                enabled = input.isNotEmpty()
            ) { Text("URL Enc") }
            OutlinedButton(
                onClick = {
                    DevToolboxEngine.decodeUrl(input)
                        .onSuccess { output = it; errorMsg = null }
                        .onFailure { errorMsg = it.message ?: "URL không hợp lệ" }
                },
                enabled = input.isNotEmpty()
            ) { Text("URL Dec") }
        }
        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        if (output.isNotEmpty()) {
            CodeBlockCard(language = "text", code = output, isEnglish = isEnglish)
            OutlinedButton(onClick = { onCopy(output) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEnglish) "Copy Result" else "Sao chép kết quả")
            }
        }
    }
}

@Composable
private fun EpochToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit
) {
    var snapshot by remember { mutableStateOf(DevToolboxEngine.currentEpochSnapshot()) }
    var input by remember { mutableStateOf(snapshot.epochSeconds.toString()) }
    val converted = remember(input) {
        if (input.isBlank()) null else DevToolboxEngine.convertEpoch(input)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEnglish) "Epoch / Timestamp Converter" else "Đổi Unix Timestamp ↔ Ngày giờ",
                style = MaterialTheme.typography.titleSmall,
                color = DaySpaceTheme.colors.textPrimary
            )
            TextButton(onClick = {
                snapshot = DevToolboxEngine.currentEpochSnapshot()
                input = snapshot.epochSeconds.toString()
            }) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isEnglish) "Now" else "Hiện tại")
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(if (isEnglish) "Unix seconds or millis" else "Nhập số giây hoặc mili-giây") },
            singleLine = true,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth()
        )
        converted?.onSuccess { res ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DaySpaceTheme.colors.surfaceSubtle,
                border = BorderStroke(0.75.dp, DaySpaceTheme.colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EpochLine("VN (UTC+7)", res.vnFormatted, onCopy)
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    EpochLine("UTC ISO-8601", res.utcIso, onCopy)
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    EpochLine("Seconds", res.epochSeconds.toString(), onCopy)
                    EpochLine("Millis", res.epochMillis.toString(), onCopy)
                }
            }
        }?.onFailure { err ->
            Text(err.message ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EpochLine(label: String, value: String, onCopy: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = DaySpaceTheme.colors.textSecondary)
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = DaySpaceTheme.colors.textPrimary
            )
        }
        TextButton(onClick = { onCopy(value) }) {
            Text("Copy")
        }
    }
}

@Composable
private fun RegexToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit,
    onSaveSnippet: (String) -> Unit
) {
    var pattern by remember { mutableStateOf("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""") }
    var testText by remember { mutableStateOf("Contact: dev@continentaldm.app or support@github.com") }
    var ignoreCase by remember { mutableStateOf(false) }
    var multiline by remember { mutableStateOf(false) }

    val result = remember(pattern, testText, ignoreCase, multiline) {
        if (pattern.isEmpty()) null
        else DevToolboxEngine.evaluateRegex(pattern, testText, ignoreCase, multiline)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isEnglish) "Regex Tester" else "Kiểm thử Regex nhanh",
            style = MaterialTheme.typography.titleSmall,
            color = DaySpaceTheme.colors.textPrimary
        )
        OutlinedTextField(
            value = pattern,
            onValueChange = { pattern = it },
            label = { Text("Regex pattern") },
            singleLine = true,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = ignoreCase, onCheckedChange = { ignoreCase = it })
                Spacer(Modifier.width(6.dp))
                Text("IgnoreCase", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = multiline, onCheckedChange = { multiline = it })
                Spacer(Modifier.width(6.dp))
                Text("Multiline", style = MaterialTheme.typography.bodySmall)
            }
        }
        OutlinedTextField(
            value = testText,
            onValueChange = { testText = it },
            label = { Text(if (isEnglish) "Test input" else "Văn bản kiểm thử") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        result?.onSuccess { matches ->
            Text(
                text = if (isEnglish) "${matches.size} match(es)" else "Tìm thấy ${matches.size} kết quả khớp",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            matches.take(15).forEachIndexed { idx, item ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DaySpaceTheme.colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "#${idx + 1} [${item.range.first}..${item.range.last}]: ${item.value}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        if (item.groups.isNotEmpty()) {
                            Text(
                                text = "Groups: ${item.groups.joinToString(" | ")}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }?.onFailure { err ->
            Text(err.message ?: "Regex không hợp lệ", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (pattern.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onCopy(pattern) }) { Text(if (isEnglish) "Copy Regex" else "Sao chép Regex") }
                OutlinedButton(onClick = { onSaveSnippet(pattern) }) { Text(if (isEnglish) "Save Snippet" else "Lưu Snippet") }
            }
        }
    }
}

@Composable
private fun GeneratorToolSection(
    isEnglish: Boolean,
    onCopy: (String) -> Unit
) {
    var uuid by remember { mutableStateOf(DevToolboxEngine.generateUuidV4()) }
    var password by remember { mutableStateOf(DevToolboxEngine.generateStrongPassword(20, true)) }
    var pwdLen by remember { mutableIntStateOf(20) }
    var hashInput by remember { mutableStateOf("") }
    val sha256 = remember(hashInput) {
        if (hashInput.isEmpty()) "" else DevToolboxEngine.sha256Hex(hashInput)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("UUID v4", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
        CodeBlockCard(language = "uuid", code = uuid, isEnglish = isEnglish)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { uuid = DevToolboxEngine.generateUuidV4() }) {
                Text(if (isEnglish) "New UUID" else "Tạo UUID mới")
            }
            OutlinedButton(onClick = { onCopy(uuid) }) { Text("Copy") }
        }

        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        Text(
            text = if (isEnglish) "Strong Password ($pwdLen chars)" else "Mật khẩu mạnh ($pwdLen ký tự)",
            style = MaterialTheme.typography.titleSmall,
            color = DaySpaceTheme.colors.textPrimary
        )
        CodeBlockCard(language = "secret", code = password, isEnglish = isEnglish)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { password = DevToolboxEngine.generateStrongPassword(pwdLen, true) }) {
                Text(if (isEnglish) "Regenerate" else "Tạo mật khẩu")
            }
            OutlinedButton(onClick = {
                pwdLen = if (pwdLen == 20) 32 else 20
                password = DevToolboxEngine.generateStrongPassword(pwdLen, true)
            }) { Text(if (pwdLen == 20) "32 chars" else "20 chars") }
            OutlinedButton(onClick = { onCopy(password) }) { Text("Copy") }
        }

        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        Text("SHA-256 Hash", style = MaterialTheme.typography.titleSmall, color = DaySpaceTheme.colors.textPrimary)
        OutlinedTextField(
            value = hashInput,
            onValueChange = { hashInput = it },
            label = { Text(if (isEnglish) "Text to hash" else "Nhập chuỗi cần băm SHA-256") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (sha256.isNotEmpty()) {
            CodeBlockCard(language = "sha256", code = sha256, isEnglish = isEnglish)
        }
    }
}
