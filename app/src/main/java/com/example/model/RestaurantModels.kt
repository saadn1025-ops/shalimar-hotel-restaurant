package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    EN("en"),
    UR("ur");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class FoodCategory(
    val key: String,
    val labelEn: String,
    val labelUr: String
) {
    CHICKEN_KARAHI("CHICKEN_KARAHI", "Chicken Karahi", "چکن کڑاہی"),
    CHICKEN_HANDI("CHICKEN_HANDI", "Chicken Handi", "چکن ہانڈی"),
    CHICKEN_DISHES("CHICKEN_DISHES", "Chicken Dishes", "چکن ڈشز"),
    BBQ("BBQ", "BBQ", "باربی کیو"),
    DAAL("DAAL", "Daal", "دال"),
    RICE_PULAO("RICE_PULAO", "Rice & Pulao", "چاول اور پلاؤ"),
    NAAN_ROTI("NAAN_ROTI", "Naan & Roti", "نان اور روٹی");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.UR) labelUr else labelEn

    companion object {
        fun fromKey(raw: String?): FoodCategory =
            entries.firstOrNull { it.key == raw } ?: CHICKEN_DISHES
    }
}

enum class PortionSize(val key: String, val labelEn: String, val labelUr: String) {
    FULL("FULL", "Full", "فل"),
    HALF("HALF", "Half", "ہاف");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.UR) labelUr else labelEn

    companion object {
        fun fromKey(raw: String?): PortionSize =
            entries.firstOrNull { it.key == raw } ?: FULL
    }
}

enum class OrderStatus(
    val key: String,
    val labelEn: String,
    val labelUr: String
) {
    PENDING("PENDING", "Pending", "زیر التواء"),
    PREPARING("PREPARING", "Preparing", "تیار ہو رہا ہے"),
    READY("READY", "Ready", "تیار ہے"),
    SERVED("SERVED", "Served", "پیش کر دیا گیا"),
    CANCELLED("CANCELLED", "Cancelled", "منسوخ");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.UR) labelUr else labelEn

    val terminal: Boolean
        get() = this == SERVED || this == CANCELLED

    companion object {
        fun fromKey(raw: String?): OrderStatus =
            entries.firstOrNull { it.key == raw } ?: PENDING
    }
}

enum class WaiterShift(val key: String, val labelEn: String, val labelUr: String) {
    MORNING("MORNING", "Morning", "صبح"),
    EVENING("EVENING", "Evening", "شام"),
    FULL_DAY("FULL_DAY", "Full Day", "پورا دن");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.UR) labelUr else labelEn

    companion object {
        fun fromKey(raw: String?): WaiterShift =
            entries.firstOrNull { it.key == raw } ?: FULL_DAY
    }
}

enum class OrderSource(val key: String) {
    MENU("MENU"),
    QR_SCAN("QR_SCAN");

    companion object {
        fun fromKey(raw: String?): OrderSource =
            entries.firstOrNull { it.key == raw } ?: MENU
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class RestaurantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val restaurantName: String = "Shalimar Hotel & Family Restaurant",
    val location: String = "Chakwal, Pakistan",
    val ownerName: String = "Malik Nazir",
    val phone: String = "+92 333 1234567",
    val language: String = "en",
    val ownerPin: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameEn: String = "",
    val nameUr: String = "",
    val category: String = FoodCategory.CHICKEN_DISHES.key,
    val descriptionEn: String? = null,
    val descriptionUr: String? = null,
    val fullPrice: Long = 0L,
    val halfPrice: Long? = null,
    val priceConfirmed: Boolean = true,
    val featuredSpecial: Boolean = false,
    val available: Boolean = true,
    val imageKey: String = "chicken_karahi",
    val customImagePath: String? = null,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.UR && nameUr.isNotBlank()) nameUr else nameEn

    fun displayDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.UR && !descriptionUr.isNullOrBlank()) descriptionUr
        else descriptionEn.orEmpty()

    fun parsedCategory(): FoodCategory = FoodCategory.fromKey(category)

    fun hasHalfPrice(): Boolean = halfPrice != null && halfPrice > 0L
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val itemId: String = "",
    val nameEn: String = "",
    val nameUr: String = "",
    val portion: String = PortionSize.FULL.key,
    val unitPrice: Long = 0L,
    val quantity: Long = 1L
) {
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.UR && nameUr.isNotBlank()) nameUr else nameEn

    fun parsedPortion(): PortionSize = PortionSize.fromKey(portion)

    fun lineTotal(): Long = unitPrice * quantity

    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "nameEn" to nameEn,
        "nameUr" to nameUr,
        "portion" to portion,
        "unitPrice" to unitPrice,
        "quantity" to quantity
    )

    companion object {
        fun fromRawMap(map: Map<*, *>): OrderLineItem = OrderLineItem(
            itemId = map["itemId"] as? String ?: "",
            nameEn = map["nameEn"] as? String ?: "",
            nameUr = map["nameUr"] as? String ?: "",
            portion = map["portion"] as? String ?: PortionSize.FULL.key,
            unitPrice = (map["unitPrice"] as? Number)?.toLong() ?: 0L,
            quantity = (map["quantity"] as? Number)?.toLong() ?: 1L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class RestaurantOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val tableNumber: String = "",
    val customerName: String? = null,
    val notes: String? = null,
    val status: String = OrderStatus.PENDING.key,
    val items: List<Map<String, Any>> = emptyList(),
    val itemCount: Long = 0L,
    val totalAmount: Long = 0L,
    val assignedWaiterName: String? = null,
    val source: String = OrderSource.MENU.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): OrderStatus = OrderStatus.fromKey(status)
    fun parsedSource(): OrderSource = OrderSource.fromKey(source)
    fun parsedItems(): List<OrderLineItem> = items.map { OrderLineItem.fromRawMap(it) }
}

@Keep
@IgnoreExtraProperties
data class WaiterAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val staffCode: String = "",
    val phone: String? = null,
    val shift: String = WaiterShift.FULL_DAY.key,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedShift(): WaiterShift = WaiterShift.fromKey(shift)
}

data class CartEntry(
    val menuItem: MenuItem,
    val portion: PortionSize,
    val quantity: Int
) {
    val key: String get() = "${menuItem.id}_${portion.key}"
    val unitPrice: Long
        get() = when {
            !menuItem.priceConfirmed -> 0L
            portion == PortionSize.HALF && menuItem.hasHalfPrice() -> menuItem.halfPrice ?: menuItem.fullPrice
            else -> menuItem.fullPrice
        }
    val lineTotal: Long get() = unitPrice * quantity
}

data class DailySalesSummary(
    val totalOrders: Int = 0,
    val activeOrders: Int = 0,
    val pendingOrders: Int = 0,
    val preparingOrders: Int = 0,
    val readyOrders: Int = 0,
    val servedOrders: Int = 0,
    val totalRevenuePkr: Long = 0L,
    val averageTicketPkr: Long = 0L,
    val qrOrdersCount: Int = 0,
    val categoryRevenue: List<Pair<FoodCategory, Long>> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class OrderFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val tableNumber: String = "",
    val customerName: String? = null,
    val rating: Long = 5L,
    val comment: String? = null,
    val itemsSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FeedbackSummary(
    val totalReviews: Int = 0,
    val averageRating: Double = 0.0,
    val starCounts: Map<Int, Int> = mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0),
    val reviewedOrderIds: Set<String> = emptySet(),
    val ratingsByOrderId: Map<String, Int> = emptyMap()
)

data class NewOrderAlert(
    val orderId: String,
    val orderNumber: String,
    val tableNumber: String,
    val itemsSummary: String,
    val itemCount: Long,
    val totalAmount: Long,
    val source: OrderSource
)

/**
 * Exact reference dishes.
 * Prices visible on the uploaded Shalimar Hotel menu banner are preserved verbatim (priceConfirmed = true).
 * Dishes whose prices were not visible on the single uploaded image are marked priceConfirmed = false
 * so Owner Malik Nazir can confirm their exact rates without guessing.
 */
object DefaultMenuCatalog {
    fun seedItems(userId: String = "guest"): List<MenuItem> = listOf(
        MenuItem(
            id = "chicken_karahi",
            userId = userId,
            nameEn = "Chicken Karahi",
            nameUr = "چکن کڑاہی",
            category = FoodCategory.CHICKEN_KARAHI.key,
            descriptionEn = "Sizzling iron-wok chicken simmered in ripe tomatoes, cracked black pepper, green chilies, and fresh ginger.",
            descriptionUr = "تازہ ٹماٹر، کالی مرچ، سبز مرچ اور ادرک کے ساتھ لوہے کی کڑاہی میں تیار روایتی چکن کڑاہی۔",
            fullPrice = 1400L,
            halfPrice = 800L,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "chicken_karahi",
            sortOrder = 1L
        ),
        MenuItem(
            id = "white_handi",
            userId = userId,
            nameEn = "White Handi",
            nameUr = "وائٹ ہانڈی",
            category = FoodCategory.CHICKEN_HANDI.key,
            descriptionEn = "Velvety clay-pot boneless chicken cooked in rich cream, yogurt, white pepper, and toasted almonds.",
            descriptionUr = "مٹی کی ہانڈی میں کریم، دہی، سفید مرچ اور بادام کے ساتھ تیار لذیذ بون لیس چکن۔",
            fullPrice = 1400L,
            halfPrice = 800L,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "white_handi",
            sortOrder = 2L
        ),
        MenuItem(
            id = "chicken_qorma",
            userId = userId,
            nameEn = "Chicken Qorma",
            nameUr = "چکن قورمہ",
            category = FoodCategory.CHICKEN_DISHES.key,
            descriptionEn = "Aromatic Shahi qorma with slow-caramelized onions, whole garam masala, cardamom, and saffron.",
            descriptionUr = "بھنی ہوئی پیاز، الائچی اور شاہی مصالحوں کے ساتھ خوشبودار چکن قورمہ۔",
            fullPrice = 0L,
            halfPrice = null,
            priceConfirmed = false,
            featuredSpecial = false,
            available = true,
            imageKey = "chicken_qorma",
            sortOrder = 3L
        ),
        MenuItem(
            id = "chicken_tikka",
            userId = userId,
            nameEn = "Chicken Tikka",
            nameUr = "چکن تکہ",
            category = FoodCategory.BBQ.key,
            descriptionEn = "Charcoal-grilled spiced chicken piece served sizzling with mint chutney, lemon, and onion rings.",
            descriptionUr = "کوئلوں پر سکا ہوا مصالحہ دار چکن تکہ، پودینے کی چٹنی اور تازہ سلاد کے ساتھ۔",
            fullPrice = 1400L,
            halfPrice = 800L,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "chicken_tikka",
            sortOrder = 4L
        ),
        MenuItem(
            id = "chicken_boti",
            userId = userId,
            nameEn = "Chicken Boti",
            nameUr = "چکن بوٹی",
            category = FoodCategory.BBQ.key,
            descriptionEn = "Juicy boneless chicken cubes marinated in signature Shalimar spices and roasted over live embers.",
            descriptionUr = "شالیمار کے خاص مصالحوں میں میرینیٹ اور کوئلوں پر تیار نرم چکن بوٹی۔",
            fullPrice = 1400L,
            halfPrice = 800L,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "chicken_boti",
            sortOrder = 5L
        ),
        MenuItem(
            id = "daal_mash",
            userId = userId,
            nameEn = "Daal Mash",
            nameUr = "دال ماش",
            category = FoodCategory.DAAL.key,
            descriptionEn = "Slow-cooked urad lentils finished with a sizzling desi ghee tarka of cumin, ginger, and red chilies.",
            descriptionUr = "دیسی گھی، زیرہ، ادرک اور ثابت لال مرچ کے تڑکے والی خاص فرائی دال ماش۔",
            fullPrice = 0L,
            halfPrice = null,
            priceConfirmed = false,
            featuredSpecial = false,
            available = true,
            imageKey = "daal_mash",
            sortOrder = 6L
        ),
        MenuItem(
            id = "daal_chana",
            userId = userId,
            nameEn = "Daal Chana",
            nameUr = "دال چنا",
            category = FoodCategory.DAAL.key,
            descriptionEn = "Golden split chickpea lentils tempered with aromatic garlic butter tarka and fresh coriander.",
            descriptionUr = "لہسن اور مکھن کے خوشبودار تڑکے کے ساتھ روایتی دال چنا فرائی۔",
            fullPrice = 0L,
            halfPrice = null,
            priceConfirmed = false,
            featuredSpecial = false,
            available = true,
            imageKey = "daal_chana",
            sortOrder = 7L
        ),
        MenuItem(
            id = "special_matka_biryani",
            userId = userId,
            nameEn = "Special Matka Biryani",
            nameUr = "سپیشل مٹکا بریانی",
            category = FoodCategory.RICE_PULAO.key,
            descriptionEn = "Fragrant saffron basmati rice layered with spiced chicken and sealed in an earthen terracotta matka.",
            descriptionUr = "مٹی کے مٹکے میں دم کی گئی زعفرانی باسمتی چاول اور مصالحہ دار چکن بریانی۔",
            fullPrice = 2000L,
            halfPrice = 1000L,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "matka_biryani",
            sortOrder = 8L
        ),
        MenuItem(
            id = "roghni_naan",
            userId = userId,
            nameEn = "Roghni Naan",
            nameUr = "روغنی نان",
            category = FoodCategory.NAAN_ROTI.key,
            descriptionEn = "Fluffy clay-tandoor flatbread brushed with melted desi ghee and toasted white sesame seeds.",
            descriptionUr = "تندور سے تازہ نکلا ہوا، دیسی گھی اور سفید تل لگا نرم روغنی نان۔",
            fullPrice = 150L,
            halfPrice = null,
            priceConfirmed = true,
            featuredSpecial = true,
            available = true,
            imageKey = "roghni_naan",
            sortOrder = 9L
        )
    )
}
