package com.dorsu.baoncoach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dorsu.baoncoach.R
import com.dorsu.baoncoach.data.BudgetRepository
import com.dorsu.baoncoach.util.money
import kotlinx.coroutines.launch

/** Navigation destinations. State-driven (no Navigation-Compose graph): the
 *  selected screen is a single StateFlow-like value, which keeps this solo
 *  MVP simple to explain in the defense ("one state variable drives which
 *  screen is composed; BackHandler maps each screen to its parent"). */
private sealed interface Screen {
    data object Welcome : Screen
    data object Home : Screen
    data object Add : Screen
    data object Coach : Screen
    data object History : Screen
    data object Settings : Screen
    data class ExpenseDetail(val expenseId: String) : Screen
    data class PlanDetail(val planId: String) : Screen
}

@Composable
fun BaonCoachApp() {
    // The repository is captured by the factory directly instead of reading
    // the Application from CreationExtras (that key moved in newer
    // lifecycle versions — see AI_LOG Bug #2).
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        BudgetRepository(context.applicationContext)
    }
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
                    return BudgetViewModel(repository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
    val viewModel: BudgetViewModel = viewModel(factory = factory)

    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    var screen by remember {
        mutableStateOf<Screen>(
            if (state.settings.onboarded) Screen.Home else Screen.Welcome
        )
    }
    var detailOrigin by remember { mutableStateOf<Screen>(Screen.History) }
    var replayingWelcome by remember { mutableStateOf(false) }

    fun openExpense(id: String, from: Screen) {
        detailOrigin = from
        screen = Screen.ExpenseDetail(id)
    }

    fun openPlan(id: String, from: Screen) {
        detailOrigin = from
        screen = Screen.PlanDetail(id)
    }

    // System back: details return to where they were opened from, tab
    // screens return Home, Home exits normally. Welcome handles its own
    // page-back internally; a replayed welcome returns to Settings.
    BackHandler(enabled = screen is Screen.Welcome && replayingWelcome) {
        viewModel.saveSettings(state.settings.copy(onboarded = true))
        replayingWelcome = false
        screen = Screen.Settings
    }
    BackHandler(
        enabled = screen !is Screen.Welcome && screen !is Screen.Home
    ) {
        screen = when (val current = screen) {
            is Screen.ExpenseDetail, is Screen.PlanDetail -> detailOrigin
            else -> Screen.Home
        }
    }

    val currentTab: Screen = when (screen) {
        is Screen.ExpenseDetail, is Screen.PlanDetail -> Screen.History
        else -> screen
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (screen !is Screen.Welcome) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavItem(
                            label = "Home",
                            iconRes = R.drawable.ic_home,
                            selected = currentTab == Screen.Home,
                            onClick = { screen = Screen.Home }
                        )
                        NavItem(
                            label = "Add",
                            iconRes = R.drawable.ic_add,
                            selected = currentTab == Screen.Add,
                            onClick = { screen = Screen.Add }
                        )
                        NavItem(
                            label = "Coach",
                            iconRes = R.drawable.ic_sparkle,
                            selected = currentTab == Screen.Coach,
                            onClick = { screen = Screen.Coach }
                        )
                        NavItem(
                            label = "History",
                            iconRes = R.drawable.ic_history,
                            selected = currentTab == Screen.History,
                            onClick = { screen = Screen.History }
                        )
                        NavItem(
                            label = "Settings",
                            iconRes = R.drawable.ic_settings,
                            selected = currentTab == Screen.Settings,
                            onClick = { screen = Screen.Settings }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .statusBarsPadding()
            .then(
                if (screen is Screen.Welcome) Modifier.navigationBarsPadding() else Modifier
            )

        Box(contentModifier) {
            when (val current = screen) {
                Screen.Welcome -> WelcomeScreen(
                    initialAllowance = state.settings.weeklyAllowance,
                    initialGoal = state.settings.savingsGoal,
                    initialPercent = state.settings.savingsTargetPercent,
                    onFinish = { allowance, goal, percent ->
                        viewModel.completeOnboarding(allowance, goal, percent)
                        replayingWelcome = false
                        screen = Screen.Home
                        showMessage("Welcome! Your weekly budget is set")
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.Home -> HomeScreen(
                    state = state,
                    onAddExpense = { screen = Screen.Add },
                    onOpenExpense = { openExpense(it, Screen.Home) },
                    onOpenCoach = { screen = Screen.Coach },
                    onOpenHistory = { screen = Screen.History },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.Add -> AddExpenseScreen(
                    viewModel = viewModel,
                    state = state,
                    onSaved = { expense ->
                        screen = Screen.History
                        showMessage("Saved ${expense.title} • ${money(expense.amount)}")
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.Coach -> CoachScreen(
                    viewModel = viewModel,
                    state = state,
                    onOpenPlan = { openPlan(it, Screen.Coach) },
                    onOpenSettings = { screen = Screen.Settings },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.History -> HistoryScreen(
                    state = state,
                    onOpenExpense = { openExpense(it, Screen.History) },
                    onOpenPlan = { openPlan(it, Screen.History) },
                    onOpenCoach = { screen = Screen.Coach },
                    modifier = Modifier.fillMaxSize()
                )

                Screen.Settings -> SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onReplayWelcome = {
                        replayingWelcome = true
                        viewModel.replayOnboarding()
                        screen = Screen.Welcome
                    },
                    showMessage = { showMessage(it) },
                    modifier = Modifier.fillMaxSize()
                )

                is Screen.ExpenseDetail -> ExpenseDetailScreen(
                    expense = state.expenses.firstOrNull { it.id == current.expenseId },
                    viewModel = viewModel,
                    onBack = { screen = detailOrigin },
                    onUpdated = {
                        screen = detailOrigin
                        showMessage("Expense updated")
                    },
                    onDeleted = {
                        screen = Screen.History
                        showMessage("Expense deleted")
                    },
                    modifier = Modifier.fillMaxSize()
                )

                is Screen.PlanDetail -> PlanDetailScreen(
                    plan = state.plans.firstOrNull { it.id == current.planId },
                    viewModel = viewModel,
                    onBack = { screen = detailOrigin },
                    onDeleted = {
                        screen = Screen.History
                        showMessage("Plan deleted")
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { AppIcon(iconRes, contentDescription = label) },
        label = { Text(label) },
        alwaysShowLabel = true
    )
}
