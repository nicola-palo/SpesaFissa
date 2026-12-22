package it.casachiara.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import it.casachiara.app.R

private val MainRoutes = setOf("home", "payments", "agenda", "settings")

@Composable
fun SpesaFissaApp(mainViewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val state by mainViewModel.uiState.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val errorMessage by mainViewModel.errorMessage.collectAsStateWithLifecycle()
    val isSaving by mainViewModel.isSaving.collectAsStateWithLifecycle()
    val pendingCsv by mainViewModel.pendingCsv.collectAsStateWithLifecycle()
    val importResult by mainViewModel.importResult.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        mainViewModel.clearError()
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (currentRoute in MainRoutes) {
                SpesaFissaBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = ::navigateTopLevel,
                    onAdd = { navController.navigate("add") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(180)) + slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> width / 12 }
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(140)) + slideOutHorizontally(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> -width / 12 }
                )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(180)) + slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -width / 12 }
                )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(140)) + slideOutHorizontally(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> width / 12 }
                )
            }
        ) {
            composable("home") {
                HomeScreen(
                    state = state,
                    onAdd = { navController.navigate("add") },
                    onHistory = { navController.navigate("history") },
                    onPayments = { navigateTopLevel("payments") },
                    onAgenda = { navigateTopLevel("agenda") },
                    onSettings = { navigateTopLevel("settings") },
                    onPayment = { paymentId, occurrenceId -> navController.navigate("detail/$paymentId?occurrenceId=$occurrenceId") }
                )
            }

            composable("payments") {
                PaymentsScreen(
                    state = state,
                    onAdd = { navController.navigate("add") },
                    onHistory = { navController.navigate("history") },
                    onPayment = { paymentId, occurrenceId -> navController.navigate("detail/$paymentId?occurrenceId=$occurrenceId") }
                )
            }

            composable("agenda") {
                AgendaScreen(
                    state = state,
                    onHistory = { navController.navigate("history") },
                    onPayment = { paymentId, occurrenceId -> navController.navigate("detail/$paymentId?occurrenceId=$occurrenceId") }
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    onNotificationsChange = mainViewModel::setNotificationsEnabled,
                    onDefaultReminderDaysChange = mainViewModel::setDefaultReminderDays,
                    onDarkModeChange = mainViewModel::setDarkModeEnabled,
                    onHistory = { navController.navigate("history") },
                    onExport = { navController.navigate("export/all") },
                    onImport = { navController.navigate("import") }
                )
            }

            composable("history") {
                HistoryScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onExport = { navController.navigate("export/all") },
                    onImport = { navController.navigate("import") },
                    onExportMonth = { month -> navController.navigate("export/$month") },
                    onPayment = { paymentId, occurrenceId -> navController.navigate("detail/$paymentId?occurrenceId=$occurrenceId") }
                )
            }

            composable("import") {
                ImportScreen(
                    isImporting = isSaving,
                    result = importResult,
                    onImport = mainViewModel::importCsv,
                    onClearResult = mainViewModel::clearImportResult,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "export/{monthFilter}",
                arguments = listOf(navArgument("monthFilter") { type = NavType.StringType })
            ) { entry ->
                ExportScreen(
                    monthFilter = entry.arguments?.getString("monthFilter") ?: "all",
                    state = state,
                    pendingCsv = pendingCsv,
                    onPendingCsvChange = mainViewModel::setPendingCsv,
                    onBack = { navController.popBackStack() },
                    onImport = { navController.navigate("import") },
                    onCreateCsv = mainViewModel::exportCsv
                )
            }

            composable(
                route = "detail/{paymentId}?occurrenceId={occurrenceId}",
                arguments = listOf(
                    navArgument("paymentId") { type = NavType.LongType },
                    navArgument("occurrenceId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                PaymentDetailScreen(
                    paymentId = entry.arguments?.getLong("paymentId") ?: -1,
                    occurrenceId = entry.arguments?.getLong("occurrenceId") ?: -1,
                    state = state,
                    onBack = { navController.popBackStack() },
                    onEdit = { paymentId -> navController.navigate("edit/$paymentId") },
                    onDelete = { paymentId ->
                        mainViewModel.deletePayment(paymentId) {
                            navController.popBackStack()
                        }
                    },
                    onSetPaid = mainViewModel::setPaid
                )
            }

            composable("add") {
                PaymentFormScreen(
                    payment = null,
                    defaultReminderDays = settings.defaultReminderDays,
                    isSaving = isSaving,
                    onBack = { navController.popBackStack() },
                    onSave = { payment ->
                        mainViewModel.addPayment(payment) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = "edit/{paymentId}",
                arguments = listOf(navArgument("paymentId") { type = NavType.LongType })
            ) { entry ->
                val paymentId = entry.arguments?.getLong("paymentId") ?: -1
                val payment = state.payments.firstOrNull { it.id == paymentId }
                if (payment == null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        DetailTopBar(
                            title = stringResource(R.string.main_edit_payment_title),
                            onBack = { navController.popBackStack() }
                        )
                        EmptyState(
                            title = stringResource(R.string.main_payment_not_found_title),
                            message = stringResource(R.string.main_payment_not_found_message)
                        )
                    }
                } else {
                    PaymentFormScreen(
                        payment = payment,
                        defaultReminderDays = settings.defaultReminderDays,
                    isSaving = isSaving,
                        onBack = { navController.popBackStack() },
                        onSave = { updatedPayment ->
                            mainViewModel.updatePayment(updatedPayment) {
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SpesaFissaBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onAdd: () -> Unit
) {
    BoxWithConstraints {
        val settingsLabel = if (maxWidth < 360.dp) stringResource(R.string.main_nav_settings_short) else stringResource(R.string.main_nav_settings)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            BottomNavItem(
                modifier = Modifier.weight(1f),
                selected = currentRoute == "home",
                label = stringResource(R.string.main_nav_home),
                icon = Icons.Rounded.Home,
                onClick = { onNavigate("home") }
            )
            BottomNavItem(
                modifier = Modifier.weight(1f),
                selected = currentRoute == "payments",
                label = stringResource(R.string.main_payments_title),
                icon = Icons.Rounded.Payments,
                onClick = { onNavigate("payments") }
            )
            BottomNavItem(
                modifier = Modifier.weight(1f),
                selected = false,
                label = stringResource(R.string.main_nav_add),
                icon = Icons.Rounded.Add,
                onClick = onAdd,
                emphasized = true
            )
            BottomNavItem(
                modifier = Modifier.weight(1f),
                selected = currentRoute == "agenda",
                label = stringResource(R.string.main_due_dates),
                icon = Icons.Rounded.CalendarMonth,
                onClick = { onNavigate("agenda") }
            )
            BottomNavItem(
                modifier = Modifier.weight(1f),
                selected = currentRoute == "settings",
                label = settingsLabel,
                icon = Icons.Rounded.Settings,
                onClick = { onNavigate("settings") }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val highlighted = selected || emphasized
    val containerColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(220),
        label = "bottomNavContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "bottomNavContent"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = tween(220),
        label = "bottomNavIconScale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                tint = contentColor
            )
        }
        Text(
            text = label,
            modifier = Modifier.padding(top = 3.dp),
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
