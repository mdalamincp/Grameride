package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.GramRideRepository
import com.example.ui.GramRideViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.CallsAndSavedScreen
import com.example.ui.screens.DriverHubScreen
import com.example.ui.screens.FindRideScreen
import com.example.ui.theme.GramRideTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_RIDES = "rides"
const val ROUTE_DRIVER_HUB = "driver_hub"
const val ROUTE_CALLS = "calls"

data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GramRideTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            GramRideAppShell(
                currentUser = user,
                currentUserId = user.uid,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GramRideAppShell(
    currentUser: FirebaseUser,
    currentUserId: String,
) {
    val viewModel: GramRideViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GramRideViewModel(GramRideRepository(db), currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val driversUiState by viewModel.publishedDriversState.collectAsStateWithLifecycle()
    val myDriversUiState by viewModel.myDriversState.collectAsStateWithLifecycle()
    val callLogsUiState by viewModel.callLogsState.collectAsStateWithLifecycle()
    val favoritesUiState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val filteredDrivers by viewModel.filteredDrivers.collectAsStateWithLifecycle()
    val availableStands by viewModel.availableStands.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var openDriverEditorTrigger by remember { mutableIntStateOf(0) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.actionMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = ROUTE_RIDES,
                labelRes = R.string.nav_find_ride,
                selectedIcon = Icons.Rounded.LocalTaxi,
                unselectedIcon = Icons.Outlined.LocalTaxi,
                testTag = "nav_find_ride",
            ),
            NavDestinationItem(
                route = ROUTE_DRIVER_HUB,
                labelRes = R.string.nav_driver_hub,
                selectedIcon = Icons.Rounded.DirectionsCar,
                unselectedIcon = Icons.Outlined.DirectionsCar,
                testTag = "nav_driver_hub",
            ),
            NavDestinationItem(
                route = ROUTE_CALLS,
                labelRes = R.string.nav_calls_saved,
                selectedIcon = Icons.Rounded.Call,
                unselectedIcon = Icons.Outlined.Call,
                testTag = "nav_calls_saved",
            ),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ElectricRickshaw,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("account_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account",
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_RIDES,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_RIDES) {
                        FindRideScreen(
                            driversUiState = driversUiState,
                            filteredDrivers = filteredDrivers,
                            availableStands = availableStands,
                            favoriteIds = favoriteIds,
                            filterState = filterState,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectVehicleType = viewModel::selectVehicleType,
                            onSelectStand = viewModel::selectStand,
                            onToggleAvailableOnly = viewModel::toggleAvailableOnly,
                            onClearFilters = viewModel::clearFilters,
                            onCallDriver = { driver, note ->
                                viewModel.logCallAndNotify(driver, note)
                            },
                            onToggleFavorite = { driver, isFav ->
                                viewModel.toggleFavorite(
                                    driverId = driver.id,
                                    driverName = driver.driverName,
                                    standPhone = driver.standPhone,
                                    vehicleType = driver.parsedVehicleType,
                                    standName = driver.standName,
                                    currentlyFavorite = isFav,
                                )
                            },
                            onGoToDriverHub = {
                                openDriverEditorTrigger += 1
                                navigateToRoute(ROUTE_DRIVER_HUB)
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )
                    }

                    composable(ROUTE_DRIVER_HUB) {
                        DriverHubScreen(
                            myDriversUiState = myDriversUiState,
                            isSaving = isSaving,
                            openEditorTrigger = openDriverEditorTrigger,
                            onSaveDriver = { existingId, name, phone, type, stand, label, seats, fare, route, availability, published, onComplete ->
                                viewModel.saveDriverProfile(
                                    existingId = existingId,
                                    driverName = name,
                                    standPhone = phone,
                                    vehicleType = type,
                                    standName = stand,
                                    vehicleLabel = label,
                                    seatCount = seats,
                                    fareNote = fare,
                                    routeNote = route,
                                    availability = availability,
                                    published = published,
                                    onComplete = onComplete,
                                )
                            },
                            onUpdateAvailability = viewModel::updateAvailability,
                            onDeleteDriver = viewModel::deleteDriverProfile,
                        )
                    }

                    composable(ROUTE_CALLS) {
                        CallsAndSavedScreen(
                            callLogsUiState = callLogsUiState,
                            favoritesUiState = favoritesUiState,
                            onDeleteCallLog = viewModel::deleteCallLog,
                            onRemoveFavorite = { fav ->
                                viewModel.toggleFavorite(
                                    driverId = fav.id,
                                    driverName = fav.driverName,
                                    standPhone = fav.standPhone,
                                    vehicleType = fav.parsedVehicleType,
                                    standName = fav.standName,
                                    currentlyFavorite = true,
                                )
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        val displayLabel = currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.email
            ?: currentUser.uid
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text(stringResource(R.string.app_name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.account_signed_in_as, displayLabel),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    currentUser.email?.takeIf { it.isNotBlank() && it != displayLabel }?.let { email ->
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccountDialog = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}
