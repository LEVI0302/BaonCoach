package com.dorsu.baoncoach.data

import java.util.UUID

/** Where an expense / plan result came from. Shown in the UI so Demo Mode
 *  is never mistaken for a live Gemini call (Guidelines §Mandatory Rules). */
object Source {
    const val LIVE = "Live Gemini"
    const val DEMO = "Demo Mode"
    const val MANUAL = "Manual"
}

/** Fixed category list. The Gemini prompt forces the AI to pick from this
 *  list, and the parser falls back to "Other" if the model hallucinates
 *  a category that is not here (see AI_LOG Bug #3). */
object Categories {
    val ALL = listOf(
        "Food & Dining",
        "Transport",
        "School Supplies",
        "Load & Data",
        "Personal",
        "Entertainment",
        "Savings",
        "Other"
    )

    const val OTHER = "Other"

    fun isValid(category: String): Boolean = category in ALL

    /** Default 50/30/20-style bucket for a category (manual entry + demo). */
    fun bucketFor(category: String): String = when (category) {
        "Savings" -> "Savings"
        "Entertainment" -> "Wants"
        "Food & Dining", "Transport", "School Supplies", "Load & Data", "Personal" -> "Needs"
        else -> "Needs"
    }
}

object Buckets {
    val ALL = listOf("Needs", "Wants", "Savings")
}

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val category: String = Categories.OTHER,
    val bucket: String = Categories.bucketFor(category),
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val tip: String = "",
    val reason: String = "",
    val source: String = Source.MANUAL
)

data class Allocation(
    val label: String,
    val percent: Int,
    val amount: Double,
    val advice: String
)

data class CoachPlan(
    val id: String = UUID.randomUUID().toString(),
    val createdMillis: Long = System.currentTimeMillis(),
    val weeklyAllowance: Double,
    val savingsGoal: String,
    val savingsTargetPercent: Int,
    val summary: String,
    val source: String,
    val allocations: List<Allocation>,
    val tips: List<String>,
    val watchOuts: List<String>
)

/** What the AI returns for one expense (mapped straight into UI cards). */
data class CategorizeResult(
    val category: String,
    val bucket: String,
    val tip: String,
    val reason: String
)

/** What the AI returns for a weekly plan, before id/date are attached. */
data class PlanDraft(
    val summary: String,
    val allocations: List<Allocation>,
    val tips: List<String>,
    val watchOuts: List<String>
)

data class BudgetSettings(
    val weeklyAllowance: Double = 2000.0,
    val savingsGoal: String = "Emergency fund",
    val savingsTargetPercent: Int = 20,
    val demoMode: Boolean = true,
    val onboarded: Boolean = false,
    val apiKey: String = ""
)
