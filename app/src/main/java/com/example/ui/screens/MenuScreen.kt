package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.FoodCategory
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PortionSize
import com.example.model.RestaurantOrder
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.LuxuryDishCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StarRatingRow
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
import com.example.ui.theme.StatusReadyFg
import com.example.util.formatPkr
import com.example.util.tr

@Composable
fun MenuScreen(
    menuItems: List<MenuItem>,
    orders: List<RestaurantOrder>,
    language: AppLanguage,
    selectedCategory: FoodCategory?,
    searchQuery: String,
    activeTableNumber: String,
    isQrSession: Boolean,
    onSelectCategory: (FoodCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddToOrder: (MenuItem, PortionSize) -> Unit,
    ratingsByOrderId: Map<String, Int> = emptyMap(),
    onRateOrder: ((RestaurantOrder) -> Unit)? = null,
    contentPadding: PaddingValues
) {
    val filteredItems = remember(menuItems, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        menuItems.filter { item ->
            val catMatch = selectedCategory == null || item.parsedCategory() == selectedCategory
            val queryMatch = q.isEmpty() ||
                item.nameEn.lowercase().contains(q) ||
                item.nameUr.lowercase().contains(q) ||
                item.parsedCategory().labelEn.lowercase().contains(q) ||
                item.parsedCategory().labelUr.contains(q) ||
                (item.descriptionEn?.lowercase()?.contains(q) == true)
            catMatch && queryMatch
        }
    }

    val recentOrders = remember(orders) {
        orders.filter { it.parsedStatus() != OrderStatus.CANCELLED }.take(6)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop)
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 580.dp -> 2
            else -> 1
        }
        val rows = remember(filteredItems, columns) { filteredItems.chunked(columns) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // QR active session banner
            if (isQrSession) {
                item {
                    Surface(
                        color = MaroonElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusReadyFg.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = StatusReadyFg)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr(
                                    language,
                                    "QR Menu Active • Ordering for $activeTableNumber",
                                    "کیو آر مینو فعال ہے • $activeTableNumber"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamPure
                            )
                        }
                    }
                }
            }

            // Live customer order tracker + SERVED meal feedback strip
            if (recentOrders.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr(language, "Your Orders & Feedback", "آپ کے آرڈرز اور رائے"),
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentOrders, key = { it.id }) { order ->
                                val st = order.parsedStatus()
                                val submittedRating = ratingsByOrderId[order.id]
                                Surface(
                                    color = MaroonDark,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (st == OrderStatus.SERVED && submittedRating == null) {
                                            GoldBright
                                        } else {
                                            GoldPrimary.copy(alpha = 0.55f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = "${order.orderNumber} • ${order.tableNumber}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CreamPure
                                            )
                                            Text(
                                                text = "${order.itemCount} ${tr(language, "items", "آئٹمز")} • ${formatPkr(order.totalAmount, language)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CreamMuted
                                            )
                                        }
                                        if (st == OrderStatus.SERVED && onRateOrder != null) {
                                            if (submittedRating != null) {
                                                Column(horizontalAlignment = Alignment.End) {
                                                    OrderStatusBadge(st, language)
                                                    Spacer(Modifier.height(4.dp))
                                                    StarRatingRow(rating = submittedRating, starSize = 13.dp)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onRateOrder(order) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = GoldPrimary,
                                                        contentColor = MaroonDeepest
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("rate_order_${order.id}")
                                                ) {
                                                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = tr(language, "Rate Meal", "ریٹ کریں"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        } else {
                                            OrderStatusBadge(st, language)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Header & Search Bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoldSectionHeader(
                        title = tr(language, "Our Royal Menu", "ہمارا شاہی مینو"),
                        subtitle = tr(
                            language,
                            "Every dish displays its exact matching photograph & verified price",
                            "ہر ڈش کی اپنی اصل تصویر اور تصدیق شدہ قیمت"
                        )
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                tr(
                                    language,
                                    "Search Karahi, Handi, Tikka, Biryani, Daal...",
                                    "کڑاہی، ہانڈی، تکہ، بریانی، دال تلاش کریں..."
                                ),
                                color = CreamMuted
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = GoldBright)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = CreamMuted)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldBright,
                            unfocusedBorderColor = GoldSubtle,
                            focusedContainerColor = MaroonDark,
                            unfocusedContainerColor = MaroonDark,
                            focusedTextColor = CreamPure,
                            unfocusedTextColor = CreamPure
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )
                }
            }

            // Category Filter Chips (All + 7 requested categories)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val allSelected = selectedCategory == null
                        FilterChip(
                            selected = allSelected,
                            onClick = { onSelectCategory(null) },
                            label = {
                                Text(
                                    tr(language, "All (${menuItems.size})", "سب (${menuItems.size})"),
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
                                selected = allSelected,
                                borderColor = GoldSubtle,
                                selectedBorderColor = GoldBright
                            ),
                            modifier = Modifier.testTag("category_chip_all")
                        )
                    }
                    items(FoodCategory.entries, key = { it.key }) { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(if (selected) null else category) },
                            label = {
                                Text(
                                    category.label(language),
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
                            modifier = Modifier.testTag("category_chip_${category.key.lowercase()}")
                        )
                    }
                }
            }

            // Empty search result state
            if (rows.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            tint = GoldPrimary.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tr(language, "No matching dishes found", "کوئی ڈش نہیں ملی"),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBright,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                language,
                                "Try another dish name or select All categories.",
                                "کوئی اور نام تلاش کریں یا تمام کیٹیگریز دیکھیں۔"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { dish ->
                            LuxuryDishCard(
                                item = dish,
                                language = language,
                                onAddToOrder = onAddToOrder,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
