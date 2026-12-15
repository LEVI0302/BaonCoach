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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.data.Buckets
import com.dorsu.baoncoach.data.Categories
import com.dorsu.baoncoach.data.CoachPlan
import com.dorsu.baoncoach.data.Expense
import com.dorsu.baoncoach.util.formatDate
import com.dorsu.baoncoach.util.money
import com.dorsu.baoncoach.util.relativeDayLabel

/**
 * Expense Detail: the full persisted record, its AI tip + reasoning and
 * source label, an edit-category fix-up (in case the AI guessed wrong),
 * and delete-with-confirmation.
 */
@Composable
fun ExpenseDetailScreen(
    expense: Expense?,
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onUpdated: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember(expense?.id) { mutableStateOf(expense?.category ?: Categories.OTHER) }
    var bucket by remember(expense?.id) {
        mutableStateOf(expense?.bucket ?: Categories.bucketFor(Categories.OTHER))
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (expense == null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(title = "Expense detail", onBack = onBack)
            EmptyState(
                iconRes = R.drawable.ic_history,
                title = "This expense is gone",
                body = "It may have just been deleted. Head back to History to see what is saved."
            )
        }
        return
    }

    val hasChanges = category != expense.category || bucket != expense.bucket

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = "Expense detail",
            subtitle = "${relativeDayLabel(expense.dateMillis)} • ${formatDate(expense.dateMillis)}",
            onBack = onBack
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryAvatar(expense.category, size = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(expense.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${expense.category} • ${expense.bucket}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    money(expense.amount),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (expense.tip.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(R.drawable.ic_sparkle, contentDescription = null, size = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Coach tip", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        SourceChip(expense.source)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(expense.tip, style = MaterialTheme.typography.bodyMedium)
                    if (expense.reason.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Why this category: ${expense.reason}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                DetailRow("Category", expense.category)
                DetailRow("Bucket", expense.bucket)
                DetailRow("Date", formatDate(expense.dateMillis))
                DetailRow("Note", expense.note.ifBlank { "—" })
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Source",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(110.dp)
                    )
                    SourceChip(expense.source)
                }
            }
        }

        Column {
            Text("Fix the category if needed", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "The AI can misclassify. Changing it here updates the saved record and your Home breakdown.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OptionGrid(
                options = Categories.ALL,
                selected = category,
                colorFor = { categoryColor(it) }
            ) { chosen ->
                category = chosen
                bucket = Categories.bucketFor(chosen)
            }
            Spacer(Modifier.height(14.dp))
            Text("Bucket", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            OptionGrid(
                options = Buckets.ALL,
                selected = bucket,
                colorFor = { MaterialTheme.colorScheme.primary }
            ) { chosen ->
                bucket = chosen
            }
        }

        Button(
            onClick = {
                viewModel.updateExpense(expense.copy(category = category, bucket = bucket))
                onUpdated()
            },
            enabled = hasChanges,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save category changes", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            AppIcon(R.drawable.ic_delete, contentDescription = null, size = 20.dp)
            Spacer(Modifier.width(8.dp))
            Text("Delete expense", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete this expense?",
            body = "\"${expense.title}\" (${money(expense.amount)}) will be removed from this device. This cannot be undone.",
            confirmText = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteExpense(expense.id)
                onDeleted()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/** Plan Detail: the saved weekly plan, re-rendered from History storage. */
@Composable
fun PlanDetailScreen(
    plan: CoachPlan?,
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteConfirm by remember(plan?.id) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            title = "Coach plan",
            subtitle = "Saved on this device",
            onBack = onBack
        )

        if (plan == null) {
            EmptyState(
                iconRes = R.drawable.ic_sparkle,
                title = "This plan is gone",
                body = "It may have just been deleted. Head back to History to see your saved plans."
            )
        } else {
            PlanContent(plan = plan)

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                AppIcon(R.drawable.ic_delete, contentDescription = null, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("Delete this plan", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDeleteConfirm && plan != null) {
        ConfirmDialog(
            title = "Delete this plan?",
            body = "The coach plan from ${formatDate(plan.createdMillis)} will be removed from this device. This cannot be undone.",
            confirmText = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deletePlan(plan.id)
                onDeleted()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
    }
}
