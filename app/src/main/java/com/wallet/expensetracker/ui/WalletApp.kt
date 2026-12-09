package com.wallet.expensetracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wallet.expensetracker.ui.screens.ActivityScreen
import com.wallet.expensetracker.ui.screens.AddEditScreen
import com.wallet.expensetracker.ui.screens.BudgetScreen
import com.wallet.expensetracker.ui.screens.HomeScreen
import com.wallet.expensetracker.ui.screens.InsightsScreen
import com.wallet.expensetracker.ui.screens.OnboardingScreen
import com.wallet.expensetracker.ui.screens.ProfileScreen

object Routes {
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val BUDGET = "budget"
    const val INSIGHTS = "insights"
    const val PROFILE = "profile"
    const val ADD = "add?txnId={txnId}"
    fun add(txnId: String? = null) = "add?txnId=${txnId ?: ""}"
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem(Routes.HOME, "Home", Icons.Filled.Home),
    NavItem(Routes.ACTIVITY, "Activity", Icons.Filled.ReceiptLong),
    NavItem(Routes.BUDGET, "Budget", Icons.Filled.PieChart),
    NavItem(Routes.INSIGHTS, "Insights", Icons.Filled.TrendingUp),
    NavItem(Routes.PROFILE, "You", Icons.Filled.Person)
)

@Composable
fun WalletRoot(viewModel: WalletViewModel) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val onboarded by viewModel.onboarded.collectAsStateWithLifecycle()

    WalletTheme(themePreference = theme) {
        if (!onboarded) {
            OnboardingScreen(onDone = viewModel::completeOnboarding)
        } else {
            WalletShell(viewModel)
        }
    }
}

@Composable
private fun WalletShell(viewModel: WalletViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(message) {
        val text = message
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevel = navItems.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (topLevel) {
                WalletBottomBar(currentRoute = currentRoute) { route ->
                    if (route != currentRoute) {
                        navController.navigate(route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (topLevel) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.add()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add transaction", modifier = Modifier.size(26.dp))
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    viewModel = viewModel,
                    onAdd = { navController.navigate(Routes.add()) },
                    onSeeAll = { navController.navigate(Routes.ACTIVITY) },
                    onOpenBudget = { navController.navigate(Routes.BUDGET) },
                    onOpenProfile = { navController.navigate(Routes.PROFILE) },
                    onOpenTransaction = { id -> navController.navigate(Routes.add(id)) }
                )
            }
            composable(Routes.ACTIVITY) {
                ActivityScreen(
                    viewModel = viewModel,
                    onOpenTransaction = { id -> navController.navigate(Routes.add(id)) },
                    onAdd = { navController.navigate(Routes.add()) },
                    onOpenBudget = { navController.navigate(Routes.BUDGET) }
                )
            }
            composable(Routes.BUDGET) {
                BudgetScreen(viewModel = viewModel)
            }
            composable(Routes.INSIGHTS) {
                InsightsScreen(viewModel = viewModel, onOpenBudget = { navController.navigate(Routes.BUDGET) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(viewModel = viewModel, context = context)
            }
            composable(Routes.ADD) { entry ->
                val txnId = entry.arguments?.getString("txnId")?.takeIf { it.isNotBlank() }
                AddEditScreen(
                    viewModel = viewModel,
                    transactionId = txnId,
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun WalletBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val extras = LocalWalletColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = extras.glass,
            border = BorderStroke(1.dp, extras.glassLine),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = item.route == currentRoute
                    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.route) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(22.dp))
                            Text(
                                item.label,
                                color = tint,
                                fontSize = 10.sp,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
