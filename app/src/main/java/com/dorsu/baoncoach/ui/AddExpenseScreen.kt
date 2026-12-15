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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.data.Buckets
import com.dorsu.baoncoach.data.Categories
import com.dorsu.baoncoach.data.CategorizeOutcome
import com.dorsu.baoncoach.data.Expense
import com.dorsu.baoncoach.data.Source
import com.dorsu.baoncoach.util.formatDate
import com.dorsu.baoncoach.util.relativeDayLabel
import com.dorsu.baoncoach.util.startOfDay
import kotlinx.coroutines.launch

private data class Suggestion(val title: String, val amount: String, val category: String)

private val DEMO_SUGGESTIONS = listOf(
    Suggestion("Jeep fare to school", "15", "Transport"),
    Suggestion("Jollibee meal", "149", "Food & Dining"),
    Suggestion("Load (Globe)", "100", "Load & Data"),
    Suggestion("Notebook", "85", "School Supplies")
)

/**
 * Screen 3 (Core AI Screen, Track C Embedded Process AI):
 * the student logs an expense, taps Smart Categorize, and Gemini returns
 * structured JSON (category / bucket / tip / reason) that is applied to the
 * form as editable cards. There is deliberately NO chat interface — the AI
 * operates inside the task flow. Loading, error + retry, and a clearly
 * labelled Demo Mode fallback are all handled here.
 */
@Composable
fun AddExpenseScreen(
    viewModel: BudgetViewModel,
    state: BudgetViewModel.UiState,
    onSaved: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Categories.OTHER) }
    var bucket by remember { mutableStateOf(Categories.bucketFor(Categories.OTHER)) }
    var dateMillis by remember { mutableStateOf(startOfDay(System.currentTimeMillis())) }
    var aiOutcome by remember { mutableStateOf<CategorizeOutcome?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val dayMillis = 24L * 60 * 60 * 1000

    fun parsedAmount(): Double? =
        amountText.replace(",", "").trim().toDoubleOrNull()

    fun runCategorize() {
        val amount = parsedAmount()
        when {
            title.isBlank() -> errorText = "Please enter what you bought first."
            amount == null || amount <= 0 -> errorText = "Please enter a valid amount in pesos (above ₱0)."
            else -> {
                errorText = null
                isLoading = true
                scope.launch {
                    var shownError: String? = null
                    viewModel.categorize(title.trim(), amount, note.trim())
                        .onSuccess { outcome ->
                            aiOutcome = outcome
                            category = outcome.result.category
                            bucket = outcome.result.bucket
                        }
                        .onFailure { error ->
                            shownError = error.message
                                ?: "Something went wrong. Please try again."
                        }
                    if (shownError != null) errorText = shownError
                    isLoading = false
                }
            }
        }
    }

    fun save() {
        val amount = parsedAmount()
        when {
            title.isBlank() -> errorText = "Please enter what you bought first."
            amount == null || amount <= 0 -> errorText = "Please enter a valid amount in pesos (above ₱0)."
            else -> {
                val outcome = aiOutcome
                val expense = Expense(
                    title = title.trim(),
                    amount = amount,
                    category = category,
                    bucket = bucket,
                    note = note.trim(),
                    dateMillis = dateMillis,
                    tip = outcome?.result?.tip ?: "",
                    reason = outcome?.result?.reason ?: "",
                    source = outcome?.source ?: Source.MANUAL
                )
                viewModel.addExpense(expense)
                onSaved(expense)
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
            Text("Add an expense", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Log it, let AI sort it, save it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.demoActive) {
            DemoBanner(
                "Demo Mode is active — Smart Categorize runs on-device with keyword matching. " +
                    "Add a live Gemini key in Settings and turn Demo Mode off for real AI."
            )
        }

        // ---- Quick-fill suggestions (fast live demo) ------------------------
        Text("Quick try (for demo)", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DEMO_SUGGESTIONS.take(2).forEach { s ->
                SuggestionChipButton(
                    label = "${s.title} • ₱${s.amount}",
                    modifier = Modifier.weight(1f)
                ) {
                    title = s.title
                    amountText = s.amount
                    category = s.category
                    bucket = Categories.bucketFor(s.category)
                    aiOutcome = null
                    errorText = null
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DEMO_SUGGESTIONS.drop(2).forEach { s ->
                SuggestionChipButton(
                    label = "${s.title} • ₱${s.amount}",
                    modifier = Modifier.weight(1f)
                ) {
                    title = s.title
                    amountText = s.amount
                    category = s.category
                    bucket = Categories.bucketFor(s.category)
                    aiOutcome = null
                    errorText = null
                }
            }
        }

        // ---- Form -----------------------------------------------------------
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                aiOutcome = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("What did you buy?") },
            placeholder = { Text("Example: Jeep fare to school") },
            singleLine = true
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = it
                aiOutcome = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Amount") },
            placeholder = { Text("0") },
            leadingIcon = { Text("₱", style = MaterialTheme.typography.titleMedium) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Note (optional)") },
            placeholder = { Text("Example: with friends after class") },
            minLines = 1,
            maxLines = 3
        )

        // Date stepper: − / + day buttons (no date-picker entitlement bugs).
        Column {
            Text("Date", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { dateMillis -= dayMillis },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            relativeDayLabel(dateMillis),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            formatDate(dateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { dateMillis += dayMillis },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Use − to log an expense from an earlier day.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column {
            Text("Category", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            OptionGrid(
                options = Categories.ALL,
                selected = category,
                colorFor = { categoryColor(it) }
            ) { chosen ->
                category = chosen
                bucket = Categories.bucketFor(chosen)
                aiOutcome = null
            }
        }

        Column {
            Text("Budget bucket", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            OptionGrid(
                options = Buckets.ALL,
                selected = bucket,
                colorFor = { MaterialTheme.colorScheme.primary }
            ) { chosen ->
                bucket = chosen
            }
        }

        // ---- AI action ------------------------------------------------------
        BigPrimaryButton(
            text = if (state.demoActive) "Smart Categorize (Demo)" else "Smart Categorize with AI",
            iconRes = R.drawable.ic_sparkle,
            loading = isLoading,
            onClick = { runCategorize() }
        )

        if (isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (state.demoActive) "Demo coach is sorting this on your device…"
                    else "Asking Gemini to sort this expense…",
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
                        Text(
                            "!",
                            color = MaterialTheme.colorScheme.onError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Could not finish that step", style = MaterialTheme.typography.titleSmall)
                        Text(failure, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        onClick = { runCategorize() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        // ---- AI result card(s) ----------------------------------------------
        val outcome = aiOutcome
        if (outcome != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(R.drawable.ic_sparkle, contentDescription = null, size = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("AI suggestion applied", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        SourceChip(outcome.source)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${outcome.result.category} • ${outcome.result.bucket}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (outcome.result.reason.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Why: ${outcome.result.reason}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(outcome.result.tip, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Category and bucket are already applied above. Edit them anytime before saving.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // ---- Save ------------------------------------------------------------
        BigPrimaryButton(
            text = "Save expense",
            iconRes = R.drawable.ic_check,
            onClick = { save() }
        )
        OutlinedButton(
            onClick = {
                title = ""
                amountText = ""
                note = ""
                category = Categories.OTHER
                bucket = Categories.bucketFor(Categories.OTHER)
                dateMillis = startOfDay(System.currentTimeMillis())
                aiOutcome = null
                errorText = null
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Clear form")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SuggestionChipButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Selectable option grid with >=48dp targets (chips alone are only 32dp).
 *  Shared with Expense Detail, which lets the student fix a miscategorised expense. */
@Composable
fun OptionGrid(
    options: List<String>,
    selected: String,
    colorFor: @Composable (String) -> androidx.compose.ui.graphics.Color,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(3).forEach { rowOptions ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowOptions.forEach { option ->
                    val isSelected = option == selected
                    val accent = colorFor(option)
                    Surface(
                        onClick = { onSelect(option) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        border = if (isSelected) null
                        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                option,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else accent,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
                // Keep ragged rows (e.g. 8 categories) aligned to a 3-col grid.
                repeat(3 - rowOptions.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
