package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppLanguage
import com.example.model.CartEntry
import com.example.model.DefaultMenuCatalog
import com.example.model.FoodCategory
import com.example.model.MenuItem
import com.example.model.OrderFeedback
import com.example.model.OrderLineItem
import com.example.model.OrderSource
import com.example.model.OrderStatus
import com.example.model.RestaurantOrder
import com.example.model.RestaurantProfile
import com.example.model.WaiterAccount
import com.example.model.WaiterShift
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class ShalimarRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun menuCol(uid: String) = userDoc(uid).collection("menu_items")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun waitersCol(uid: String) = userDoc(uid).collection("waiters")
    private fun feedbackCol(uid: String) = userDoc(uid).collection("feedback")

    /**
     * Ensures the authenticated user's restaurant profile and default menu catalog exist in Firestore
     * on first launch. Does not overwrite existing menu items or owner price edits.
     */
    suspend fun ensureWorkspaceSeeded(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val profilePath = "users/$uid"
        return try {
            val profileSnap = userDoc(uid).get().await()
            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "restaurantName" to "Shalimar Hotel & Family Restaurant",
                    "location" to "Chakwal, Pakistan",
                    "ownerName" to "Malik Nazir",
                    "phone" to "+92 333 1234567",
                    "language" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(profilePayload).await()
            }

            val existingMenu = menuCol(uid).limit(1).get().await()
            if (existingMenu.isEmpty) {
                val batch = db.batch()
                DefaultMenuCatalog.seedItems(uid).forEach { dish ->
                    val ref = menuCol(uid).document(dish.id)
                    val payload = buildMap<String, Any?> {
                        put("userId", uid)
                        put("nameEn", dish.nameEn)
                        put("nameUr", dish.nameUr)
                        put("category", dish.category)
                        put("descriptionEn", dish.descriptionEn)
                        put("descriptionUr", dish.descriptionUr)
                        put("fullPrice", dish.fullPrice)
                        put("halfPrice", dish.halfPrice)
                        put("priceConfirmed", dish.priceConfirmed)
                        put("featuredSpecial", dish.featuredSpecial)
                        put("available", dish.available)
                        put("imageKey", dish.imageKey)
                        put("sortOrder", dish.sortOrder)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }.filterValues { it != null }
                    batch.set(ref, payload)
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeProfile(): Flow<RestaurantProfile> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            RestaurantProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: RestaurantProfile(userId = uid)
                    } else {
                        RestaurantProfile(userId = uid)
                    }
                }
                .catch { error ->
                    val fsError = extractFirestoreRootError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMenuItems(): Flow<List<MenuItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/menu_items"
        emitAll(
            menuCol(uid)
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MenuItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreRootError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(): Flow<List<RestaurantOrder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/orders"
        emitAll(
            ordersCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RestaurantOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreRootError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWaiters(): Flow<List<WaiterAccount>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/waiters"
        emitAll(
            waitersCol(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WaiterAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreRootError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeedback(): Flow<List<OrderFeedback>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/feedback"
        emitAll(
            feedbackCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        OrderFeedback::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreRootError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- PROFILE MUTATIONS ---

    suspend fun updateLanguage(language: AppLanguage): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "language" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnerPin(pin: String?): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmed = pin?.trim()?.take(10)?.ifEmpty { null }
            userDoc(uid).update(
                mapOf(
                    "ownerPin" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- OWNER MENU CRUD ---

    suspend fun addMenuItem(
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
        sortOrder: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/menu_items"
        return try {
            val uid = requireUserId()
            val cleanEn = nameEn.trim().take(100)
            val cleanUr = nameUr.trim().ifEmpty { cleanEn }.take(120)
            require(cleanEn.isNotEmpty()) { "Dish name is required" }
            require(fullPrice in 0L..500_000L) { "Invalid full price" }
            if (halfPrice != null) require(halfPrice in 0L..500_000L) { "Invalid half price" }

            val docRef = menuCol(uid).document()
            path = docRef.path
            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("nameEn", cleanEn)
                put("nameUr", cleanUr)
                put("category", category.key)
                put("descriptionEn", descriptionEn?.trim()?.take(300)?.ifEmpty { null })
                put("descriptionUr", descriptionUr?.trim()?.take(300)?.ifEmpty { null })
                put("fullPrice", fullPrice)
                put("halfPrice", halfPrice?.takeIf { it > 0L })
                put("priceConfirmed", priceConfirmed)
                put("featuredSpecial", featuredSpecial)
                put("available", available)
                put("imageKey", imageKey.trim().take(80).ifEmpty { "chicken_karahi" })
                put("customImagePath", customImagePath?.trim()?.take(500)?.ifEmpty { null })
                put("sortOrder", sortOrder.coerceIn(0L, 10_000L))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMenuItem(
        itemId: String,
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
        customImagePath: String?
    ): Result<Unit> {
        var path = "users/unauthenticated/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Menu item ID is required" }
            val cleanEn = nameEn.trim().take(100)
            val cleanUr = nameUr.trim().ifEmpty { cleanEn }.take(120)
            require(cleanEn.isNotEmpty()) { "Dish name is required" }
            require(fullPrice in 0L..500_000L) { "Invalid full price" }

            val docRef = menuCol(uid).document(itemId)
            path = docRef.path
            val updates = mapOf<String, Any?>(
                "nameEn" to cleanEn,
                "nameUr" to cleanUr,
                "category" to category.key,
                "descriptionEn" to descriptionEn?.trim()?.take(300)?.ifEmpty { null },
                "descriptionUr" to descriptionUr?.trim()?.take(300)?.ifEmpty { null },
                "fullPrice" to fullPrice,
                "halfPrice" to halfPrice?.takeIf { it > 0L },
                "priceConfirmed" to priceConfirmed,
                "featuredSpecial" to featuredSpecial,
                "available" to available,
                "imageKey" to imageKey.trim().take(80).ifEmpty { "chicken_karahi" },
                "customImagePath" to customImagePath?.trim()?.take(500)?.ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSpecial(itemId: String, featuredSpecial: Boolean): Result<Unit> {
        var path = "users/unauthenticated/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = menuCol(uid).document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "featuredSpecial" to featuredSpecial,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(itemId: String, available: Boolean): Result<Unit> {
        var path = "users/unauthenticated/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = menuCol(uid).document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> {
        var path = "users/unauthenticated/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = menuCol(uid).document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOMER ORDERS & WAITER STATUS UPDATES ---

    suspend fun submitOrder(
        tableNumber: String,
        customerName: String?,
        notes: String?,
        cartEntries: List<CartEntry>,
        source: OrderSource
    ): Result<String> {
        var path = "users/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            val cleanTable = tableNumber.trim().take(30)
            require(cleanTable.isNotEmpty()) { "Table number is required" }
            require(cartEntries.isNotEmpty()) { "Order must contain at least one item" }

            val boundedEntries = cartEntries.take(50)
            val lineMaps = boundedEntries.map { entry ->
                OrderLineItem(
                    itemId = entry.menuItem.id,
                    nameEn = entry.menuItem.nameEn,
                    nameUr = entry.menuItem.nameUr,
                    portion = entry.portion.key,
                    unitPrice = entry.unitPrice,
                    quantity = entry.quantity.toLong()
                ).toMap()
            }
            val itemCount = boundedEntries.sumOf { it.quantity.toLong() }.coerceIn(1L, 500L)
            val totalAmount = boundedEntries.sumOf { it.lineTotal }.coerceIn(0L, 5_000_000L)
            val orderNumber = "SH-${Random.nextInt(1000, 9999)}"

            val docRef = ordersCol(uid).document()
            path = docRef.path
            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("orderNumber", orderNumber)
                put("tableNumber", cleanTable)
                put("customerName", customerName?.trim()?.take(80)?.ifEmpty { null })
                put("notes", notes?.trim()?.take(300)?.ifEmpty { null })
                put("status", OrderStatus.PENDING.key)
                put("items", lineMaps)
                put("itemCount", itemCount)
                put("totalAmount", totalAmount)
                put("source", source.key)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        assignedWaiterName: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val docRef = ordersCol(uid).document(orderId)
            path = docRef.path
            val updates = if (!assignedWaiterName.isNullOrBlank()) {
                mapOf(
                    "status" to newStatus.key,
                    "assignedWaiterName" to assignedWaiterName.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "status" to newStatus.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        var path = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val docRef = ordersCol(uid).document(orderId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- WAITER STAFF MANAGEMENT ---

    suspend fun addWaiter(
        name: String,
        staffCode: String,
        phone: String?,
        shift: WaiterShift
    ): Result<Unit> {
        var path = "users/unauthenticated/waiters"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanCode = staffCode.trim().take(24)
            require(cleanName.isNotEmpty()) { "Waiter name is required" }
            require(cleanCode.length >= 2) { "Staff code must be at least 2 characters" }

            val docRef = waitersCol(uid).document()
            path = docRef.path
            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("name", cleanName)
                put("staffCode", cleanCode)
                put("phone", phone?.trim()?.take(30)?.ifEmpty { null })
                put("shift", shift.key)
                put("active", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWaiterActive(waiterId: String, active: Boolean): Result<Unit> {
        var path = "users/unauthenticated/waiters/$waiterId"
        return try {
            val uid = requireUserId()
            require(waiterId.isNotBlank())
            val docRef = waitersCol(uid).document(waiterId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWaiter(waiterId: String): Result<Unit> {
        var path = "users/unauthenticated/waiters/$waiterId"
        return try {
            val uid = requireUserId()
            require(waiterId.isNotBlank())
            val docRef = waitersCol(uid).document(waiterId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOMER FEEDBACK & RATINGS (SERVED ORDERS) ---

    suspend fun submitFeedback(
        order: RestaurantOrder,
        rating: Int,
        comment: String?,
        customerName: String?
    ): Result<Unit> {
        var path = "users/unauthenticated/feedback/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Order ID is required" }
            require(order.parsedStatus() == OrderStatus.SERVED) { "Only served orders can be rated" }
            val boundedRating = rating.coerceIn(1, 5).toLong()

            val summary = order.parsedItems()
                .joinToString(", ") { "${it.quantity}× ${it.nameEn}" }
                .take(300)
                .ifEmpty { null }

            val docRef = feedbackCol(uid).document(order.id)
            path = docRef.path
            val payload = buildMap<String, Any?> {
                put("userId", uid)
                put("orderId", order.id)
                put("orderNumber", order.orderNumber.take(24))
                put("tableNumber", order.tableNumber.take(30))
                put(
                    "customerName",
                    (customerName?.trim()?.ifEmpty { null } ?: order.customerName?.trim()?.ifEmpty { null })
                        ?.take(80)
                )
                put("rating", boundedRating)
                put("comment", comment?.trim()?.take(500)?.ifEmpty { null })
                put("itemsSummary", summary)
                put("createdAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedback(feedbackId: String): Result<Unit> {
        var path = "users/unauthenticated/feedback/$feedbackId"
        return try {
            val uid = requireUserId()
            require(feedbackId.isNotBlank())
            val docRef = feedbackCol(uid).document(feedbackId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
