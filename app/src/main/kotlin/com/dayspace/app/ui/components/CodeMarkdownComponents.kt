package com.dayspace.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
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

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF161B22) else Color(0xFFF6F8FA)
    val headerBg = if (isDark) Color(0xFF21262D) else Color(0xFFEFF2F5)
    val highlighted = remember(code, language, isDark) {
        highlightCodeSnippet(code, language, isDark)
    }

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
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textSecondary
                )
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
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            Text(
                text = highlighted,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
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

@Composable
fun MarkdownAndChatGptText(
    text: String,
    style: TextStyle,
    color: Color,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blocks = remember(text) { parseMarkdownCodeBlocks(text) }
    val boldRegex = remember { Regex("\\*\\*(.+?)\\*\\*") }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is RichTextBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        isEnglish = isEnglish
                    )
                }
                is RichTextBlock.Prose -> {
                    val lines = block.text.lines()
                    var idx = 0
                    while (idx < lines.size) {
                        val line = lines[idx].trimEnd()
                        val trimmed = line.trimStart()
                        when {
                            trimmed == "---" || trimmed == "***" -> {
                                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                idx++
                            }
                            trimmed.startsWith("# ") -> {
                                Text(
                                    text = trimmed.removePrefix("# "),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                                idx++
                            }
                            trimmed.startsWith("## ") -> {
                                Text(
                                    text = trimmed.removePrefix("## "),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                                idx++
                            }
                            trimmed.startsWith("### ") -> {
                                Text(
                                    text = trimmed.removePrefix("### "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = color
                                )
                                idx++
                            }
                            trimmed.startsWith("> ") -> {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = trimmed.removePrefix("> "),
                                        style = style,
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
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
                                        Text(
                                            text = buf.toString(),
                                            style = style,
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else color
                                        )
                                    }
                                }
                                idx = nextIdx
                            }
                            trimmed.isNotBlank() -> {
                                val displayLine = if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                                    "• " + trimmed.drop(2)
                                } else {
                                    line
                                }
                                val linkAnnotated = buildLinkifiedAnnotatedString(
                                    text = displayLine,
                                    linkColor = MaterialTheme.colorScheme.primary
                                )
                                val annotated = remember(displayLine, boldRegex) {
                                    if (!displayLine.contains("**")) {
                                        linkAnnotated
                                    } else {
                                        buildAnnotatedString {
                                            var last = 0
                                            boldRegex.findAll(displayLine).forEach { m ->
                                                if (m.range.first > last) append(displayLine.substring(last, m.range.first))
                                                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                                                append(m.groupValues[1])
                                                pop()
                                                last = m.range.last + 1
                                            }
                                            if (last < displayLine.length) append(displayLine.substring(last))
                                        }
                                    }
                                }
                                var layoutResult by remember(displayLine) { mutableStateOf<TextLayoutResult?>(null) }
                                Text(
                                    text = annotated,
                                    style = style,
                                    color = color,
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
                                idx++
                            }
                            else -> idx++
                        }
                    }
                }
            }
        }
    }
}
