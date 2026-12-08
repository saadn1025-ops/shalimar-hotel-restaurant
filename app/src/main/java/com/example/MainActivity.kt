package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.RoomService
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ShalimarRepository
import com.example.data.attemptAutoSignIn
import com.example.data.performSignOut
import com.example.model.AppLanguage
import com.example.model.OrderSource
import com.example.model.RestaurantOrder
import com.example.model.RestaurantProfile
import com.example.model.UiState
import com.example.ui.components.CartCheckoutBottomSheet
import com.example.ui.components.FloatingCartBar
import com.example.ui.components.LiveOrderAlertBanner
import com.example.ui.components.MealFeedbackBottomSheet
import com.example.ui.components.ShalimarTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.QrMenuScreen
import com.example.ui.screens.WaiterDashboardScreen
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPure
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MaroonCrimson
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.ShalimarTheme
import com.example.util.OrderNotificationHelper
import com.example.util.tr
import com.example.viewmodel.ShalimarViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppDestination(
    val route: String,
    val labelEn: String,
    val labelUr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", "ہوم", Icons.Filled.Home, Icons.Outlined.Home),
    MENU("menu", "Menu", "مینو", Icons.Filled.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    QR("qr_menu", "QR", "کیو آر", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
    WAITER("waiter_dashboard", "Waiter", "ویٹر", Icons.Filled.RoomService, Icons.Outlined.RoomService),
    OWNER("owner_dashboard", "Owner", "اونر", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

class MainActivity : ComponentActivity() {

    private var deepLinkTableState = mutableStateOf<String?>(null)
    private var openWaiterFromNotifState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(MaroonDark.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(MaroonDark.toArgb())
        )
        OrderNotificationHelper.ensureChannel(applicationContext)
        deepLinkTableState.value = extractTableFromIntent(intent)
        openWaiterFromNotifState.value = intent?.getStringExtra("open_tab") == "waiter"

        setContent {
            ShalimarTheme {
                ShalimarRoot(
                    deepLinkTable = deepLinkTableState.value,
                    openWaiterFromNotif = openWaiterFromNotifState.value,
                    onConsumeDeepLink = { deepLinkTableState.value = null },
                    onConsumeOpenWaiter = { openWaiterFromNotifState.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTableFromIntent(intent)?.let { deepLinkTableState.value = it }
        if (intent.getStringExtra("open_tab") == "waiter") {
            openWaiterFromNotifState.value = true
        }
    }

    private fun extractTableFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme == "shalimar" && data.host == "menu") {
            return data.getQueryParameter("table")?.trim()?.takeIf { it.isNotEmpty() } ?: "Table 1"
        }
        return null
    }
}

@Composable
private fun ShalimarRoot(
    deepLinkTable: String?,
    openWaiterFromNotif: Boolean,
    onConsumeDeepLink: () -> Unit,
    onConsumeOpenWaiter: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestLanguage by remember { mutableStateOf(AppLanguage.EN) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto-sign-in once on cold start
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* stay on AuthScreen with visible Google Sign-In button */ },
                scope = scope
            )
        }
    }

    if (currentUser == null) {
        val layoutDir = if (guestLanguage == AppLanguage.UR) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            AuthScreen(
                language = guestLanguage,
                onToggleLanguage = {
                    guestLanguage = if (guestLanguage == AppLanguage.EN) AppLanguage.UR else AppLanguage.EN
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                initialDeepLinkTable = deepLinkTable
            )
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val factory = remember(uid) {
                viewModelFactory {
                    initializer {
                        ShalimarViewModel(ShalimarRepository(context.applicationContext))
                    }
                }
            }
            val vm: ShalimarViewModel = viewModel(key = uid, factory = factory)
            AuthenticatedShalimarApp(
                viewModel = vm,
                deepLinkTable = deepLinkTable,
                openWaiterFromNotif = openWaiterFromNotif,
                onConsumeDeepLink = onConsumeDeepLink,
                onConsumeOpenWaiter = onConsumeOpenWaiter,
                onSignOut = {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedShalimarApp(
    viewModel: ShalimarViewModel,
    deepLinkTable: String?,
    openWaiterFromNotif: Boolean,
    onConsumeDeepLink: () -> Unit,
    onConsumeOpenWaiter: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var showCartSheet by remember { mutableStateOf(false) }
    var ratingOrder by remember { mutableStateOf<RestaurantOrder?>(null) }
    var askedNotifPermission by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Graceful: in-app live alert banner works regardless of permission result */ }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val menuState by viewModel.menuState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val waitersState by viewModel.waitersState.collectAsStateWithLifecycle()
    val feedbackState by viewModel.feedbackState.collectAsStateWithLifecycle()
    val feedbackSummary by viewModel.feedbackSummary.collectAsStateWithLifecycle()
    val dailySales by viewModel.dailySales.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeTable by viewModel.activeTableNumber.collectAsStateWithLifecycle()
    val orderSource by viewModel.orderSource.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val activeWaiterName by viewModel.activeWaiterName.collectAsStateWithLifecycle()
    val ownerUnlocked by viewModel.ownerUnlocked.collectAsStateWithLifecycle()
    val latestOrderAlert by viewModel.latestOrderAlert.collectAsStateWithLifecycle()
    val newOrderIds by viewModel.newOrderIds.collectAsStateWithLifecycle()
    val soundAlertsEnabled by viewModel.soundAlertsEnabled.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Real-time stream listener firing system notifications & alert chime when new orders arrive
    LaunchedEffect(Unit) {
        viewModel.newOrderAlerts.collect { alert ->
            OrderNotificationHelper.showNewOrderNotification(
                context = context.applicationContext,
                alert = alert,
                playChime = viewModel.soundAlertsEnabled.value
            )
        }
    }

    // Auto-dismiss the floating in-app alert banner after 7 seconds
    LaunchedEffect(latestOrderAlert?.orderId) {
        if (latestOrderAlert != null) {
            kotlinx.coroutines.delay(7000L)
            viewModel.dismissLatestOrderAlert()
        }
    }

    // Request POST_NOTIFICATIONS politely on Android 13+ when entering Waiter or Owner dashboard
    LaunchedEffect(destination) {
        if (!askedNotifPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (destination == AppDestination.WAITER || destination == AppDestination.OWNER) &&
            !OrderNotificationHelper.hasNotificationPermission(context)
        ) {
            askedNotifPermission = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openWaiterFromNotif) {
        if (openWaiterFromNotif) {
            destination = AppDestination.WAITER
            viewModel.dismissLatestOrderAlert()
            onConsumeOpenWaiter()
        }
    }

    LaunchedEffect(deepLinkTable) {
        if (!deepLinkTable.isNullOrBlank()) {
            viewModel.bindQrTable(deepLinkTable)
            destination = AppDestination.MENU
            onConsumeDeepLink()
        }
    }

    if (destination != AppDestination.HOME) {
        BackHandler { destination = AppDestination.HOME }
    }

    val profile = (profileState as? UiState.Success)?.data ?: RestaurantProfile()
    val menuItems = (menuState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val waiters = (waitersState as? UiState.Success)?.data.orEmpty()
    val feedbackList = (feedbackState as? UiState.Success)?.data.orEmpty()
    val activeOrdersCount = dailySales.activeOrders
    val showCartFloating = cart.isNotEmpty() &&
        (destination == AppDestination.HOME || destination == AppDestination.MENU || destination == AppDestination.QR)

    val layoutDir = if (language == AppLanguage.UR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaroonDeepest)
        ) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaroonDark,
                        contentColor = GoldBright,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = destination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { destination = dest },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        activeOrdersCount = activeOrdersCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = tr(language, dest.labelEn, dest.labelUr),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaroonDeepest,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldPrimary,
                                    unselectedIconColor = CreamMuted,
                                    unselectedTextColor = CreamMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = MaroonDeepest,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = MaroonElevated,
                                contentColor = CreamPure,
                                actionColor = GoldBright
                            )
                        }
                    },
                    topBar = {
                        ShalimarTopBar(
                            language = language,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSignOut = onSignOut,
                            activeTable = activeTable,
                            isQrSession = orderSource == OrderSource.QR_SCAN,
                            modifier = Modifier.statusBarsPadding()
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaroonDark,
                                contentColor = GoldBright,
                                tonalElevation = 4.dp
                            ) {
                                AppDestination.entries.forEach { dest ->
                                    val selected = destination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { destination = dest },
                                        icon = {
                                            DestinationIcon(
                                                dest = dest,
                                                selected = selected,
                                                activeOrdersCount = activeOrdersCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tr(language, dest.labelEn, dest.labelUr),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaroonDeepest,
                                            selectedTextColor = GoldBright,
                                            indicatorColor = GoldPrimary,
                                            unselectedIconColor = CreamMuted,
                                            unselectedTextColor = CreamMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (menuState is UiState.Loading && menuItems.isEmpty() && destination != AppDestination.QR) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = GoldPrimary)
                                    Text(
                                        text = tr(language, "Loading Shalimar live menu...", "مینو لوڈ ہو رہا ہے..."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CreamMuted,
                                        modifier = Modifier.padding(top = 12.dp)
                                    )
                                }
                            }
                        } else {
                            when (destination) {
                                AppDestination.HOME -> HomeScreen(
                                    profile = profile,
                                    menuItems = menuItems,
                                    activeOrderCount = activeOrdersCount,
                                    language = language,
                                    onViewMenu = { destination = AppDestination.MENU },
                                    onOpenQrMenu = { destination = AppDestination.QR },
                                    onOpenOwnerDashboard = { destination = AppDestination.OWNER },
                                    onOpenWaiterDashboard = { destination = AppDestination.WAITER },
                                    onAddToOrder = viewModel::addToCart,
                                    contentPadding = innerPadding
                                )

                                AppDestination.MENU -> MenuScreen(
                                    menuItems = menuItems,
                                    orders = orders,
                                    language = language,
                                    selectedCategory = selectedCategory,
                                    searchQuery = searchQuery,
                                    activeTableNumber = activeTable,
                                    isQrSession = orderSource == OrderSource.QR_SCAN,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onAddToOrder = viewModel::addToCart,
                                    ratingsByOrderId = feedbackSummary.ratingsByOrderId,
                                    onRateOrder = { order -> ratingOrder = order },
                                    contentPadding = innerPadding
                                )

                                AppDestination.QR -> QrMenuScreen(
                                    language = language,
                                    currentTableNumber = activeTable,
                                    onOpenTableMenu = { tbl ->
                                        viewModel.bindQrTable(tbl)
                                        destination = AppDestination.MENU
                                    },
                                    contentPadding = innerPadding
                                )

                                AppDestination.WAITER -> WaiterDashboardScreen(
                                    orders = orders,
                                    waiters = waiters,
                                    activeWaiterName = activeWaiterName,
                                    newOrderIds = newOrderIds,
                                    soundAlertsEnabled = soundAlertsEnabled,
                                    language = language,
                                    onSelectWaiter = viewModel::setActiveWaiterName,
                                    onToggleSoundAlerts = viewModel::toggleSoundAlerts,
                                    onUpdateStatus = { order, newStatus ->
                                        viewModel.markOrderSeen(order.id)
                                        viewModel.updateOrderStatus(order, newStatus)
                                    },
                                    contentPadding = innerPadding
                                )

                                AppDestination.OWNER -> OwnerDashboardScreen(
                                    profile = profile,
                                    menuItems = menuItems,
                                    orders = orders,
                                    waiters = waiters,
                                    feedbackList = feedbackList,
                                    feedbackSummary = feedbackSummary,
                                    sales = dailySales,
                                    language = language,
                                    ownerUnlocked = ownerUnlocked,
                                    onUnlockWithPin = viewModel::unlockOwnerDashboard,
                                    onLockDashboard = viewModel::lockOwnerDashboard,
                                    onSaveOwnerPin = viewModel::saveOwnerPin,
                                    onSaveMenuItem = viewModel::saveMenuItem,
                                    onToggleSpecial = viewModel::toggleSpecial,
                                    onToggleAvailability = viewModel::toggleAvailability,
                                    onDeleteMenuItem = viewModel::deleteMenuItem,
                                    onUpdateOrderStatus = { order, st ->
                                        viewModel.markOrderSeen(order.id)
                                        viewModel.updateOrderStatus(order, st)
                                    },
                                    onAddWaiter = viewModel::addWaiter,
                                    onToggleWaiterActive = viewModel::toggleWaiterActive,
                                    onDeleteWaiter = viewModel::deleteWaiter,
                                    onDeleteFeedback = viewModel::deleteFeedback,
                                    contentPadding = innerPadding
                                )
                            }
                        }

                        // Real-time floating alert banner for newly arrived table/QR orders
                        LiveOrderAlertBanner(
                            alert = latestOrderAlert,
                            language = language,
                            onViewInWaiter = {
                                destination = AppDestination.WAITER
                                viewModel.dismissLatestOrderAlert()
                            },
                            onDismiss = viewModel::dismissLatestOrderAlert,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(
                                    top = innerPadding.calculateTopPadding() + 8.dp,
                                    start = 12.dp,
                                    end = 12.dp
                                )
                        )

                        if (showCartFloating) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                                    )
                            ) {
                                FloatingCartBar(
                                    cart = cart,
                                    language = language,
                                    tableNumber = activeTable,
                                    onClick = { showCartSheet = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCartSheet && cart.isNotEmpty()) {
            CartCheckoutBottomSheet(
                cart = cart,
                language = language,
                initialTableNumber = activeTable,
                orderSource = orderSource,
                onUpdateQty = viewModel::updateCartQuantity,
                onClearCart = {
                    viewModel.clearCart()
                    showCartSheet = false
                },
                onSubmitOrder = { tableNum, guestName, notes ->
                    viewModel.submitCustomerOrder(
                        tableNumber = tableNum,
                        customerName = guestName,
                        notes = notes,
                        onSuccess = { showCartSheet = false }
                    )
                },
                onDismiss = { showCartSheet = false }
            )
        }

        if (ratingOrder != null) {
            MealFeedbackBottomSheet(
                order = ratingOrder!!,
                language = language,
                onSubmit = { stars, comment, guestName ->
                    viewModel.submitOrderFeedback(
                        order = ratingOrder!!,
                        rating = stars,
                        comment = comment,
                        customerName = guestName,
                        onDone = { ratingOrder = null }
                    )
                },
                onDismiss = { ratingOrder = null }
            )
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: AppDestination,
    selected: Boolean,
    activeOrdersCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == AppDestination.WAITER && activeOrdersCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaroonCrimson, contentColor = GoldBright) {
                    Text("$activeOrdersCount")
                }
            }
        ) {
            Icon(icon, contentDescription = dest.labelEn)
        }
    } else {
        Icon(icon, contentDescription = dest.labelEn)
    }
}
