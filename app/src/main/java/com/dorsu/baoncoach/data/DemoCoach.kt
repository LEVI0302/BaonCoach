package com.dorsu.baoncoach.data

import com.dorsu.baoncoach.util.money
import kotlin.math.roundToInt

/**
 * Offline Demo Mode (Guidelines §3.2 step 4 + Mandatory Rule 2).
 *
 * This is a transparent, on-device keyword coach used only when the user has
 * no Gemini key / no connection, or explicitly enables Demo Mode in Settings.
 * Every result it produces is labelled "Demo Mode" in the UI — it is NEVER
 * presented as a live Gemini call. Its weekly plan is still computed from the
 * student's real logged expenses, so the demo flow is honest and data-driven.
 *
 * Pure Kotlin (no Android imports) so it can be unit-tested on the JVM.
 */
object DemoCoach {

    private data class Rule(
        val category: String,
        val keywords: List<String>
    )

    // Order matters: more specific intents are checked first.
    private val rules = listOf(
        Rule("Savings", listOf("ipon", "save", "saving", "savings", "alkansya")),
        Rule(
            "Transport",
            listOf("jeep", "tricycle", "trike", "bus", "fare", "pamasahe", "gas", "gasoline", "parking", "toll")
        ),
        Rule(
            "Load & Data",
            listOf("load", "globe", "smart", "prepaid", "wifi", "data plan")
        ),
        Rule(
            "School Supplies",
            listOf("notebook", "ballpen", "pen", "papel", "paper", "book", "libro", "photocopy", "xerox", "print", "folder")
        ),
        Rule(
            "Food & Dining",
            listOf(
                "rice", "kanin", "ulam", "meal", "lunch", "dinner", "breakfast",
                "almusal", "tanghalian", "hapunan", "jollibee", "mcdo", "karinderya",
                "carinderia", "coffee", "kape", "milktea", "milk tea", "snack",
                "meryenda", "merienda", "sandwich", "burger", "lugaw", "goto", "pares"
            )
        ),
        Rule(
            "Entertainment",
            listOf("movie", "sine", "game", "games", "concert", "outing", "gala", "netflix", "spotify")
        ),
        Rule(
            "Personal",
            listOf("soap", "sabon", "shampoo", "toothpaste", "laundry", "labada", "lotion", "tissue")
        )
    )

    fun categorize(title: String, amount: Double, note: String): CategorizeResult {
        val text = "$title $note".lowercase()
        val hit = rules.firstOrNull { rule -> rule.keywords.any { text.contains(it) } }
        val matchedWord = hit?.keywords?.firstOrNull { text.contains(it) }.orEmpty()
        val category = hit?.category ?: Categories.OTHER
        val reason = if (hit != null) {
            "Demo Mode matched \"$matchedWord\" in your description, so it guessed $category. " +
                "Change the category above if that looks wrong."
        } else {
            "Demo Mode could not match a keyword, so it kept $category. " +
                "Pick the closest category above, or connect a live Gemini key in Settings."
        }
        return CategorizeResult(
            category = category,
            bucket = Categories.bucketFor(category),
            tip = tipFor(category, amount),
            reason = reason
        )
    }

    fun tipFor(category: String, amount: Double): String = when (category) {
        "Food & Dining" ->
            "You spent ${money(amount)} on food. One home-baon day can free up cash for your savings goal."
        "Transport" ->
            "Fare adds up fast ${money(amount)} at a time. Walk short trips when you safely can."
        "School Supplies" ->
            "School spending is a need — just check your bag first so you do not buy duplicates."
        "Load & Data" ->
            "Before reloading, check your current data balance to avoid paying for extras you will not use."
        "Entertainment" ->
            "Fun spending is okay when it fits the Wants budget. Try swapping one paid outing for a free one this week."
        "Personal" ->
            "Personal needs matter. Buying in bigger packs can be cheaper per use than sachets every week."
        "Savings" ->
            "Good move — money you set aside is progress, even when it is small."
        else ->
            "Small spends count too. Logging them today keeps your weekly total honest."
    }

    fun weeklyPlan(settings: BudgetSettings, expenses: List<Expense>): PlanDraft {
        val allowance = settings.weeklyAllowance.coerceAtLeast(0.0)
        val recent = last7Days(expenses)
        val spent = totalSpent(recent)
        val byCategory = recent.groupBy { it.category }.entries
            .sortedByDescending { totalSpent(it.value) }
        val topCategory = byCategory.firstOrNull()
        val savingsLogged = recent.filter { it.category == "Savings" }.sumOf { it.amount }
        val wantsLogged = recent.filter { it.bucket == "Wants" }.sumOf { it.amount }

        val savingsPercent = settings.savingsTargetPercent.coerceIn(0, 100)
        val needsPercent = ((100 - savingsPercent) * 0.65).roundToInt()
        val wantsPercent = (100 - savingsPercent - needsPercent).coerceAtLeast(0)

        fun bucketAmount(percent: Int): Double = allowance * percent / 100.0

        val needsAdvice = if (topCategory != null) {
            "Protect your biggest need first: ${topCategory.key} at ${money(totalSpent(topCategory.value))} in the last 7 days."
        } else {
            "Cover food, fare, school, and load first before any wants."
        }
        val wantsAdvice = if (wantsLogged > 0) {
            "You logged ${money(wantsLogged)} of Wants in 7 days. Keep fun spending inside this slice."
        } else {
            "No Wants logged yet — keep one small treat inside this slice so the budget stays realistic."
        }
        val savingsAdvice = if (savingsLogged > 0) {
            "You already set aside ${money(savingsLogged)}. Add to it until you reach ${money(bucketAmount(savingsPercent))} this week."
        } else {
            "Move ${money(bucketAmount(savingsPercent))} to savings for \"${settings.savingsGoal}\" as soon as the allowance arrives."
        }

        val allocations = listOf(
            Allocation("Needs", needsPercent, bucketAmount(needsPercent), needsAdvice),
            Allocation("Wants", wantsPercent, bucketAmount(wantsPercent), wantsAdvice),
            Allocation("Savings", savingsPercent, bucketAmount(savingsPercent), savingsAdvice)
        )

        val tips = mutableListOf<String>()
        tips += "Pay yourself first: set aside ${money(bucketAmount(savingsPercent))} for ${settings.savingsGoal} on day one."
        if (topCategory != null) {
            tips += "${topCategory.key} took ${money(totalSpent(topCategory.value))} in 7 days. " +
                "Try one no-spend day there this week and move what you save to your goal."
        }
        tips += if (savingsLogged > 0) {
            "You already logged ${money(savingsLogged)} as Savings — keep that streak going."
        } else {
            "You have not logged any Savings yet. One small transfer today starts the habit."
        }
        tips += "Log every expense the same day. Three unlogged ₱30 spends can break a weekly plan."

        val watchOuts = mutableListOf<String>()
        if (allowance > 0 && spent > allowance) {
            watchOuts += "You already spent ${money(spent)} in 7 days — more than the ${money(allowance)} allowance. Pause Wants until the next allowance."
        }
        if (wantsLogged > bucketAmount(savingsPercent) && bucketAmount(savingsPercent) > 0) {
            watchOuts += "Wants (${money(wantsLogged)}) are higher than your savings target of ${money(bucketAmount(savingsPercent))} this week."
        }
        if (watchOuts.isEmpty()) {
            watchOuts += "Small ₱20–₱50 spends add up quietly. A quick weekend total keeps the plan honest."
        }

        val summary = "Demo Mode plan from your last 7 days: you spent ${money(spent)} of your " +
            "${money(allowance)} weekly allowance. This plan protects " +
            "${money(bucketAmount(savingsPercent))} for ${settings.savingsGoal}, " +
            "keeps Needs covered, and leaves a small slice for Wants."

        return PlanDraft(
            summary = summary,
            allocations = allocations,
            tips = tips,
            watchOuts = watchOuts
        )
    }
}
