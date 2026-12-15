package com.dorsu.baoncoach.data

import android.content.Context
import com.dorsu.baoncoach.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

/** Result of a categorise call, tagged with its honest source. */
data class CategorizeOutcome(val result: CategorizeResult, val source: String)

/** Result of a weekly-plan call, tagged with its honest source. */
data class PlanOutcome(val draft: PlanDraft, val source: String)

/**
 * Local persistence (Guidelines §5.3): expenses, coach plans and settings are
 * stored on-device in SharedPreferences as JSON and survive an app restart.
 * SharedPreferences is explicitly allowed by the guidelines and needs no
 * extra Room/KSP setup, which keeps this solo MVP buildable in 4 weeks.
 */
class BudgetRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ------------------------------------------------------------------ load

    fun loadExpenses(): List<Expense> {
        val raw = prefs.getString(KEY_EXPENSES, null) ?: return emptyList()
        val list = mutableListOf<Expense>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                list += Expense(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    amount = o.optDouble("amount", 0.0),
                    category = o.optString("category", Categories.OTHER),
                    bucket = o.optString("bucket", Categories.bucketFor(o.optString("category"))),
                    note = o.optString("note"),
                    dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                    tip = o.optString("tip"),
                    reason = o.optString("reason"),
                    source = o.optString("source", Source.MANUAL)
                )
            }
        }
        return list.sortedByDescending { it.dateMillis }
    }

    fun loadPlans(): List<CoachPlan> {
        val raw = prefs.getString(KEY_PLANS, null) ?: return emptyList()
        val list = mutableListOf<CoachPlan>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val allocs = mutableListOf<Allocation>()
                val allocArray = o.optJSONArray("allocations") ?: JSONArray()
                for (j in 0 until allocArray.length()) {
                    val a = allocArray.optJSONObject(j) ?: continue
                    allocs += Allocation(
                        label = a.optString("label"),
                        percent = a.optInt("percent", 0),
                        amount = a.optDouble("amount", 0.0),
                        advice = a.optString("advice")
                    )
                }
                list += CoachPlan(
                    id = o.optString("id"),
                    createdMillis = o.optLong("createdMillis", System.currentTimeMillis()),
                    weeklyAllowance = o.optDouble("weeklyAllowance", 0.0),
                    savingsGoal = o.optString("savingsGoal"),
                    savingsTargetPercent = o.optInt("savingsTargetPercent", 20),
                    summary = o.optString("summary"),
                    source = o.optString("source", Source.DEMO),
                    allocations = allocs,
                    tips = o.optJSONArray("tips").toStringList(),
                    watchOuts = o.optJSONArray("watchOuts").toStringList()
                )
            }
        }
        return list.sortedByDescending { it.createdMillis }
    }

    fun loadSettings(): BudgetSettings = BudgetSettings(
        weeklyAllowance = prefs.getFloat(KEY_ALLOWANCE, 2000f).toDouble(),
        savingsGoal = prefs.getString(KEY_GOAL, "Emergency fund") ?: "Emergency fund",
        savingsTargetPercent = prefs.getInt(KEY_SAVINGS_PERCENT, 20),
        demoMode = prefs.getBoolean(KEY_DEMO_MODE, true),
        onboarded = prefs.getBoolean(KEY_ONBOARDED, false),
        apiKey = prefs.getString(KEY_API_KEY, "") ?: ""
    )

    /**
     * The key the app will actually use: the one typed into Settings wins,
     * otherwise the BuildConfig key injected from local.properties at build
     * time. Neither is ever written into source control.
     */
    fun effectiveApiKey(settings: BudgetSettings): String =
        settings.apiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }

    val hasLiveKey: Boolean get() = effectiveApiKey(loadSettings()).isNotBlank()

    /** True when calls will be answered locally by Demo Mode. */
    fun isDemoActive(settings: BudgetSettings): Boolean =
        settings.demoMode || effectiveApiKey(settings).isBlank()

    // ------------------------------------------------------------------ save

    fun saveExpenses(expenses: List<Expense>) {
        val array = JSONArray()
        expenses.forEach { e ->
            array.put(
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("amount", e.amount)
                    .put("category", e.category)
                    .put("bucket", e.bucket)
                    .put("note", e.note)
                    .put("dateMillis", e.dateMillis)
                    .put("tip", e.tip)
                    .put("reason", e.reason)
                    .put("source", e.source)
            )
        }
        prefs.edit().putString(KEY_EXPENSES, array.toString()).apply()
    }

    fun savePlans(plans: List<CoachPlan>) {
        val array = JSONArray()
        plans.forEach { p ->
            val allocArray = JSONArray()
            p.allocations.forEach { a ->
                allocArray.put(
                    JSONObject()
                        .put("label", a.label)
                        .put("percent", a.percent)
                        .put("amount", a.amount)
                        .put("advice", a.advice)
                )
            }
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("createdMillis", p.createdMillis)
                    .put("weeklyAllowance", p.weeklyAllowance)
                    .put("savingsGoal", p.savingsGoal)
                    .put("savingsTargetPercent", p.savingsTargetPercent)
                    .put("summary", p.summary)
                    .put("source", p.source)
                    .put("allocations", allocArray)
                    .put("tips", JSONArray(p.tips))
                    .put("watchOuts", JSONArray(p.watchOuts))
            )
        }
        prefs.edit().putString(KEY_PLANS, array.toString()).apply()
    }

    fun saveSettings(settings: BudgetSettings) {
        prefs.edit()
            .putFloat(KEY_ALLOWANCE, settings.weeklyAllowance.toFloat())
            .putString(KEY_GOAL, settings.savingsGoal)
            .putInt(KEY_SAVINGS_PERCENT, settings.savingsTargetPercent)
            .putBoolean(KEY_DEMO_MODE, settings.demoMode)
            .putBoolean(KEY_ONBOARDED, settings.onboarded)
            .putString(KEY_API_KEY, settings.apiKey)
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    // ------------------------------------------------------------- AI routing

    /**
     * One entry point for the UI: Demo Mode is answered locally, live mode
     * goes to Gemini. The caller always gets the [Source] back so the UI can
     * label the result honestly.
     */
    suspend fun categorize(
        title: String,
        amount: Double,
        note: String,
        settings: BudgetSettings,
        recentExpenses: List<Expense>
    ): Result<CategorizeOutcome> {
        if (isDemoActive(settings)) {
            return Result.success(
                CategorizeOutcome(DemoCoach.categorize(title, amount, note), Source.DEMO)
            )
        }
        val client = GeminiClient(effectiveApiKey(settings), BuildConfig.GEMINI_MODEL)
        return runCatching {
            CategorizeOutcome(
                client.categorize(title, amount, note, settings, recentExpenses),
                Source.LIVE
            )
        }
    }

    suspend fun generatePlan(
        settings: BudgetSettings,
        expenses: List<Expense>
    ): Result<PlanOutcome> {
        if (isDemoActive(settings)) {
            return Result.success(
                PlanOutcome(DemoCoach.weeklyPlan(settings, expenses), Source.DEMO)
            )
        }
        val client = GeminiClient(effectiveApiKey(settings), BuildConfig.GEMINI_MODEL)
        return runCatching {
            PlanOutcome(client.weeklyPlan(settings, expenses), Source.LIVE)
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private companion object {
        const val PREFS_NAME = "baoncoach_prefs"
        const val KEY_EXPENSES = "expenses_json"
        const val KEY_PLANS = "plans_json"
        const val KEY_ALLOWANCE = "weekly_allowance"
        const val KEY_GOAL = "savings_goal"
        const val KEY_SAVINGS_PERCENT = "savings_target_percent"
        const val KEY_DEMO_MODE = "demo_mode"
        const val KEY_ONBOARDED = "onboarded"
        const val KEY_API_KEY = "gemini_api_key"
    }
}

// ------------------------------------------------------- derived-data helpers

/** Expenses from the last 7 days (rolling window) — used on Home + prompts. */
fun last7Days(expenses: List<Expense>, now: Long = System.currentTimeMillis()): List<Expense> =
    expenses.filter { it.dateMillis >= now - 7L * 24 * 60 * 60 * 1000 }

fun totalSpent(expenses: List<Expense>): Double = expenses.sumOf { it.amount }
