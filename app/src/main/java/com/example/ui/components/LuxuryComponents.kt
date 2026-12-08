package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AppLanguage
import com.example.model.CartEntry
import com.example.model.MenuItem
import com.example.model.OrderSource
import com.example.model.OrderStatus
import com.example.model.PortionSize
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPure
import com.example.ui.theme.CreamSoft
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.EspressoMuted
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSubtle
import com.example.ui.theme.MaroonCrimson
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.ShalimarBrushes
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusPreparingBg
import com.example.ui.theme.StatusPreparingFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusServedBg
import com.example.ui.theme.StatusServedFg
import com.example.util.DishImageResolver
import com.example.util.QrCodeGenerator
import com.example.util.formatPkr
import com.example.util.tr

@Composable
fun ShalimarTopBar(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    activeTable: String? = null,
    isQrSession: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaroonDark.copy(alpha = 0.98f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_shalimar_logo_1796722754791),
                    contentDescription = stringResource(R.string.cd_restaurant_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ShalimarBrushes.goldBorder, CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(language, "SHALIMAR HOTEL", "شالیمار ہوٹل"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            brush = ShalimarBrushes.goldGradient
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(
                            language,
                            "Family Restaurant • Chakwal",
                            "فیملی ریسٹورنٹ • چکوال"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!activeTable.isNullOrBlank() && isQrSession) {
                    Surface(
                        color = GoldPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = activeTable,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleLanguage,
                    color = MaroonElevated,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = tr(language, "Switch language", "زبان تبدیل کریں"),
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (language == AppLanguage.EN) "اردو" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamPure
                        )
                    }
                }

                if (onSignOut != null) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = tr(language, "Sign out", "لاگ آؤٹ"),
                            tint = CreamMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ShalimarBrushes.goldGradient)
            )
        }
    }
}

@Composable
fun GoldSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, GoldPrimary))
                    )
            )
            Text(
                text = "  ✦  $title  ✦  ",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(listOf(GoldPrimary, Color.Transparent))
                    )
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CreamMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(99.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 38.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerBadgeChip(
    language: AppLanguage,
    ownerName: String = "Malik Nazir",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.85f)),
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(ShalimarBrushes.goldGradient)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaroonDeepest,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = tr(language, "Owner: $ownerName", "مالک: ملک نذیر"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaroonDeepest
            )
        }
    }
}

@Composable
fun LuxuryDishCard(
    item: MenuItem,
    language: AppLanguage,
    onAddToOrder: (MenuItem, PortionSize) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showDescription: Boolean = !compact
) {
    var selectedPortion by remember(item.id, item.halfPrice) {
        mutableStateOf(PortionSize.FULL)
    }
    val context = LocalContext.current
    val imageModel = remember(item.imageKey, item.customImagePath) {
        DishImageResolver.resolveCoilModel(item.imageKey, item.customImagePath)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamCard,
        border = BorderStroke(1.5.dp, GoldPrimary),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("dish_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (compact) 1.38f else 1.48f)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.dp, GoldDark.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.displayName(language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Special Dish ribbon
                if (item.featuredSpecial) {
                    Surface(
                        color = MaroonDark.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, GoldBright),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = tr(language, "Special", "خاص"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                        }
                    }
                }
                // Unavailable overlay
                if (!item.available) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaroonDeepest.copy(alpha = 0.68f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = StatusCancelledBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StatusCancelledFg)
                        ) {
                            Text(
                                text = tr(language, "Sold Out", "ختم ہو گیا"),
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusCancelledFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start
            ) {
                if (!compact) {
                    Text(
                        text = item.parsedCategory().label(language).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaroonPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = item.displayName(language),
                    style = if (compact) {
                        MaterialTheme.typography.titleLarge.copy(fontSize = 16.spOrDefault())
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = EspressoInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (compact) TextAlign.Center else TextAlign.Start
                )
                val desc = item.displayDescription(language)
                if (showDescription && desc.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = EspressoMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (!item.priceConfirmed) {
                    Surface(
                        color = MaroonPrimary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldDark.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Price pending owner confirmation",
                                "قیمت مالک کی تصدیق کے بعد"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaroonPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                } else if (item.hasHalfPrice()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PortionPill(
                            label = "${formatPkr(item.fullPrice, language)} / ${PortionSize.FULL.label(language)}",
                            selected = selectedPortion == PortionSize.FULL,
                            onClick = { selectedPortion = PortionSize.FULL },
                            modifier = Modifier.weight(1f)
                        )
                        PortionPill(
                            label = "${formatPkr(item.halfPrice ?: 0L, language)} / ${PortionSize.HALF.label(language)}",
                            selected = selectedPortion == PortionSize.HALF,
                            onClick = { selectedPortion = PortionSize.HALF },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Text(
                        text = formatPkr(item.fullPrice, language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EspressoInk,
                        textAlign = if (compact) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { onAddToOrder(item, selectedPortion) },
                    enabled = item.available,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaroonPrimary,
                        contentColor = CreamPure,
                        disabledContainerColor = EspressoMuted.copy(alpha = 0.35f),
                        disabledContentColor = CreamSoft
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("add_to_order_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddShoppingCart,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr(language, "Add to Order", "آرڈر میں شامل کریں"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun Int.spOrDefault() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
private fun PortionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaroonDark else CreamSoft,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) GoldPrimary else GoldDark.copy(alpha = 0.35f)),
        modifier = modifier.heightIn(min = 34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) GoldBright else EspressoInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> StatusPendingBg to StatusPendingFg
        OrderStatus.PREPARING -> StatusPreparingBg to StatusPreparingFg
        OrderStatus.READY -> StatusReadyBg to StatusReadyFg
        OrderStatus.SERVED -> StatusServedBg to StatusServedFg
        OrderStatus.CANCELLED -> StatusCancelledBg to StatusCancelledFg
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Text(
            text = status.label(language),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun QrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    darkColor: Color = MaroonDeepest,
    lightColor: Color = CreamPure
) {
    val matrix = remember(content) { QrCodeGenerator.encode(content) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(lightColor)
            .border(2.dp, GoldPrimary, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = matrix.size
            if (n == 0) return@Canvas
            val cellW = this.size.width / n
            val cellH = this.size.height / n
            for (y in 0 until n) {
                for (x in 0 until n) {
                    if (matrix[y][x]) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(x * cellW, y * cellH),
                            size = Size(cellW + 0.4f, cellH + 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCartBar(
    cart: List<CartEntry>,
    language: AppLanguage,
    tableNumber: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (cart.isEmpty()) return
    val totalCount = cart.sumOf { it.quantity }
    val totalAmount = cart.sumOf { it.lineTotal }
    val hasUnconfirmed = cart.any { !it.menuItem.priceConfirmed }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, GoldBright),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(listOf(MaroonCrimson, MaroonPrimary, MaroonDark))
            )
            .testTag("floating_cart_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = GoldBright,
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaroonDeepest
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(language, "View Order • $tableNumber", "آرڈر دیکھیں • $tableNumber"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CreamPure
                )
                Text(
                    text = if (hasUnconfirmed) {
                        tr(
                            language,
                            "${formatPkr(totalAmount, language)} (+ TBC item)",
                            "${formatPkr(totalAmount, language)} (+ تصدیق طلب)"
                        )
                    } else {
                        formatPkr(totalAmount, language)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright
                )
            }
            Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = null,
                tint = GoldBright
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutBottomSheet(
    cart: List<CartEntry>,
    language: AppLanguage,
    initialTableNumber: String,
    orderSource: OrderSource,
    isGuestMode: Boolean = false,
    onUpdateQty: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onSubmitOrder: (tableNumber: String, customerName: String?, notes: String?) -> Unit,
    onRequestSignIn: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tableNumber by remember(initialTableNumber) { mutableStateOf(initialTableNumber) }
    var customerName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val totalAmount = cart.sumOf { it.lineTotal }
    val hasUnconfirmed = cart.any { !it.menuItem.priceConfirmed }

    val quickTables = listOf("Table 1", "Table 2", "Table 3", "Table 4", "Table 5", "Family Hall", "Takeaway")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaroonDark,
        contentColor = CreamPure
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = tr(language, "Your Table Order", "آپ کا آرڈر"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldBright
                    )
                    if (orderSource == OrderSource.QR_SCAN) {
                        Text(
                            text = tr(language, "QR Table Menu Session", "کیو آر ٹیبل مینو سیشن"),
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusReadyFg
                        )
                    }
                }
                if (cart.isNotEmpty()) {
                    IconButton(onClick = onClearCart) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = tr(language, "Clear order", "آرڈر خالی کریں"),
                            tint = CreamMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = GoldSubtle)
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cart, key = { it.key }) { entry ->
                    Surface(
                        color = MaroonElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GoldSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.menuItem.displayName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamPure
                                )
                                Text(
                                    text = if (entry.menuItem.priceConfirmed) {
                                        "${entry.portion.label(language)} • ${formatPkr(entry.unitPrice, language)}"
                                    } else {
                                        "${entry.portion.label(language)} • ${tr(language, "Price TBC", "قیمت تصدیق طلب")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldBright
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateQty(entry.key, -1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = CreamPure)
                                }
                                Text(
                                    text = "${entry.quantity}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamPure,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { onUpdateQty(entry.key, 1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase", tint = GoldBright)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = tr(language, "Select or Enter Table Number", "ٹیبل نمبر منتخب کریں"),
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTables.take(4).forEach { tbl ->
                    val active = tableNumber.equals(tbl, ignoreCase = true)
                    Surface(
                        onClick = { tableNumber = tbl },
                        color = if (active) GoldPrimary else MaroonElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tbl.replace("Table ", "T-"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) MaroonDeepest else CreamPure,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldBright,
                unfocusedBorderColor = GoldSubtle,
                focusedTextColor = CreamPure,
                unfocusedTextColor = CreamPure,
                focusedLabelColor = GoldBright,
                unfocusedLabelColor = CreamMuted
            )

            OutlinedTextField(
                value = tableNumber,
                onValueChange = { tableNumber = it.take(30) },
                label = { Text(tr(language, "Table Number *", "ٹیبل نمبر *")) },
                leadingIcon = { Icon(Icons.Default.TableRestaurant, contentDescription = null, tint = GoldBright) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_table_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it.take(80) },
                    label = { Text(tr(language, "Guest Name (optional)", "مہمان کا نام")) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text(tr(language, "Spice / Notes", "ہدایات")) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = GoldSubtle)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Total Bill", "کل بل"),
                    style = MaterialTheme.typography.titleMedium,
                    color = CreamSoft
                )
                Text(
                    text = if (hasUnconfirmed) {
                        "${formatPkr(totalAmount, language)} +"
                    } else {
                        formatPkr(totalAmount, language)
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldBright
                )
            }

            Spacer(Modifier.height(14.dp))

            if (isGuestMode && onRequestSignIn != null) {
                Button(
                    onClick = onRequestSignIn,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("guest_checkout_signin_button")
                ) {
                    Text(
                        text = tr(language, "Sign in with Google to Send Order", "آرڈر بھیجنے کے لیے گوگل سائن ان کریں"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = {
                        if (tableNumber.isNotBlank() && cart.isNotEmpty()) {
                            onSubmitOrder(
                                tableNumber.trim(),
                                customerName.trim().ifEmpty { null },
                                notes.trim().ifEmpty { null }
                            )
                        }
                    },
                    enabled = tableNumber.isNotBlank() && cart.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = MaroonDeepest),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_order_button")
                ) {
                    Text(
                        text = tr(language, "Submit Live Order to Kitchen", "کچن کو آرڈر بھیجیں"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun SectionBannerCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaroonElevated,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = GoldBright)
            Spacer(Modifier.height(4.dp))
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = CreamSoft)
            if (action != null) {
                Spacer(Modifier.height(10.dp))
                action()
            }
        }
    }
}
