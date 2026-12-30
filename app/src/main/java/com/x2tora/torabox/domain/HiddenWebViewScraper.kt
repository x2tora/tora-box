package com.x2tora.torabox.domain

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.model.TrackingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

sealed interface WebViewScrapeOutcome {
    data class Success(val result: TrackingResult) : WebViewScrapeOutcome
    data object BlockedByCaptcha : WebViewScrapeOutcome
    data object Empty : WebViewScrapeOutcome
}

/**
 * Offscreen WebView fallback for JS-rendered carrier tracking pages when HTTP endpoints fail.
 * Respects CAPTCHA and login walls (never attempts to bypass them).
 */
object HiddenWebViewScraper {

    private const val MAX_SPA_POLL_ATTEMPTS = 4
    private const val SPA_POLL_DELAY_MS = 650L
    private val scrapeSemaphore = Semaphore(1)

    private val blockedMarkers = listOf(
        "recaptcha", "hcaptcha", "turnstile", "보안문자", "자동입력방지", "captcha",
        "로그인 후 조회", "로그인 후 확인", "로그인이 필요", "로그인해 주세요", "로그인 해주세요", "로그인하셔야"
    )

    suspend fun fetchTracking(
        context: Context,
        carrier: CarrierInfo,
        waybill: String
    ): TrackingResult? = (fetchTrackingOutcome(context, carrier, waybill) as? WebViewScrapeOutcome.Success)?.result

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetchTrackingOutcome(
        context: Context,
        carrier: CarrierInfo,
        waybill: String
    ): WebViewScrapeOutcome {
        val template = carrier.trackingUrlTemplate
        if (template.isBlank() || !template.contains("{waybill}")) return WebViewScrapeOutcome.Empty
        val targetUrl = template.replace("{waybill}", waybill)

        return scrapeSemaphore.withPermit {
            val outcome = withTimeoutOrNull(14_000L) {
                withContext(Dispatchers.Main.immediate) {
                    suspendCancellableCoroutine<WebViewScrapeOutcome> { cont ->
                        val webView = WebView(context.applicationContext)
                        val finished = AtomicBoolean(false)
                        val pollStarted = AtomicBoolean(false)
                        val mainHandler = Handler(Looper.getMainLooper())
                        var pendingPoll: Runnable? = null

                        fun destroyOnMain() {
                            val action = Runnable {
                                runCatching {
                                    pendingPoll?.let(webView::removeCallbacks)
                                    pendingPoll = null
                                    webView.stopLoading()
                                    webView.destroy()
                                }
                            }
                            if (Looper.myLooper() == Looper.getMainLooper()) {
                                action.run()
                            } else {
                                mainHandler.post(action)
                            }
                        }

                        fun complete(result: WebViewScrapeOutcome) {
                            if (finished.compareAndSet(false, true)) {
                                destroyOnMain()
                                if (cont.isActive) cont.resume(result)
                            }
                        }

                        val extractJs = """
                            (function() {
                                var text = document.body ? document.body.innerText : '';
                                var rows = [];
                                var trs = document.querySelectorAll('table tbody tr, .tracking-list li, .delivery-step li, [class*="track"] tr, [class*="history"] li');
                                for (var i = 0; i < trs.length && i < 40; i++) {
                                    var rowText = trs[i].innerText.replace(/\s+/g, ' ').trim();
                                    if (rowText.length > 4) rows.push(rowText);
                                }
                                return JSON.stringify({ body: text.slice(0, 2500), rows: rows });
                            })();
                        """.trimIndent()

                        fun pollDom(view: WebView, attempt: Int) {
                            if (finished.get()) return
                            view.evaluateJavascript(extractJs) { raw ->
                                if (finished.get()) return@evaluateJavascript
                                val parsed = parseEvaluatedOutcome(raw.orEmpty(), carrier, waybill)
                                when {
                                    parsed is WebViewScrapeOutcome.Success ||
                                        parsed is WebViewScrapeOutcome.BlockedByCaptcha ||
                                        attempt >= MAX_SPA_POLL_ATTEMPTS -> complete(parsed)
                                    else -> {
                                        val nextPoll = Runnable { pollDom(view, attempt + 1) }
                                        pendingPoll = nextPoll
                                        view.postDelayed(nextPoll, SPA_POLL_DELAY_MS)
                                    }
                                }
                            }
                        }

                        webView.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadsImagesAutomatically = false
                            blockNetworkImage = true
                            cacheMode = WebSettings.LOAD_NO_CACHE
                        }

                        webView.webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (view == null || finished.get()) return
                                if (pollStarted.compareAndSet(false, true)) {
                                    pollDom(view, attempt = 1)
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    complete(WebViewScrapeOutcome.Empty)
                                }
                            }
                        }

                        cont.invokeOnCancellation {
                            if (finished.compareAndSet(false, true)) {
                                destroyOnMain()
                            }
                        }
                        webView.loadUrl(targetUrl)
                    }
                }
            }
            outcome ?: WebViewScrapeOutcome.Empty
        }
    }

    internal fun parseEvaluatedPayload(
        rawEvalResult: String,
        carrier: CarrierInfo,
        waybill: String
    ): TrackingResult? = (parseEvaluatedOutcome(rawEvalResult, carrier, waybill) as? WebViewScrapeOutcome.Success)?.result

    internal fun parseEvaluatedOutcome(
        rawEvalResult: String,
        carrier: CarrierInfo,
        waybill: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): WebViewScrapeOutcome {
        val trimmed = rawEvalResult.trim()
        if (trimmed.isEmpty() || trimmed == "null") return WebViewScrapeOutcome.Empty

        val decodedJsonText = runCatching {
            val token = JSONTokener(trimmed).nextValue()
            when (token) {
                is String -> token
                is JSONObject -> token.toString()
                else -> trimmed
            }
        }.getOrElse {
            trimmed
                .removeSurrounding("\"")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
        }

        val json = runCatching { JSONObject(decodedJsonText) }.getOrNull() ?: return WebViewScrapeOutcome.Empty
        val body = json.optString("body")
        if (blockedMarkers.any { body.contains(it, ignoreCase = true) }) {
            return WebViewScrapeOutcome.BlockedByCaptcha
        }

        val refCal = Calendar.getInstance(Locale.KOREA).apply { timeInMillis = nowEpochMs }
        val refYear = refCal.get(Calendar.YEAR)
        val refMonth = refCal.get(Calendar.MONTH) + 1

        val rowsArray = json.optJSONArray("rows") ?: JSONArray()
        val events = mutableListOf<TrackingEvent>()
        val timeRegex = Regex("""(\d{4}[.\-/]\d{2}[.\-/]\d{2}(?:\s+\d{2}:\d{2}(?::\d{2})?)?|\d{2}[.\-/]\d{2}\s+\d{2}:\d{2})""")

        for (i in 0 until rowsArray.length()) {
            val row = rowsArray.optString(i).trim()
            if (row.length < 6) continue
            val timeMatch = timeRegex.find(row)?.groupValues?.getOrNull(1).orEmpty()
            if (timeMatch.isEmpty()) continue
            val remainder = row.replace(timeMatch, "").replace(Regex("\\s+"), " ").trim()
            if (remainder.isBlank()) continue
            val normalizedTime = normalizeTimestampYearAware(timeMatch, refYear, refMonth)
            val phase = KoreanCarrierCatalog.inferPhaseFromText(remainder)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, remainder, phase)
            events += TrackingEvent(
                timeIso = normalizedTime,
                displayTime = normalizedTime.take(16),
                statusName = remainder.take(28),
                phase = phase,
                carrierStageIndex = stageIdx,
                location = "",
                description = remainder
            )
        }

        if (events.isEmpty()) return WebViewScrapeOutcome.Empty
        val sorted = events.sortedByDescending { it.timeIso }
        val latest = sorted.first()
        return WebViewScrapeOutcome.Success(
            TrackingResult(
                carrierId = carrier.id,
                waybillNumber = waybill,
                currentStatusLabel = latest.statusName,
                currentPhase = latest.phase,
                currentCarrierStageIndex = latest.carrierStageIndex,
                events = sorted,
                syncSource = "WebView 자동조회"
            )
        )
    }

    private fun normalizeTimestampYearAware(raw: String, refYear: Int, refMonth: Int): String {
        val dotted = raw.replace("-", ".").replace("/", ".")
        if (dotted.length >= 4 && dotted.take(4).all(Char::isDigit)) {
            return dotted
        }
        val month = dotted.take(2).toIntOrNull()
        val year = if (month != null && month > refMonth + 1) refYear - 1 else refYear
        return "$year.$dotted"
    }
}
