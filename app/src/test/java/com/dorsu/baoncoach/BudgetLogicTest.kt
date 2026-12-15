package com.dorsu.baoncoach

import com.dorsu.baoncoach.data.BudgetSettings
import com.dorsu.baoncoach.data.Categories
import com.dorsu.baoncoach.data.DemoCoach
import com.dorsu.baoncoach.data.Expense
import com.dorsu.baoncoach.data.last7Days
import com.dorsu.baoncoach.util.money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for the pure-Kotlin logic (Demo Coach + formatting + the
 * rolling 7-day window). Run with: gradlew testDebugUnitTest
 */
class BudgetLogicTest {

    @Test
    fun demoCoach_categorizesJeepFareAsTransport() {
        val result = DemoCoach.categorize("Jeep fare to school", 15.0, "")
        assertEquals("Transport", result.category)
        assertEquals("Needs", result.bucket)
        assertTrue(result.tip.isNotBlank())
        assertTrue(result.reason.contains("Demo Mode"))
    }

    @Test
    fun demoCoach_categorizesNotebookAsSchoolSupplies() {
        val result = DemoCoach.categorize("Notebook", 85.0, "for school")
        assertEquals("School Supplies", result.category)
        assertEquals("Needs", result.bucket)
    }

    @Test
    fun demoCoach_unknownExpenseFallsBackToOther() {
        val result = DemoCoach.categorize("Mystery item", 50.0, "")
        assertEquals(Categories.OTHER, result.category)
    }

    @Test
    fun weeklyPlan_percentsSumTo100AndAmountsSumToAllowance() {
        val settings = BudgetSettings(
            weeklyAllowance = 2000.0,
            savingsGoal = "Emergency fund",
            savingsTargetPercent = 20
        )
        val expenses = listOf(
            Expense(title = "Jeep fare", amount = 15.0, category = "Transport"),
            Expense(title = "Lunch", amount = 120.0, category = "Food & Dining")
        )
        val plan = DemoCoach.weeklyPlan(settings, expenses)

        assertEquals(100, plan.allocations.sumOf { it.percent })
        val amountSum = plan.allocations.sumOf { it.amount }
        assertEquals(2000.0, amountSum, 0.01)
        assertEquals(20, plan.allocations.first { it.label == "Savings" }.percent)
        assertTrue(plan.tips.isNotEmpty())
        assertTrue(plan.watchOuts.isNotEmpty())
    }

    @Test
    fun last7Days_excludesOlderExpenses() {
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val expenses = listOf(
            Expense(title = "Today", amount = 10.0, dateMillis = now),
            Expense(title = "Six days ago", amount = 10.0, dateMillis = now - 6 * day),
            Expense(title = "Eight days ago", amount = 10.0, dateMillis = now - 8 * day)
        )
        val recent = last7Days(expenses, now)
        assertEquals(listOf("Today", "Six days ago"), recent.map { it.title })
    }

    @Test
    fun money_formatsPesosWithGrouping() {
        assertEquals("₱1,234.50", money(1234.5))
        assertEquals("₱0.00", money(0.0))
    }
}
