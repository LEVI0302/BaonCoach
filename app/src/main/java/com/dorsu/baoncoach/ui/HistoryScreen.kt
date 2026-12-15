package com.dorsu.baoncoach.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.util.formatDate
import com.dorsu.baoncoach.util.money

private enum class HistoryTab { EXPENSES, PLANS }

/**
 * Screen 5: History. Proof of local persistence — expenses and coach plans
 * loaded from SharedPreferences survive force-close and restart. Tap any
 * row to open its Detail screen.
 */
@Composable
fun HistoryScreen(
    state: BudgetViewModel.UiState,
    onOpenExpense: (String) -> Unit,
    onOpenPlan: (String) -> Unit,
    onOpenCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableStateOf(HistoryTab.EXPENSES) }
    var query by remember { mutableStateOf("") }

    val filteredExpenses = remember(state.expenses, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            state.expenses
        } else {
            state.expenses.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.note.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("History", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Everything stays on this device — close and reopen the app, it is still here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- Segmented tabs (>=48dp targets) --------------------------------
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HistoryTab.entries.forEach { entry ->
                val selected = tab == entry
                Surface(
                    onClick = { tab = entry },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                    border = if (selected) null
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (entry == HistoryTab.EXPENSES) "Expenses" else "Coach plans",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (entry == HistoryTab.EXPENSES) {
                                "${state.expenses.size} saved"
                            } else {
                                "${state.plans.size} saved"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (tab) {
            HistoryTab.EXPENSES -> {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search expenses") },
                    placeholder = { Text("Try: jeep, load, notebook") },
                    singleLine = true
                )

                if (state.expenses.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_history,
                        title = "Nothing saved yet",
                        body = "Expenses you add will appear here and stay on this device."
                    )
                } else if (filteredExpenses.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_history,
                        title = "No matches",
                        body = "Nothing matches \"$query\". Try another word, or clear the search."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredExpenses.forEach { expense ->
                            ExpenseRow(
                                expense = expense,
                                onClick = { onOpenExpense(expense.id) }
                            )
                        }
                    }
                    Text(
                        "Showing ${filteredExpenses.size} expense(s) • Total ${money(filteredExpenses.sumOf { it.amount })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HistoryTab.PLANS -> {
                if (state.plans.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_sparkle,
                        title = "No coach plans yet",
                        body = "Generate a weekly plan on the Coach screen and it will be saved here automatically.",
                        actionText = "Open Weekly Coach",
                        onAction = onOpenCoach
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.plans.forEach { plan ->
                            Surface(
                                onClick = { onOpenPlan(plan.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${money(plan.weeklyAllowance)} week • ${formatDate(plan.createdMillis)}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            plan.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    SourceChip(plan.source)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
