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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.data.last7Days
import com.dorsu.baoncoach.data.totalSpent
import com.dorsu.baoncoach.util.formatDate
import com.dorsu.baoncoach.util.money
import java.util.concurrent.TimeUnit

/**
 * Screen 2: Home / Dashboard. A rolling 7-day view: allowance hero card,
 * savings-goal progress, category breakdown bars, the latest AI tip, and
 * recent expenses. All numbers are derived from the persisted expense list
 * in the ViewModel state — nothing here is stored twice.
 */
@Composable
fun HomeScreen(
    state: BudgetViewModel.UiState,
    onAddExpense: () -> Unit,
    onOpenExpense: (String) -> Unit,
    onOpenCoach: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = remember { System.currentTimeMillis() }
    val recent = remember(state.expenses, now) { last7Days(state.expenses, now) }
    val spent = remember(recent) { totalSpent(recent) }
    val allowance = state.settings.weeklyAllowance
    val remaining = allowance - spent
    val spentFraction = if (allowance > 0) (spent / allowance).toFloat() else 0f
    val savingsTarget = allowance * state.settings.savingsTargetPercent / 100.0
    val savingsLogged = recent.filter { it.category == "Savings" }.sumOf { it.amount }
    val savingsFraction = if (savingsTarget > 0) (savingsLogged / savingsTarget).toFloat() else 0f
    val byCategory = remember(recent) {
        recent.groupBy { it.category }.entries
            .sortedByDescending { totalSpent(it.value) }
            .take(4)
    }
    val latestTip = state.expenses.firstOrNull { it.tip.isNotBlank() }
    val weekStart = now - TimeUnit.DAYS.toMillis(6)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                "Kumusta! Here is your week",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${formatDate(weekStart)} – ${formatDate(now)} • last 7 days",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.demoActive) {
            DemoBanner(
                message = if (state.hasLiveKey) {
                    "Demo Mode is ON: coach results are generated on this device for practice, " +
                        "not live Gemini. Turn Demo Mode off in Settings for live AI."
                } else {
                    "Offline Demo Mode: add your free Gemini key in Settings for live AI. " +
                        "Everything in this app still works."
                }
            )
        }

        // ---- Allowance hero -------------------------------------------------
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "REMAINING THIS WEEK",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    money(remaining),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "of ${money(allowance)} weekly allowance",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                MoneyBar(fraction = spentFraction, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Spent ${money(spent)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        if (allowance > 0) "${(spentFraction * 100).toInt()}% used" else "—",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (remaining < 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Over allowance by ${money(-remaining)}. The Coach screen can help you rebalance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ---- Savings goal ---------------------------------------------------
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar("Savings", size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Goal: ${state.settings.savingsGoal}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "${money(savingsLogged)} saved of ${money(savingsTarget)} target this week",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${state.settings.savingsTargetPercent}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF15803D),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                MoneyBar(fraction = savingsFraction, color = Color(0xFF15803D))
            }
        }

        // ---- Quick actions --------------------------------------------------
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onAddExpense,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                AppIcon(R.drawable.ic_add, contentDescription = null, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("Add expense", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(
                onClick = onOpenCoach,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                AppIcon(R.drawable.ic_sparkle, contentDescription = null, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("Weekly plan", style = MaterialTheme.typography.labelLarge)
            }
        }

        // ---- Latest AI tip --------------------------------------------------
        if (latestTip != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(R.drawable.ic_sparkle, contentDescription = null, size = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Latest coach tip", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.weight(1f))
                        SourceChip(latestTip.source)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(latestTip.tip, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // ---- Category breakdown --------------------------------------------
        SectionTitle("Where it went (7 days)")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                if (byCategory.isEmpty()) {
                    Text(
                        "No category totals yet. Add an expense and your breakdown bars will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    byCategory.forEachIndexed { index, entry ->
                        val catTotal = totalSpent(entry.value)
                        Column(Modifier.padding(vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryAvatar(entry.key, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    entry.key,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    money(catTotal),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            MoneyBar(
                                fraction = if (allowance > 0) (catTotal / allowance).toFloat() else 0f,
                                color = categoryColor(entry.key)
                            )
                        }
                        if (index < byCategory.lastIndex) {
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }

        // ---- Recent expenses ------------------------------------------------
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTitle("Recent expenses")
            if (state.expenses.size > 3) {
                TextButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("See all")
                }
            }
        }

        if (state.expenses.isEmpty()) {
            EmptyState(
                iconRes = R.drawable.ic_wallet,
                title = "No expenses yet",
                body = "Add your first spend — a jeep fare or a meal — then tap Smart Categorize and watch the AI sort it.",
                actionText = "Add your first expense",
                onAction = onAddExpense
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.expenses.take(3).forEach { expense ->
                    ExpenseRow(expense = expense, onClick = { onOpenExpense(expense.id) })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
