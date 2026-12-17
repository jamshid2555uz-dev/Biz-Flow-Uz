package com.example.ui.navigation

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyCode
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.repository.BizFlowRepository
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.ui.auth.AuthScreen
import com.example.ui.components.SyncBadge
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AzureInfo
import com.example.ui.theme.BizFlowTheme
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldProfit
import com.example.ui.viewmodel.BizFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object DashboardRoute
@Serializable data object OrdersRoute
@Serializable data object FinanceRoute
@Serializable data object CustomersRoute
@Serializable data object MoreRoute
@Serializable data object InventoryRoute
@Serializable data object TasksRoute
@Serializable data object ReportsRoute
@Serializable data object SettingsRoute

@Composable
fun BizFlowRoot() {
    val context = LocalContext.current
    val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }
    val prefs by prefsRepo.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
    val scope = rememberCoroutineScope()

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    BizFlowTheme(themeMode = prefs.themeMode) {
        CompositionLocalProvider(LocalStrings provides strings) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    selectedLanguage = prefs.language,
                    onLanguageSelected = { lang ->
                        scope.launch { prefsRepo.setLanguage(lang) }
                    },
                    onAuthSuccess = { /* AuthStateFlow updates automatically */ }
                )
            } else {
                key(user.uid) {
                    AuthenticatedWorkspace(user = user)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(user: FirebaseUser) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: BizFlowViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                BizFlowViewModel(
                    repository = BizFlowRepository(app),
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty()
                )
            }
        }
    )

    val profile by vm.profile.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()

    val currency = CurrencyCode.fromRaw(profile?.currency ?: prefs.currency.name)
    val language = AppLanguage.fromCode(profile?.language ?: prefs.language.code)
    val themeMode = ThemeMode.fromRaw(profile?.themeMode ?: prefs.themeMode.name)
    val businessName = profile?.businessName?.ifBlank { strings.appName } ?: strings.appName

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    fun navigateSingleTop(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentTitle = when {
        currentDest?.hasRoute<OrdersRoute>() == true -> strings.navOrders
        currentDest?.hasRoute<FinanceRoute>() == true -> strings.navFinance
        currentDest?.hasRoute<CustomersRoute>() == true -> strings.navCustomers
        currentDest?.hasRoute<InventoryRoute>() == true -> strings.navInventory
        currentDest?.hasRoute<TasksRoute>() == true -> strings.navTasks
        currentDest?.hasRoute<ReportsRoute>() == true -> strings.navReports
        currentDest?.hasRoute<SettingsRoute>() == true -> strings.navSettings
        currentDest?.hasRoute<MoreRoute>() == true -> strings.navMore
        else -> businessName
    }

    val isSecondaryRoute = currentDest?.hasRoute<InventoryRoute>() == true ||
        currentDest?.hasRoute<TasksRoute>() == true ||
        currentDest?.hasRoute<ReportsRoute>() == true ||
        currentDest?.hasRoute<SettingsRoute>() == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (isSecondaryRoute && !useRail) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                            }
                        }
                    },
                    actions = {
                        SyncBadge(syncStatus = syncStatus, onClick = { vm.syncNow() })
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<DashboardRoute>() == true,
                            onClick = { navigateSingleTop(DashboardRoute) },
                            icon = { Icon(Icons.Rounded.Dashboard, contentDescription = strings.navDashboard) },
                            label = { Text(strings.navDashboard, maxLines = 1) },
                            modifier = Modifier.testTag("nav_dashboard")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<OrdersRoute>() == true,
                            onClick = { navigateSingleTop(OrdersRoute) },
                            icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = strings.navOrders) },
                            label = { Text(strings.navOrders, maxLines = 1) },
                            modifier = Modifier.testTag("nav_orders")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<FinanceRoute>() == true,
                            onClick = { navigateSingleTop(FinanceRoute) },
                            icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = strings.navFinance) },
                            label = { Text(strings.navFinance, maxLines = 1) },
                            modifier = Modifier.testTag("nav_finance")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<CustomersRoute>() == true,
                            onClick = { navigateSingleTop(CustomersRoute) },
                            icon = { Icon(Icons.Rounded.People, contentDescription = strings.navCustomers) },
                            label = { Text(strings.navCustomers, maxLines = 1) },
                            modifier = Modifier.testTag("nav_customers")
                        )
                        NavigationBarItem(
                            selected = currentDest?.hasRoute<MoreRoute>() == true || isSecondaryRoute,
                            onClick = { navigateSingleTop(MoreRoute) },
                            icon = { Icon(Icons.Rounded.Apps, contentDescription = strings.navMore) },
                            label = { Text(strings.navMore, maxLines = 1) },
                            modifier = Modifier.testTag("nav_more")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        val railItems = listOf(
                            Triple(DashboardRoute, Icons.Rounded.Dashboard, strings.navDashboard),
                            Triple(OrdersRoute, Icons.Rounded.ReceiptLong, strings.navOrders),
                            Triple(FinanceRoute, Icons.Rounded.AccountBalanceWallet, strings.navFinance),
                            Triple(CustomersRoute, Icons.Rounded.People, strings.navCustomers),
                            Triple(InventoryRoute, Icons.Rounded.Inventory2, strings.navInventory),
                            Triple(TasksRoute, Icons.Rounded.TaskAlt, strings.navTasks),
                            Triple(ReportsRoute, Icons.Rounded.Assessment, strings.navReports),
                            Triple(SettingsRoute, Icons.Rounded.Settings, strings.navSettings)
                        )
                        railItems.forEach { (route, icon, label) ->
                            val selected = currentDest?.hasRoute(route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateSingleTop(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                businessName = businessName,
                                currency = currency,
                                syncStatus = syncStatus,
                                orders = orders,
                                transactions = transactions,
                                products = products,
                                customers = customers,
                                tasks = tasks,
                                onSyncClick = { vm.syncNow() },
                                onNavigateOrders = { navigateSingleTop(OrdersRoute) },
                                onNavigateFinance = { navigateSingleTop(FinanceRoute) },
                                onNavigateCustomers = { navigateSingleTop(CustomersRoute) },
                                onNavigateInventory = { navController.navigate(InventoryRoute) },
                                onNavigateTasks = { navController.navigate(TasksRoute) },
                                onNavigateReports = { navController.navigate(ReportsRoute) },
                                onNavigateSettings = { navController.navigate(SettingsRoute) }
                            )
                        }
                        composable<OrdersRoute> {
                            OrdersScreen(
                                orders = orders,
                                customers = customers,
                                products = products,
                                currency = currency,
                                onSaveOrder = { id, num, cId, cName, summary, lines, total, paid, status, notes, due ->
                                    vm.saveOrder(id, num, cId, cName, summary, lines, total, paid, status, notes, due, strings.savedSuccess)
                                },
                                onUpdateStatus = { id, status -> vm.updateOrderStatus(id, status) },
                                onRecordPayment = { id, amt, method ->
                                    vm.recordOrderPayment(id, amt, method, strings.savedSuccess)
                                },
                                onDeleteOrder = { id -> vm.deleteOrder(id, strings.deletedSuccess) }
                            )
                        }
                        composable<FinanceRoute> {
                            FinanceScreen(
                                transactions = transactions,
                                customers = customers,
                                currency = currency,
                                onSaveTransaction = { id, type, cat, title, amt, method, cId, cName, settled, notes, date ->
                                    vm.saveTransaction(id, type, cat, title, amt, method, cId, cName, settled, notes, date, strings.savedSuccess)
                                },
                                onSettleDebt = { id -> vm.settleDebt(id, strings.savedSuccess) },
                                onDeleteTransaction = { id -> vm.deleteTransaction(id, strings.deletedSuccess) }
                            )
                        }
                        composable<CustomersRoute> {
                            CustomersScreen(
                                customers = customers,
                                orders = orders,
                                currency = currency,
                                onSaveCustomer = { id, name, phone, email, company, address, notes, debt ->
                                    vm.saveCustomer(id, name, phone, email, company, address, notes, debt, strings.savedSuccess)
                                },
                                onDeleteCustomer = { id -> vm.deleteCustomer(id, strings.deletedSuccess) }
                            )
                        }
                        composable<MoreRoute> {
                            MoreHubScreen(
                                onOpenInventory = { navController.navigate(InventoryRoute) },
                                onOpenTasks = { navController.navigate(TasksRoute) },
                                onOpenReports = { navController.navigate(ReportsRoute) },
                                onOpenSettings = { navController.navigate(SettingsRoute) }
                            )
                        }
                        composable<InventoryRoute> {
                            InventoryScreen(
                                products = products,
                                currency = currency,
                                onSaveProduct = { id, name, sku, cat, unit, cost, sell, qty, threshold ->
                                    vm.saveProduct(id, name, sku, cat, unit, cost, sell, qty, threshold, strings.savedSuccess)
                                },
                                onAdjustStock = { id, delta -> vm.adjustStock(id, delta) },
                                onDeleteProduct = { id -> vm.deleteProduct(id, strings.deletedSuccess) }
                            )
                        }
                        composable<TasksRoute> {
                            TasksScreen(
                                tasks = tasks,
                                onSaveTask = { id, title, desc, prio, status, due, reminder, cust ->
                                    vm.saveTask(context, id, title, desc, prio, status, due, reminder, cust, strings.savedSuccess)
                                },
                                onToggleCompleted = { id -> vm.toggleTaskCompleted(context, id) },
                                onDeleteTask = { id -> vm.deleteTask(context, id, strings.deletedSuccess) }
                            )
                        }
                        composable<ReportsRoute> {
                            ReportsScreen(
                                businessName = businessName,
                                currency = currency,
                                orders = orders,
                                transactions = transactions,
                                products = products,
                                documents = documents,
                                onUploadDocument = { uri, name, mime, size, cat ->
                                    vm.uploadDocument(uri, name, mime, size, cat, strings.uploadedToCloud, strings.savedLocallyPendingCloud)
                                },
                                onDeleteDocument = { id -> vm.deleteDocument(id, strings.deletedSuccess) },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                profile = profile,
                                currentLanguage = language,
                                currentThemeMode = themeMode,
                                currentCurrency = currency,
                                lastSyncedAtMillis = prefs.lastSyncedAtMillis,
                                syncStatus = syncStatus,
                                onSaveProfile = { bName, oName, phone, cur, lang, theme ->
                                    vm.saveProfile(bName, oName, phone, cur, lang, theme, strings.savedSuccess)
                                },
                                onLanguageChange = { lang -> vm.setLanguage(lang) },
                                onThemeChange = { mode -> vm.setThemeMode(mode) },
                                onSyncNow = { vm.syncNow() },
                                onExportBackupJson = { vm.generateBackupJson() },
                                onRestoreBackupJson = { raw -> vm.restoreBackupJson(raw, strings.backupRestored) },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HubModuleCard(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun MoreHubScreen(
    onOpenInventory: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalStrings.current
    val modules = listOf(
        HubModuleCard(strings.navInventory, Icons.Rounded.Inventory2, EmeraldProfit, "hub_inventory", onOpenInventory),
        HubModuleCard(strings.navTasks, Icons.Rounded.TaskAlt, AmberWarning, "hub_tasks", onOpenTasks),
        HubModuleCard(strings.navReports, Icons.Rounded.Assessment, ChampagneGold, "hub_reports", onOpenReports),
        HubModuleCard(strings.navSettings, Icons.Rounded.Settings, AzureInfo, "hub_settings", onOpenSettings)
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(modules) { item ->
            Card(
                onClick = item.onClick,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag(item.tag)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
