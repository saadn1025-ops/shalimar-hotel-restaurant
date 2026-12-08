package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.onGoogleSignInClicked
import com.example.model.AppLanguage
import com.example.model.CartEntry
import com.example.model.DefaultMenuCatalog
import com.example.model.FoodCategory
import com.example.model.OrderSource
import com.example.model.PortionSize
import com.example.ui.components.CartCheckoutBottomSheet
import com.example.ui.components.FloatingCartBar
import com.example.ui.components.OwnerBadgeChip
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
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledFg
import com.example.util.tr

/**
 * Unauthenticated entry experience.
 * Executes ZERO Firestore queries or listeners while signed out.
 * Provides interactive Google Sign-In (GetSignInWithGoogleOption) plus an optional
 * offline guest preview of the bundled Shalimar menu & table QR catalog.
 */
@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    initialDeepLinkTable: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var browsingGuestMenu by remember(initialDeepLinkTable) { mutableStateOf(!initialDeepLinkTable.isNullOrBlank()) }
    var guestCategory by remember { mutableStateOf<FoodCategory?>(null) }
    var guestSearch by remember { mutableStateOf("") }
    var guestCart by remember { mutableStateOf<List<CartEntry>>(emptyList()) }
    var showGuestCart by remember { mutableStateOf(false) }

    val triggerSignIn = {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    if (browsingGuestMenu) {
        BackHandler { browsingGuestMenu = false }
        val guestItems = remember { DefaultMenuCatalog.seedItems("guest") }
        Scaffold(
            containerColor = MaroonDeepest,
            topBar = {
                Surface(color = MaroonDark) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { browsingGuestMenu = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr(language, "Back to Sign In", "واپس"),
                                tint = GoldBright
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Guest Menu Preview", "مہمان مینو"),
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Sign in with Google for live ordering",
                                    "لائیو آرڈر کے لیے گوگل سائن ان کریں"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamMuted
                            )
                        }
                        Button(
                            onClick = triggerSignIn,
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = MaroonDeepest
                            ),
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("guest_bar_signin_button")
                        ) {
                            Text(
                                text = tr(language, "Sign In", "سائن ان"),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (guestCart.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        FloatingCartBar(
                            cart = guestCart,
                            language = language,
                            tableNumber = initialDeepLinkTable ?: "Table 1",
                            onClick = { showGuestCart = true }
                        )
                    }
                }
            }
        ) { innerPadding ->
            MenuScreen(
                menuItems = guestItems,
                orders = emptyList(),
                language = language,
                selectedCategory = guestCategory,
                searchQuery = guestSearch,
                activeTableNumber = initialDeepLinkTable ?: "Table 1",
                isQrSession = !initialDeepLinkTable.isNullOrBlank(),
                onSelectCategory = { guestCategory = it },
                onSearchQueryChange = { guestSearch = it },
                onAddToOrder = { item, portion ->
                    val effective = if (portion == PortionSize.HALF && item.hasHalfPrice()) PortionSize.HALF else PortionSize.FULL
                    val key = "${item.id}_${effective.key}"
                    val existing = guestCart.firstOrNull { it.key == key }
                    guestCart = if (existing != null) {
                        guestCart.map { if (it.key == key) it.copy(quantity = it.quantity + 1) else it }
                    } else {
                        guestCart + CartEntry(item, effective, 1)
                    }
                },
                contentPadding = innerPadding
            )
        }

        if (showGuestCart) {
            CartCheckoutBottomSheet(
                cart = guestCart,
                language = language,
                initialTableNumber = initialDeepLinkTable ?: "Table 1",
                orderSource = if (!initialDeepLinkTable.isNullOrBlank()) OrderSource.QR_SCAN else OrderSource.MENU,
                isGuestMode = true,
                onUpdateQty = { key, delta ->
                    guestCart = guestCart.mapNotNull {
                        if (it.key == key) {
                            val n = it.quantity + delta
                            if (n <= 0) null else it.copy(quantity = n)
                        } else it
                    }
                },
                onClearCart = { guestCart = emptyList(); showGuestCart = false },
                onSubmitOrder = { _, _, _ -> triggerSignIn() },
                onRequestSignIn = { showGuestCart = false; triggerSignIn() },
                onDismiss = { showGuestCart = false }
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaroonDeepest)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_feast_1796722791217),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ShalimarBrushes.heroScrim)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OwnerBadgeChip(language = language)
                Surface(
                    onClick = onToggleLanguage,
                    color = MaroonDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, GoldPrimary),
                    modifier = Modifier.testTag("auth_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (language == AppLanguage.EN) "اردو" else "English",
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamPure
                        )
                    }
                }
            }

            Spacer(Modifier.height(48.dp))

            Image(
                painter = painterResource(id = R.drawable.ic_shalimar_logo_1796722754791),
                contentDescription = stringResource(R.string.cd_restaurant_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ShalimarBrushes.goldBorder, CircleShape)
            )

            Spacer(Modifier.height(20.dp))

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

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = tr(language, "Chakwal, Pakistan", "چکوال، پاکستان"),
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamSoft
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    language,
                    "Delicious Food  •  Happy Family  •  Great Taste",
                    "لذیذ کھانے  •  خوشحال فیملی  •  بہترین ذائقہ"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = GoldBright.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaroonDark.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, GoldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr(
                            language,
                            "Welcome to Five-Star Dining",
                            "فائیو اسٹار ضیافت میں خوش آمدید"
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldBright,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(
                            language,
                            "Sign in with Google for real-time menu updates, live QR table ordering, Owner Dashboard (Malik Nazir), and Waiter Dashboard.",
                            "لائیو مینو اپڈیٹس، کیو آر ٹیبل آرڈرنگ، اونر ڈیش بورڈ اور ویٹر ڈیش بورڈ کے لیے گوگل کے ساتھ سائن ان کریں۔"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamMuted,
                        textAlign = TextAlign.Center
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = StatusCancelledBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusCancelledFg.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCancelledFg,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = triggerSignIn,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = MaroonDeepest
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaroonDeepest,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Login,
                                contentDescription = null,
                                tint = MaroonDeepest
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr(language, "Sign in with Google", "گوگل کے ساتھ سائن ان کریں"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { browsingGuestMenu = true },
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("browse_guest_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(language, "Browse Menu Without Login", "بغیر لاگ ان مینو دیکھیں"),
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldBright
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = GoldSubtle,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(
                                language,
                                "Contact: +92 333 1234567 • Chakwal",
                                "رابطہ: 1234567 333 92+ • چکوال"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
