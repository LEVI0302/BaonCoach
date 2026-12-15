package com.dorsu.baoncoach.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.data.CoachPlan
import com.dorsu.baoncoach.data.last7Days
import com.dorsu.baoncoach.data.totalSpent
import com.dorsu.baoncoach.util.formatDate
import com.dorsu.baoncoach.util.money
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Screen 4 (second embedded-AI workflow): one-tap weekly plan generation.
 * The AI never chats — it returns structured JSON (summary / allocations /
 * tips / watch-outs) that this screen renders as cards, and the ViewModel
 * saves the plan to History automatically.
 */
@Composable
fun CoachScreen(
    viewModel: BudgetViewModel,
    state: BudgetViewModel.UiState,
    onOpenPlan: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var allowanceText by remember(state.settings.weeklyAllowance) {
        mutableStateOf(formatPlainAmount(state.settings.weeklyAllowance))
    }
    var goalText by remember(state.settings.savingsGoal) { mutableStateOf(state.settings.savingsGoal) }
    var savingsPercent by remember(state.settings.savingsTargetPercent) {
        mutableFloatStateOf(state.settings.savingsTargetPercent.coerceIn(0, 60).toFloat())
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var generatedPlanId by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val recent = remember(state.expenses) { last7Days(state.expenses) }
    val spent = remember(recent) { totalSpent(recent) }

    fun generate() {
        val allowance = allowanceText.replace(",", "").trim().toDoubleOrNull()
        if (allowance == null || allowance <= 0) {
            errorText = "Please enter a valid weekly allowance in pesos."
            return
        }
        // Sync the on-screen inputs into Settings first, so the saved plan
        // and every later prompt use exactly these numbers.
        viewModel.saveSettings(
            state.settings.copy(
                weeklyAllowance = allowance,
                savingsGoal = goalText.trim().ifBlank { "Emergency fund" },
                savingsTargetPercent = savingsPercent.roundToInt()
            )
        )
        errorText = null
        isLoading = true
        scope.launch {
            var failure: String? = null
            viewModel.generateAndSavePlan()
                .onSuccess { plan -> generatedPlanId = plan.id }
                .onFailure { error ->
                    failure = error.message ?: "Could not generate your plan. Please try again."
                }
            if (failure != null) errorText = failure
            isLoading = false
        }
    }

    val shownPlan = remember(state.plans, generatedPlanId) {
        state.plans.firstOrNull { it.id == generatedPlanId } ?: state.plans.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("Weekly Coach", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "One tap turns your real spending into a one-week plan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.demoActive) {
            DemoBanner(
                if (state.hasLiveKey) {
                    "Demo Mode is ON — this plan is computed on-device from your logged expenses. " +
                        "Turn Demo Mode off in Settings for a live Gemini plan."
                } else {
                    "Offline Demo Mode — this plan is computed on-device from your logged expenses. " +
                        "Add a free Gemini key in Settings for live AI."
                }
            )
        }

        // ---- Inputs ---------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = allowanceText,
                    onValueChange = { allowanceText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Weekly allowance") },
                    leadingIcon = { Text("₱", style = MaterialTheme.typography.titleMedium) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Savings goal") },
                    singleLine = true
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Save this share", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${savingsPercent.roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = savingsPercent,
                    onValueChange = { savingsPercent = it },
                    valueRange = 0f..60f,
                    steps = 11
                )
                Text(
                    "Spent in the last 7 days: ${money(spent)} across ${recent.size} expense(s). " +
                        "The plan below reads these real numbers — log expenses first for a sharper plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        BigPrimaryButton(
            text = if (state.demoActive) "Generate my weekly plan (Demo)" else "Generate my weekly plan",
            iconRes = R.drawable.ic_sparkle,
            loading = isLoading,
            onClick = { generate() }
        )

        if (!state.demoActive) {
            Text(
                "Live mode: your allowance, goal, and expense totals are sent to Google Gemini to build this plan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (state.demoActive) "Building your plan on this device…"
                    else "Asking Gemini to build your weekly plan…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val failure = errorText
        if (failure != null && !isLoading) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("!", color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Plan generation failed", style = MaterialTheme.typography.titleSmall)
                        Text(failure, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        onClick = { generate() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        if (!state.hasLiveKey && state.settings.demoMode) {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Add a live Gemini key in Settings")
            }
        }

        // ---- Latest plan ------------------------------------------------------
        if (shownPlan != null) {
            SectionTitle("Your latest plan")
            PlanContent(plan = shownPlan)
        } else if (!isLoading) {
            EmptyState(
                iconRes = R.drawable.ic_sparkle,
                title = "No plan yet",
                body = "Tap Generate my weekly plan above. Your plan will be saved here and in History, even after you restart the app."
            )
        }

        // ---- Saved plans --------------------------------------------------------
        if (state.plans.size > 1) {
            SectionTitle("Saved plans")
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
                                    money(plan.weeklyAllowance) + " week • " + formatDate(plan.createdMillis),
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
        Spacer(Modifier.height(8.dp))
    }
}

/** Renders one saved plan as cards. Reused by Plan Detail in History. */
@Composable
fun PlanContent(plan: CoachPlan, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Week of ${formatDate(plan.createdMillis)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    SourceChip(plan.source)
                }
                Spacer(Modifier.height(8.dp))
                Text(plan.summary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Allowance ${money(plan.weeklyAllowance)} • Goal: ${plan.savingsGoal} (${plan.savingsTargetPercent}%)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        plan.allocations.forEach { allocation ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            allocation.label,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${allocation.percent}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = allocationColor(allocation.label),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            money(allocation.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    MoneyBar(
                        fraction = allocation.percent / 100f,
                        color = allocationColor(allocation.label)
                    )
                    if (allocation.advice.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            allocation.advice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (plan.tips.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Do this week", style = MaterialTheme.typography.titleMedium)
                    plan.tips.forEach { tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            AppIcon(
                                R.drawable.ic_check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 20.dp,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(tip, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        if (plan.watchOuts.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Watch out", style = MaterialTheme.typography.titleMedium)
                    plan.watchOuts.forEach { watchOut ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "!",
                                    color = MaterialTheme.colorScheme.onError,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(watchOut, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun allocationColor(label: String): Color = when {
    label.contains("Savings", ignoreCase = true) -> Color(0xFF15803D)
    label.contains("Wants", ignoreCase = true) -> Color(0xFFB45309)
    label.contains("Needs", ignoreCase = true) -> Color(0xFF0F766E)
    else -> categoryColor(label)
}

private fun formatPlainAmount(amount: Double): String =
    if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()
