package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AppLanguage
import com.example.model.MenuItem
import com.example.model.PortionSize
import com.example.model.RestaurantProfile
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.LuxuryDishCard
import com.example.ui.components.OwnerBadgeChip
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
import com.example.util.tr

@Composable
fun HomeScreen(
    profile: RestaurantProfile,
    menuItems: List<MenuItem>,
    activeOrderCount: Int,
    language: AppLanguage,
    onViewMenu: () -> Unit,
    onOpenQrMenu: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenWaiterDashboard: () -> Unit,
    onAddToOrder: (MenuItem, PortionSize) -> Unit,
    contentPadding: PaddingValues
) {
    val specials = remember(menuItems) {
        menuItems.filter { it.featuredSpecial }.ifEmpty { menuItems.take(6) }
    }
    var showOriginalBannerZoom by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. GRAND ROYAL HERO BANNER
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(355.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_feast_1796722791217),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaroonDeepest.copy(alpha = 0.42f),
                                    MaroonDeepest.copy(alpha = 0.62f),
                                    MaroonDeepest.copy(alpha = 0.96f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OwnerBadgeChip(language = language, ownerName = profile.ownerName)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_shalimar_logo_1796722754791),
                            contentDescription = stringResource(R.string.cd_restaurant_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .border(2.dp, ShalimarBrushes.goldBorder, CircleShape)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr(language, "Welcome to", "خوش آمدید"),
                            style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                            color = GoldBright
                        )
                        Text(
                            text = tr(
                                language,
                                "SHALIMAR HOTEL &\nFAMILY RESTAURANT",
                                "شالیمار ہوٹل اینڈ\nفیملی ریسٹورنٹ"
                            ),
                            style = MaterialTheme.typography.displayMedium.copy(
                                brush = ShalimarBrushes.goldGradient
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tr(language, profile.location, "چکوال، پاکستان"),
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamPure
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        // Golden Motto Ribbon matching reference banner
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ShalimarBrushes.goldGradient)
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tr(language, "Good Food is Good Mood", "اچھا کھانا، اچھا موڈ"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaroonDeepest
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onViewMenu,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = MaroonDeepest
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_view_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestaurantMenu,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(language, "View Menu", "مینو دیکھیں"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenQrMenu,
                            border = BorderStroke(1.5.dp, GoldBright),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaroonDark.copy(alpha = 0.72f),
                                contentColor = GoldBright
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_scan_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(language, "Scan QR Menu", "کیو آر مینو"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 2. TODAY'S SPECIAL MENU SHOWCASE
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                GoldSectionHeader(
                    title = tr(language, "Today's Special Menu", "آج کا خاص مینو"),
                    subtitle = tr(
                        language,
                        "Chef's signature Pakistani dishes — updated live by Owner Malik Nazir",
                        "شیف کے خاص پاکستانی پکوان — لائیو قیمتوں کے ساتھ"
                    ),
                    actionLabel = tr(language, "View Full Menu →", "مکمل مینو دیکھیں ←"),
                    onAction = onViewMenu,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(14.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(specials, key = { it.id }) { dish ->
                        LuxuryDishCard(
                            item = dish,
                            language = language,
                            onAddToOrder = onAddToOrder,
                            compact = true,
                            showDescription = false,
                            modifier = Modifier.width(232.dp)
                        )
                    }
                }
            }
        }

        // 3. FIVE-STAR HOSPITALITY PILLARS (from user's reference banner)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeatureBadgeCard(
                        icon = Icons.Default.Restaurant,
                        title = tr(language, "Delicious Food", "لذیذ کھانے"),
                        subtitle = tr(language, "Authentic Chakwal taste", "اصلی دیسی ذائقہ"),
                        modifier = Modifier.weight(1f)
                    )
                    FeatureBadgeCard(
                        icon = Icons.Default.Groups,
                        title = tr(language, "Family Friendly", "فیملی ماحول"),
                        subtitle = tr(language, "Dedicated family hall", "کشادہ فیملی ہال"),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeatureBadgeCard(
                        icon = Icons.Default.VerifiedUser,
                        title = tr(language, "Hygienic Food", "صاف ستھرا کھانا"),
                        subtitle = tr(language, "Fresh halal ingredients", "تازہ حلال اجزاء"),
                        modifier = Modifier.weight(1f)
                    )
                    FeatureBadgeCard(
                        icon = Icons.Default.DeliveryDining,
                        title = tr(language, "Fast Service", "تیز سروس"),
                        subtitle = tr(language, "Live table QR orders", "لائیو ٹیبل آرڈرز"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. STAFF & OWNER DASHBOARD QUICK LAUNCH
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoldSectionHeader(
                    title = tr(language, "Manage Restaurant", "ریسٹورنٹ مینجمنٹ"),
                    subtitle = tr(
                        language,
                        "Real-time menu pricing, waiter workflow, and sales analytics",
                        "مینو، ویٹر آرڈرز اور روزانہ سیلز رپورٹ"
                    )
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenOwnerDashboard,
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, GoldBright),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ShalimarBrushes.goldGradient)
                            .testTag("home_owner_dashboard_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaroonDeepest,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(language, "Owner Dashboard", "اونر ڈیش بورڈ"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaroonDeepest
                            )
                            Text(
                                text = tr(language, "Malik Nazir", "ملک نذیر"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaroonDark
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenWaiterDashboard,
                        shape = RoundedCornerShape(16.dp),
                        color = MaroonElevated,
                        border = BorderStroke(1.5.dp, GoldPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_waiter_dashboard_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RoomService,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(26.dp)
                                )
                                if (activeOrderCount > 0) {
                                    Surface(
                                        color = MaroonCrimson,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, GoldBright)
                                    ) {
                                        Text(
                                            text = "$activeOrderCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = GoldBright,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(language, "Waiter Dashboard", "ویٹر ڈیش بورڈ"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = GoldBright
                            )
                            Text(
                                text = tr(language, "Live table orders", "لائیو آرڈرز"),
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted
                            )
                        }
                    }
                }
            }
        }

        // 5. ORIGINAL UPLOADED REFERENCE MENU PHOTOGRAPH
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                GoldSectionHeader(
                    title = tr(language, "Original Menu Board", "اصل مینو بورڈ"),
                    subtitle = tr(
                        language,
                        "Tap to view uploaded Shalimar Hotel reference picture",
                        "بڑا دیکھنے کے لیے تصویر پر ٹیپ کریں"
                    )
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaroonDark,
                    border = BorderStroke(1.5.dp, GoldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showOriginalBannerZoom = true }
                        .testTag("original_menu_banner_card")
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_original_menu_banner),
                            contentDescription = stringResource(R.string.cd_original_menu),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.48f)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr(
                                        language,
                                        "Verified rates shown • Edit more in Owner panel",
                                        "تصدیق شدہ قیمتیں • مزید اونر پینل سے اپڈیٹ کریں"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamSoft
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. LUXURY FOOTER
        item {
            Surface(
                color = MaroonDark,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr(
                            language,
                            "Thank you for visiting Shalimar Hotel & Family Restaurant",
                            "شالیمار ہوٹل اینڈ فیملی ریسٹورنٹ تشریف آوری کا شکریہ"
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                        color = GoldBright,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = GoldBright, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(profile.phone, style = MaterialTheme.typography.bodySmall, color = CreamPure)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = GoldBright, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                tr(language, profile.location, "چکوال، پاکستان"),
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamPure
                            )
                        }
                    }
                }
            }
        }
    }

    if (showOriginalBannerZoom) {
        Dialog(
            onDismissRequest = { showOriginalBannerZoom = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaroonDeepest.copy(alpha = 0.94f))
                    .clickable { showOriginalBannerZoom = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_original_menu_banner),
                    contentDescription = stringResource(R.string.cd_original_menu),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, GoldPrimary, RoundedCornerShape(14.dp))
                )
                IconButton(
                    onClick = { showOriginalBannerZoom = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .background(MaroonDark, CircleShape)
                        .border(1.dp, GoldPrimary, CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = GoldBright)
                }
            }
        }
    }
}

@Composable
private fun FeatureBadgeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaroonDark,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
        modifier = modifier.heightIn(min = 74.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CreamPure
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = CreamMuted
                )
            }
        }
    }
}
