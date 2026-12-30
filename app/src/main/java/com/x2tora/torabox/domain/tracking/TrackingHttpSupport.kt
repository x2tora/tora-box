package com.x2tora.torabox.domain.tracking

import kotlinx.coroutines.delay
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import kotlin.random.Random

internal data class HttpReply(
    val statusCode: Int,
    val body: String,
    val cookies: String = ""
)

/**
 * Shared HTTP client (with suspending exponential backoff + jitter for idempotent GETs)
 * and HTML/JSON parsing helpers used across carrier tracker adapters.
 */
object TrackingHttpSupport {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 15; SM-S938N) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

    private const val MAX_GET_RETRIES = 2
    private val RETRYABLE_HTTP_CODES = setOf(429, 502, 503, 504)

    private fun backoffDelayMs(attempt: Int): Long {
        val base = 300L * (1L shl attempt)
        return base + Random.nextLong(0L, 180L)
    }

    private fun extractSetCookies(conn: HttpURLConnection): String =
        conn.headerFields
            .entries
            .firstOrNull { it.key.equals("Set-Cookie", ignoreCase = true) }
            ?.value
            ?.joinToString("; ") { it.substringBefore(";").trim() }
            .orEmpty()

    internal suspend fun httpGetSuspend(
        urlStr: String,
        cookies: String = "",
        responseCharset: Charset = Charsets.UTF_8
    ): HttpReply {
        var lastErr: IOException? = null
        for (attempt in 0..MAX_GET_RETRIES) {
            try {
                val reply = httpGet(urlStr, cookies, responseCharset)
                if (reply.statusCode in RETRYABLE_HTTP_CODES && attempt < MAX_GET_RETRIES) {
                    delay(backoffDelayMs(attempt))
                    continue
                }
                return reply
            } catch (e: IOException) {
                lastErr = e
                if (attempt < MAX_GET_RETRIES) {
                    delay(backoffDelayMs(attempt))
                }
            }
        }
        throw lastErr!!
    }

    internal fun httpGet(
        urlStr: String,
        cookies: String = "",
        responseCharset: Charset = Charsets.UTF_8
    ): HttpReply {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "text/html,application/json,*/*")
            if (cookies.isNotBlank()) setRequestProperty("Cookie", cookies)
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(responseCharset)?.use { it.readText() }.orEmpty()
            HttpReply(code, body, extractSetCookies(conn))
        } finally {
            conn.disconnect()
        }
    }

    // POSTs are not idempotent and are never retried blindly.
    internal suspend fun httpPostSuspend(
        urlStr: String,
        formBody: String,
        cookies: String = "",
        responseCharset: Charset = Charsets.UTF_8
    ): HttpReply = httpPost(urlStr, formBody, cookies, responseCharset)

    internal fun httpPost(
        urlStr: String,
        formBody: String,
        cookies: String = "",
        responseCharset: Charset = Charsets.UTF_8
    ): HttpReply {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 9000
            readTimeout = 12000
            doOutput = true
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json,text/html,*/*")
            if (cookies.isNotBlank()) setRequestProperty("Cookie", cookies)
        }
        return try {
            conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(responseCharset)?.use { it.readText() }.orEmpty()
            HttpReply(code, body, extractSetCookies(conn))
        } finally {
            conn.disconnect()
        }
    }

    internal suspend fun httpPostJsonSuspend(urlStr: String, jsonBody: String): HttpReply =
        httpPostJson(urlStr, jsonBody)

    internal fun httpPostJson(urlStr: String, jsonBody: String): HttpReply {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 9000
            readTimeout = 12000
            doOutput = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpReply(code, body, extractSetCookies(conn))
        } finally {
            conn.disconnect()
        }
    }

    fun extractTrs(html: String): List<String> =
        Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }.toList()

    fun extractTdTextsPreserveBreaks(html: String): List<String> =
        Regex("""<td\b[^>]*>([\s\S]*?)</td>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { match ->
                val withNewlines = match.groupValues[1]
                    .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                stripTags(withNewlines)
            }
            .toList()

    fun extractThTdMap(html: String): Map<String, String> {
        val map = linkedMapOf<String, String>()
        val pairRegex = Regex("""<th\b[^>]*>([\s\S]*?)</th>\s*<td\b[^>]*>([\s\S]*?)</td>""", RegexOption.IGNORE_CASE)
        pairRegex.findAll(html).forEach { m ->
            val k = stripTags(m.groupValues[1]).replace(Regex("\\s+"), " ").trim()
            val v = stripTags(m.groupValues[2]).replace(Regex("\\s+"), " ").trim()
            if (k.isNotBlank() && v.isNotBlank()) map[k] = v
        }
        return map
    }

    fun stripTags(raw: String): String {
        val noComments = raw.replace(Regex("""<!--[\s\S]*?-->"""), "")
        val noScripts = noComments.replace(Regex("""<script\b[^>]*>[\s\S]*?</script>""", RegexOption.IGNORE_CASE), "")
        val noTags = noScripts.replace(Regex("""<[^>]+>"""), " ")
        return decodeHtmlEntities(noTags)
            .lines()
            .joinToString("\n") { it.replace(Regex("""[ \t]+"""), " ").trim() }
            .trim()
    }

    fun decodeHtmlEntities(text: String): String = text
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    fun cleanValue(raw: String?): String {
        val t = raw?.trim().orEmpty()
        return if (t.equals("null", ignoreCase = true) || t == "-") "" else t
    }

    fun formatDateTimePair(dateRaw: String, timeRaw: String): String {
        val dDigits = dateRaw.filter(Char::isDigit)
        val formattedDate = if (dDigits.length >= 8) {
            "${dDigits.substring(0, 4)}.${dDigits.substring(4, 6)}.${dDigits.substring(6, 8)}"
        } else {
            dateRaw.replace("-", ".")
        }
        val tDigits = timeRaw.filter(Char::isDigit)
        val formattedTime = when {
            tDigits.length >= 4 -> "${tDigits.substring(0, 2)}:${tDigits.substring(2, 4)}"
            timeRaw.isNotBlank() -> timeRaw
            else -> ""
        }
        return listOf(formattedDate, formattedTime).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun extractDriverInfo(text: String): Pair<String, String> {
        val phone = Regex("""0\d{1,2}-\d{3,4}-\d{4}""").find(text)?.value.orEmpty()
        val name = Regex("""(?:배송기사|담당자|기사님|집배원|사원)?\s*([가-힣]{2,4})\s*\(?0\d{1,2}-\d{3,4}-\d{4}""")
            .find(text)?.groupValues?.getOrNull(1).orEmpty()
        return name to phone
    }
}
