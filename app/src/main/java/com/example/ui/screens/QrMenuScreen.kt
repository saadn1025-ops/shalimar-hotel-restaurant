package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamPure
import com.example.ui.theme.CreamSoft
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.EspressoMuted
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSubtle
import com.example.ui.theme.MaroonDark
import com.example.ui.theme.MaroonDeepest
import com.example.ui.theme.MaroonElevated
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.ShalimarBrushes
import com.example.util.tr

@Composable
fun QrMenuScreen(
    language: AppLanguage,
    currentTableNumber: String,
    onOpenTableMenu: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val presetTables = remember {
        listOf(
            "Table 1", "Table 2", "Table 3", "Table 4", "Table 5", "Table 6",
            "Table 7", "Table 8", "Family Hall 1", "Family Hall 2", "Takeaway"
        )
    }
    var selectedTable by remember(currentTableNumber) {
        mutableStateOf(currentTableNumber.ifBlank { "Table 1" })
    }
    val qrPayload = remember(selectedTable) {
        "shalimar://menu?table=${Uri.encode(selectedTable.trim())}"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ShalimarBrushes.maroonBackdrop),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GoldSectionHeader(
                title = tr(language, "Table QR Code System", "کیو آر کوڈ مینو سسٹم"),
                subtitle = tr(
                    language,
                    "Scannable ISO QR codes linking directly to your live restaurant menu",
                    "ٹیبل کا کیو آر کوڈ اسکین کریں اور براہِ راست آرڈر کریں"
                )
            )
        }

        // Table selector chips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(language, "Select Restaurant Table", "ٹیبل منتخب کریں"),
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presetTables) { tbl ->
                        val active = selectedTable.equals(tbl, ignoreCase = true)
                        FilterChip(
                            selected = active,
                            onClick = { selectedTable = tbl },
                            label = { Text(tbl, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = MaroonDeepest,
                                containerColor = MaroonDark,
                                labelColor = CreamSoft
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = GoldSubtle,
                                selectedBorderColor = GoldBright
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = selectedTable,
                    onValueChange = { selectedTable = it.take(30) },
                    label = { Text(tr(language, "Custom Table / Hall Label", "کسٹم ٹیبل یا ہال")) },
                    leadingIcon = { Icon(Icons.Default.TableRestaurant, contentDescription = null, tint = GoldBright) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = GoldSubtle,
                        focusedContainerColor = MaroonDark,
                        unfocusedContainerColor = MaroonDark,
                        focusedTextColor = CreamPure,
                        unfocusedTextColor = CreamPure,
                        focusedLabelColor = GoldBright,
                        unfocusedLabelColor = CreamMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_table_input")
                )
            }
        }

        // Printable Luxury Gold-Bordered Table Tent QR Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CreamCard,
                border = BorderStroke(2.5.dp, GoldPrimary),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr(language, "SHALIMAR HOTEL", "شالیمار ہوٹل"),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaroonPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = tr(language, "Family Restaurant • Chakwal", "فیملی ریسٹورنٹ • چکوال"),
                        style = MaterialTheme.typography.bodySmall,
                        color = EspressoMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MaroonPrimary,
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Text(
                            text = selectedTable.ifBlank { "Table 1" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    QrCodeCanvas(
                        content = qrPayload,
                        size = 224.dp
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr(language, "Scan QR for Live Menu", "لائیو مینو کے لیے کیو آر اسکین کریں"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EspressoInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = qrPayload,
                        style = MaterialTheme.typography.labelSmall,
                        color = EspressoMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { onOpenTableMenu(selectedTable.ifBlank { "Table 1" }) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaroonPrimary,
                            contentColor = CreamPure
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("qr_open_table_menu_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = GoldBright)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(
                                language,
                                "Open Menu as ${selectedTable.ifBlank { "Table 1" }}",
                                "${selectedTable.ifBlank { "Table 1" }} کا مینو کھولیں"
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            val shareText = "Shalimar Hotel & Family Restaurant (Chakwal) — " +
                                "Digital Menu for ${selectedTable.ifBlank { "Table 1" }}:\n$qrPayload"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Shalimar Hotel Menu QR")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Table Menu Link"))
                        },
                        border = BorderStroke(1.dp, MaroonPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("qr_share_link_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MaroonPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(language, "Share Table Menu Link", "ٹیبل مینو لنک شیئر کریں"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaroonPrimary
                        )
                    }
                }
            }
        }

        // How it works card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaroonElevated,
                border = BorderStroke(1.dp, GoldSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(language, "How Customer QR Ordering Works", "کیو آر آرڈرنگ کا طریقہ"),
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldBright
                        )
                    }
                    Text(
                        text = tr(
                            language,
                            "1. Choose a table above and place its printed QR card on the table.\n" +
                                "2. Customers scan the QR code to open the full illustrated menu with live verified prices.\n" +
                                "3. Orders placed include the exact table number and appear immediately on the Waiter & Owner dashboards.",
                            "1. اوپر سے ٹیبل منتخب کریں اور پرنٹ شدہ کیو آر کارڈ ٹیبل پر رکھیں۔\n" +
                                "2. مہمان کیو آر کوڈ اسکین کر کے تصاویر اور قیمتوں سمیت مکمل مینو دیکھتے ہیں۔\n" +
                                "3. آرڈر فوراً ٹیبل نمبر کے ساتھ ویٹر اور اونر ڈیش بورڈ پر ظاہر ہوتا ہے۔"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamSoft
                    )
                }
            }
        }
    }
}
