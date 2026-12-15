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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.BuildConfig
import com.dorsu.baoncoach.R
import kotlin.math.roundToInt

/**
 * Screen 6: Settings. Weekly budget inputs, the savings goal, and the
 * Gemini API key — stored only in this app's private on-device storage
 * (or injected at build time from git-ignored local.properties). The key
 * is never hardcoded in source and never committed (Guidelines §Mandatory
 * Rules). Demo Mode is an explicit, labelled switch.
 */
@Composable
fun SettingsScreen(
    state: BudgetViewModel.UiState,
    viewModel: BudgetViewModel,
    onReplayWelcome: () -> Unit,
    showMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var allowanceText by remember(state.settings.weeklyAllowance) {
        mutableStateOf(formatAmountForField(state.settings.weeklyAllowance))
    }
    var goalText by remember(state.settings.savingsGoal) { mutableStateOf(state.settings.savingsGoal) }
    var savingsPercent by remember(state.settings.savingsTargetPercent) {
        mutableFloatStateOf(state.settings.savingsTargetPercent.coerceIn(0, 60).toFloat())
    }
    var apiKeyText by remember(state.settings.apiKey) { mutableStateOf(state.settings.apiKey) }
    var keyVisible by remember { mutableStateOf(false) }
    var demoMode by remember(state.settings.demoMode) { mutableStateOf(state.settings.demoMode) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val statusTitle = when {
        !state.hasLiveKey -> "No live Gemini key yet"
        state.settings.demoMode -> "Gemini key ready — Demo Mode is ON"
        else -> "Live Gemini is ready"
    }
    val statusBody = when {
        !state.hasLiveKey ->
            "Smart Categorize and the Weekly Coach are using the on-device Demo Mode. " +
                "Add a free key below (or in local.properties) to switch to live Gemini."
        state.settings.demoMode ->
            "Results are generated on this device for practice and labelled Demo Mode. " +
                "Turn Demo Mode off below to use your live key."
        else ->
            "Requests go to Google Gemini (${BuildConfig.GEMINI_MODEL}). Only the expense " +
                "title, amount, note, and weekly totals are sent — no accounts or photos."
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Your allowance, your goal, and your AI connection.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- AI status ------------------------------------------------------
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(R.drawable.ic_sparkle, contentDescription = null, size = 28.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(statusTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(statusBody, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // ---- Budget settings --------------------------------------------------
        SectionTitle("Weekly budget")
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
                    Text("Savings target", style = MaterialTheme.typography.titleSmall)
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
            }
        }

        // ---- Gemini key ---------------------------------------------------------
        SectionTitle("Gemini API key")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = apiKeyText,
                    onValueChange = { apiKeyText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Gemini API key (this device only)") },
                    placeholder = { Text("Paste your free key here") },
                    singleLine = true,
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(
                            onClick = { keyVisible = !keyVisible },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (keyVisible) "Hide" else "Show")
                        }
                    },
                    supportingText = {
                        Text(
                            if (state.hasLiveKey && state.settings.apiKey.isBlank()) {
                                "A key is already supplied by local.properties at build time. " +
                                    "Typing one here overrides it on this device only."
                            } else {
                                "Stored only in this app's private storage on this phone. " +
                                    "Never share it, screenshot it, or commit it to GitHub."
                            }
                        )
                    }
                )
                Text(
                    "Getting a free key: 1) Open Google AI Studio (aistudio.google.com) and sign in. " +
                        "2) Create an API key. 3) Paste it here and tap Save settings — or put it in " +
                        "local.properties as GEMINI_API_KEY=… and rebuild (see README).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Demo Mode", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "On-device sample coach for offline practice. Results are always labelled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = demoMode, onCheckedChange = { demoMode = it })
                }
            }
        }

        val failure = errorText
        if (failure != null) {
            Text(
                failure,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        BigPrimaryButton(
            text = "Save settings",
            iconRes = R.drawable.ic_check,
            onClick = {
                val allowance = allowanceText.replace(",", "").trim().toDoubleOrNull()
                if (allowance == null || allowance <= 0) {
                    errorText = "Please enter a valid weekly allowance in pesos."
                } else {
                    errorText = null
                    viewModel.saveSettings(
                        state.settings.copy(
                            weeklyAllowance = allowance,
                            savingsGoal = goalText.trim().ifBlank { "Emergency fund" },
                            savingsTargetPercent = savingsPercent.roundToInt(),
                            apiKey = apiKeyText.trim(),
                            demoMode = demoMode
                        )
                    )
                    showMessage("Settings saved on this device")
                }
            }
        )

        // ---- Privacy ------------------------------------------------------------
        SectionTitle("Your data")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrivacyLine("Expenses and coach plans are stored only on this phone and survive restarts.")
                PrivacyLine("Live Gemini requests send just the expense text, amount, and weekly totals. Demo Mode sends nothing.")
                PrivacyLine("No account, no camera, no location permissions are used by this Track C app.")
            }
        }

        OutlinedButton(
            onClick = onReplayWelcome,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            AppIcon(R.drawable.ic_history, contentDescription = null, size = 20.dp)
            Spacer(Modifier.width(8.dp))
            Text("Replay welcome screens")
        }

        OutlinedButton(
            onClick = { showClearConfirm = true },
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
            Text("Clear all data on this device")
        }

        Text(
            "BaonCoach 1.0 • Track C: Embedded Process AI • Model ${BuildConfig.GEMINI_MODEL}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(8.dp))
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "Clear all data?",
            body = "All expenses, coach plans, settings, and the saved API key on this device will be removed. This cannot be undone.",
            confirmText = "Clear everything",
            onConfirm = {
                showClearConfirm = false
                viewModel.clearAllData()
                showMessage("All BaonCoach data cleared")
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
@Composable
private fun PrivacyLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        AppIcon(
            R.drawable.ic_check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            size = 20.dp,
            modifier = Modifier.padding(top = 1.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatAmountForField(amount: Double): String =
    if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()
