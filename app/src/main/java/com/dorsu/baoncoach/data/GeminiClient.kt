package com.dorsu.baoncoach.data

import com.dorsu.baoncoach.util.money
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/** User-presentable failure. Messages never contain the API key or raw URLs. */
class GeminiException(message: String, val httpCode: Int = 0) : Exception(message)

/**
 * Minimal Gemini REST client (Guidelines §3.2 checklist):
 *  - endpoint: generativelanguage.googleapis.com/v1beta/models/{model}:generateContent
 *  - auth via the `x-goog-api-key` header (the key never appears in a URL we log)
 *  - `responseMimeType = "application/json"` so the app renders reliable cards
 *    instead of fragile markdown text
 *  - strict prompt contract + defensive parsing with fallbacks
 *  - timeouts and friendly offline/HTTP error messages
 *  - on HTTP 503 (model overloaded) it automatically retries the next Flash
 *    model in the fallback chain (see [postWithFallback])
 *
 * Only the expense title/amount/note and weekly totals are sent — no names,
 * accounts, photos, or location are ever included.
 */
class GeminiClient(
    private val apiKey: String,
    private val model: String = "gemini-3.5-flash-lite"
) {

    suspend fun categorize(
        title: String,
        amount: Double,
        note: String,
        settings: BudgetSettings,
        recentExpenses: List<Expense>
    ): CategorizeResult {
        val spent = totalSpent(last7Days(recentExpenses))
        val prompt = buildString {
            append("You are BaonCoach, a budgeting assistant for a Filipino college student ")
            append("spending a weekly baon allowance in Philippine pesos (PHP).\n\n")
            append("Classify this ONE expense.\n")
            append("- category: exactly one of [${Categories.ALL.joinToString(", ")}]\n")
            append("- bucket: exactly one of [Needs, Wants, Savings]. ")
            append("Use Savings only when the money is being set aside and kept, not spent.\n")
            append("- tip: one short, practical money-saving tip for this exact purchase.\n")
            append("- reason: one short sentence explaining why you chose that category.\n\n")
            append("Return ONLY valid JSON with keys category, bucket, tip, reason. No markdown.\n\n")
            append("Expense: ${oneLine(title, 120)} — ${money(amount)}")
            if (note.isNotBlank()) append(" (note: ${oneLine(note, 160)})")
            append("\nWeekly allowance: ${money(settings.weeklyAllowance)}")
            append("\nAlready spent in the last 7 days: ${money(spent)}")
            append("\nSavings goal: ${oneLine(settings.savingsGoal, 80)} (${settings.savingsTargetPercent}% of allowance)")
        }

        val json = JSONObject(postWithFallback(prompt, maxTokens = 2048))
        val rawCategory = json.optString("category").trim()
        // Bug #3 guard: never trust a hallucinated category name.
        val category = if (Categories.isValid(rawCategory)) rawCategory else Categories.OTHER
        val rawBucket = json.optString("bucket").trim()
        val bucket = if (rawBucket in Buckets.ALL) rawBucket else Categories.bucketFor(category)
        // Guard: some models return a non-string tip (e.g. 0) — optString
        // would surface it literally as "0", so only accept real strings.
        val tip = (json.opt("tip") as? String)?.trim().orEmpty().ifBlank {
            "Saved under $category — tap a category chip above if that looks wrong."
        }
        val reason = json.optString("reason").trim()
        return CategorizeResult(category = category, bucket = bucket, tip = tip, reason = reason)
    }

    suspend fun weeklyPlan(
        settings: BudgetSettings,
        expenses: List<Expense>
    ): PlanDraft {
        val recent = last7Days(expenses)
        val byCategory = recent.groupBy { it.category }
            .entries
            .sortedByDescending { totalSpent(it.value) }

        val prompt = buildString {
            append("You are BaonCoach, a budgeting assistant for a Filipino college student ")
            append("spending a weekly baon allowance in Philippine pesos (PHP).\n\n")
            append("Create a realistic ONE-WEEK spending plan from the student's actual logged expenses.\n")
            append("Return ONLY valid JSON with keys:\n")
            append("- summary: 2 short sentences on this week's money situation\n")
            append("- allocations: 3 to 5 objects with label, percent (integer), amount (PHP number), advice (one short sentence). ")
            append("Labels should be buckets or categories like Needs, Food & Dining, Transport, Wants, Savings. ")
            append("Percents must add up to 100 and amounts to the weekly allowance.\n")
            append("- tips: 3 to 5 short, practical saving tips tied to the actual expenses below\n")
            append("- watchOuts: 1 to 3 honest warnings about overspending risks in this data\n\n")
            append("Weekly allowance: ${money(settings.weeklyAllowance)}\n")
            append("Savings goal: ${oneLine(settings.savingsGoal, 80)} — aim to save ${settings.savingsTargetPercent}% this week.\n\n")
            append("Spent in the last 7 days by category:\n")
            if (byCategory.isEmpty()) {
                append("(nothing logged yet)\n")
            } else {
                byCategory.forEach { (category, items) ->
                    append("- $category: ${money(totalSpent(items))}\n")
                }
            }
            append("\nRecent expenses (newest first):\n")
            if (recent.isEmpty()) {
                append("(none)\n")
            } else {
                recent.take(25).forEach { e ->
                    append("- ${oneLine(e.title, 80)} — ${money(e.amount)} [${e.category}]\n")
                }
            }
        }

        val json = JSONObject(postWithFallback(prompt, maxTokens = 4096))
        val allocations = mutableListOf<Allocation>()
        val allocArray = json.optJSONArray("allocations") ?: JSONArray()
        for (i in 0 until allocArray.length()) {
            val a = allocArray.optJSONObject(i) ?: continue
            val label = a.optString("label").trim()
            if (label.isBlank()) continue
            // Some models emit percent as a JSON string ("20") — accept both.
            val percent = (a.optString("percent").toIntOrNull() ?: a.optInt("percent", 0)).coerceIn(0, 100)
            var amount = a.optDouble("amount", 0.0)
            if (amount <= 0.0 && percent > 0 && settings.weeklyAllowance > 0) {
                amount = settings.weeklyAllowance * percent / 100.0
            }
            allocations += Allocation(
                label = label,
                percent = percent,
                amount = amount,
                advice = a.optString("advice").trim()
            )
        }
        if (allocations.isEmpty()) {
            throw GeminiException("Gemini returned an unexpected format. Please try again.")
        }
        return PlanDraft(
            summary = json.optString("summary").trim()
                .ifBlank { "Here is a one-week plan based on your logged expenses." },
            allocations = allocations,
            tips = json.optJSONArray("tips").toStrings(max = 5),
            watchOuts = json.optJSONArray("watchOuts").toStrings(max = 3)
        )
    }

    /**
     * POSTs one prompt and returns the model's text (which is JSON because of
     * responseMimeType). Throws [GeminiException] with a student-friendly
     * message for every expected failure: no connection, timeout, quota,
     * bad key, unexpected HTTP status.
     */
    private suspend fun postJson(prompt: String, maxTokens: Int, modelName: String): String = withContext(Dispatchers.IO) {
        val connection = (URL(ENDPOINT_BASE + modelName + ":generateContent")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val payload = JSONObject()
                .put(
                    "contents", JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                )
                .put(
                    "generationConfig", JSONObject()
                        .put("temperature", 0.2)
                        .put("responseMimeType", "application/json")
                        .put("maxOutputTokens", maxTokens)
                )
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: ""
            if (code !in 200..299) {
                throw GeminiException(httpErrorMessage(code), code)
            }
            extractText(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GeminiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw GeminiException("The request timed out. Check your connection, or use Demo Mode in Settings.")
        } catch (e: UnknownHostException) {
            throw GeminiException("No internet connection. Reconnect, or use Demo Mode in Settings.")
        } catch (e: IOException) {
            throw GeminiException("Network problem while contacting Gemini. Please try again.")
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Tries the configured model, then Flash fallbacks, **only** when the
     * failure is HTTP 503 (model overloaded — a transient capacity spike we
     * observed live on 16 Dec when lite saturated). Other errors (bad key,
     * offline, timeout) fail immediately with their friendly message, and
     * the UI's Retry button remains the last resort. This keeps a defense
     * demo alive if one model pool is momentarily saturated.
     */
    private suspend fun postWithFallback(prompt: String, maxTokens: Int): String {
        val models = listOf(model, "gemini-3.1-flash-lite", "gemini-3.5-flash").distinct()
        var lastError: GeminiException? = null
        for (candidate in models) {
            try {
                return postJson(prompt, maxTokens, candidate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiException) {
                if (e.httpCode != 503) throw e
                lastError = e
            }
        }
        throw lastError ?: GeminiException("Gemini is unavailable right now. Please try again later.", 503)
    }

    private fun extractText(responseBody: String): String {
        val root = runCatching { JSONObject(responseBody) }.getOrElse {
            throw GeminiException("Gemini returned an unreadable response. Please try again.")
        }
        val candidates = root.optJSONArray("candidates")
        val first = candidates?.optJSONObject(0)
        val parts = first?.optJSONObject("content")?.optJSONArray("parts")
        val texts = mutableListOf<String>()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val t = parts.optJSONObject(i)?.optString("text")?.trim().orEmpty()
                if (t.isNotBlank()) texts += t
            }
        }
        // Thinking-capable models may include thought parts before the final
        // answer; the final JSON text is the last part starting with '{'.
        val text = texts.lastOrNull { it.startsWith("{") } ?: texts.lastOrNull().orEmpty()
        if (text.isBlank()) {
            throw GeminiException("Gemini returned an empty response. Please try again.")
        }
        return text
    }

    private fun httpErrorMessage(code: Int): String = when (code) {
        400 -> "Gemini rejected the request (400). Please try again."
        401, 403 -> "Your Gemini API key was rejected. Check the key in Settings."
        404 -> "The Gemini model was not found. Check GEMINI_MODEL in local.properties."
        429 -> "Gemini free-tier quota is busy right now. Wait a moment, or use Demo Mode."
        in 500..599 -> "Gemini is unavailable right now (HTTP $code). Please try again later."
        else -> "Gemini request failed (HTTP $code). Please try again."
    }

    /** Collapses whitespace/newlines so user text can't break the prompt layout. */
    private fun oneLine(text: String, max: Int): String =
        text.replace(Regex("\\s+"), " ").trim().take(max)

    private fun JSONArray?.toStrings(max: Int): List<String> {
        if (this == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until length()) {
            val s = optString(i).trim()
            if (s.isNotBlank()) out += s
            if (out.size >= max) break
        }
        return out
    }

    private companion object {
        const val ENDPOINT_BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/"
    }
}
