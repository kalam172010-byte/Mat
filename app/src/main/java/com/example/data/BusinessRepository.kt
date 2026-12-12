package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class BusinessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(resolveDatabaseId(context.applicationContext))
    )

    companion object {
        private const val FALLBACK_DATABASE_ID =
            "ai-studio-android-kamarajm-adf2e8e6-cb18-46c7-bb59-31f5c21067e5"

        fun resolveDatabaseId(context: Context): String {
            val resId = context.resources.getIdentifier(
                "firestore_database_id",
                "string",
                context.packageName
            )
            if (resId == 0) return FALLBACK_DATABASE_ID
            return runCatching { context.getString(resId) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: FALLBACK_DATABASE_ID
        }
    }

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Real-time Observers ---

    fun observeShopProfile(userId: String): Flow<ShopProfile> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/shop/profile"
        emitAll(
            userDoc(uid).collection("shop").document("profile")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: ShopProfile()
                    } else {
                        ShopProfile()
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMaterials(userId: String): Flow<List<MaterialItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/materials"
        emitAll(
            userDoc(uid).collection("materials")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MaterialItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBills(userId: String): Flow<List<BillRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/bills"
        emitAll(
            userDoc(uid).collection("bills")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BillRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<BillRecord> { it.billDate }
                                .thenByDescending { it.billNumber }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCollections(userId: String): Flow<List<CollectionRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/collections"
        emitAll(
            userDoc(uid).collection("collections")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CollectionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.collectionDate }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePurchases(userId: String): Flow<List<PurchaseRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/purchases"
        emitAll(
            userDoc(uid).collection("purchases")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.purchaseDate }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeExpenses(userId: String): Flow<List<ExpenseRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/expenses"
        emitAll(
            userDoc(uid).collection("expenses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.expenseDate }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- Shop Profile ---

    suspend fun ensureShopProfile(userId: String): Result<Unit> {
        val path = "users/$userId/shop/profile"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("shop").document("profile")
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "shopName" to DefaultBusinessDetails.SHOP_NAME,
                    "address" to DefaultBusinessDetails.ADDRESS,
                    "phone" to DefaultBusinessDetails.PHONE,
                    "ownerName" to DefaultBusinessDetails.OWNER_NAME,
                    "nextBillNumber" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(
        userId: String,
        shopName: String,
        address: String,
        phone: String,
        ownerName: String,
        ownerPhotoBase64: String?
    ): Result<Unit> {
        val path = "users/$userId/shop/profile"
        return try {
            val uid = requireUserId(userId)
            val cleanShopName = shopName.trim().take(120)
            require(cleanShopName.isNotEmpty()) { "Shop name is required." }
            val ref = userDoc(uid).collection("shop").document("profile")
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "shopName" to cleanShopName,
                    "address" to address.trim().take(200),
                    "phone" to phone.trim().take(20),
                    "ownerName" to ownerName.trim().take(100),
                    "nextBillNumber" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!ownerPhotoBase64.isNullOrBlank()) {
                    payload["ownerPhotoBase64"] = ownerPhotoBase64.take(180000)
                }
                ref.set(payload).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "shopName" to cleanShopName,
                    "address" to address.trim().take(200),
                    "phone" to phone.trim().take(20),
                    "ownerName" to ownerName.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!ownerPhotoBase64.isNullOrBlank()) {
                    updateMap["ownerPhotoBase64"] = ownerPhotoBase64.take(180000)
                }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Materials ---

    suspend fun addMaterial(
        userId: String,
        name: String,
        category: String,
        unit: String,
        buyPrice: Double,
        sellPrice: Double,
        stockQuantity: Double,
        lowStockAlertLevel: Double
    ): Result<String> {
        var path = "users/$userId/materials"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            val cleanUnit = unit.trim().take(40)
            require(cleanName.isNotEmpty()) { "Material name is required." }
            require(cleanUnit.isNotEmpty()) { "Unit is required." }
            val ref = userDoc(uid).collection("materials").document()
            path = ref.path
            val validCat = if (category in setOf("sengal", "m_sand", "free_sand", "jalli_kal", "steel", "cement", "other")) {
                category
            } else {
                "other"
            }
            val payload = mapOf(
                "name" to cleanName,
                "category" to validCat,
                "unit" to cleanUnit,
                "buyPrice" to max(0.0, buyPrice),
                "sellPrice" to max(0.0, sellPrice),
                "stockQuantity" to max(0.0, stockQuantity),
                "lowStockAlertLevel" to max(0.0, lowStockAlertLevel),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMaterial(
        userId: String,
        materialId: String,
        name: String,
        category: String,
        unit: String,
        buyPrice: Double,
        sellPrice: Double,
        stockQuantity: Double,
        lowStockAlertLevel: Double
    ): Result<Unit> {
        val path = "users/$userId/materials/$materialId"
        return try {
            val uid = requireUserId(userId)
            require(materialId.isNotBlank()) { "Material ID is required." }
            val cleanName = name.trim().take(100)
            val cleanUnit = unit.trim().take(40)
            require(cleanName.isNotEmpty()) { "Material name is required." }
            require(cleanUnit.isNotEmpty()) { "Unit is required." }
            val validCat = if (category in setOf("sengal", "m_sand", "free_sand", "jalli_kal", "steel", "cement", "other")) {
                category
            } else {
                "other"
            }
            userDoc(uid).collection("materials").document(materialId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "category" to validCat,
                        "unit" to cleanUnit,
                        "buyPrice" to max(0.0, buyPrice),
                        "sellPrice" to max(0.0, sellPrice),
                        "stockQuantity" to max(0.0, stockQuantity),
                        "lowStockAlertLevel" to max(0.0, lowStockAlertLevel),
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

    suspend fun deleteMaterial(userId: String, materialId: String): Result<Unit> {
        val path = "users/$userId/materials/$materialId"
        return try {
            val uid = requireUserId(userId)
            require(materialId.isNotBlank()) { "Material ID is required." }
            userDoc(uid).collection("materials").document(materialId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Multi-Item Billing with Automatic Stock Reduction ---

    suspend fun createBill(
        userId: String,
        billDate: String,
        customerMobile: String,
        items: List<BillLineItem>,
        discount: Double,
        transportCharge: Double,
        paidAmount: Double,
        deliveryStatus: String,
        currentMaterials: List<MaterialItem>,
        currentNextBillNumber: Long
    ): Result<BillRecord> {
        var path = "users/$userId/bills"
        return try {
            val uid = requireUserId(userId)
            require(isValidTenDigitMobile(customerMobile)) { "Enter a valid 10-digit customer mobile number." }
            require(items.isNotEmpty() && items.size <= 50) { "Add at least one material to the bill." }

            // Ensure shop profile exists so we can increment nextBillNumber cleanly
            val profileRef = userDoc(uid).collection("shop").document("profile")
            val profileSnap = profileRef.get().await()
            val billNum = if (profileSnap.exists()) {
                max(1L, profileSnap.getLong("nextBillNumber") ?: currentNextBillNumber)
            } else {
                ensureShopProfile(uid)
                1L
            }

            val subtotal = items.sumOf { it.lineTotal }
            val safeDiscount = max(0.0, discount)
            val safeTransport = max(0.0, transportCharge)
            val grandTotal = max(0.0, subtotal - safeDiscount + safeTransport)
            val safePaid = max(0.0, paidAmount)
            val creditBalance = max(0.0, grandTotal - safePaid)
            val safeDelivery = if (deliveryStatus == BillRecord.DELIVERY_COMPLETED) {
                BillRecord.DELIVERY_COMPLETED
            } else {
                BillRecord.DELIVERY_WAITING
            }

            val billRef = userDoc(uid).collection("bills").document()
            path = billRef.path

            val batch = db.batch()
            val billPayload = mapOf(
                "billNumber" to billNum,
                "billDate" to billDate,
                "customerMobile" to customerMobile,
                "items" to items.map { it.toMap() },
                "subtotal" to subtotal,
                "discount" to safeDiscount,
                "transportCharge" to safeTransport,
                "grandTotal" to grandTotal,
                "paidAmount" to safePaid,
                "creditBalance" to creditBalance,
                "deliveryStatus" to safeDelivery,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(billRef, billPayload)

            batch.update(
                profileRef,
                mapOf(
                    "nextBillNumber" to (billNum + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Aggregate quantities per materialId and deduct stock automatically
            val materialsById = currentMaterials.associateBy { it.id }
            val qtyByMatId = mutableMapOf<String, Double>()
            for (line in items) {
                if (line.materialId.isNotBlank() && materialsById.containsKey(line.materialId)) {
                    qtyByMatId[line.materialId] = (qtyByMatId[line.materialId] ?: 0.0) + line.quantity
                }
            }
            for ((matId, deducted) in qtyByMatId) {
                val mat = materialsById[matId] ?: continue
                val updatedStock = max(0.0, mat.stockQuantity - deducted)
                val matRef = userDoc(uid).collection("materials").document(matId)
                batch.update(
                    matRef,
                    mapOf(
                        "stockQuantity" to updatedStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()

            Result.success(
                BillRecord(
                    id = billRef.id,
                    billNumber = billNum,
                    billDate = billDate,
                    customerMobile = customerMobile,
                    items = items,
                    subtotal = subtotal,
                    discount = safeDiscount,
                    transportCharge = safeTransport,
                    grandTotal = grandTotal,
                    paidAmount = safePaid,
                    creditBalance = creditBalance,
                    deliveryStatus = safeDelivery
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBill(
        userId: String,
        bill: BillRecord,
        currentMaterials: List<MaterialItem>
    ): Result<Unit> {
        val path = "users/$userId/bills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Bill ID is required." }
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("bills").document(bill.id))

            // Restore deducted stock when a bill is deleted
            val materialsById = currentMaterials.associateBy { it.id }
            val qtyByMatId = mutableMapOf<String, Double>()
            for (line in bill.items) {
                if (line.materialId.isNotBlank() && materialsById.containsKey(line.materialId)) {
                    qtyByMatId[line.materialId] = (qtyByMatId[line.materialId] ?: 0.0) + line.quantity
                }
            }
            for ((matId, restored) in qtyByMatId) {
                val mat = materialsById[matId] ?: continue
                val matRef = userDoc(uid).collection("materials").document(matId)
                batch.update(
                    matRef,
                    mapOf(
                        "stockQuantity" to (mat.stockQuantity + restored),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markDeliveryCompleted(userId: String, billId: String): Result<Unit> {
        val path = "users/$userId/bills/$billId"
        return try {
            val uid = requireUserId(userId)
            require(billId.isNotBlank()) { "Bill ID is required." }
            userDoc(uid).collection("bills").document(billId)
                .update(
                    mapOf(
                        "deliveryStatus" to BillRecord.DELIVERY_COMPLETED,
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

    // --- Customer Credit Collections ---

    suspend fun recordCollection(
        userId: String,
        bill: BillRecord,
        amount: Double,
        collectionDate: String,
        note: String
    ): Result<Unit> {
        val path = "users/$userId/collections"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Bill ID is required." }
            require(amount > 0.0) { "Collection amount must be greater than zero." }
            val newPaid = bill.paidAmount + amount
            val newCredit = max(0.0, bill.grandTotal - newPaid)

            val batch = db.batch()
            val billRef = userDoc(uid).collection("bills").document(bill.id)
            batch.update(
                billRef,
                mapOf(
                    "paidAmount" to newPaid,
                    "creditBalance" to newCredit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val colRef = userDoc(uid).collection("collections").document()
            batch.set(
                colRef,
                mapOf(
                    "billId" to bill.id,
                    "billNumber" to bill.billNumber,
                    "customerMobile" to bill.customerMobile,
                    "collectionDate" to collectionDate,
                    "amount" to amount,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Purchases (Stock-In & Supplier Dues) ---

    suspend fun addPurchase(
        userId: String,
        purchaseDate: String,
        supplierName: String,
        supplierPhone: String,
        material: MaterialItem?,
        materialName: String,
        quantity: Double,
        unit: String,
        unitBuyPrice: Double,
        paidAmount: Double
    ): Result<Unit> {
        var path = "users/$userId/purchases"
        return try {
            val uid = requireUserId(userId)
            val cleanSupplier = supplierName.trim().take(100)
            val cleanMaterialName = (material?.name ?: materialName).trim().take(100)
            val cleanUnit = unit.trim().take(40)
            require(cleanSupplier.isNotEmpty()) { "Supplier name is required." }
            require(cleanMaterialName.isNotEmpty()) { "Material name is required." }
            require(cleanUnit.isNotEmpty()) { "Unit is required." }
            require(quantity > 0.0) { "Quantity must be greater than zero." }

            val safeBuyPrice = max(0.0, unitBuyPrice)
            val totalAmount = quantity * safeBuyPrice
            val safePaid = max(0.0, paidAmount)
            val dueAmount = max(0.0, totalAmount - safePaid)

            val batch = db.batch()
            val purRef = userDoc(uid).collection("purchases").document()
            path = purRef.path
            batch.set(
                purRef,
                mapOf(
                    "purchaseDate" to purchaseDate,
                    "supplierName" to cleanSupplier,
                    "supplierPhone" to supplierPhone.trim().take(20),
                    "materialId" to (material?.id ?: ""),
                    "materialName" to cleanMaterialName,
                    "quantity" to quantity,
                    "unit" to cleanUnit,
                    "unitBuyPrice" to safeBuyPrice,
                    "totalAmount" to totalAmount,
                    "paidAmount" to safePaid,
                    "dueAmount" to dueAmount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Automatically increase stock on linked material
            if (material != null && material.id.isNotBlank()) {
                val matRef = userDoc(uid).collection("materials").document(material.id)
                val updateData = if (safeBuyPrice > 0.0) {
                    mapOf(
                        "stockQuantity" to (material.stockQuantity + quantity),
                        "buyPrice" to safeBuyPrice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "stockQuantity" to (material.stockQuantity + quantity),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                batch.update(matRef, updateData)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun paySupplierDue(
        userId: String,
        purchase: PurchaseRecord,
        paymentAmount: Double
    ): Result<Unit> {
        val path = "users/$userId/purchases/${purchase.id}"
        return try {
            val uid = requireUserId(userId)
            require(purchase.id.isNotBlank()) { "Purchase ID is required." }
            require(paymentAmount > 0.0) { "Payment amount must be greater than zero." }
            val newPaid = purchase.paidAmount + paymentAmount
            val newDue = max(0.0, purchase.totalAmount - newPaid)
            userDoc(uid).collection("purchases").document(purchase.id)
                .update(
                    mapOf(
                        "paidAmount" to newPaid,
                        "dueAmount" to newDue,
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

    suspend fun deletePurchase(userId: String, purchaseId: String): Result<Unit> {
        val path = "users/$userId/purchases/$purchaseId"
        return try {
            val uid = requireUserId(userId)
            require(purchaseId.isNotBlank()) { "Purchase ID is required." }
            userDoc(uid).collection("purchases").document(purchaseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Expenses ---

    suspend fun addExpense(
        userId: String,
        expenseDate: String,
        category: String,
        amount: Double,
        note: String
    ): Result<Unit> {
        var path = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            val cleanCategory = category.trim().take(60)
            require(cleanCategory.isNotEmpty()) { "Expense category is required." }
            require(amount > 0.0) { "Expense amount must be greater than zero." }
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "expenseDate" to expenseDate,
                    "category" to cleanCategory,
                    "amount" to amount,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        val path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            userDoc(uid).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
