package com.dayspace.app.domain.model

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID

data class DecodedJwtResult(
    val headerJson: String,
    val payloadJson: String,
    val subject: String?,
    val issuedAtEpoch: Long?,
    val expiresAtEpoch: Long?,
    val isExpired: Boolean?,
    val statusLabelVi: String,
    val statusLabelEn: String
)

data class EpochConversionResult(
    val epochSeconds: Long,
    val epochMillis: Long,
    val utcIso: String,
    val localFormatted: String,
    val vnFormatted: String
)

data class RegexMatchItem(
    val range: IntRange,
    val value: String,
    val groups: List<String>
)

private class PureJsonParser(private val src: String) {
    private var pos = 0

    fun parseRoot(): Any? {
        skipWhitespace()
        if (pos >= src.length) fail("Empty JSON input")
        val value = parseValue()
        skipWhitespace()
        if (pos < src.length) {
            fail("Unexpected trailing character '${src[pos]}'")
        }
        return value
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) fail("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> fail("Unexpected character '$ch'")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (true) {
            skipWhitespace()
            if (pos >= src.length || src[pos] != '"') {
                fail("Expected object key string")
            }
            val key = parseString()
            skipWhitespace()
            if (pos >= src.length || src[pos] != ':') {
                fail("Expected ':' after key \"$key\"")
            }
            pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos >= src.length) fail("Unterminated object")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> fail("Expected ',' or '}' in object")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = ArrayList<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (true) {
            list += parseValue()
            skipWhitespace()
            if (pos >= src.length) fail("Unterminated array")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> fail("Expected ',' or ']' in array")
            }
        }
    }

    private fun parseString(): String {
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= src.length) fail("Unterminated escape sequence")
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) fail("Invalid unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            val code = hex.toIntOrNull(16) ?: fail("Invalid hex unicode '$hex'")
                            sb.append(code.toChar())
                            pos += 4
                        }
                        else -> fail("Unknown escape '\\$esc'")
                    }
                }
                else -> {
                    if (ch.code < 0x20) fail("Unescaped control character in string")
                    sb.append(ch)
                }
            }
        }
        fail("Unterminated string literal")
    }

    private fun parseNumber(): JsonNumberToken {
        val start = pos
        if (src[pos] == '-') pos++
        if (pos >= src.length) fail("Invalid number")
        if (src[pos] == '0') {
            pos++
        } else if (src[pos] in '1'..'9') {
            while (pos < src.length && src[pos] in '0'..'9') pos++
        } else {
            fail("Invalid number")
        }
        if (pos < src.length && src[pos] == '.') {
            pos++
            if (pos >= src.length || src[pos] !in '0'..'9') fail("Invalid fractional number")
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            if (pos >= src.length || src[pos] !in '0'..'9') fail("Invalid exponent")
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        return JsonNumberToken(src.substring(start, pos))
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!src.startsWith(literal, pos)) {
            fail("Expected '$literal'")
        }
        pos += literal.length
        return value
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos] in charArrayOf(' ', '\t', '\r', '\n')) {
            pos++
        }
    }

    private fun fail(message: String): Nothing {
        var line = 1
        var col = 1
        val limit = pos.coerceAtMost(src.length)
        for (i in 0 until limit) {
            if (src[i] == '\n') {
                line++
                col = 1
            } else {
                col++
            }
        }
        throw IllegalArgumentException("$message (line $line, col $col)")
    }
}

private data class JsonNumberToken(val raw: String)

private fun appendJsonString(sb: StringBuilder, value: String) {
    sb.append('"')
    for (ch in value) {
        when (ch) {
            '"' -> sb.append("\\\"")
            '\\' -> sb.append("\\\\")
            '\b' -> sb.append("\\b")
            '\u000C' -> sb.append("\\f")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            else -> if (ch.code < 0x20) {
                sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
            } else {
                sb.append(ch)
            }
        }
    }
    sb.append('"')
}

private fun renderJsonValue(sb: StringBuilder, value: Any?, indentSpaces: Int, depth: Int) {
    when (value) {
        null -> sb.append("null")
        is Boolean -> sb.append(value.toString())
        is JsonNumberToken -> sb.append(value.raw)
        is String -> appendJsonString(sb, value)
        is Map<*, *> -> {
            if (value.isEmpty()) {
                sb.append("{}")
                return
            }
            sb.append('{')
            val entries = value.entries.toList()
            entries.forEachIndexed { idx, (k, v) ->
                if (indentSpaces > 0) {
                    sb.append('\n').append(" ".repeat((depth + 1) * indentSpaces))
                }
                appendJsonString(sb, k.toString())
                sb.append(if (indentSpaces > 0) ": " else ":")
                renderJsonValue(sb, v, indentSpaces, depth + 1)
                if (idx < entries.lastIndex) sb.append(',')
            }
            if (indentSpaces > 0) {
                sb.append('\n').append(" ".repeat(depth * indentSpaces))
            }
            sb.append('}')
        }
        is List<*> -> {
            if (value.isEmpty()) {
                sb.append("[]")
                return
            }
            sb.append('[')
            value.forEachIndexed { idx, item ->
                if (indentSpaces > 0) {
                    sb.append('\n').append(" ".repeat((depth + 1) * indentSpaces))
                }
                renderJsonValue(sb, item, indentSpaces, depth + 1)
                if (idx < value.lastIndex) sb.append(',')
            }
            if (indentSpaces > 0) {
                sb.append('\n').append(" ".repeat(depth * indentSpaces))
            }
            sb.append(']')
        }
        else -> appendJsonString(sb, value.toString())
    }
}

object DevToolboxEngine {
    private val secureRandom = SecureRandom()
    private val vnZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val displayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")

    fun formatJson(input: String, indentSpaces: Int = 2): Result<String> = runCatching {
        val parsed = PureJsonParser(input).parseRoot()
        StringBuilder().also { renderJsonValue(it, parsed, indentSpaces.coerceIn(0, 8), 0) }.toString()
    }

    fun minifyJson(input: String): Result<String> = formatJson(input, indentSpaces = 0)

    fun decodeJwt(
        token: String,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Result<DecodedJwtResult> = runCatching {
        val clean = token.trim().removePrefix("Bearer ").trim()
        val parts = clean.split('.')
        require(parts.size >= 2) { "JWT phải có ít nhất 2 phần (header.payload)" }
        val decoder = Base64.getUrlDecoder()
        val rawHeader = String(decoder.decode(padBase64(parts[0])), StandardCharsets.UTF_8)
        val rawPayload = String(decoder.decode(padBase64(parts[1])), StandardCharsets.UTF_8)

        val headerMap = PureJsonParser(rawHeader).parseRoot() as? Map<*, *>
        val payloadMap = PureJsonParser(rawPayload).parseRoot() as? Map<*, *>
        require(headerMap != null && payloadMap != null) { "JWT Header/Payload không phải JSON object hợp lệ" }

        val prettyHeader = formatJson(rawHeader, 2).getOrThrow()
        val prettyPayload = formatJson(rawPayload, 2).getOrThrow()

        val sub = payloadMap["sub"]?.toString()
        val iat = (payloadMap["iat"] as? JsonNumberToken)?.raw?.toDoubleOrNull()?.toLong()
        val exp = (payloadMap["exp"] as? JsonNumberToken)?.raw?.toDoubleOrNull()?.toLong()
        val expired = exp?.let { it <= nowEpochSeconds }

        val (statusVi, statusEn) = when (expired) {
            true -> "Token đã hết hạn (exp: $exp)" to "Token expired (exp: $exp)"
            false -> {
                val minsLeft = ((exp - nowEpochSeconds) / 60L).coerceAtLeast(0L)
                "Token còn hiệu lực (~${minsLeft} phút)" to "Token valid (~${minsLeft}m left)"
            }
            null -> "Không có trường exp" to "No exp claim"
        }

        DecodedJwtResult(
            headerJson = prettyHeader,
            payloadJson = prettyPayload,
            subject = sub,
            issuedAtEpoch = iat,
            expiresAtEpoch = exp,
            isExpired = expired,
            statusLabelVi = statusVi,
            statusLabelEn = statusEn
        )
    }

    private fun padBase64(segment: String): String {
        val mod = segment.length % 4
        return if (mod == 0) segment else segment + "=".repeat(4 - mod)
    }

    fun encodeBase64(input: String): String =
        Base64.getEncoder().encodeToString(input.toByteArray(StandardCharsets.UTF_8))

    fun decodeBase64(input: String): Result<String> = runCatching {
        val cleaned = input.trim().replace("\n", "").replace("\r", "")
        val bytes = runCatching { Base64.getDecoder().decode(padBase64(cleaned)) }
            .getOrElse { Base64.getUrlDecoder().decode(padBase64(cleaned)) }
        String(bytes, StandardCharsets.UTF_8)
    }

    fun encodeUrl(input: String): String =
        URLEncoder.encode(input, StandardCharsets.UTF_8.name())

    fun decodeUrl(input: String): Result<String> = runCatching {
        URLDecoder.decode(input, StandardCharsets.UTF_8.name())
    }

    fun currentEpochSnapshot(zoneId: ZoneId = ZoneId.systemDefault()): EpochConversionResult {
        val nowMillis = System.currentTimeMillis()
        return buildEpochResult(nowMillis / 1000L, nowMillis, zoneId)
    }

    fun convertEpoch(rawInput: String, zoneId: ZoneId = ZoneId.systemDefault()): Result<EpochConversionResult> =
        runCatching {
            val trimmed = rawInput.trim()
            val num = trimmed.toLongOrNull() ?: error("Timestamp phải là số nguyên (giây hoặc mili-giây)")
            val isMillis = kotlin.math.abs(num) >= 100_000_000_000L
            val millis = if (isMillis) num else num * 1000L
            val seconds = if (isMillis) num / 1000L else num
            buildEpochResult(seconds, millis, zoneId)
        }

    private fun buildEpochResult(
        seconds: Long,
        millis: Long,
        zoneId: ZoneId
    ): EpochConversionResult {
        val instant = Instant.ofEpochMilli(millis)
        val utcIso = DateTimeFormatter.ISO_INSTANT.format(instant)
        val localFormatted = instant.atZone(zoneId).format(displayFmt)
        val vnFormatted = instant.atZone(vnZone).format(displayFmt)
        return EpochConversionResult(
            epochSeconds = seconds,
            epochMillis = millis,
            utcIso = utcIso,
            localFormatted = localFormatted,
            vnFormatted = vnFormatted
        )
    }

    fun evaluateRegex(
        pattern: String,
        text: String,
        ignoreCase: Boolean = false,
        multiline: Boolean = false
    ): Result<List<RegexMatchItem>> = runCatching {
        require(pattern.isNotEmpty()) { "Vui lòng nhập biểu thức Regex" }
        val options = buildSet {
            if (ignoreCase) add(RegexOption.IGNORE_CASE)
            if (multiline) add(RegexOption.MULTILINE)
        }
        val regex = Regex(pattern, options)
        regex.findAll(text).map { match ->
            RegexMatchItem(
                range = match.range,
                value = match.value,
                groups = match.groupValues.drop(1)
            )
        }.toList()
    }

    fun generateUuidV4(): String = UUID.randomUUID().toString()

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateStrongPassword(length: Int = 20, includeSymbols: Boolean = true): String {
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#$%^&*_-+="
        val pool = upper + lower + digits + if (includeSymbols) symbols else ""
        val targetLength = length.coerceIn(8, 64)
        return buildString(targetLength) {
            repeat(targetLength) {
                append(pool[secureRandom.nextInt(pool.length)])
            }
        }
    }
}
