package com.dayspace.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

const val URL_ANNOTATION_TAG = "DAYSPACE_URL"
const val COPY_ANNOTATION_TAG = "DAYSPACE_COPY"

data class DetectedTextLink(
    val start: Int,
    val end: Int,
    val rawText: String,
    val normalizedUrl: String
)

private val TRAILING_PUNCTUATION = setOf(
    '.', ',', ';', ':', '!', '?', '\'', '"', '”', '’', '>', ']', '}'
)

private val FEED_LINK_REGEX = Regex(
    pattern = """https?://[^\s<>"]+|(?<![A-Za-z0-9@._/-])www\.[^\s<>"]+|(?<![A-Za-z0-9@._/-])(?:(?:vt|vm|m)\.)?tiktok\.com/[^\s<>"]+|(?<![A-Za-z0-9@._/-])(?:m\.)?facebook\.com/[^\s<>"]+|(?<![A-Za-z0-9@._/-])fb\.(?:watch|me)/[^\s<>"]+|(?<![A-Za-z0-9@._/-])(?:(?:m\.)?youtube\.com|youtu\.be)/[^\s<>"]+|(?<![A-Za-z0-9@._/-])(?:instagram\.com|x\.com|twitter\.com|threads\.net|google\.com|github\.com|gitlab\.com|stackoverflow\.com|figma\.com|notion\.so|linear\.app|developer\.android\.com|kotlinlang\.org|docs\.google\.com|npmjs\.com|pypi\.org|medium\.com|dev\.to)/[^\s<>"]+""",
    options = setOf(RegexOption.IGNORE_CASE)
)

fun normalizeExternalUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("https://", ignoreCase = true) ->
            "https://" + trimmed.substring(8)
        trimmed.startsWith("http://", ignoreCase = true) ->
            "http://" + trimmed.substring(7)
        else -> "https://$trimmed"
    }
}

fun extractTextLinks(text: String): List<DetectedTextLink> {
    if (text.isBlank()) return emptyList()
    val results = mutableListOf<DetectedTextLink>()
    FEED_LINK_REGEX.findAll(text).forEach { match ->
        val start = match.range.first
        var end = match.range.last + 1
        while (end > start) {
            val candidate = text.substring(start, end)
            val lastChar = candidate.last()
            val shouldTrim = lastChar in TRAILING_PUNCTUATION ||
                (lastChar == ')' && candidate.count { it == ')' } > candidate.count { it == '(' })
            if (shouldTrim) {
                end--
            } else {
                break
            }
        }
        if (end > start) {
            val raw = text.substring(start, end)
            results += DetectedTextLink(
                start = start,
                end = end,
                rawText = raw,
                normalizedUrl = normalizeExternalUrl(raw)
            )
        }
    }
    return results
}

fun buildLinkifiedAnnotatedString(
    text: String,
    linkColor: Color
): AnnotatedString {
    val links = extractTextLinks(text)
    return buildAnnotatedString {
        append(text)
        links.forEach { link ->
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline
                ),
                start = link.start,
                end = link.end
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

private val INLINE_HASH_REGEX = Regex("""(?<=^|\s)#(\S+)""")
private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")

/**
 * Formats feed post text:
 * - Any text after `#` (either `#token` or a `# line` prefix) is rendered in [linkColor]
 *   and the `#` character itself is removed from display, with tap-to-copy support.
 * - Detected email addresses and external URLs are also styled and interactive.
 */
fun buildFeedPostAnnotatedString(
    text: String,
    linkColor: Color
): AnnotatedString {
    val hashEntries = mutableListOf<Pair<IntRange, String>>()
    val cleanBuilder = StringBuilder()
    val lines = text.split('\n')

    lines.forEachIndexed { lineIndex, line ->
        if (lineIndex > 0) cleanBuilder.append('\n')
        val leadingWsLen = line.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) line.length else it }
        val afterWs = line.substring(leadingWsLen)
        if (afterWs.startsWith("# ")) {
            cleanBuilder.append(line.substring(0, leadingWsLen))
            val content = afterWs.drop(1).trimStart()
            if (content.isNotEmpty()) {
                val start = cleanBuilder.length
                cleanBuilder.append(content)
                hashEntries += (start until cleanBuilder.length) to content
            }
        } else {
            var cursor = 0
            INLINE_HASH_REGEX.findAll(line).forEach { match ->
                if (match.range.first > cursor) {
                    cleanBuilder.append(line, cursor, match.range.first)
                }
                val token = match.groupValues[1]
                val start = cleanBuilder.length
                cleanBuilder.append(token)
                hashEntries += (start until cleanBuilder.length) to token
                cursor = match.range.last + 1
            }
            if (cursor < line.length) {
                cleanBuilder.append(line, cursor, line.length)
            }
        }
    }

    val cleanText = cleanBuilder.toString()
    val links = extractTextLinks(cleanText)
    val emails = EMAIL_REGEX.findAll(cleanText).toList()
    return buildAnnotatedString {
        append(cleanText)
        hashEntries.forEach { (range, copyValue) ->
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium
                ),
                start = range.first,
                end = range.last + 1
            )
            addStringAnnotation(
                tag = COPY_ANNOTATION_TAG,
                annotation = copyValue,
                start = range.first,
                end = range.last + 1
            )
        }
        emails.forEach { emailMatch ->
            val eStart = emailMatch.range.first
            val eEnd = emailMatch.range.last + 1
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium
                ),
                start = eStart,
                end = eEnd
            )
            addStringAnnotation(
                tag = COPY_ANNOTATION_TAG,
                annotation = emailMatch.value,
                start = eStart,
                end = eEnd
            )
        }
        links.forEach { link ->
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline
                ),
                start = link.start,
                end = link.end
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

fun findUrlAtTapOffset(
    annotatedText: AnnotatedString,
    layout: TextLayoutResult,
    tapOffset: Offset
): String? {
    if (tapOffset.y < 0f || tapOffset.y > layout.size.height) return null
    val line = layout.getLineForVerticalPosition(tapOffset.y)
    if (tapOffset.x < layout.getLineLeft(line) || tapOffset.x > layout.getLineRight(line)) {
        return null
    }
    val offset = layout.getOffsetForPosition(tapOffset)
    return annotatedText
        .getStringAnnotations(tag = URL_ANNOTATION_TAG, start = offset, end = offset)
        .firstOrNull()
        ?.item
}

fun findCopyableAtTapOffset(
    annotatedText: AnnotatedString,
    layout: TextLayoutResult,
    tapOffset: Offset
): String? {
    if (tapOffset.y < 0f || tapOffset.y > layout.size.height) return null
    val line = layout.getLineForVerticalPosition(tapOffset.y)
    if (tapOffset.x < layout.getLineLeft(line) || tapOffset.x > layout.getLineRight(line)) {
        return null
    }
    val offset = layout.getOffsetForPosition(tapOffset)
    return annotatedText
        .getStringAnnotations(tag = COPY_ANNOTATION_TAG, start = offset, end = offset)
        .firstOrNull()
        ?.item
}

fun openExternalLink(context: Context, rawUrl: String): Boolean {
    val normalized = normalizeExternalUrl(rawUrl)
    val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
    val browsableIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedBrowsable = runCatching {
        context.startActivity(browsableIntent)
        true
    }.getOrDefault(false)
    if (openedBrowsable) return true

    val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(fallbackIntent)
        true
    }.getOrDefault(false)
}
