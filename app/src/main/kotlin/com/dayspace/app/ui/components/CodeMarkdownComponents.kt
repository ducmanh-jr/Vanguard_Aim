package com.dayspace.app.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.data.usage.ChatGptShareImporter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.ui.theme.DaySpaceTheme

sealed interface RichTextBlock {
    data class Prose(val text: String) : RichTextBlock
    data class CodeBlock(val language: String, val code: String) : RichTextBlock
}

private val CODE_KEYWORDS = setOf(
    "fun", "val", "var", "class", "interface", "object", "data", "sealed", "enum",
    "return", "if", "else", "when", "for", "while", "try", "catch", "finally",
    "import", "package", "private", "public", "internal", "override", "suspend",
    "true", "false", "null", "const", "let", "function", "async", "await", "export",
    "def", "from", "with", "as", "SELECT", "FROM", "WHERE", "INSERT", "INTO",
    "UPDATE", "DELETE", "JOIN", "ON", "GROUP", "BY", "ORDER", "LIMIT", "CREATE", "TABLE",
    "select", "from", "where", "insert", "into", "update", "delete", "join", "order", "group",
    "git", "adb", "docker", "kubectl", "npm", "npx", "gradlew", "curl"
)

private val INLINE_CODE_REGEX = Regex("`([^`\n]+)`")
private val UNCLOSED_MD_LINK_REGEX = Regex("\\[[^\\]]*\\]\\([^\\)\\s]*$")
private val EMPTY_MD_LINK_REGEX = Regex("\\[\\s*\\]\\(\\s*\\)")
private val BROKEN_AI_SHARE_URL_REGEX = Regex("https?://(?:chatgpt\\.com|chat\\.openai\\.com|gemini\\.google\\.com|g\\.co)/[^\\s]*", RegexOption.IGNORE_CASE)

/**
 * Validates Markdown syntax and returns a localized compilation error message if invalid.
 */
fun validateMarkdownSyntax(text: String, isEnglish: Boolean): String? {
    if (text.isBlank()) return null
    val lines = text.lines()
    var inCode = false
    var codeStartLine = 0

    for (i in lines.indices) {
        val lineNo = i + 1
        val line = lines[i]
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                inCode = true
                codeStartLine = lineNo
            } else {
                inCode = false
                codeStartLine = 0
            }
            continue
        }
        if (inCode) continue

        val tickCount = line.count { it == '`' }
        if (tickCount % 2 != 0) {
            return if (isEnglish) {
                "Markdown compile error: Unclosed inline backtick (`) on line $lineNo."
            } else {
                "Lỗi biên dịch Markdown: Dấu backtick (`) chưa được đóng ở dòng $lineNo."
            }
        }

        if (UNCLOSED_MD_LINK_REGEX.containsMatchIn(line) || EMPTY_MD_LINK_REGEX.containsMatchIn(line)) {
            return if (isEnglish) {
                "Markdown compile error: Invalid link syntax [title](url) on line $lineNo."
            } else {
                "Lỗi biên dịch Markdown: Cú pháp liên kết [tên](link) bị sai hoặc thiếu ngoặc ở dòng $lineNo."
            }
        }

        val cleanedForBold = line.replace("***", "").replace(Regex("^\\s*\\*\\s+"), "")
        val boldPairs = Regex("\\*\\*").findAll(cleanedForBold).count()
        if (boldPairs % 2 != 0) {
            return if (isEnglish) {
                "Markdown compile error: Unclosed bold marker (**) on line $lineNo."
            } else {
                "Lỗi biên dịch Markdown: Cú pháp in đậm (**) chưa được đóng ở dòng $lineNo."
            }
        }

        if (trimmed.startsWith("|") && i + 1 < lines.size) {
            val nextTrimmed = lines[i + 1].trim()
            val prevIsTable = i > 0 && lines[i - 1].trimStart().startsWith("|")
            if (!prevIsTable && nextTrimmed.startsWith("|") && !nextTrimmed.matches(Regex("^\\|?[\\s:\\-|]+\\|?$"))) {
                return if (isEnglish) {
                    "Markdown compile error: Missing or invalid table separator row (|---|) after line $lineNo."
                } else {
                    "Lỗi biên dịch Markdown: Thiếu hoặc sai dòng phân cách bảng (|---|) sau dòng $lineNo."
                }
            }
        }
    }

    if (inCode) {
        return if (isEnglish) {
            "Markdown compile error: Unclosed code block (```) opened on line $codeStartLine."
        } else {
            "Lỗi biên dịch Markdown: Khối code (```) mở ở dòng $codeStartLine chưa được đóng."
        }
    }
    return null
}

/**
 * Validates AI share link syntax and flags obviously broken/incomplete share URLs.
 */
fun validateAiShareLinkSyntax(text: String, isEnglish: Boolean): String? {
    val match = BROKEN_AI_SHARE_URL_REGEX.find(text) ?: return null
    val rawUrl = match.value.trimEnd('.', ',', ';', ')', ']')
    val isSharePath = rawUrl.contains("/s/", ignoreCase = true) ||
        rawUrl.contains("/share/", ignoreCase = true) ||
        rawUrl.contains("g.co/gemini/share", ignoreCase = true)
    if (!isSharePath) return null
    val validExtracted = ChatGptShareImporter.extractShareUrl(rawUrl)
    val lastSegment = rawUrl.substringAfterLast('/').substringBefore('?').substringBefore('#')
    if (validExtracted == null || lastSegment.length < 6) {
        return if (isEnglish) {
            "Link compile error: Incomplete or invalid AI share URL."
        } else {
            "Lỗi biên dịch liên kết: Đường dẫn chia sẻ AI bị hỏng hoặc thiếu mã hội thoại."
        }
    }
    return null
}

@Composable
fun CompileErrorNoticeCard(
    message: String,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEnglish) "Compilation error" else "Lỗi biên dịch",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

fun parseMarkdownCodeBlocks(text: String): List<RichTextBlock> {
    if (text.isEmpty()) return emptyList()
    if (!text.contains("```")) return listOf(RichTextBlock.Prose(text))

    val blocks = mutableListOf<RichTextBlock>()
    val lines = text.lines()
    val proseBuf = StringBuilder()
    val codeBuf = StringBuilder()
    var inCode = false
    var currentLang = ""

    fun flushProse() {
        val content = proseBuf.toString().trim('\n')
        if (content.isNotBlank()) {
            blocks += RichTextBlock.Prose(content)
        }
        proseBuf.clear()
    }

    lines.forEach { line ->
        val trimmed = line.trimStart()
        if (!inCode && trimmed.startsWith("```")) {
            flushProse()
            currentLang = trimmed.removePrefix("```").trim()
            inCode = true
        } else if (inCode && trimmed.startsWith("```")) {
            blocks += RichTextBlock.CodeBlock(
                language = currentLang.ifBlank { "code" },
                code = codeBuf.toString().trimEnd('\n')
            )
            codeBuf.clear()
            currentLang = ""
            inCode = false
        } else if (inCode) {
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(line)
        } else {
            if (proseBuf.isNotEmpty()) proseBuf.append('\n')
            proseBuf.append(line)
        }
    }

    if (inCode) {
        blocks += RichTextBlock.CodeBlock(
            language = currentLang.ifBlank { "code" },
            code = codeBuf.toString().trimEnd('\n')
        )
    } else {
        flushProse()
    }
    return blocks
}

fun highlightCodeSnippet(
    code: String,
    language: String = "",
    isDark: Boolean = false
): AnnotatedString {
    val baseColor = if (isDark) Color(0xFFE6EDF3) else Color(0xFF1F2328)
    val keywordColor = if (isDark) Color(0xFFFF7B72) else Color(0xFFCF222E)
    val stringColor = if (isDark) Color(0xFFA5D6FF) else Color(0xFF0A3069)
    val commentColor = if (isDark) Color(0xFF8B949E) else Color(0xFF6E7781)
    val numberColor = if (isDark) Color(0xFF79C0FF) else Color(0xFF0550AE)
    val annotationColor = if (isDark) Color(0xFFD2A8FF) else Color(0xFF8250DF)
    val jsonKeyColor = if (isDark) Color(0xFF7EE787) else Color(0xFF116329)

    return buildAnnotatedString {
        append(code)
        addStyle(SpanStyle(color = baseColor), 0, code.length)

        // Numbers
        Regex("""\b\d+(?:\.\d+)?\b""").findAll(code).forEach { m ->
            addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
        }

        // Keywords
        Regex("""\b[A-Za-z_][A-Za-z0-9_]*\b""").findAll(code).forEach { m ->
            if (m.value in CODE_KEYWORDS) {
                addStyle(
                    SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium),
                    m.range.first,
                    m.range.last + 1
                )
            }
        }

        // Annotations / decorators
        Regex("""@[A-Za-z_][A-Za-z0-9_]*""").findAll(code).forEach { m ->
            addStyle(SpanStyle(color = annotationColor), m.range.first, m.range.last + 1)
        }

        // Strings (single & double quotes)
        val isJson = language.equals("json", ignoreCase = true)
        Regex(""""(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'""").findAll(code).forEach { m ->
            val tail = code.drop(m.range.last + 1).trimStart()
            val color = if (isJson && tail.startsWith(":")) jsonKeyColor else stringColor
            addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
        }

        // Line & block comments (applied last so comments override keywords/strings)
        Regex("""//[^\n]*|/\*[\s\S]*?\*/|--[^\n]*|#[^\n]*""").findAll(code).forEach { m ->
            addStyle(SpanStyle(color = commentColor), m.range.first, m.range.last + 1)
        }
    }
}

fun buildProseWithInlineCodeAndLinks(
    text: String,
    linkColor: Color,
    inlineCodeBg: Color,
    inlineCodeFg: Color
): AnnotatedString {
    val links = extractTextLinks(text)
    return buildAnnotatedString {
        append(text)
        INLINE_CODE_REGEX.findAll(text).forEach { m ->
            addStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = inlineCodeBg,
                    color = inlineCodeFg,
                    fontSize = 13.sp
                ),
                m.range.first,
                m.range.last + 1
            )
        }
        links.forEach { link ->
            addStyle(
                SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline
                ),
                link.start,
                link.end
            )
            addStringAnnotation(
                tag = URL_ANNOTATION_TAG,
                annotation = link.normalizedUrl,
                start = link.start,
                end = link.end
            )
        }
    }
}

private fun isAsciiDiagram(code: String): Boolean {
    val boxChars = charArrayOf('┌', '┐', '└', '┘', '│', '─', '├', '┤', '┬', '┴', '┼', '╔', '╗', '╚', '╝', '║', '═', '▼', '▲')
    if (code.any { it in boxChars }) return true
    return code.contains("+---") && code.contains("|")
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    isEnglish: Boolean,
    maxPreviewLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF161B22) else Color(0xFFF6F8FA)
    val headerBg = if (isDark) Color(0xFF21262D) else Color(0xFFEFF2F5)
    val isDiagram = remember(code) { isAsciiDiagram(code) }
    var showFullscreenDiagram by remember { mutableStateOf(false) }

    val displayCode = remember(code, maxPreviewLines) {
        if (maxPreviewLines < Int.MAX_VALUE) {
            val all = code.lines()
            if (all.size > maxPreviewLines) all.take(maxPreviewLines).joinToString("\n") + "\n..." else code
        } else {
            code
        }
    }
    val highlighted = remember(displayCode, language, isDark, isDiagram) {
        if (isDiagram) AnnotatedString(displayCode) else highlightCodeSnippet(displayCode, language, isDark)
    }
    val maxLineCols = remember(displayCode) { displayCode.lines().maxOfOrNull { it.length } ?: 40 }
    val codeFontSize = remember(isDiagram, maxLineCols) {
        when {
            isDiagram && maxLineCols > 60 -> 8.5.sp
            isDiagram && maxLineCols > 42 -> 9.5.sp
            isDiagram -> 10.5.sp
            else -> 12.sp
        }
    }
    val codeLineHeight = remember(codeFontSize) { (codeFontSize.value * 1.38f).sp }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cardBg,
        border = BorderStroke(0.75.dp, DaySpaceTheme.colors.divider),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isDiagram) (if (isEnglish) "DIAGRAM" else "SƠ ĐỒ") else language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDiagram) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDiagram) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showFullscreenDiagram = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEnglish) "Expand" else "Phóng to",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    AnimatedCopyActionButton(
                        isEnglish = isEnglish,
                        onCopy = {
                            clipboard.setText(AnnotatedString(code))
                            Toast.makeText(
                                context,
                                if (isEnglish) "Copied code" else "Đã sao chép code",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = highlighted,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = codeFontSize,
                        lineHeight = codeLineHeight,
                        color = if (isDark) Color(0xFFE6EDF3) else Color(0xFF1F2328)
                    ),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    if (showFullscreenDiagram) {
        var zoomSp by remember { mutableFloatStateOf(11f) }
        Dialog(
            onDismissRequest = { showFullscreenDiagram = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = cardBg,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isEnglish) "Diagram Viewer" else "Xem sơ đồ chi tiết",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { zoomSp = (zoomSp - 1.5f).coerceAtLeast(6.5f) }
                            ) {
                                Text(
                                    text = "A-",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { zoomSp = (zoomSp + 1.5f).coerceAtMost(18f) }
                            ) {
                                Text(
                                    text = "A+",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = { showFullscreenDiagram = false }) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = code,
                            softWrap = false,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = zoomSp.sp,
                                lineHeight = (zoomSp * 1.38f).sp,
                                color = if (isDark) Color(0xFFE6EDF3) else Color(0xFF1F2328)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RichCodeAndLinkText(
    text: String,
    style: TextStyle,
    color: Color,
    isEnglish: Boolean,
    collapsedMaxLines: Int = Int.MAX_VALUE,
    onOverflowChange: ((Boolean) -> Unit)? = null,
    onClickWhenNotLink: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary
    val inlineBg = DaySpaceTheme.colors.surfaceSubtle
    val inlineFg = DaySpaceTheme.colors.textPrimary
    val blocks = remember(text) { parseMarkdownCodeBlocks(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is RichTextBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        isEnglish = isEnglish
                    )
                }
                is RichTextBlock.Prose -> {
                    val annotated = remember(block.text, linkColor, inlineBg, inlineFg) {
                        buildProseWithInlineCodeAndLinks(
                            text = block.text,
                            linkColor = linkColor,
                            inlineCodeBg = inlineBg,
                            inlineCodeFg = inlineFg
                        )
                    }
                    var layoutResult by remember(block.text) { mutableStateOf<TextLayoutResult?>(null) }
                    Text(
                        text = annotated,
                        style = style,
                        color = color,
                        maxLines = if (idx == 0) collapsedMaxLines else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { result ->
                            layoutResult = result
                            if (idx == 0) {
                                onOverflowChange?.invoke(result.hasVisualOverflow)
                            }
                        },
                        modifier = Modifier.pointerInput(annotated, onClickWhenNotLink, isEnglish) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val clickedUrl = layoutResult?.let { layout ->
                                        findUrlAtTapOffset(annotated, layout, up.position)
                                    }
                                    if (clickedUrl != null) {
                                        up.consume()
                                        if (!openExternalLink(context, clickedUrl)) {
                                            Toast.makeText(
                                                context,
                                                if (isEnglish) "Unable to open link" else "Không thể mở liên kết",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } else if (onClickWhenNotLink != null) {
                                        up.consume()
                                        onClickWhenNotLink()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

private val MD_INLINE_TOKEN_REGEX = Regex(
    "(\\[[^\\]]+\\]\\(https?://[^\\s)]+\\))" + // [label](url)
        "|(`[^`\\n]+`)" +                        // `inline code`
        "|(\\*\\*\\*[^*\\n]+\\*\\*\\*)" +        // ***bold italic***
        "|(\\*\\*[^*\\n]+\\*\\*)" +              // **bold**
        "|(~~[^~\\n]+~~)" +                      // ~~strikethrough~~
        "|(\\*[^*\\n]+\\*)" +                    // *italic*
        "|((?<!\\w)_[^_\\n]+_(?!\\w))" +         // _italic_ (not snake_case)
        "|(https?://[^\\s)\\]]+)"                // bare url
)

private fun buildMarkdownInlineAnnotated(
    text: String,
    linkColor: Color,
    codeBgColor: Color,
    codeTextColor: Color
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in MD_INLINE_TOKEN_REGEX.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("[") && token.contains("](") && token.endsWith(")") -> {
                val label = token.substringAfter("[").substringBefore("](")
                val url = token.substringAfter("](").substringBeforeLast(")")
                val start = length
                pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium))
                append(label)
                pop()
                addStringAnnotation(tag = "URL", annotation = url, start = start, end = length)
            }
            token.startsWith("`") && token.endsWith("`") -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = codeTextColor
                    )
                )
                append(" ${token.substring(1, token.length - 1)} ")
                pop()
            }
            token.startsWith("***") && token.endsWith("***") -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                append(token.substring(3, token.length - 3))
                pop()
            }
            token.startsWith("**") && token.endsWith("**") -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(token.substring(2, token.length - 2))
                pop()
            }
            token.startsWith("~~") && token.endsWith("~~") -> {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                append(token.substring(2, token.length - 2))
                pop()
            }
            token.startsWith("*") && token.endsWith("*") -> {
                pushStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                append(token.substring(1, token.length - 1))
                pop()
            }
            token.startsWith("_") && token.endsWith("_") && token.length > 2 -> {
                pushStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                append(token.substring(1, token.length - 1))
                pop()
            }
            token.startsWith("http://") || token.startsWith("https://") -> {
                val start = length
                pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                append(token)
                pop()
                addStringAnnotation(tag = "URL", annotation = token, start = start, end = length)
            }
            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

@Composable
fun MarkdownAndChatGptText(
    text: String,
    style: TextStyle,
    color: Color,
    isEnglish: Boolean,
    onWebViewTouchActive: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blocks = remember(text) { parseMarkdownCodeBlocks(text) }
    val linkColor = MaterialTheme.colorScheme.primary
    val inlineCodeBg = DaySpaceTheme.colors.surfaceSubtle
    val orderedListRegex = remember { Regex("^(\\d+\\.\\s+)(.+)$") }
    val shareUrl = remember(text) { ChatGptShareImporter.extractShareUrl(text) }
    var isMarkdownExpanded by remember(text) { mutableStateOf(false) }
    val totalLineCount = remember(text) { text.lines().size }
    val isLongMarkdown = totalLineCount > 7 || blocks.size > 1 || text.length > 320
    val visibleBlocks = if (isLongMarkdown && !isMarkdownExpanded) blocks.take(1) else blocks

    @Composable
    fun InlineRichLine(
        raw: String,
        lineStyle: TextStyle = style,
        lineColor: Color = color,
        maxLines: Int = Int.MAX_VALUE
    ) {
        val annotated = remember(raw, linkColor, inlineCodeBg, lineColor) {
            buildMarkdownInlineAnnotated(raw, linkColor, inlineCodeBg, lineColor)
        }
        var layoutResult by remember(raw) { mutableStateOf<TextLayoutResult?>(null) }
        Text(
            text = annotated,
            style = lineStyle,
            color = lineColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layoutResult = it },
            modifier = Modifier.pointerInput(annotated) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation()
                    if (up != null && !up.isConsumed) {
                        val url = layoutResult?.let { findUrlAtTapOffset(annotated, it, up.position) }
                        if (url != null) {
                            up.consume()
                            if (!openExternalLink(context, url)) {
                                Toast.makeText(
                                    context,
                                    if (isEnglish) "Unable to open link" else "Không thể mở liên kết",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            }
        )
    }

    val mdCompileError = remember(text, isEnglish) { validateMarkdownSyntax(text, isEnglish) }
    val linkSyntaxError = remember(text, isEnglish) { validateAiShareLinkSyntax(text, isEnglish) }

    Column(
        modifier = modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val syntaxError = linkSyntaxError ?: mdCompileError
        if (syntaxError != null) {
            CompileErrorNoticeCard(
                message = syntaxError,
                isEnglish = isEnglish
            )
        }
        visibleBlocks.forEachIndexed { blockIdx, block ->
            when (block) {
                is RichTextBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        isEnglish = isEnglish,
                        maxPreviewLines = if (isLongMarkdown && !isMarkdownExpanded) 6 else Int.MAX_VALUE
                    )
                }
                is RichTextBlock.Prose -> {
                    val allLines = block.text.lines()
                    val lines = if (isLongMarkdown && !isMarkdownExpanded) {
                        allLines.filter { it.isNotBlank() }.take(5)
                    } else {
                        allLines
                    }
                    var idx = 0
                    while (idx < lines.size) {
                        val line = lines[idx].trimEnd()
                        val trimmed = line.trimStart()
                        when {
                            trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                idx++
                            }
                            trimmed.startsWith("|") && idx + 1 < lines.size && lines[idx + 1].trim().matches(Regex("^\\|?[\\s:\\-|]+\\|?$")) -> {
                                // Markdown Table
                                val tableRows = mutableListOf<List<String>>()
                                tableRows += trimmed.trim('|').split("|").map { it.trim() }
                                var rIdx = idx + 2 // skip separator row
                                while (rIdx < lines.size && lines[rIdx].trimStart().startsWith("|")) {
                                    tableRows += lines[rIdx].trim().trim('|').split("|").map { it.trim() }
                                    rIdx++
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DaySpaceTheme.colors.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, DaySpaceTheme.colors.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        tableRows.forEachIndexed { rowIndex, cells ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                cells.forEach { cell ->
                                                    Box(modifier = Modifier.width(112.dp)) {
                                                        InlineRichLine(
                                                            raw = cell,
                                                            lineStyle = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal
                                                            ),
                                                            lineColor = color
                                                        )
                                                    }
                                                }
                                            }
                                            if (rowIndex == 0 && tableRows.size > 1) {
                                                HorizontalDivider(
                                                    thickness = 0.5.dp,
                                                    color = DaySpaceTheme.colors.divider,
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                idx = rIdx
                            }
                            trimmed.startsWith("# ") -> {
                                InlineRichLine(trimmed.removePrefix("# "), MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                idx++
                            }
                            trimmed.startsWith("## ") -> {
                                InlineRichLine(trimmed.removePrefix("## "), MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                idx++
                            }
                            trimmed.startsWith("### ") || trimmed.startsWith("#### ") -> {
                                val heading = trimmed.removePrefix("#### ").removePrefix("### ")
                                InlineRichLine(heading, MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                idx++
                            }
                            trimmed.startsWith("> ") -> {
                                val quoteBuf = StringBuilder(trimmed.removePrefix("> "))
                                var qIdx = idx + 1
                                while (qIdx < lines.size && lines[qIdx].trimStart().startsWith("> ")) {
                                    quoteBuf.append('\n').append(lines[qIdx].trimStart().removePrefix("> "))
                                    qIdx++
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        InlineRichLine(quoteBuf.toString())
                                    }
                                }
                                idx = qIdx
                            }
                            trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.startsWith("- [ ] ") -> {
                                val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                                val label = trimmed.drop(6)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (checked) "☑" else "☐",
                                        style = style,
                                        color = if (checked) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary
                                    )
                                    InlineRichLine(if (checked) "~~$label~~" else label)
                                }
                                idx++
                            }
                            trimmed.startsWith("You said:", ignoreCase = true) ||
                                trimmed.startsWith("User:", ignoreCase = true) ||
                                trimmed.startsWith("ChatGPT said:", ignoreCase = true) ||
                                trimmed.startsWith("Assistant:", ignoreCase = true) -> {
                                val isUser = trimmed.startsWith("You said:", ignoreCase = true) ||
                                    trimmed.startsWith("User:", ignoreCase = true)
                                val buf = StringBuilder(trimmed.substringAfter(":").trim())
                                var nextIdx = idx + 1
                                while (nextIdx < lines.size) {
                                    val nextTrimmed = lines[nextIdx].trimStart()
                                    val isNextSpeaker = nextTrimmed == "---" || nextTrimmed == "***" ||
                                        nextTrimmed.startsWith("You said:", ignoreCase = true) ||
                                        nextTrimmed.startsWith("User:", ignoreCase = true) ||
                                        nextTrimmed.startsWith("ChatGPT said:", ignoreCase = true) ||
                                        nextTrimmed.startsWith("Assistant:", ignoreCase = true)
                                    if (isNextSpeaker) break
                                    if (nextTrimmed.isNotBlank()) {
                                        if (buf.isNotEmpty()) buf.append('\n')
                                        buf.append(lines[nextIdx].trimEnd())
                                    }
                                    nextIdx++
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isUser) MaterialTheme.colorScheme.primaryContainer else DaySpaceTheme.colors.surfaceSubtle,
                                    border = if (isUser) null else BorderStroke(1.dp, DaySpaceTheme.colors.divider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (isUser) (if (isEnglish) "You" else "Bạn") else "ChatGPT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else DaySpaceTheme.colors.success
                                        )
                                        InlineRichLine(
                                            raw = buf.toString(),
                                            lineColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else color
                                        )
                                    }
                                }
                                idx = nextIdx
                            }
                            trimmed.isNotBlank() -> {
                                val orderedMatch = orderedListRegex.matchEntire(trimmed)
                                val displayLine = when {
                                    orderedMatch != null -> "${orderedMatch.groupValues[1]}${orderedMatch.groupValues[2]}"
                                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> "• ${trimmed.drop(2)}"
                                    else -> line
                                }
                                InlineRichLine(
                                    raw = displayLine,
                                    maxLines = if (isLongMarkdown && !isMarkdownExpanded) 3 else Int.MAX_VALUE
                                )
                                idx++
                            }
                            else -> idx++
                        }
                    }
                }
            }
        }

        if (isLongMarkdown) {
            Text(
                text = if (isMarkdownExpanded) {
                    if (isEnglish) "Show less" else "Thu gọn"
                } else {
                    if (isEnglish) "See more" else "Xem thêm"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isMarkdownExpanded = !isMarkdownExpanded }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            )
        }

        if (shareUrl != null) {
            InlineAiShareWebViewCard(
                url = shareUrl,
                isEnglish = isEnglish,
                onTouchActive = onWebViewTouchActive
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InlineAiShareWebViewCard(
    url: String,
    isEnglish: Boolean,
    onTouchActive: (Boolean) -> Unit = {}
) {
    val isDark = false
    val bgArgb = android.graphics.Color.WHITE
    val bgHex = "#FFFFFF"
    val surfaceHex = "#FFFFFF"
    val borderHex = "#E5E7EB"
    val textHex = "#111827"
    val accentHex = "#2563EB"
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var loadProgress by remember(url) { mutableStateOf(15) }
    var loadError by remember(url) { mutableStateOf<String?>(null) }
    var isExpanded by remember(url) { mutableStateOf(false) }
    var showFullscreen by remember(url) { mutableStateOf(false) }
    var isHoldGestureActive by remember(url) { mutableStateOf(false) }
    var holdDragX by remember(url) { mutableStateOf(0f) }
    val cardHeight = if (isExpanded) 560.dp else 300.dp

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .pointerInput(url, isExpanded) {
                    val touchSlopPx = 20.dp.toPx()
                    val triggerThresholdPx = 56.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        onTouchActive(true)
                        val downPos = down.position
                        var holdEngaged = false
                        var movedTooEarly = false
                        val startMs = System.currentTimeMillis()
                        var lastX = downPos.x

                        try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (holdEngaged) {
                                    change.consume()
                                    val dx = lastX - downPos.x
                                    if (dx < -triggerThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isExpanded = !isExpanded
                                    } else if (dx > triggerThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showFullscreen = true
                                    }
                                }
                                isHoldGestureActive = false
                                holdDragX = 0f
                                break
                            }

                            lastX = change.position.x
                            val distFromDown = kotlin.math.hypot(
                                change.position.x - downPos.x,
                                change.position.y - downPos.y
                            )
                            val elapsed = System.currentTimeMillis() - startMs

                            if (!holdEngaged && !movedTooEarly) {
                                if (distFromDown > touchSlopPx) {
                                    movedTooEarly = true
                                } else if (elapsed >= 380L) {
                                    holdEngaged = true
                                    isHoldGestureActive = true
                                    holdDragX = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    change.consume()
                                }
                            } else if (holdEngaged) {
                                holdDragX = change.position.x - downPos.x
                                change.consume()
                            }
                        }
                        } finally {
                            onTouchActive(false)
                        }
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (loadError != null) {
                    CompileErrorNoticeCard(
                        message = loadError!!,
                        isEnglish = isEnglish,
                        modifier = Modifier.padding(10.dp)
                    )
                } else {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                setBackgroundColor(bgArgb)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = false
                                settings.blockNetworkImage = true
                                settings.useWideViewPort = false
                                settings.loadWithOverviewMode = false
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onCompileError(reason: String) {
                                        post { loadError = reason }
                                    }
                                },
                                "CdmReaderBridge"
                            )
                                isLongClickable = false
                                isHapticFeedbackEnabled = false
                                setOnLongClickListener { true }
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onCompileError(reason: String) {
                                            post { loadError = reason }
                                        }
                                    },
                                    "CdmReaderBridge"
                                )
                                setOnTouchListener { v, event ->
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                            v.parent?.requestDisallowInterceptTouchEvent(true)
                                        }
                                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                            v.parent?.requestDisallowInterceptTouchEvent(false)
                                        }
                                    }
                                    false
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        if (newProgress >= 75) {
                                            injectCleanReaderMode(
                                                webView = view,
                                                isDark = isDark,
                                                bgHex = bgHex,
                                                surfaceHex = surfaceHex,
                                                borderHex = borderHex,
                                                textHex = textHex,
                                                accentHex = accentHex,
                                                isEnglish = isEnglish,
                                                compactMode = true
                                            )
                                        }
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                                        super.onPageFinished(view, finishedUrl)
                                        injectCleanReaderMode(
                                            webView = view,
                                            isDark = isDark,
                                            bgHex = bgHex,
                                            surfaceHex = surfaceHex,
                                            borderHex = borderHex,
                                            textHex = textHex,
                                            accentHex = accentHex,
                                            isEnglish = isEnglish,
                                            compactMode = true
                                        )
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            loadError = if (isEnglish) {
                                                "Compilation error: Shared link failed to load (${error?.description})."
                                            } else {
                                                "Lỗi biên dịch liên kết: Không thể tải link chia sẻ (${error?.description})."
                                            }
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                            val code = errorResponse?.statusCode ?: 404
                                            loadError = if (isEnglish) {
                                                "Compilation error: Shared link is broken or unavailable (HTTP $code)."
                                            } else {
                                                "Lỗi biên dịch liên kết: Link chia sẻ bị hỏng hoặc không tồn tại (HTTP $code)."
                                            }
                                        }
                                    }
                                }
                                loadUrl(url)
                            }
                        }
                    )
                }
            }

            if (isHoldGestureActive) {
                val actionHint = when {
                    holdDragX < -100f -> if (isExpanded) {
                        if (isEnglish) "← Release to collapse" else "← Thả để thu gọn"
                    } else {
                        if (isEnglish) "← Release to see more" else "← Thả để xem thêm"
                    }
                    holdDragX > 100f -> if (isEnglish) "Release for fullscreen →" else "Thả để toàn màn hình →"
                    else -> if (isEnglish) "← See more · Fullscreen →" else "← Xem thêm · Toàn màn hình →"
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = actionHint,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (showFullscreen) {
        AiShareWebViewDialog(
            url = url,
            isEnglish = isEnglish,
            onDismiss = { showFullscreen = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AiShareWebViewDialog(
    url: String,
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var loadProgress by remember { mutableStateOf(15) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val isDark = false
    val bgArgb = android.graphics.Color.WHITE
    val bgHex = "#FFFFFF"
    val surfaceHex = "#FFFFFF"
    val borderHex = "#E5E7EB"
    val textHex = "#111827"
    val accentHex = "#2563EB"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                        Text(
                            text = if (url.contains("gemini", ignoreCase = true)) "Gemini" else "ChatGPT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                    IconButton(onClick = { openExternalLink(context, url) }) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = if (isEnglish) "Open in browser" else "Mở trình duyệt"
                        )
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (loadError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .border(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = loadError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(bgArgb)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onCompileError(reason: String) {
                                        post { loadError = reason }
                                    }
                                },
                                "CdmReaderBridge"
                            )
                            setOnTouchListener { v, event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                }
                                false
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    if (newProgress >= 75) {
                                        injectCleanReaderMode(
                                            webView = view,
                                            isDark = isDark,
                                            bgHex = bgHex,
                                            surfaceHex = surfaceHex,
                                            borderHex = borderHex,
                                            textHex = textHex,
                                            accentHex = accentHex,
                                            isEnglish = isEnglish,
                                            compactMode = true
                                        )
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                                    super.onPageFinished(view, finishedUrl)
                                    injectCleanReaderMode(
                                        webView = view,
                                        isDark = isDark,
                                        bgHex = bgHex,
                                        surfaceHex = surfaceHex,
                                        borderHex = borderHex,
                                        textHex = textHex,
                                        accentHex = accentHex,
                                        isEnglish = isEnglish
                                    )
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        loadError = if (isEnglish) {
                                            "Compilation error: Shared link failed to load (${error?.description})."
                                        } else {
                                            "Lỗi biên dịch liên kết: Không thể tải trang chia sẻ (${error?.description})."
                                        }
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                        val code = errorResponse?.statusCode ?: 404
                                        loadError = if (isEnglish) {
                                            "Compilation error: Shared link is broken or unavailable (HTTP $code)."
                                        } else {
                                            "Lỗi biên dịch liên kết: Link chia sẻ bị hỏng hoặc không tồn tại (HTTP $code)."
                                        }
                                    }
                                }
                            }
                            loadUrl(url)
                        }
                    }
                )
            }
        }
    }
}

private fun injectCleanReaderMode(
    webView: WebView?,
    isDark: Boolean,
    bgHex: String,
    surfaceHex: String,
    borderHex: String,
    textHex: String,
    accentHex: String,
    isEnglish: Boolean,
    compactMode: Boolean = false
) {
    if (webView == null) return
    val userLabel = if (isEnglish) "You" else "Bạn"
    val userBgHex = if (isDark) "#163859" else "#EBF3FC"
    val codeBgHex = if (isDark) "#11161D" else "#F3F2F1"
    val aiBadgeHex = if (isDark) "#54B054" else "#107C10"

    val js = """
        (function() {
            if (window.__cdmExtracted) return;
            if (!document.getElementById('cdm-pre-style') && document.head) {
                var pre = document.createElement('style');
                pre.id = 'cdm-pre-style';
                pre.textContent =
                    'html, body { background: $bgHex !important; color: $textHex !important; overflow-x: hidden !important; } ' +
                    'header, nav, aside, form, footer, [data-testid*="composer"], [class*="bg-linear-to-t"], [class*="sticky"], [class*="fixed"] { display: none !important; opacity: 0 !important; pointer-events: none !important; }';
                document.head.appendChild(pre);
            }
            if (window.__cdmWatching) return;
            window.__cdmWatching = true;
            var startMs = Date.now();
            var firstMatchAt = 0;
            var pendingTimer = null;
            var observer = null;

            function cleanCloneHtml(contentNode) {
                var clone = contentNode.cloneNode(true);
                clone.querySelectorAll('button, svg, form, input, textarea, nav, header, footer, [aria-hidden="true"], [data-testid*="composer"], [class*="bg-linear-to-t"]').forEach(function(bad) {
                    bad.remove();
                });
                if (${if (compactMode) "true" else "false"}) {
                    clone.querySelectorAll('img, picture, figure, video, [data-testid*="citation"], [data-testid*="webpage"], [class*="citation"], [class*="footnote"]').forEach(function(bad) {
                        bad.remove();
                    });
                }
                clone.querySelectorAll('div, span, section, figure, aside').forEach(function(el) {
                    if (!el.querySelector('img, video, table, pre, code') && !(el.textContent || '').trim()) {
                        el.remove();
                    }
                });
                return clone.innerHTML || '';
            }

            function isBoilerplate(txt) {
                var t = txt.trim();
                if (!t || /^[\d.\-\s]+$/.test(t)) return true;
                return /^(đây là bản sao|báo cáo hội thoại|this is a copy|report conversation|chatgpt có thể mắc lỗi|chatgpt là ai và có thể mắc lỗi|chatgpt can make mistakes|chatgpt is ai and can make mistakes|hỏi chatgpt|ask anything|đăng nhập|log in|sign up|bạn đã nói|you said)\.?$/i.test(t);
            }

            function collectItems(allowFallback) {
                var items = [];
                var nodes = document.querySelectorAll('[data-message-author-role], user-query, model-response');
                if (nodes && nodes.length > 0) {
                    nodes.forEach(function(node) {
                        var roleAttr = (node.getAttribute('data-message-author-role') || node.tagName || '').toLowerCase();
                        var isUser = roleAttr === 'user' || roleAttr === 'user-query';
                        var contentNode = node.querySelector('.markdown, .whitespace-pre-wrap, [class*="query-text"], [class*="model-response-text"]') || node;
                        var html = cleanCloneHtml(contentNode);
                        var plain = html.replace(/<[^>]*>/g, '').trim();
                        if (plain.length > 0 && !isBoilerplate(plain)) {
                            items.push({ isUser: isUser, html: html, plainLen: plain.length });
                        }
                    });
                    if (items.length > 0) return items;
                }

                var turns = document.querySelectorAll('article, [data-testid^="conversation-turn"]');
                if (turns && turns.length > 0) {
                    turns.forEach(function(turn) {
                        var isUser = !!turn.querySelector('[data-message-author-role="user"], .bg-token-message-surface');
                        var contentNode = turn.querySelector('.markdown, .prose, .whitespace-pre-wrap') || turn;
                        var html = cleanCloneHtml(contentNode);
                        var plain = html.replace(/<[^>]*>/g, '').trim();
                        if (plain.length > 0 && !isBoilerplate(plain)) {
                            items.push({ isUser: isUser, html: html, plainLen: plain.length });
                        }
                    });
                    if (items.length > 0) return items;
                }

                var mdNodes = document.querySelectorAll('main .markdown, main .prose, [role="main"] .markdown, [role="main"] .prose');
                if (mdNodes && mdNodes.length > 0) {
                    mdNodes.forEach(function(md) {
                        var html = cleanCloneHtml(md);
                        var plain = html.replace(/<[^>]*>/g, '').trim();
                        if (plain.length > 0 && !isBoilerplate(plain)) {
                            items.push({ isUser: false, html: html, plainLen: plain.length });
                        }
                    });
                    if (items.length > 0) return items;
                }

                if (allowFallback) {
                    var mainEl = document.querySelector('main, [role="main"]') || document.body;
                    if (mainEl) {
                        var clone = mainEl.cloneNode(true);
                        clone.querySelectorAll('header, nav, aside, form, footer, button, svg, input, textarea, [role="dialog"], [data-testid*="composer"], [class*="bg-linear-to-t"], [class*="sticky"], [class*="fixed"]').forEach(function(bad) {
                            bad.remove();
                        });
                        clone.querySelectorAll('p, div, span, a').forEach(function(el) {
                            var t = (el.innerText || el.textContent || '').trim();
                            if (t.length > 0 && t.length < 220 && (
                                t.indexOf('Đây là bản sao của một cuộc trò chuyện') !== -1 ||
                                t.indexOf('Báo cáo hội thoại') !== -1 ||
                                t.indexOf('This is a copy of a conversation') !== -1 ||
                                t.indexOf('Report conversation') !== -1 ||
                                t.indexOf('ChatGPT có thể mắc lỗi') !== -1 ||
                                t.indexOf('ChatGPT là AI và có thể mắc lỗi') !== -1 ||
                                t.indexOf('ChatGPT can make mistakes') !== -1 ||
                                t === 'Đăng nhập' || t === 'Log in' || t === 'Sign up'
                            )) {
                                el.remove();
                            }
                        });
                        var html = clone.innerHTML || '';
                        var plain = html.replace(/<[^>]*>/g, '').trim();
                        if (plain.length > 30 && !isBoilerplate(plain)) {
                            items.push({ isUser: false, html: html, plainLen: plain.length });
                        }
                    }
                }
                return items;
            }

            function scheduleExtract(delayMs) {
                if (window.__cdmExtracted) return;
                if (pendingTimer) clearTimeout(pendingTimer);
                pendingTimer = setTimeout(tryExtract, delayMs);
            }

            function tryExtract() {
                if (window.__cdmExtracted) return;
                var elapsed = Date.now() - startMs;
                var allowFallback = elapsed >= 6500;
                var items = collectItems(allowFallback);
                var totalLen = 0;
                for (var i = 0; i < items.length; i++) totalLen += items[i].plainLen;

                var bodyText = ((document.body && (document.body.innerText || document.body.textContent)) || '').toLowerCase();
                var isBrokenPage = elapsed >= 2000 && items.length === 0 && (
                    bodyText.indexOf('unable to load conversation') !== -1 ||
                    bodyText.indexOf('conversation not found') !== -1 ||
                    bodyText.indexOf('shared link has been deleted') !== -1 ||
                    bodyText.indexOf('không thể tải cuộc trò chuyện') !== -1 ||
                    bodyText.indexOf('không tìm thấy cuộc trò chuyện') !== -1 ||
                    bodyText.indexOf('page not found') !== -1 ||
                    (bodyText.indexOf('404') !== -1 && bodyText.length < 400)
                );
                if (isBrokenPage) {
                    window.__cdmExtracted = true;
                    if (observer) { try { observer.disconnect(); } catch (e) {} }
                    if (window.CdmReaderBridge && window.CdmReaderBridge.onCompileError) {
                        window.CdmReaderBridge.onCompileError('${if (isEnglish) "Compilation error: Broken or deleted shared conversation link." else "Lỗi biên dịch liên kết: Link chia sẻ bị hỏng hoặc cuộc trò chuyện đã bị xóa."}');
                    }
                    return;
                }

                if (!items || items.length === 0 || (totalLen < 25 && elapsed < 9000)) {
                    if (elapsed < 10500) {
                        scheduleExtract(350);
                    } else {
                        window.__cdmExtracted = true;
                        if (observer) { try { observer.disconnect(); } catch (e) {} }
                        if (window.CdmReaderBridge && window.CdmReaderBridge.onCompileError) {
                            window.CdmReaderBridge.onCompileError('${if (isEnglish) "Compilation error: Shared link is broken or contains no readable conversation." else "Lỗi biên dịch liên kết: Link hỏng hoặc không có nội dung hội thoại hợp lệ."}');
                        }
                    }
                    return;
                }
                if (firstMatchAt === 0) {
                    firstMatchAt = Date.now();
                    scheduleExtract(350);
                    return;
                }
                if (Date.now() - firstMatchAt < 300 && elapsed < 12000) {
                    scheduleExtract(200);
                    return;
                }

                window.__cdmExtracted = true;
                if (observer) {
                    try { observer.disconnect(); } catch (e) {}
                }

                var root = document.createElement('div');
                root.id = 'cdm-clean-reader';
                items.forEach(function(item) {
                    var card = document.createElement('div');
                    card.className = 'cdm-turn ' + (item.isUser ? 'user' : 'ai');
                    var badge = document.createElement('div');
                    badge.className = 'cdm-badge ' + (item.isUser ? 'user' : 'ai');
                    badge.textContent = item.isUser ? '$userLabel' : 'AI';
                    var body = document.createElement('div');
                    body.className = 'cdm-body';
                    body.innerHTML = item.html;
                    card.appendChild(badge);
                    card.appendChild(body);
                    root.appendChild(card);
                });

                document.head.innerHTML = '<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">';
                var st = document.createElement('style');
                st.textContent =
                    'html, body { margin: 0; padding: 6px 10px 10px 10px; background: $bgHex; color: $textHex; font-family: -apple-system, Roboto, sans-serif; font-size: 14.5px; line-height: 1.5; max-width: 100%; overflow-x: hidden; word-wrap: break-word; box-sizing: border-box; } ' +
                    '*, *::before, *::after { box-sizing: border-box; max-width: 100%; } ' +
                    '.cdm-turn { padding: 8px 10px; margin-bottom: 6px; border-radius: 10px; background: $surfaceHex; border: 1px solid $borderHex; } ' +
                    '.cdm-turn:first-child { margin-top: 0; } ' +
                    '.cdm-turn.user { background: $userBgHex; border-color: transparent; } ' +
                    '.cdm-badge { font-size: 10.5px; font-weight: 700; margin-bottom: 2px; letter-spacing: 0.3px; } ' +
                    '.cdm-badge.user { color: $accentHex; } ' +
                    '.cdm-badge.ai { color: $aiBadgeHex; } ' +
                    '.cdm-body > :first-child { margin-top: 0 !important; } ' +
                    '.cdm-body p { margin: 4px 0; } ' +
                    '.cdm-body div:not(.cdm-source-chip):not(.cdm-turn) { border: none !important; box-shadow: none !important; } ' +
                    '.cdm-body ul, .cdm-body ol { padding-left: 18px; margin: 4px 0; } ' +
                    '.cdm-body li { margin: 2px 0; } ' +
                    '.cdm-body pre { background: $codeBgHex; padding: 8px 10px; border-radius: 8px; overflow-x: auto; font-size: 12.5px; } ' +
                    '.cdm-body code { background: $codeBgHex; padding: 1px 4px; border-radius: 4px; font-size: 12.5px; } ' +
                    '.cdm-body a { color: $accentHex; text-decoration: underline; } ' +
                    ${if (compactMode) "'html, body, * { -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; } img, picture, figure, video { display: none !important; } ' +" else ""}
                    '.cdm-body img { max-width: 100%; height: auto; border-radius: 8px; } ' +
                    '.cdm-body img.cdm-favicon { width: 14px !important; height: 14px !important; min-width: 14px !important; max-width: 14px !important; display: inline-block !important; vertical-align: middle !important; border-radius: 3px !important; margin: 0 3px 0 0 !important; object-fit: contain !important; } ' +
                    '.cdm-body a.cdm-source-chip, .cdm-body .cdm-source-chip { display: inline-flex !important; align-items: center !important; gap: 4px !important; padding: 2px 8px !important; margin: 2px 4px 2px 0 !important; border-radius: 999px !important; background: #F1F5F9 !important; border: 1px solid #E2E8F0 !important; color: #334155 !important; font-size: 12px !important; line-height: 1.3 !important; text-decoration: none !important; vertical-align: middle !important; width: auto !important; } ' +
                    '.cdm-body .cdm-source-chip * { display: inline !important; margin: 0 !important; padding: 0 !important; }';
                document.head.appendChild(st);
                root.querySelectorAll('img').forEach(function(img) {
                    var w = parseInt(img.getAttribute('width') || '0', 10);
                    var h = parseInt(img.getAttribute('height') || '0', 10);
                    var src = (img.getAttribute('src') || '').toLowerCase();
                    var inLink = !!img.closest('a, button, [class*="citation"], [class*="pill"], [class*="chip"], [class*="source"]');
                    var isSmall = (w > 0 && w <= 48) || (h > 0 && h <= 48) || (img.naturalWidth > 0 && img.naturalWidth <= 96 && img.naturalHeight <= 96);
                    if (inLink || isSmall || src.indexOf('favicon') !== -1 || src.indexOf('s2/favicons') !== -1 || src.indexOf('icon') !== -1) {
                        if (${if (compactMode) "true" else "false"}) {
                            var badChip = img.parentElement;
                            while (badChip && badChip.parentElement && badChip.parentElement !== root && !badChip.parentElement.classList.contains('cdm-body')) {
                                var bp = badChip.parentElement;
                                var bpText = (bp.innerText || bp.textContent || '').trim();
                                if (bpText.length <= 45 && !bp.querySelector('p, ul, ol, h1, h2, h3, h4, pre, table')) {
                                    badChip = bp;
                                } else {
                                    break;
                                }
                            }
                            if (badChip && badChip !== root && (badChip.innerText || badChip.textContent || '').trim().length <= 45) {
                                badChip.remove();
                            } else {
                                img.remove();
                            }
                        } else {
                            img.classList.add('cdm-favicon');
                            var chip = img.parentElement;
                            while (chip && chip.parentElement && chip.parentElement !== root && !chip.parentElement.classList.contains('cdm-body')) {
                                var p = chip.parentElement;
                                var pText = (p.innerText || p.textContent || '').trim();
                                if (pText.length <= 45 && !p.querySelector('p, ul, ol, h1, h2, h3, h4, pre, table')) {
                                    chip = p;
                                } else {
                                    break;
                                }
                            }
                            if (chip && chip !== root && (chip.innerText || chip.textContent || '').trim().length <= 45) {
                                chip.classList.add('cdm-source-chip');
                            }
                        }
                    } else {
                        img.addEventListener('load', function() {
                            if (img.naturalWidth > 0 && img.naturalWidth <= 96 && img.naturalHeight <= 96) {
                                if (${if (compactMode) "true" else "false"}) {
                                    img.remove();
                                } else {
                                    img.classList.add('cdm-favicon');
                                }
                            }
                        });
                    }
                });
                if (${if (compactMode) "true" else "false"}) {
                    root.querySelectorAll('span, div, a').forEach(function(el) {
                        var t = (el.innerText || el.textContent || '').trim();
                        if (/^\+\d+$/.test(t)) {
                            el.remove();
                        }
                    });
                }
                document.body.innerHTML = '';
                document.body.appendChild(root);
                window.scrollTo(0, 0);
                setTimeout(function() { window.scrollTo(0, 0); }, 100);
                setTimeout(function() { window.scrollTo(0, 0); }, 350);
            }

            if (typeof MutationObserver !== 'undefined' && document.documentElement) {
                observer = new MutationObserver(function() {
                    if (!window.__cdmExtracted) {
                        scheduleExtract(250);
                    }
                });
                observer.observe(document.documentElement, { childList: true, subtree: true });
            }
            scheduleExtract(350);
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}
