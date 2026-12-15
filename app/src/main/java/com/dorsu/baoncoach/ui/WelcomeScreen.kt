package com.dorsu.baoncoach.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dorsu.baoncoach.R
import kotlin.math.roundToInt

/**
 * Screen 1 of 4+ (Guidelines §5.1): Welcome / Onboarding.
 * Shown on first launch only (persisted `onboarded` flag) and replayable
 * from Settings. The last page collects the weekly allowance + savings
 * goal that every later AI prompt is grounded in.
 */
@Composable
fun WelcomeScreen(
    initialAllowance: Double,
    initialGoal: String,
    initialPercent: Int,
    onFinish: (allowance: Double, goal: String, savingsPercent: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableIntStateOf(0) }
    var allowanceText by remember {
        mutableStateOf(
            if (initialAllowance > 0) {
                if (initialAllowance == initialAllowance.toLong().toDouble()) {
                    initialAllowance.toLong().toString()
                } else {
                    initialAllowance.toString()
                }
            } else {
                "2000"
            }
        )
    }
    var goalText by remember { mutableStateOf(initialGoal.ifBlank { "Emergency fund" }) }
    var savingsPercent by remember {
        mutableFloatStateOf(initialPercent.coerceIn(10, 40).toFloat())
    }

    BackHandler(enabled = page > 0) { page -= 1 }

    fun finish() {
        val allowance = allowanceText.replace(",", "").trim().toDoubleOrNull() ?: 2000.0
        onFinish(
            allowance.coerceAtLeast(1.0),
            goalText.trim().ifBlank { "Emergency fund" },
            savingsPercent.roundToInt().coerceIn(0, 100)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Scrollable hero/form area; dots + buttons below stay pinned to the
        // bottom of the screen instead of floating mid-screen on tall phones.
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (page < 3) {
                TextButton(
                    onClick = { finish() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Skip")
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (page) {
            0 -> WelcomeHero(
                iconRes = R.drawable.ic_wallet,
                title = "Welcome to BaonCoach",
                body = "Your weekly baon, finally organized. Log what you spent in seconds, " +
                    "let AI sort it into a category, and keep a little aside for your future self."
            )
            1 -> WelcomeHero(
                iconRes = R.drawable.ic_sparkle,
                title = "AI sorts every expense",
                body = "Type \"jeep fare — ₱15\" and tap Smart Categorize. Gemini suggests the " +
                    "category, the budget bucket (Needs, Wants, or Savings), and one practical tip. " +
                    "No chat screen — the AI works inside the flow."
            )
            2 -> WelcomeHero(
                iconRes = R.drawable.ic_check,
                title = "A plan that fits your week",
                body = "The Coach turns your real spending into a one-week plan: how much goes to " +
                    "needs, wants, and your savings goal — with honest watch-outs when spending runs hot."
            )
            else -> {
                Text(
                    "Set up your week",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Two quick things. You can change both anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
                Text("Weekly allowance", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = allowanceText,
                    onValueChange = { allowanceText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Amount in pesos") },
                    leadingIcon = { Text("₱", style = MaterialTheme.typography.titleMedium) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = { Text("Example: 2000 for ₱2,000 this week") }
                )
                Spacer(Modifier.height(16.dp))
                Text("What are you saving for?", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Savings goal") },
                    supportingText = { Text("Example: Emergency fund, new bag, load fund") }
                )
                Spacer(Modifier.height(20.dp))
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
                    valueRange = 10f..40f,
                    steps = 5
                )
                Text(
                    "Of every allowance, aim to set this share aside first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(32.dp))
        } // end scrollable hero area

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..3) {
                Box(
                    Modifier
                        .size(if (i == page) 12.dp else 9.dp)
                        .clip(CircleShape)
                        .background(
                            if (i == page) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
                if (i < 3) Spacer(Modifier.size(8.dp))
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) {
                OutlinedButton(
                    onClick = { page -= 1 },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Back")
                }
                Spacer(Modifier.size(12.dp))
            }
            Button(
                onClick = { if (page < 3) page += 1 else finish() },
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (page < 3) "Next" else "Start budgeting", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WelcomeHero(@DrawableRes iconRes: Int, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                iconRes,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 46.dp
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
