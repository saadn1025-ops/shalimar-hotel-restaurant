package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.NewOrderAlert
import com.example.model.OrderSource
import com.example.model.RestaurantOrder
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
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.util.formatPkr
import com.example.util.tr

@Composable
fun LiveSyncPulseBadge(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_sync_pulse")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        color = StatusReadyBg,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, StatusReadyFg.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(StatusReadyFg)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = tr(language, "LIVE", "لائیو"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StatusReadyFg
            )
        }
    }
}

@Composable
fun LiveOrderAlertBanner(
    alert: NewOrderAlert?,
    language: AppLanguage,
    onViewInWaiter: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (alert != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, GoldBright),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(listOf(MaroonCrimson, MaroonDark))
                    )
                    .clickable(onClick = onViewInWaiter)
                    .testTag("live_order_alert_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = GoldPrimary,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaroonDeepest,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tr(
                                    language,
                                    "NEW ORDER • ${alert.tableNumber}",
                                    "نیا آرڈر • ${alert.tableNumber}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldBright
                            )
                            if (alert.source == OrderSource.QR_SCAN) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "QR",
                                    tint = StatusReadyFg,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = "${alert.orderNumber}: ${alert.itemsSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamPure,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatPkr(alert.totalAmount, language),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusReadyFg
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr(language, "Dismiss", "بند کریں"),
                                tint = CreamMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onViewInWaiter,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = MaroonDeepest
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = tr(language, "Open", "کھولیں"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = null,
                tint = if (i <= rating) GoldBright else CreamMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealFeedbackBottomSheet(
    order: RestaurantOrder,
    language: AppLanguage,
    onSubmit: (rating: Int, comment: String?, customerName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var guestName by remember(order.customerName) { mutableStateOf(order.customerName.orEmpty()) }

    val quickTags = remember(language) {
        if (language == AppLanguage.UR) {
            listOf("لذیذ ذائقہ", "تیز سروس", "تازہ اور گرم", "بہترین ماحول")
        } else {
            listOf("Delicious Taste", "Fast Service", "Fresh & Hot", "Great Family Ambience")
        }
    }

    val ratingCaption = when (rating) {
        5 -> tr(language, "Excellent — Five-Star Experience!", "شاندار — فائیو اسٹار ذائقہ!")
        4 -> tr(language, "Very Good — Enjoyed the Meal", "بہت عمدہ — کھانا پسند آیا")
        3 -> tr(language, "Good — Satisfactory", "اچھا — تسلی بخش")
        2 -> tr(language, "Fair — Needs Improvement", "مناسب — بہتری کی گنجائش")
        else -> tr(language, "Poor — Tell us how to improve", "کمزور — بہتری کے لیے رائے دیں")
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = GoldSubtle,
        focusedTextColor = CreamPure,
        unfocusedTextColor = CreamPure,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = CreamMuted
    )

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tr(language, "Rate Your Meal", "اپنے کھانے کی درجہ بندی کریں"),
                style = MaterialTheme.typography.headlineSmall,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${order.orderNumber} • ${order.tableNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = CreamMuted
            )

            Spacer(Modifier.height(14.dp))

            // Interactive 1..5 Gold Star Picker
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (star in 1..5) {
                    IconButton(
                        onClick = { rating = star },
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("feedback_star_$star")
                    ) {
                        Icon(
                            imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "$star stars",
                            tint = if (star <= rating) GoldBright else CreamMuted,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
            Text(
                text = ratingCaption,
                style = MaterialTheme.typography.labelLarge,
                color = GoldBright,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = GoldSubtle.copy(alpha = 0.4f))
            Spacer(Modifier.height(12.dp))

            // Quick praise chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                quickTags.forEach { tag ->
                    val included = comment.contains(tag, ignoreCase = true)
                    FilterChip(
                        selected = included,
                        onClick = {
                            comment = if (included) {
                                comment.replace(tag, "").replace("  ", " ").trim(',', ' ')
                            } else {
                                if (comment.isBlank()) tag else "$comment, $tag".take(500)
                            }
                        },
                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = MaroonDeepest,
                            containerColor = MaroonElevated,
                            labelColor = CreamSoft
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it.take(80) },
                label = { Text(tr(language, "Your Name (optional)", "آپ کا نام (اختیاری)")) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it.take(500) },
                label = { Text(tr(language, "Optional comment about food or service", "کھانے یا سروس کے بارے میں تبصرہ")) },
                minLines = 2,
                maxLines = 4,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_comment_input")
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onSubmit(
                        rating,
                        comment.trim().ifEmpty { null },
                        guestName.trim().ifEmpty { null }
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = MaroonDeepest
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_feedback_button")
            ) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(language, "Submit Feedback ($rating★)", "رائے جمع کروائیں ($rating★)"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
