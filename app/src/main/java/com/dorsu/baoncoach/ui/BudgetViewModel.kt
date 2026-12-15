package com.dorsu.baoncoach.ui

import androidx.lifecycle.ViewModel
import com.dorsu.baoncoach.data.BudgetRepository
import com.dorsu.baoncoach.data.BudgetSettings
import com.dorsu.baoncoach.data.CategorizeOutcome
import com.dorsu.baoncoach.data.CoachPlan
import com.dorsu.baoncoach.data.Expense
import com.dorsu.baoncoach.data.PlanOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth for the UI (defense talking point: "state flow").
 *
 * The ViewModel survives rotation/recomposition, loads everything from
 * [BudgetRepository] on start, and every mutation writes through to
 * SharedPreferences BEFORE updating [uiState], so what you see is always
 * what is saved. Screens only collect [uiState] and call these functions —
 * they never touch storage directly.
 *
 * AI work is exposed as suspend functions returning Result so each screen
 * can own its loading / error / retry state locally.
 */
class BudgetViewModel(
    private val repository: BudgetRepository
) : ViewModel() {

    data class UiState(
        val expenses: List<Expense> = emptyList(),
        val plans: List<CoachPlan> = emptyList(),
        val settings: BudgetSettings = BudgetSettings(),
        val demoActive: Boolean = true,
        val hasLiveKey: Boolean = false
    )

    private val initialSettings = repository.loadSettings()

    private val _uiState = MutableStateFlow(
        UiState(
            expenses = repository.loadExpenses(),
            plans = repository.loadPlans(),
            settings = initialSettings,
            demoActive = repository.isDemoActive(initialSettings),
            hasLiveKey = repository.effectiveApiKey(initialSettings).isNotBlank()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // ------------------------------------------------------------ settings

    fun saveSettings(settings: BudgetSettings) {
        repository.saveSettings(settings)
        _uiState.update {
            it.copy(
                settings = settings,
                demoActive = repository.isDemoActive(settings),
                hasLiveKey = repository.effectiveApiKey(settings).isNotBlank()
            )
        }
    }

    fun completeOnboarding(allowance: Double, goal: String, savingsPercent: Int) {
        val current = _uiState.value.settings
        saveSettings(
            current.copy(
                weeklyAllowance = allowance.coerceAtLeast(0.0),
                savingsGoal = goal.ifBlank { "Emergency fund" },
                savingsTargetPercent = savingsPercent.coerceIn(0, 100),
                onboarded = true
            )
        )
    }

    fun replayOnboarding() {
        saveSettings(_uiState.value.settings.copy(onboarded = false))
    }

    fun clearAllData() {
        repository.clearAll()
        _uiState.value = UiState(settings = BudgetSettings(onboarded = true))
    }

    // ------------------------------------------------------------- expenses

    fun addExpense(expense: Expense): Expense {
        val updated = (_uiState.value.expenses + expense)
            .sortedByDescending { it.dateMillis }
        repository.saveExpenses(updated)
        _uiState.update { it.copy(expenses = updated) }
        return expense
    }

    fun updateExpense(expense: Expense) {
        val updated = _uiState.value.expenses
            .map { if (it.id == expense.id) expense else it }
            .sortedByDescending { it.dateMillis }
        repository.saveExpenses(updated)
        _uiState.update { it.copy(expenses = updated) }
    }

    fun deleteExpense(id: String) {
        val updated = _uiState.value.expenses.filterNot { it.id == id }
        repository.saveExpenses(updated)
        _uiState.update { it.copy(expenses = updated) }
    }

    // ---------------------------------------------------------------- plans

    fun addPlan(plan: CoachPlan): CoachPlan {
        val updated = (_uiState.value.plans + plan)
            .sortedByDescending { it.createdMillis }
        repository.savePlans(updated)
        _uiState.update { it.copy(plans = updated) }
        return plan
    }

    fun deletePlan(id: String) {
        val updated = _uiState.value.plans.filterNot { it.id == id }
        repository.savePlans(updated)
        _uiState.update { it.copy(plans = updated) }
    }

    // -------------------------------------------------------------------- AI

    suspend fun categorize(
        title: String,
        amount: Double,
        note: String
    ): Result<CategorizeOutcome> {
        val state = _uiState.value
        return repository.categorize(title, amount, note, state.settings, state.expenses)
    }

    /** Generates a plan (with the allowance/goal currently in Settings) and
     *  saves it to History before returning it to the UI. */
    suspend fun generateAndSavePlan(): Result<CoachPlan> {
        val state = _uiState.value
        return repository.generatePlan(state.settings, state.expenses)
            .map { outcome: PlanOutcome ->
                val draft = outcome.draft
                val plan = CoachPlan(
                    weeklyAllowance = state.settings.weeklyAllowance,
                    savingsGoal = state.settings.savingsGoal,
                    savingsTargetPercent = state.settings.savingsTargetPercent,
                    summary = draft.summary,
                    source = outcome.source,
                    allocations = draft.allocations,
                    tips = draft.tips,
                    watchOuts = draft.watchOuts
                )
                addPlan(plan)
                plan
            }
    }
}
