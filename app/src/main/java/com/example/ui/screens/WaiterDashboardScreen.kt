package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.OrderSource
import com.example.model.OrderStatus
import com.example.model.RestaurantOrder
import com.example.model.WaiterAccount
import com.example.ui.components.LiveSyncPulseBadge
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPure
import com.example.ui.theme.CreamSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSubtle
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.ShalimarBrushes
import com.example.ui.theme.StatusPreparingFg
import com.example.ui.theme.StatusReadyFg
import com.example.util.formatPkr
import com.example.util.tr
import java.text.SimpleDateFormat
import java.util.Locale

private enum class WaiterFilter(val labelEn: String, val labelUr: String) {
    ACTIVE("Active", "جاری"),
    PENDING("Pending", "نئے"),
    PREPARING("Preparing", "تیاری میں"),
    READY("Ready", "تیار"),
    SERVED("Served", "پیش شدہ")
}

@Composable
fun WaiterDashboardScreen(
    orders: List<RestaurantOrder>,
    waiters: List<WaiterAccount>,
    activeWaiterName: String,
    newOrderIds: Set<String>,
    soundAlertsEnabled: Boolean,
    language: AppLanguage,
    onSelectWaiter: (String) -> Unit,
    onToggleSoundAlerts: () -> Unit,
    onUpdateStatus: (RestaurantOrder, OrderStatus) -> Unit,
    contentPadding: PaddingValues
) {
    var filter by remember { mutableStateOf(WaiterFilter.ACTIVE) }
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val filteredOrders = remember(orders, filter) {
        when (filter) {
            WaiterFilter.ACTIVE -> orders.filter { !it.parsedStatus().terminal }
            WaiterFilter.PENDING -> orders.filter { it.parsedStatus() == OrderStatus.PENDING }
            WaiterFilter.PREPARING -> orders.filter { it.parsedStatus() == OrderStatus.PREPARING }
            WaiterFilter.READY -> orders.filter { it.parsedStatus() == OrderStatus.READY }
            WaiterFilter.SERVED -> orders.filter { it.parsedStatus() == OrderStatus.SERVED }
        }
    }

    val activeWaiters = remember(waiters) { waiters.filter { it.active } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Waiter Header
        Surface(color = MaroonDark, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = GoldPrimary.copy(alpha = 0.2f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, GoldPrimary),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.RoomService, contentDescription = null, tint = GoldBright)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Waiter Dashboard", "ویٹر ڈیش بورڈ"),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBright
                        )
                        Text(
                            text = if (activeWaiterName.isNotBlank()) {
                                tr(language, "On duty: $activeWaiterName", "ڈیوٹی پر: $activeWaiterName")
                            } else {
                                tr(language, "Auto-updating live stream", "خودکار لائیو اپڈیٹ")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted
                        )
                    }
                    LiveSyncPulseBadge(language = language)
                    IconButton(
                        onClick = onToggleSoundAlerts,
                        modifier = Modifier.testTag("waiter_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundAlertsEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = tr(language, "Toggle alert sound", "آواز آن/آف"),
                            tint = if (soundAlertsEnabled) GoldBright else CreamMuted
                        )
                    }
                }

                if (activeWaiters.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = activeWaiterName.isBlank(),
                                onClick = { onSelectWaiter("") },
                                label = { Text(tr(language, "All Staff", "تمام اسٹاف"), style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary,
                                    selectedLabelColor = MaroonDeepest,
                                    containerColor = MaroonElevated,
                                    labelColor = CreamSoft
                                )
                            )
                        }
                        items(activeWaiters, key = { it.id }) { w ->
                            FilterChip(
                                selected = activeWaiterName == w.name,
                                onClick = { onSelectWaiter(w.name) },
                                label = { Text("${w.name} (${w.staffCode})", style = MaterialTheme.typography.labelSmall) },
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
            }
        }
        HorizontalDivider(color = GoldSubtle)

        // Status filter strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WaiterFilter.entries) { f ->
                val count = when (f) {
                    WaiterFilter.ACTIVE -> orders.count { !it.parsedStatus().terminal }
                    WaiterFilter.PENDING -> orders.count { it.parsedStatus() == OrderStatus.PENDING }
                    WaiterFilter.PREPARING -> orders.count { it.parsedStatus() == OrderStatus.PREPARING }
                    WaiterFilter.READY -> orders.count { it.parsedStatus() == OrderStatus.READY }
                    WaiterFilter.SERVED -> orders.count { it.parsedStatus() == OrderStatus.SERVED }
                }
                val selected = filter == f
                FilterChip(
                    selected = selected,
                    onClick = { filter = f },
                    label = {
                        Text(
                            text = "${if (language == AppLanguage.UR) f.labelUr else f.labelEn} ($count)",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary,
                        selectedLabelColor = MaroonDeepest,
                        containerColor = MaroonDark,
                        labelColor = CreamSoft
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = GoldSubtle,
                        selectedBorderColor = GoldBright
                    ),
                    modifier = Modifier.testTag("waiter_filter_${f.name.lowercase()}")
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.RoomService,
                        contentDescription = null,
                        tint = GoldPrimary.copy(alpha = 0.55f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(language, "No orders in this queue", "اس لسٹ میں کوئی آرڈر نہیں"),
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldBright,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            language,
                            "New table and QR orders appear here instantly in real time.",
                            "نئے ٹیبل اور کیو آر آرڈرز فوری طور پر یہاں ظاہر ہوں گے۔"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    val status = order.parsedStatus()
                    val timeStr = order.createdAt?.toDate()?.let { timeFormatter.format(it) }.orEmpty()

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaroonDark,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = when (status) {
                                OrderStatus.READY -> StatusReadyFg
                                OrderStatus.PREPARING -> StatusPreparingFg
                                else -> GoldPrimary
                            }
                        ),
                        modifier = Modifier.testTag("waiter_order_card_${order.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = GoldPrimary,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.TableRestaurant, contentDescription = null, tint = MaroonDeepest, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = order.tableNumber,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaroonDeepest
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, color = CreamPure)
                                            if (order.parsedSource() == OrderSource.QR_SCAN) {
                                                Spacer(Modifier.width(5.dp))
                                                Icon(Icons.Default.QrCode2, contentDescription = "QR", tint = StatusReadyFg, modifier = Modifier.size(15.dp))
                                            }
                                            if (order.id in newOrderIds) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = GoldBright,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = tr(language, "NEW", "نیا"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaroonDeepest,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (timeStr.isNotEmpty()) {
                                            Text(timeStr, style = MaterialTheme.typography.labelSmall, color = CreamMuted)
                                        }
                                    }
                                }
                                OrderStatusBadge(status, language)
                            }

                            if (!order.customerName.isNullOrBlank() || !order.notes.isNullOrBlank()) {
                                Surface(
                                    color = MaroonElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        if (!order.customerName.isNullOrBlank()) {
                                            Text(
                                                text = "${tr(language, "Guest", "مہمان")}: ${order.customerName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldBright
                                            )
                                        }
                                        if (!order.notes.isNullOrBlank()) {
                                            Text(
                                                text = "${tr(language, "Note", "ہدایت")}: ${order.notes}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CreamPure
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = GoldSubtle.copy(alpha = 0.35f))

                            // Ordered food items & quantities
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                order.parsedItems().forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Surface(
                                                color = MaroonElevated,
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, GoldSubtle)
                                            ) {
                                                Text(
                                                    text = "${line.quantity}×",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = GoldBright,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = line.displayName(language),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = CreamPure
                                            )
                                        }
                                        Text(
                                            text = line.parsedPortion().label(language),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CreamMuted
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = GoldSubtle.copy(alpha = 0.35f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = formatPkr(order.totalAmount, language),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = GoldBright
                                    )
                                    if (!order.assignedWaiterName.isNullOrBlank()) {
                                        Text(
                                            text = "${tr(language, "Waiter", "ویٹر")}: ${order.assignedWaiterName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CreamMuted
                                        )
                                    }
                                }

                                // Bold one-tap status action buttons
                                when (status) {
                                    OrderStatus.PENDING -> {
                                        Button(
                                            onClick = { onUpdateStatus(order, OrderStatus.PREPARING) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = StatusPreparingFg,
                                                contentColor = MaroonDeepest
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("waiter_mark_preparing_${order.id}")
                                        ) {
                                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr(language, "Mark Preparing", "تیاری شروع"), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    OrderStatus.PREPARING -> {
                                        Button(
                                            onClick = { onUpdateStatus(order, OrderStatus.READY) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = StatusReadyFg,
                                                contentColor = MaroonDeepest
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("waiter_mark_ready_${order.id}")
                                        ) {
                                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr(language, "Mark Ready", "تیار ہے"), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    OrderStatus.READY -> {
                                        Button(
                                            onClick = { onUpdateStatus(order, OrderStatus.SERVED) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = GoldPrimary,
                                                contentColor = MaroonDeepest
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("waiter_mark_served_${order.id}")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr(language, "Mark Served", "پیش کر دیا"), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
