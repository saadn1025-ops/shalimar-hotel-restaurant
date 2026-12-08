package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppLanguage
import com.example.model.DailySalesSummary
import com.example.model.FeedbackSummary
import com.example.model.FoodCategory
import com.example.model.MenuItem
import com.example.model.OrderFeedback
import com.example.model.OrderSource
import com.example.model.OrderStatus
import com.example.model.RestaurantOrder
import com.example.model.RestaurantProfile
import com.example.model.WaiterAccount
import com.example.model.WaiterShift
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPure
import com.example.ui.theme.CreamSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSubtle
import com.example.ui.theme.MaroonCrimson
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.ShalimarBrushes
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusReadyFg
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.font.FontStyle
import com.example.util.DishImageResolver
import com.example.util.formatPkr
import com.example.util.tr
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OwnerDashboardScreen(
    profile: RestaurantProfile,
    menuItems: List<MenuItem>,
    orders: List<RestaurantOrder>,
    waiters: List<WaiterAccount>,
    feedbackList: List<OrderFeedback>,
    feedbackSummary: FeedbackSummary,
    sales: DailySalesSummary,
    language: AppLanguage,
    ownerUnlocked: Boolean,
    onUnlockWithPin: (String) -> Boolean,
    onLockDashboard: () -> Unit,
    onSaveOwnerPin: (String?) -> Unit,
    onSaveMenuItem: (
        editingId: String?,
        nameEn: String,
        nameUr: String,
        category: FoodCategory,
        descEn: String?,
        descUr: String?,
        fullPrice: Long,
        halfPrice: Long?,
        priceConfirmed: Boolean,
        featuredSpecial: Boolean,
        available: Boolean,
        imageKey: String,
        customImagePath: String?,
        onDone: () -> Unit
    ) -> Unit,
    onToggleSpecial: (MenuItem) -> Unit,
    onToggleAvailability: (MenuItem) -> Unit,
    onDeleteMenuItem: (String) -> Unit,
    onUpdateOrderStatus: (RestaurantOrder, OrderStatus) -> Unit,
    onAddWaiter: (name: String, staffCode: String, phone: String?, shift: WaiterShift, onDone: () -> Unit) -> Unit,
    onToggleWaiterActive: (WaiterAccount) -> Unit,
    onDeleteWaiter: (String) -> Unit,
    onDeleteFeedback: (String) -> Unit,
    contentPadding: PaddingValues
) {
    if (!ownerUnlocked && !profile.ownerPin.isNullOrBlank()) {
        OwnerPinGate(
            language = language,
            ownerName = profile.ownerName,
            onUnlock = onUnlockWithPin,
            contentPadding = contentPadding
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingDish by remember { mutableStateOf<MenuItem?>(null) }
    var showCreateDishDialog by remember { mutableStateOf(false) }
    var deletingDish by remember { mutableStateOf<MenuItem?>(null) }
    var showAddWaiterDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val unconfirmedDishes = remember(menuItems) { menuItems.filter { !it.priceConfirmed } }

    val tabTitles = listOf(
        tr(language, "Sales", "سیلز"),
        tr(language, "Menu", "مینو"),
        tr(language, "Orders", "آرڈرز"),
        tr(language, "Waiters", "ویٹرز"),
        tr(language, "Reviews", "آراء")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Owner Header Banner
        Surface(
            color = MaroonDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = GoldPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaroonDeepest)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(language, "Owner Dashboard", "اونر ڈیش بورڈ"),
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldBright
                    )
                    Text(
                        text = tr(language, "${profile.ownerName} • Real-time sync", "ملک نذیر • لائیو سنک"),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamMuted
                    )
                }
                IconButton(
                    onClick = { showPinDialog = true },
                    modifier = Modifier.testTag("owner_pin_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = tr(language, "Dashboard PIN lock", "پن لاک"),
                        tint = if (profile.ownerPin.isNullOrBlank()) CreamMuted else GoldBright
                    )
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaroonDark,
            contentColor = GoldBright,
            indicator = { positions ->
                if (selectedTab < positions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = GoldBright
                    )
                }
            },
            divider = { HorizontalDivider(color = GoldSubtle) }
        ) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == idx) GoldBright else CreamMuted,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("owner_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> OwnerSalesTab(
                sales = sales,
                feedbackSummary = feedbackSummary,
                unconfirmedDishes = unconfirmedDishes,
                hasPin = !profile.ownerPin.isNullOrBlank(),
                language = language,
                onEditDish = { editingDish = it; selectedTab = 1 },
                onOpenReviews = { selectedTab = 4 },
                onLockNow = onLockDashboard,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            1 -> OwnerMenuTab(
                menuItems = menuItems,
                language = language,
                onAddDish = { showCreateDishDialog = true },
                onEditDish = { editingDish = it },
                onToggleSpecial = onToggleSpecial,
                onToggleAvailability = onToggleAvailability,
                onRequestDelete = { deletingDish = it },
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            2 -> OwnerOrdersTab(
                orders = orders,
                language = language,
                onUpdateStatus = onUpdateOrderStatus,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            3 -> OwnerWaitersTab(
                waiters = waiters,
                language = language,
                onAddWaiter = { showAddWaiterDialog = true },
                onToggleActive = onToggleWaiterActive,
                onDeleteWaiter = onDeleteWaiter,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            4 -> OwnerReviewsTab(
                feedbackList = feedbackList,
                summary = feedbackSummary,
                language = language,
                onDeleteFeedback = onDeleteFeedback,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
        }
    }

    if (showCreateDishDialog || editingDish != null) {
        DishEditorDialog(
            initial = editingDish,
            language = language,
            onDismiss = {
                showCreateDishDialog = false
                editingDish = null
            },
            onSave = { nameEn, nameUr, category, descEn, descUr, fullPrice, halfPrice, confirmed, special, available, imageKey, customPath ->
                onSaveMenuItem(
                    editingDish?.id,
                    nameEn, nameUr, category, descEn, descUr,
                    fullPrice, halfPrice, confirmed, special, available, imageKey, customPath
                ) {
                    showCreateDishDialog = false
                    editingDish = null
                }
            }
        )
    }

    if (deletingDish != null) {
        AlertDialog(
            onDismissRequest = { deletingDish = null },
            containerColor = MaroonDark,
            titleContentColor = GoldBright,
            textContentColor = CreamSoft,
            title = { Text(tr(language, "Delete Dish?", "ڈش حذف کریں؟")) },
            text = {
                Text(
                    tr(
                        language,
                        "Remove \"${deletingDish!!.nameEn}\" from the live customer menu?",
                        "کیا آپ \"${deletingDish!!.displayName(AppLanguage.UR)}\" کو مینو سے ہٹانا چاہتے ہیں؟"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMenuItem(deletingDish!!.id)
                        deletingDish = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaroonCrimson, contentColor = CreamPure)
                ) {
                    Text(tr(language, "Delete", "حذف کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDish = null }) {
                    Text(tr(language, "Cancel", "منسوخ"), color = CreamMuted)
                }
            }
        )
    }

    if (showAddWaiterDialog) {
        AddWaiterDialog(
            language = language,
            onDismiss = { showAddWaiterDialog = false },
            onSave = { name, code, phone, shift ->
                onAddWaiter(name, code, phone, shift) {
                    showAddWaiterDialog = false
                }
            }
        )
    }

    if (showPinDialog) {
        OwnerPinSettingsDialog(
            currentPin = profile.ownerPin,
            language = language,
            onDismiss = { showPinDialog = false },
            onSave = { newPin ->
                onSaveOwnerPin(newPin)
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun OwnerSalesTab(
    sales: DailySalesSummary,
    feedbackSummary: FeedbackSummary,
    unconfirmedDishes: List<MenuItem>,
    hasPin: Boolean,
    language: AppLanguage,
    onEditDish: (MenuItem) -> Unit,
    onOpenReviews: () -> Unit,
    onLockNow: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (unconfirmedDishes.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StatusPendingBg,
                    border = BorderStroke(1.dp, StatusPendingFg.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusPendingFg, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    language,
                                    "${unconfirmedDishes.size} dish prices need owner confirmation",
                                    "${unconfirmedDishes.size} ڈشز کی قیمتوں کی تصدیق باقی ہے"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusPendingFg
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                language,
                                "Only 1 reference menu image was uploaded. Tap a dish below to enter its exact PKR rate:",
                                "اصل قیمت درج کرنے کے لیے نیچے ڈش پر ٹیپ کریں:"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamSoft
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(unconfirmedDishes, key = { it.id }) { dish ->
                                OutlinedButton(
                                    onClick = { onEditDish(dish) },
                                    border = BorderStroke(1.dp, StatusPendingFg),
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(dish.displayName(language), color = StatusPendingFg, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = tr(language, "Total Revenue", "کل آمدنی"),
                    value = formatPkr(sales.totalRevenuePkr, language),
                    accent = GoldBright,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = tr(language, "Total Orders", "کل آرڈرز"),
                    value = "${sales.totalOrders}",
                    accent = CreamPure,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = tr(language, "Active Kitchen", "جاری آرڈرز"),
                    value = "${sales.activeOrders}",
                    accent = StatusPendingFg,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = tr(language, "Served", "مکمل"),
                    value = "${sales.servedOrders}",
                    accent = StatusReadyFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = tr(language, "Avg. Ticket", "اوسط بل"),
                    value = formatPkr(sales.averageTicketPkr, language),
                    accent = GoldPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = tr(language, "QR Orders", "کیو آر آرڈرز"),
                    value = "${sales.qrOrdersCount}",
                    accent = StatusReadyFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Guest satisfaction quick summary card linking to Reviews tab
        item {
            Surface(
                onClick = onOpenReviews,
                shape = RoundedCornerShape(16.dp),
                color = MaroonElevated,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = tr(language, "Guest Satisfaction", "مہمانوں کا اطمینان"),
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (feedbackSummary.totalReviews > 0) {
                                    String.format(java.util.Locale.US, "%.1f ★", feedbackSummary.averageRating)
                                } else {
                                    "— ★"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "(${feedbackSummary.totalReviews} ${tr(language, "reviews", "تبصرے")})",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamSoft
                            )
                        }
                    }
                    Text(
                        text = tr(language, "View All →", "سب دیکھیں ←"),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright
                    )
                }
            }
        }

        // Category revenue bar breakdown
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaroonDark,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(language, "Sales by Category", "کیٹیگری کے مطابق سیلز"),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                    if (sales.categoryRevenue.isEmpty()) {
                        Text(
                            text = tr(
                                language,
                                "Submit a customer order from Menu or QR screen to see live category sales.",
                                "لائیو سیلز رپورٹ دیکھنے کے لیے مینو یا کیو آر سے آرڈر درج کریں۔"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted
                        )
                    } else {
                        val maxRev = sales.categoryRevenue.maxOf { it.second }.coerceAtLeast(1L)
                        sales.categoryRevenue.forEach { (cat, rev) ->
                            val ratio = (rev.toFloat() / maxRev.toFloat()).coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.label(language), style = MaterialTheme.typography.bodySmall, color = CreamPure)
                                    Text(formatPkr(rev, language), style = MaterialTheme.typography.labelMedium, color = GoldBright)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(MaroonElevated)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(ShalimarBrushes.goldGradient)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasPin) {
            item {
                OutlinedButton(
                    onClick = onLockNow,
                    border = BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(language, "Lock Owner Dashboard", "اونر ڈیش بورڈ لاک کریں"), color = GoldBright)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaroonDark,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = CreamMuted)
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OwnerMenuTab(
    menuItems: List<MenuItem>,
    language: AppLanguage,
    onAddDish: () -> Unit,
    onEditDish: (MenuItem) -> Unit,
    onToggleSpecial: (MenuItem) -> Unit,
    onToggleAvailability: (MenuItem) -> Unit,
    onRequestDelete: (MenuItem) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAddDish,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("owner_add_dish_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(language, "Add New Food Item", "نئی ڈش شامل کریں"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        items(menuItems, key = { it.id }) { item ->
            val model = remember(item.imageKey, item.customImagePath) {
                DishImageResolver.resolveCoilModel(item.imageKey, item.customImagePath)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaroonDark,
                border = BorderStroke(
                    1.dp,
                    if (!item.priceConfirmed) StatusPendingFg.copy(alpha = 0.7f) else GoldPrimary.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                            contentDescription = item.displayName(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, GoldPrimary, RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName(language),
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamPure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.parsedCategory().label(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamMuted
                            )
                            Spacer(Modifier.height(3.dp))
                            if (!item.priceConfirmed) {
                                Text(
                                    text = tr(language, "⚠ Confirm exact price", "⚠ قیمت کی تصدیق کریں"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusPendingFg
                                )
                            } else {
                                val halfStr = if (item.hasHalfPrice()) {
                                    "  •  ${formatPkr(item.halfPrice ?: 0L, language)}/Half"
                                } else ""
                                Text(
                                    text = "${formatPkr(item.fullPrice, language)}/Full$halfStr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright
                                )
                            }
                        }
                        IconButton(onClick = { onToggleSpecial(item) }) {
                            Icon(
                                imageVector = if (item.featuredSpecial) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = tr(language, "Toggle Today's Special", "آج کی خاص ڈش"),
                                tint = if (item.featuredSpecial) GoldBright else CreamMuted
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = GoldSubtle.copy(alpha = 0.25f))
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = item.available,
                                onCheckedChange = { onToggleAvailability(item) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaroonDeepest,
                                    checkedTrackColor = GoldPrimary
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (item.available) tr(language, "Available", "دستیاب") else tr(language, "Sold Out", "ختم"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.available) StatusReadyFg else StatusCancelledFg
                            )
                        }

                        Row {
                            TextButton(
                                onClick = { onEditDish(item) },
                                modifier = Modifier.testTag("owner_edit_dish_${item.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(language, "Edit", "ترمیم"), color = GoldBright)
                            }
                            IconButton(
                                onClick = { onRequestDelete(item) },
                                modifier = Modifier.testTag("owner_delete_dish_${item.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusCancelledFg, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerOrdersTab(
    orders: List<RestaurantOrder>,
    language: AppLanguage,
    onUpdateStatus: (RestaurantOrder, OrderStatus) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    if (orders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr(language, "No customer orders yet.", "ابھی تک کوئی آرڈر نہیں آیا۔"),
                style = MaterialTheme.typography.titleMedium,
                color = CreamMuted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(orders, key = { it.id }) { order ->
            val st = order.parsedStatus()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaroonDark,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${order.tableNumber} • ${order.orderNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright
                            )
                            if (order.parsedSource() == OrderSource.QR_SCAN) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Default.QrCode2, contentDescription = "QR", tint = StatusReadyFg, modifier = Modifier.size(16.dp))
                            }
                        }
                        OrderStatusBadge(st, language)
                    }
                    order.parsedItems().forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${line.quantity}× ${line.displayName(language)} (${line.parsedPortion().label(language)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamPure
                            )
                            Text(
                                text = formatPkr(line.lineTotal(), language),
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted
                            )
                        }
                    }
                    HorizontalDivider(color = GoldSubtle.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatPkr(order.totalAmount, language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright
                        )
                        if (!st.terminal) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val next = when (st) {
                                    OrderStatus.PENDING -> OrderStatus.PREPARING
                                    OrderStatus.PREPARING -> OrderStatus.READY
                                    OrderStatus.READY -> OrderStatus.SERVED
                                    else -> null
                                }
                                if (next != null) {
                                    Button(
                                        onClick = { onUpdateStatus(order, next) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Text(next.label(language), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (st != OrderStatus.READY) {
                                    TextButton(onClick = { onUpdateStatus(order, OrderStatus.CANCELLED) }) {
                                        Text(tr(language, "Cancel", "منسوخ"), color = StatusCancelledFg, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerWaitersTab(
    waiters: List<WaiterAccount>,
    language: AppLanguage,
    onAddWaiter: () -> Unit,
    onToggleActive: (WaiterAccount) -> Unit,
    onDeleteWaiter: (String) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAddWaiter,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("owner_add_waiter_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(language, "Add Waiter Account", "نیا ویٹر شامل کریں"), style = MaterialTheme.typography.labelLarge)
            }
        }

        if (waiters.isEmpty()) {
            item {
                Text(
                    text = tr(
                        language,
                        "No waiter accounts added yet. Add waiters to assign and track table orders.",
                        "ابھی کوئی ویٹر شامل نہیں کیا گیا۔"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                )
            }
        } else {
            items(waiters, key = { it.id }) { waiter ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaroonDark,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(waiter.name, style = MaterialTheme.typography.titleMedium, color = CreamPure)
                            Text(
                                text = "${waiter.staffCode} • ${waiter.parsedShift().label(language)}" +
                                    (waiter.phone?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright
                            )
                        }
                        Switch(
                            checked = waiter.active,
                            onCheckedChange = { onToggleActive(waiter) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaroonDeepest,
                                checkedTrackColor = GoldPrimary
                            )
                        )
                        IconButton(onClick = { onDeleteWaiter(waiter.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove waiter", tint = StatusCancelledFg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DishEditorDialog(
    initial: MenuItem?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (
        nameEn: String,
        nameUr: String,
        category: FoodCategory,
        descEn: String?,
        descUr: String?,
        fullPrice: Long,
        halfPrice: Long?,
        priceConfirmed: Boolean,
        featuredSpecial: Boolean,
        available: Boolean,
        imageKey: String,
        customImagePath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var nameEn by remember { mutableStateOf(initial?.nameEn.orEmpty()) }
    var nameUr by remember { mutableStateOf(initial?.nameUr.orEmpty()) }
    var category by remember { mutableStateOf(initial?.parsedCategory() ?: FoodCategory.CHICKEN_KARAHI) }
    var descEn by remember { mutableStateOf(initial?.descriptionEn.orEmpty()) }
    var descUr by remember { mutableStateOf(initial?.descriptionUr.orEmpty()) }
    var fullPriceText by remember { mutableStateOf(initial?.fullPrice?.takeIf { it > 0L }?.toString().orEmpty()) }
    var halfPriceText by remember { mutableStateOf(initial?.halfPrice?.takeIf { it > 0L }?.toString().orEmpty()) }
    var priceConfirmed by remember { mutableStateOf(initial?.priceConfirmed ?: true) }
    var featuredSpecial by remember { mutableStateOf(initial?.featuredSpecial ?: false) }
    var available by remember { mutableStateOf(initial?.available ?: true) }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "chicken_karahi") }
    var customImagePath by remember { mutableStateOf(initial?.customImagePath) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = DishImageResolver.persistPickedPhoto(context, uri)
            if (saved != null) customImagePath = saved
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = GoldSubtle,
        focusedTextColor = CreamPure,
        unfocusedTextColor = CreamPure,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = CreamMuted
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaroonDark,
        titleContentColor = GoldBright,
        title = {
            Text(
                text = if (initial == null) {
                    tr(language, "Add New Dish", "نئی ڈش شامل کریں")
                } else {
                    tr(language, "Edit Dish", "ڈش میں ترمیم")
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it.take(100) },
                    label = { Text(tr(language, "Dish Name (English) *", "نام (انگریزی) *")) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameUr,
                    onValueChange = { nameUr = it.take(120) },
                    label = { Text(tr(language, "Dish Name (Urdu)", "نام (اردو)")) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(tr(language, "Category", "کیٹیگری"), style = MaterialTheme.typography.labelMedium, color = GoldBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label(language), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = MaroonDeepest,
                                containerColor = MaroonElevated,
                                labelColor = CreamSoft
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fullPriceText,
                        onValueChange = { txt ->
                            fullPriceText = txt.filter { it.isDigit() }.take(6)
                            if (fullPriceText.isNotEmpty()) priceConfirmed = true
                        },
                        label = { Text(tr(language, "Full Price (PKR)", "فل قیمت")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = halfPriceText,
                        onValueChange = { halfPriceText = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(tr(language, "Half Price (opt)", "ہاف قیمت")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = descEn,
                    onValueChange = { descEn = it.take(250) },
                    label = { Text(tr(language, "Description (English)", "تفصیل (انگریزی)")) },
                    maxLines = 2,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Food Photograph Picker (Upload or Select matching bundled photo)
                Text(tr(language, "Dish Photograph", "ڈش کی تصویر"), style = MaterialTheme.typography.labelMedium, color = GoldBright)
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (customImagePath != null) {
                            tr(language, "Custom Photo Selected (Change)", "اپ لوڈ تصویر تبدیل کریں")
                        } else {
                            tr(language, "Upload Food Photo from Gallery", "گیلری سے تصویر اپ لوڈ کریں")
                        },
                        color = GoldBright,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DishImageResolver.presets, key = { it.key }) { preset ->
                        val active = customImagePath == null && imageKey == preset.key
                        Image(
                            painter = painterResource(id = preset.resId),
                            contentDescription = preset.labelEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) GoldBright else GoldSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    imageKey = preset.key
                                    customImagePath = null
                                }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr(language, "Today's Special", "آج کی خاص ڈش"), color = CreamPure, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = featuredSpecial, onCheckedChange = { featuredSpecial = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr(language, "Price Confirmed", "قیمت تصدیق شدہ"), color = CreamPure, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = priceConfirmed, onCheckedChange = { priceConfirmed = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr(language, "Available to Order", "دستیاب ہے"), color = CreamPure, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = available, onCheckedChange = { available = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val full = fullPriceText.toLongOrNull() ?: 0L
                    val half = halfPriceText.toLongOrNull()?.takeIf { it > 0L }
                    if (nameEn.isNotBlank()) {
                        onSave(
                            nameEn.trim(),
                            nameUr.trim().ifEmpty { nameEn.trim() },
                            category,
                            descEn.trim().ifEmpty { null },
                            descUr.trim().ifEmpty { null },
                            full,
                            half,
                            priceConfirmed && full > 0L,
                            featuredSpecial,
                            available,
                            imageKey,
                            customImagePath
                        )
                    }
                },
                enabled = nameEn.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) {
                Text(tr(language, "Save Live", "محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "Cancel", "منسوخ"), color = CreamMuted)
            }
        }
    )
}

@Composable
private fun AddWaiterDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (name: String, staffCode: String, phone: String?, shift: WaiterShift) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("W-01") }
    var phone by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf(WaiterShift.FULL_DAY) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = GoldSubtle,
        focusedTextColor = CreamPure,
        unfocusedTextColor = CreamPure,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = CreamMuted
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaroonDark,
        titleContentColor = GoldBright,
        title = { Text(tr(language, "Add Waiter Account", "نیا ویٹر اکاؤنٹ")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(tr(language, "Waiter Full Name *", "ویٹر کا نام *")) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(20) },
                    label = { Text(tr(language, "Staff ID / Code *", "اسٹاف کوڈ *")) },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(25) },
                    label = { Text(tr(language, "Phone (optional)", "فون نمبر")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WaiterShift.entries.forEach { s ->
                        FilterChip(
                            selected = shift == s,
                            onClick = { shift = s },
                            label = { Text(s.label(language), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = MaroonDeepest,
                                containerColor = MaroonElevated,
                                labelColor = CreamSoft
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && code.trim().length >= 2) {
                        onSave(name.trim(), code.trim(), phone.trim().ifEmpty { null }, shift)
                    }
                },
                enabled = name.isNotBlank() && code.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) {
                Text(tr(language, "Add Waiter", "شامل کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "Cancel", "منسوخ"), color = CreamMuted)
            }
        }
    )
}

@Composable
private fun OwnerPinGate(
    language: AppLanguage,
    ownerName: String,
    onUnlock: (String) -> Boolean,
    contentPadding: PaddingValues
) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop)
            .padding(contentPadding)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaroonDark,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(40.dp))
                Text(
                    text = tr(language, "Owner Dashboard Locked", "اونر ڈیش بورڈ لاک ہے"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldBright
                )
                Text(
                    text = tr(language, "Enter PIN set by $ownerName", "ملک نذیر کا پن درج کریں"),
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamMuted
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8); wrong = false },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = wrong
                )
                if (wrong) {
                    Text(tr(language, "Incorrect PIN", "غلط پن"), color = StatusCancelledFg, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { wrong = !onUnlock(pin) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(language, "Unlock", "ان لاک کریں"))
                }
            }
        }
    }
}

@Composable
private fun OwnerPinSettingsDialog(
    currentPin: String?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var pin by remember { mutableStateOf(currentPin.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaroonDark,
        titleContentColor = GoldBright,
        title = { Text(tr(language, "Owner Quick-Lock PIN", "اونر ڈیش بورڈ پن")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr(
                        language,
                        "Optional 4–6 digit PIN to lock the Owner Dashboard when handing this device to waiters or customers.",
                        "جب موبائل ویٹر یا مہمان کے پاس ہو تو اونر ڈیش بورڈ کو محفوظ رکھنے کے لیے 4 سے 6 ہندسوں کا پن لگائیں۔"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamSoft
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(tr(language, "PIN (leave blank to disable)", "پن (خالی چھوڑ کر ختم کریں)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pin.ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest)
            ) {
                Text(tr(language, "Save PIN", "محفوظ کریں"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "Cancel", "منسوخ"), color = CreamMuted)
            }
        }
    )
}

@Composable
private fun OwnerReviewsTab(
    feedbackList: List<OrderFeedback>,
    summary: FeedbackSummary,
    language: AppLanguage,
    onDeleteFeedback: (String) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    }
    var deletingFeedback by remember { mutableStateOf<OrderFeedback?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_reviews_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "reviews_summary_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaroonDark,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_reviews_summary_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(104.dp)
                    ) {
                        Text(
                            text = if (summary.totalReviews > 0) {
                                String.format(Locale.US, "%.1f", summary.averageRating)
                            } else {
                                "0.0"
                            },
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright
                        )
                        Spacer(Modifier.height(4.dp))
                        StarRatingRow(
                            rating = summary.averageRating.roundToInt().coerceIn(0, 5),
                            starSize = 15.dp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                language,
                                "${summary.totalReviews} review${if (summary.totalReviews == 1) "" else "s"}",
                                "${summary.totalReviews} آراء"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (star in 5 downTo 1) {
                            val count = summary.starCounts[star] ?: 0
                            val fraction = if (summary.totalReviews > 0) {
                                count.toFloat() / summary.totalReviews.toFloat()
                            } else {
                                0f
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "$star★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    modifier = Modifier.width(24.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = GoldBright,
                                    trackColor = MaroonElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (feedbackList.isEmpty()) {
            item(key = "reviews_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaroonDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, GoldSubtle.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = tr(language, "No guest reviews yet", "ابھی تک کوئی رائے موصول نہیں ہوئی"),
                            style = MaterialTheme.typography.titleMedium,
                            color = CreamPure,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = tr(
                                language,
                                "Once an order is marked Served, customers can submit a 1–5 star rating and optional comment from the menu screen.",
                                "آرڈر سرو ہونے کے بعد مہمان مینو اسکرین سے 1 تا 5 اسٹار ریٹنگ اور تبصرہ بھیج سکتے ہیں۔"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(feedbackList, key = { it.id }) { fb ->
                val guestName = fb.customerName?.takeIf { it.isNotBlank() }
                    ?: tr(language, "Valued Guest", "معزز مہمان")
                val timestampText = fb.createdAt?.toDate()?.let { dateFormatter.format(it) }.orEmpty()

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaroonDark,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_review_card_${fb.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = guestName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CreamPure,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(fb.tableNumber)
                                        append(" • ")
                                        append(fb.orderNumber)
                                        if (timestampText.isNotBlank()) {
                                            append(" • ")
                                            append(timestampText)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CreamMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { deletingFeedback = fb },
                                modifier = Modifier.testTag("owner_delete_review_${fb.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = tr(language, "Delete review", "رائے حذف کریں"),
                                    tint = StatusCancelledFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StarRatingRow(
                                rating = fb.rating.toInt().coerceIn(1, 5),
                                starSize = 18.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${fb.rating}/5",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                        }

                        if (!fb.itemsSummary.isNullOrBlank()) {
                            Text(
                                text = fb.itemsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!fb.comment.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaroonElevated.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "“${fb.comment}”",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = CreamSoft,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deletingFeedback?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingFeedback = null },
            containerColor = MaroonDark,
            titleContentColor = GoldBright,
            title = { Text(tr(language, "Delete Review?", "رائے حذف کریں؟")) },
            text = {
                Text(
                    text = tr(
                        language,
                        "Remove the ${target.rating}-star review for ${target.orderNumber} (${target.tableNumber})?",
                        "${target.orderNumber} (${target.tableNumber}) کی ${target.rating} اسٹار رائے حذف کریں؟"
                    ),
                    color = CreamSoft
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFeedback(target.id)
                        deletingFeedback = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCancelledFg, contentColor = CreamPure)
                ) {
                    Text(tr(language, "Delete", "حذف کریں"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingFeedback = null }) {
                    Text(tr(language, "Cancel", "منسوخ"), color = CreamMuted)
                }
            }
        )
    }
}

