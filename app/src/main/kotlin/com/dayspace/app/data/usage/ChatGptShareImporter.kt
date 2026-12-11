package com.dayspace.app.data.usage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface ChatGptImportResult {
    data class Success(val formattedMarkdown: String) : ChatGptImportResult
    data class Rejected(val reasonVi: String, val reasonEn: String) : ChatGptImportResult
}

object ChatGptShareImporter {
    private val SHARE_URL_REGEX = Regex(
        "https?://(chatgpt\\.com/(s|share)|chat\\.openai\\.com/(s|share)|gemini\\.google\\.com/share|g\\.co/gemini/share)/[^\\s)\\]]+",
        RegexOption.IGNORE_CASE
    )

    fun extractShareUrl(text: String): String? = SHARE_URL_REGEX.find(text)?.value

    suspend fun tryImportShareLink(rawUrl: String): ChatGptImportResult = withContext(Dispatchers.IO) {
        val urlStr = extractShareUrl(rawUrl.trim())
            ?: return@withContext ChatGptImportResult.Rejected(
                reasonVi = "Link không hợp lệ. Chỉ hỗ trợ link chia sẻ ChatGPT (chatgpt.com/s/... hoặc /share/...) hay Gemini (gemini.google.com/share/...).",
                reasonEn = "Invalid link. Only ChatGPT (chatgpt.com/s/... or /share/...) or Gemini (gemini.google.com/share/...) URLs are supported."
            )

        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()

            if (code == 403 || code == 429 || code == 503 ||
                body.contains("Just a moment", ignoreCase = true) ||
                body.contains("cf-browser-verification", ignoreCase = true) ||
                body.contains("Enable JavaScript and cookies", ignoreCase = true)
            ) {
                return@withContext ChatGptImportResult.Rejected(
                    reasonVi = "Từ chối đọc tự động: Link ChatGPT được bảo vệ chống bot (Cloudflare / yêu cầu trình duyệt). Vui lòng mở link trên trình duyệt hoặc copy đoạn hội thoại dán vào đây.",
                    reasonEn = "Auto-import declined: ChatGPT share link is protected by anti-bot verification. Please open it in a browser or paste the copied conversation here."
                )
            }

            if (code !in 200..299 || body.isBlank()) {
                return@withContext ChatGptImportResult.Rejected(
                    reasonVi = "Không thể mở link ChatGPT (mã lỗi HTTP $code). Link có thể đã bị thu hồi hoặc hết hạn.",
                    reasonEn = "Unable to open ChatGPT link (HTTP $code). The share link may have been revoked or expired."
                )
            }

            val titleMatch = Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE).find(body)
                ?.groupValues?.getOrNull(1)?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("ChatGPT", ignoreCase = true) }

            val descMatch = Regex("<meta\\s+name=[\"']description[\"']\\s+content=[\"'](.*?)[\"']", RegexOption.IGNORE_CASE)
                .find(body)?.groupValues?.getOrNull(1)?.trim()

            if (titleMatch == null && descMatch.isNullOrBlank()) {
                return@withContext ChatGptImportResult.Rejected(
                    reasonVi = "Từ chối đọc: Trang chia sẻ yêu cầu chạy JavaScript để giải mã nội dung. Hãy mở trên trình duyệt hoặc dán trực tiếp nội dung vào bài viết.",
                    reasonEn = "Declined: Share page requires JavaScript to render messages. Open in browser or paste the conversation text directly."
                )
            }

            val formatted = buildString {
                if (titleMatch != null) appendLine("## $titleMatch")
                if (!descMatch.isNullOrBlank()) appendLine("> $descMatch")
                appendLine("Nguồn: $urlStr")
            }.trim()

            ChatGptImportResult.Success(formatted)
        }.getOrElse { err ->
            ChatGptImportResult.Rejected(
                reasonVi = "Không thể kết nối tới link ChatGPT (${err.javaClass.simpleName}). Kiểm tra mạng hoặc dán trực tiếp nội dung hội thoại.",
                reasonEn = "Could not reach ChatGPT link (${err.javaClass.simpleName}). Check your connection or paste the conversation directly."
            )
        }
    }
}
