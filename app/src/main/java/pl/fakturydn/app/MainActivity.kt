package pl.fakturydn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.ui.screens.DashboardScreen
import pl.fakturydn.app.ui.screens.DocumentDetailScreen
import pl.fakturydn.app.ui.screens.DocumentEditorScreen
import pl.fakturydn.app.ui.screens.DocumentsScreen
import pl.fakturydn.app.ui.screens.SalesRegisterScreen
import pl.fakturydn.app.ui.screens.SettingsAndClientsScreen
import pl.fakturydn.app.ui.theme.FakturyDnTheme
import pl.fakturydn.app.ui.theme.SurfaceBackground
import pl.fakturydn.app.ui.viewmodel.DocumentEditorViewModel
import pl.fakturydn.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FakturyDnApplication
        setContent {
            FakturyDnTheme {
                FakturyDnAppRoot(app = app)
            }
        }
    }
}

private enum class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Pulpit", Icons.Default.Home),
    DOCUMENTS("documents", "Dokumenty", Icons.Default.Description),
    REGISTER("register", "Ewidencja", Icons.AutoMirrored.Filled.ListAlt),
    SETTINGS("settings", "Ustawienia", Icons.Default.Settings)
}

@Composable
private fun FakturyDnAppRoot(app: FakturyDnApplication) {
    val navController = rememberNavController()
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(app.repository)
    )
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopTab.entries.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openEditor(invoiceId: Long = 0L, type: DocumentType = DocumentType.INVOICE, duplicateId: Long = 0L) {
        navController.navigate("editor?invoiceId=$invoiceId&type=${type.name}&duplicateId=$duplicateId")
    }

    Scaffold(
        containerColor = SurfaceBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Color.White) {
                    TopTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopTab.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopTab.DASHBOARD.route) {
                DashboardScreen(
                    uiState = uiState,
                    onPreviousQuarter = mainViewModel::previousQuarter,
                    onNextQuarter = mainViewModel::nextQuarter,
                    onCreateDocument = { type -> openEditor(type = type) },
                    onOpenInvoice = { id -> navController.navigate("detail/$id") },
                    onMarkPaid = mainViewModel::markInvoicePaid,
                    onOpenSettings = { navigateToTab(TopTab.SETTINGS.route) },
                    onOpenRegister = { navigateToTab(TopTab.REGISTER.route) }
                )
            }

            composable(TopTab.DOCUMENTS.route) {
                DocumentsScreen(
                    invoices = uiState.invoices,
                    onOpenInvoice = { id -> navController.navigate("detail/$id") },
                    onCreateDocument = { type -> openEditor(type = type) },
                    onMarkPaid = mainViewModel::markInvoicePaid
                )
            }

            composable(TopTab.REGISTER.route) {
                SalesRegisterScreen(
                    selectedQuarter = uiState.selectedQuarter,
                    limitStatus = uiState.quarterLimitStatus,
                    allEntries = uiState.salesRegister,
                    onPreviousQuarter = mainViewModel::previousQuarter,
                    onNextQuarter = mainViewModel::nextQuarter,
                    onAddManualSale = mainViewModel::addManualSale,
                    onDeleteManualSale = mainViewModel::deleteManualSale,
                    onOpenInvoice = { id -> navController.navigate("detail/$id") }
                )
            }

            composable(TopTab.SETTINGS.route) {
                SettingsAndClientsScreen(
                    sellerProfile = uiState.sellerProfile,
                    clients = uiState.clients,
                    snackbarHostState = snackbarHostState,
                    onSaveProfile = mainViewModel::saveSellerProfile,
                    onUpsertClient = mainViewModel::upsertClient,
                    onDeleteClient = mainViewModel::deleteClient
                )
            }

            composable(
                route = "editor?invoiceId={invoiceId}&type={type}&duplicateId={duplicateId}",
                arguments = listOf(
                    navArgument("invoiceId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("type") { type = NavType.StringType; defaultValue = DocumentType.INVOICE.name },
                    navArgument("duplicateId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { entry ->
                val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                val typeName = entry.arguments?.getString("type") ?: DocumentType.INVOICE.name
                val duplicateId = entry.arguments?.getLong("duplicateId") ?: 0L
                val docType = runCatching { DocumentType.valueOf(typeName) }.getOrDefault(DocumentType.INVOICE)

                val editorViewModel: DocumentEditorViewModel = viewModel(
                    factory = DocumentEditorViewModel.Factory(
                        repository = app.repository,
                        invoiceId = invoiceId,
                        initialType = docType,
                        duplicateFromId = duplicateId
                    )
                )
                val editorState by editorViewModel.state.collectAsStateWithLifecycle()

                DocumentEditorScreen(
                    state = editorState,
                    savedClients = uiState.clients,
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                    onGoToSettings = {
                        navController.popBackStack()
                        navigateToTab(TopTab.SETTINGS.route)
                    },
                    onSaved = { savedId ->
                        navController.navigate("detail/$savedId") {
                            popUpTo("editor?invoiceId={invoiceId}&type={type}&duplicateId={duplicateId}") {
                                inclusive = true
                            }
                        }
                    }
                )
            }

            composable(
                route = "detail/{invoiceId}",
                arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
            ) { entry ->
                val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                val invoiceWithItems by remember(invoiceId) {
                    mainViewModel.observeInvoice(invoiceId)
                }.collectAsStateWithLifecycle(initialValue = null)

                DocumentDetailScreen(
                    invoiceWithItems = invoiceWithItems,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> openEditor(invoiceId = id) },
                    onDuplicate = { id -> openEditor(duplicateId = id) },
                    onUpdateStatus = mainViewModel::updateInvoiceStatus,
                    onDelete = mainViewModel::deleteInvoice
                )
            }
        }
    }
}
