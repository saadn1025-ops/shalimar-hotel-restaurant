package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ShalimarRepository
import com.example.data.extractFirestoreRootError
import com.example.model.AppLanguage
import com.example.model.CartEntry
import com.example.model.DailySalesSummary
import com.example.model.FeedbackSummary
import com.example.model.FoodCategory
import com.example.model.MenuItem
import com.example.model.NewOrderAlert
import com.example.model.OrderFeedback
import com.example.model.OrderSource
import com.example.model.OrderStatus
import com.example.model.PortionSize
import com.example.model.RestaurantOrder
import com.example.model.RestaurantProfile
import com.example.model.UiState
import com.example.model.WaiterAccount
import com.example.model.WaiterShift
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ShalimarViewModel(
    private val repository: ShalimarRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _selectedCategory = MutableStateFlow<FoodCategory?>(null)
    val selectedCategory: StateFlow<FoodCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTableNumber = MutableStateFlow("Table 1")
    val activeTableNumber: StateFlow<String> = _activeTableNumber.asStateFlow()

    private val _orderSource = MutableStateFlow(OrderSource.MENU)
    val orderSource: StateFlow<OrderSource> = _orderSource.asStateFlow()

    private val _cart = MutableStateFlow<List<CartEntry>>(emptyList())
    val cart: StateFlow<List<CartEntry>> = _cart.asStateFlow()

    private val _activeWaiterName = MutableStateFlow("")
    val activeWaiterName: StateFlow<String> = _activeWaiterName.asStateFlow()

    private val _ownerUnlocked = MutableStateFlow(false)
    val ownerUnlocked: StateFlow<Boolean> = _ownerUnlocked.asStateFlow()

    private val _soundAlertsEnabled = MutableStateFlow(true)
    val soundAlertsEnabled: StateFlow<Boolean> = _soundAlertsEnabled.asStateFlow()

    private val _latestOrderAlert = MutableStateFlow<NewOrderAlert?>(null)
    val latestOrderAlert: StateFlow<NewOrderAlert?> = _latestOrderAlert.asStateFlow()

    private val _newOrderAlerts = MutableSharedFlow<NewOrderAlert>(extraBufferCapacity = 16)
    val newOrderAlerts: SharedFlow<NewOrderAlert> = _newOrderAlerts.asSharedFlow()

    private val _newOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val newOrderIds: StateFlow<Set<String>> = _newOrderIds.asStateFlow()

    private var initialOrdersLoaded = false
    private val knownOrderIds = mutableSetOf<String>()

    val profileState: StateFlow<UiState<RestaurantProfile>> = repository.observeProfile()
        .map<RestaurantProfile, UiState<RestaurantProfile>> { profile ->
            _language.value = AppLanguage.fromCode(profile.language)
            if (profile.ownerPin.isNullOrBlank()) {
                _ownerUnlocked.value = true
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val fsError = extractFirestoreRootError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load restaurant profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val menuState: StateFlow<UiState<List<MenuItem>>> = repository.observeMenuItems()
        .map<List<MenuItem>, UiState<List<MenuItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = extractFirestoreRootError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load menu"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ordersState: StateFlow<UiState<List<RestaurantOrder>>> = repository.observeOrders()
        .map<List<RestaurantOrder>, UiState<List<RestaurantOrder>>> { orders ->
            if (!initialOrdersLoaded) {
                knownOrderIds.addAll(orders.map { it.id })
                initialOrdersLoaded = true
            } else {
                val newlyArrived = orders.filter { order ->
                    order.id.isNotBlank() &&
                        order.id !in knownOrderIds &&
                        order.parsedStatus() == OrderStatus.PENDING
                }
                knownOrderIds.addAll(orders.map { it.id })
                if (newlyArrived.isNotEmpty()) {
                    _newOrderIds.update { it + newlyArrived.map { o -> o.id } }
                    newlyArrived.forEach { order ->
                        val summary = order.parsedItems()
                            .joinToString(", ") { "${it.quantity}× ${it.nameEn}" }
                            .ifBlank { "${order.itemCount} items" }
                        val alert = NewOrderAlert(
                            orderId = order.id,
                            orderNumber = order.orderNumber,
                            tableNumber = order.tableNumber,
                            itemsSummary = summary,
                            itemCount = order.itemCount,
                            totalAmount = order.totalAmount,
                            source = order.parsedSource()
                        )
                        _latestOrderAlert.value = alert
                        _newOrderAlerts.tryEmit(alert)
                    }
                }
            }
            UiState.Success(orders)
        }
        .catch { error ->
            val fsError = extractFirestoreRootError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load orders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val waitersState: StateFlow<UiState<List<WaiterAccount>>> = repository.observeWaiters()
        .map<List<WaiterAccount>, UiState<List<WaiterAccount>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = extractFirestoreRootError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load waiters"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feedbackState: StateFlow<UiState<List<OrderFeedback>>> = repository.observeFeedback()
        .map<List<OrderFeedback>, UiState<List<OrderFeedback>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = extractFirestoreRootError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load customer feedback"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feedbackSummary: StateFlow<FeedbackSummary> = feedbackState
        .map { state ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            if (list.isEmpty()) {
                FeedbackSummary()
            } else {
                val counts = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
                list.forEach { fb ->
                    val r = fb.rating.toInt().coerceIn(1, 5)
                    counts[r] = (counts[r] ?: 0) + 1
                }
                val avg = list.sumOf { it.rating.coerceIn(1L, 5L) }.toDouble() / list.size.toDouble()
                FeedbackSummary(
                    totalReviews = list.size,
                    averageRating = avg,
                    starCounts = counts,
                    reviewedOrderIds = list.map { it.orderId }.toSet(),
                    ratingsByOrderId = list.associate { it.orderId to it.rating.toInt().coerceIn(1, 5) }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FeedbackSummary())

    val dailySales: StateFlow<DailySalesSummary> = combine(ordersState, menuState) { ordersRes, menuRes ->
        val orders = (ordersRes as? UiState.Success)?.data.orEmpty()
        val menuById = (menuRes as? UiState.Success)?.data.orEmpty().associateBy { it.id }

        val nonCancelled = orders.filter { it.parsedStatus() != OrderStatus.CANCELLED }
        val revenue = nonCancelled.sumOf { it.totalAmount }
        val avg = if (nonCancelled.isNotEmpty()) revenue / nonCancelled.size else 0L

        val catTotals = mutableMapOf<FoodCategory, Long>()
        nonCancelled.forEach { order ->
            order.parsedItems().forEach { line ->
                val cat = menuById[line.itemId]?.parsedCategory() ?: FoodCategory.CHICKEN_DISHES
                catTotals[cat] = (catTotals[cat] ?: 0L) + line.lineTotal()
            }
        }

        DailySalesSummary(
            totalOrders = orders.size,
            activeOrders = orders.count { !it.parsedStatus().terminal },
            pendingOrders = orders.count { it.parsedStatus() == OrderStatus.PENDING },
            preparingOrders = orders.count { it.parsedStatus() == OrderStatus.PREPARING },
            readyOrders = orders.count { it.parsedStatus() == OrderStatus.READY },
            servedOrders = orders.count { it.parsedStatus() == OrderStatus.SERVED },
            totalRevenuePkr = revenue,
            averageTicketPkr = avg,
            qrOrdersCount = orders.count { it.parsedSource() == OrderSource.QR_SCAN },
            categoryRevenue = catTotals.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DailySalesSummary())

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceSeeded().onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not initialize menu catalog.")
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.UR else AppLanguage.EN
        _language.value = next
        viewModelScope.launch {
            repository.updateLanguage(next)
        }
    }

    fun selectCategory(category: FoodCategory?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun bindQrTable(tableLabel: String) {
        val clean = tableLabel.trim().ifEmpty { "Table 1" }
        _activeTableNumber.value = clean
        _orderSource.value = OrderSource.QR_SCAN
    }

    fun setTableNumber(tableLabel: String) {
        _activeTableNumber.value = tableLabel.trim().take(30)
    }

    fun setActiveWaiterName(name: String) {
        _activeWaiterName.value = name
    }

    fun unlockOwnerDashboard(pinInput: String): Boolean {
        val profile = (profileState.value as? UiState.Success)?.data
        val savedPin = profile?.ownerPin
        return if (savedPin.isNullOrBlank() || pinInput.trim() == savedPin) {
            _ownerUnlocked.value = true
            true
        } else {
            false
        }
    }

    fun lockOwnerDashboard() {
        val savedPin = (profileState.value as? UiState.Success)?.data?.ownerPin
        if (!savedPin.isNullOrBlank()) {
            _ownerUnlocked.value = false
        }
    }

    fun saveOwnerPin(pin: String?) {
        viewModelScope.launch {
            repository.updateOwnerPin(pin)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _ownerUnlocked.value = true
                    _messages.tryEmit(
                        if (pin.isNullOrBlank()) {
                            if (isUr) "اونر پن ہٹا دیا گیا" else "Owner PIN removed"
                        } else {
                            if (isUr) "اونر پن محفوظ ہو گیا" else "Owner PIN saved"
                        }
                    )
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to update PIN")
                }
        }
    }

    // --- CART OPERATIONS ---

    fun addToCart(item: MenuItem, portion: PortionSize) {
        val effectivePortion = if (portion == PortionSize.HALF && item.hasHalfPrice()) {
            PortionSize.HALF
        } else {
            PortionSize.FULL
        }
        val key = "${item.id}_${effectivePortion.key}"
        _cart.update { current ->
            val existing = current.firstOrNull { it.key == key }
            if (existing != null) {
                current.map { if (it.key == key) it.copy(quantity = (it.quantity + 1).coerceAtMost(50)) else it }
            } else {
                current + CartEntry(menuItem = item, portion = effectivePortion, quantity = 1)
            }
        }
        val isUr = _language.value == AppLanguage.UR
        _messages.tryEmit(
            if (isUr) "${item.displayName(AppLanguage.UR)} آرڈر میں شامل ہو گیا"
            else "Added ${item.nameEn} (${effectivePortion.labelEn}) to order"
        )
    }

    fun updateCartQuantity(entryKey: String, delta: Int) {
        _cart.update { current ->
            current.mapNotNull { entry ->
                if (entry.key == entryKey) {
                    val next = entry.quantity + delta
                    if (next <= 0) null else entry.copy(quantity = next.coerceAtMost(50))
                } else {
                    entry
                }
            }
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun submitCustomerOrder(
        tableNumber: String,
        customerName: String?,
        notes: String?,
        onSuccess: (String) -> Unit
    ) {
        val entries = _cart.value
        if (entries.isEmpty()) return
        val cleanTable = tableNumber.trim().ifEmpty { _activeTableNumber.value.ifBlank { "Table 1" } }
        viewModelScope.launch {
            repository.submitOrder(
                tableNumber = cleanTable,
                customerName = customerName,
                notes = notes,
                cartEntries = entries,
                source = _orderSource.value
            ).onSuccess { orderNum ->
                _activeTableNumber.value = cleanTable
                _cart.value = emptyList()
                val isUr = _language.value == AppLanguage.UR
                _messages.tryEmit(
                    if (isUr) "آرڈر $orderNum کامیابی سے بھیج دیا گیا!"
                    else "Order $orderNum submitted for $cleanTable!"
                )
                onSuccess(orderNum)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to submit order")
            }
        }
    }

    // --- OWNER MENU MANAGEMENT ---

    fun saveMenuItem(
        editingItemId: String?,
        nameEn: String,
        nameUr: String,
        category: FoodCategory,
        descriptionEn: String?,
        descriptionUr: String?,
        fullPrice: Long,
        halfPrice: Long?,
        priceConfirmed: Boolean,
        featuredSpecial: Boolean,
        available: Boolean,
        imageKey: String,
        customImagePath: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val result = if (editingItemId.isNullOrBlank()) {
                val nextOrder = ((menuState.value as? UiState.Success)?.data?.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                repository.addMenuItem(
                    nameEn = nameEn,
                    nameUr = nameUr,
                    category = category,
                    descriptionEn = descriptionEn,
                    descriptionUr = descriptionUr,
                    fullPrice = fullPrice,
                    halfPrice = halfPrice,
                    priceConfirmed = priceConfirmed,
                    featuredSpecial = featuredSpecial,
                    available = available,
                    imageKey = imageKey,
                    customImagePath = customImagePath,
                    sortOrder = nextOrder
                )
            } else {
                repository.updateMenuItem(
                    itemId = editingItemId,
                    nameEn = nameEn,
                    nameUr = nameUr,
                    category = category,
                    descriptionEn = descriptionEn,
                    descriptionUr = descriptionUr,
                    fullPrice = fullPrice,
                    halfPrice = halfPrice,
                    priceConfirmed = priceConfirmed,
                    featuredSpecial = featuredSpecial,
                    available = available,
                    imageKey = imageKey,
                    customImagePath = customImagePath
                )
            }
            result.onSuccess {
                val isUr = _language.value == AppLanguage.UR
                _messages.tryEmit(
                    if (editingItemId.isNullOrBlank()) {
                        if (isUr) "نئی ڈش مینو میں شامل ہو گئی" else "New dish added to live menu"
                    } else {
                        if (isUr) "مینو اپڈیٹ ہو گیا" else "Dish updated on live menu"
                    }
                )
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not save dish")
            }
        }
    }

    fun toggleSpecial(item: MenuItem) {
        viewModelScope.launch {
            repository.toggleSpecial(item.id, !item.featuredSpecial)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to update special") }
        }
    }

    fun toggleAvailability(item: MenuItem) {
        viewModelScope.launch {
            repository.toggleAvailability(item.id, !item.available)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to update availability") }
        }
    }

    fun deleteMenuItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteMenuItem(itemId)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(if (isUr) "ڈش حذف کر دی گئی" else "Dish deleted from menu")
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to delete dish") }
        }
    }

    // --- ORDER STATUS & WAITERS ---

    fun updateOrderStatus(order: RestaurantOrder, newStatus: OrderStatus, waiterName: String? = null) {
        viewModelScope.launch {
            val effectiveWaiter = waiterName?.takeIf { it.isNotBlank() }
                ?: _activeWaiterName.value.takeIf { it.isNotBlank() }
            repository.updateOrderStatus(order.id, newStatus, effectiveWaiter)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(
                        if (isUr) "${order.orderNumber} اب ${newStatus.labelUr}"
                        else "${order.orderNumber} marked ${newStatus.labelEn}"
                    )
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Could not update order status") }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Could not delete order") }
        }
    }

    fun addWaiter(name: String, staffCode: String, phone: String?, shift: WaiterShift, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.addWaiter(name, staffCode, phone, shift)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(if (isUr) "ویٹر اکاؤنٹ شامل ہو گیا" else "Waiter account added")
                    onDone()
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Could not add waiter") }
        }
    }

    fun toggleWaiterActive(waiter: WaiterAccount) {
        viewModelScope.launch {
            repository.toggleWaiterActive(waiter.id, !waiter.active)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to update waiter") }
        }
    }

    fun deleteWaiter(waiterId: String) {
        viewModelScope.launch {
            repository.deleteWaiter(waiterId)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(if (isUr) "ویٹر ہٹا دیا گیا" else "Waiter removed")
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to delete waiter") }
        }
    }

    // --- REAL-TIME ALERT CONTROLS & CUSTOMER FEEDBACK ---

    fun dismissLatestOrderAlert() {
        _latestOrderAlert.value = null
    }

    fun clearNewOrderBadges() {
        _newOrderIds.value = emptySet()
    }

    fun markOrderSeen(orderId: String) {
        _newOrderIds.update { it - orderId }
    }

    fun toggleSoundAlerts() {
        _soundAlertsEnabled.update { !it }
    }

    fun submitOrderFeedback(
        order: RestaurantOrder,
        rating: Int,
        comment: String?,
        customerName: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.submitFeedback(order, rating, comment, customerName)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(
                        if (isUr) "آپ کی قیمتی رائے کا شکریہ! (${rating}★)"
                        else "Thank you for rating your meal (${rating}★)!"
                    )
                    onDone()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Could not submit feedback")
                }
        }
    }

    fun deleteFeedback(feedbackId: String) {
        viewModelScope.launch {
            repository.deleteFeedback(feedbackId)
                .onSuccess {
                    val isUr = _language.value == AppLanguage.UR
                    _messages.tryEmit(if (isUr) "تبصرہ حذف کر دیا گیا" else "Review removed")
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Could not remove review") }
        }
    }
}
