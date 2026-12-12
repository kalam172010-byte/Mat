package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillLineItem
import com.example.data.BillRecord
import com.example.data.BusinessRepository
import com.example.data.CollectionRecord
import com.example.data.ExpenseRecord
import com.example.data.MaterialItem
import com.example.data.PurchaseRecord
import com.example.data.ShopProfile
import com.example.data.formatQty
import com.example.data.todayDateString
import com.example.widget.WidgetTodaySnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomerSummary(
    val customerMobile: String,
    val totalBilled: Double,
    val totalPaid: Double,
    val totalDue: Double,
    val billCount: Int,
    val unpaidBills: List<BillRecord>
)

data class BusinessData(
    val shopProfile: ShopProfile = ShopProfile(),
    val materials: List<MaterialItem> = emptyList(),
    val bills: List<BillRecord> = emptyList(),
    val collections: List<CollectionRecord> = emptyList(),
    val purchases: List<PurchaseRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList()
) {
    val today: String get() = todayDateString()

    val todayBills: List<BillRecord>
        get() = bills.filter { it.billDate == today }

    val todaySales: Double
        get() = todayBills.sumOf { it.grandTotal }

    val todayCollections: Double
        get() = todayBills.sumOf { it.paidAmount } +
            collections.filter { it.collectionDate == today }.sumOf { it.amount }

    val todayExpenses: Double
        get() = expenses.filter { it.expenseDate == today }.sumOf { it.amount }

    val lowStockMaterials: List<MaterialItem>
        get() = materials.filter { it.needsRestock() }

    val waitingDeliveries: List<BillRecord>
        get() = bills.filter { it.deliveryStatus == BillRecord.DELIVERY_WAITING }

    val completedDeliveries: List<BillRecord>
        get() = bills.filter { it.deliveryStatus == BillRecord.DELIVERY_COMPLETED }

    val customerSummaries: List<CustomerSummary>
        get() = bills.groupBy { it.customerMobile }
            .map { (mobile, custBills) ->
                val billed = custBills.sumOf { it.grandTotal }
                val paid = custBills.sumOf { it.paidAmount }
                val due = custBills.sumOf { it.creditBalance }
                CustomerSummary(
                    customerMobile = mobile,
                    totalBilled = billed,
                    totalPaid = paid,
                    totalDue = due,
                    billCount = custBills.size,
                    unpaidBills = custBills.filter { it.creditBalance > 0.0 }
                )
            }
            .sortedByDescending { it.totalDue }

    val totalStockBuyValue: Double
        get() = materials.sumOf { it.stockQuantity * it.buyPrice }

    val totalStockSellValue: Double
        get() = materials.sumOf { it.stockQuantity * it.sellPrice }

    val totalSupplierDues: Double
        get() = purchases.sumOf { it.dueAmount }
}

sealed interface BusinessUiState {
    data object Loading : BusinessUiState
    data class Success(val data: BusinessData) : BusinessUiState
    data class Error(val message: String) : BusinessUiState
}

class BusinessViewModel(
    private val repository: BusinessRepository,
    private val currentUserId: String,
    private val onSyncWidget: (WidgetTodaySnapshot) -> Unit
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureShopProfile(currentUserId)
        }
    }

    private val firstThreeFlow = combine(
        repository.observeShopProfile(currentUserId),
        repository.observeMaterials(currentUserId),
        repository.observeBills(currentUserId)
    ) { shop, mats, bills -> Triple(shop, mats, bills) }

    private val lastThreeFlow = combine(
        repository.observeCollections(currentUserId),
        repository.observePurchases(currentUserId),
        repository.observeExpenses(currentUserId)
    ) { cols, purs, exps -> Triple(cols, purs, exps) }

    val uiState: StateFlow<BusinessUiState> = combine(firstThreeFlow, lastThreeFlow) { a, b ->
        BusinessData(
            shopProfile = a.first,
            materials = a.second,
            bills = a.third,
            collections = b.first,
            purchases = b.second,
            expenses = b.third
        )
    }
        .onEach { data ->
            val restockLines = data.lowStockMaterials.take(6).map { mat ->
                "• ${mat.name}: ${formatQty(mat.stockQuantity)} ${mat.unit} left"
            }
            onSyncWidget(
                WidgetTodaySnapshot(
                    shopName = data.shopProfile.shopName,
                    todaySales = data.todaySales,
                    todayCollected = data.todayCollections,
                    deliveriesWaiting = data.waitingDeliveries.size,
                    lowStockCount = data.lowStockMaterials.size,
                    restockLines = restockLines,
                    dateLabel = data.today
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing business data", rootError)
            throw rootError
        }
        .let { stream ->
            stream
                .let { flowData ->
                    kotlinx.coroutines.flow.flow<BusinessUiState> {
                        try {
                            flowData.collect { emit(BusinessUiState.Success(it)) }
                        } catch (e: CancellationException) {
                            val firestoreError = generateSequence(e as Throwable) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null) throw e
                            emit(BusinessUiState.Error(firestoreError.message ?: "Unable to sync business data"))
                        } catch (e: Exception) {
                            emit(BusinessUiState.Error(e.localizedMessage ?: "Unable to sync business data"))
                        }
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BusinessUiState.Loading
        )

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun updateShopProfile(
        shopName: String,
        address: String,
        phone: String,
        ownerName: String,
        ownerPhotoBase64: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateShopProfile(
                currentUserId, shopName, address, phone, ownerName, ownerPhotoBase64
            )
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "Shop details saved"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save shop details"
            }
        }
    }

    fun addMaterial(
        name: String,
        category: String,
        unit: String,
        buyPrice: Double,
        sellPrice: Double,
        stockQuantity: Double,
        lowStockAlertLevel: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addMaterial(
                currentUserId, name, category, unit, buyPrice, sellPrice, stockQuantity, lowStockAlertLevel
            )
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "$name added"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not add material"
            }
        }
    }

    fun updateMaterial(
        materialId: String,
        name: String,
        category: String,
        unit: String,
        buyPrice: Double,
        sellPrice: Double,
        stockQuantity: Double,
        lowStockAlertLevel: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateMaterial(
                currentUserId, materialId, name, category, unit, buyPrice, sellPrice, stockQuantity, lowStockAlertLevel
            )
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "$name updated"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not update material"
            }
        }
    }

    fun deleteMaterial(material: MaterialItem) {
        viewModelScope.launch {
            val result = repository.deleteMaterial(currentUserId, material.id)
            result.onSuccess {
                _toastMessage.value = "${material.name} deleted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not delete material"
            }
        }
    }

    fun createBill(
        billDate: String,
        customerMobile: String,
        items: List<BillLineItem>,
        discount: Double,
        transportCharge: Double,
        paidAmount: Double,
        deliveryStatus: String,
        currentMaterials: List<MaterialItem>,
        currentNextBillNumber: Long,
        onCreated: (BillRecord) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createBill(
                userId = currentUserId,
                billDate = billDate,
                customerMobile = customerMobile,
                items = items,
                discount = discount,
                transportCharge = transportCharge,
                paidAmount = paidAmount,
                deliveryStatus = deliveryStatus,
                currentMaterials = currentMaterials,
                currentNextBillNumber = currentNextBillNumber
            )
            _isSaving.value = false
            result.onSuccess { created ->
                _toastMessage.value = "Bill #${created.billNumber} saved & stock updated"
                onCreated(created)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save bill"
            }
        }
    }

    fun deleteBill(bill: BillRecord, currentMaterials: List<MaterialItem>) {
        viewModelScope.launch {
            val result = repository.deleteBill(currentUserId, bill, currentMaterials)
            result.onSuccess {
                _toastMessage.value = "Bill #${bill.billNumber} deleted & stock restored"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not delete bill"
            }
        }
    }

    fun markDeliveryCompleted(billId: String) {
        viewModelScope.launch {
            val result = repository.markDeliveryCompleted(currentUserId, billId)
            result.onSuccess {
                _toastMessage.value = "Delivery marked completed"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not update delivery"
            }
        }
    }

    fun recordCollection(
        bill: BillRecord,
        amount: Double,
        collectionDate: String,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.recordCollection(currentUserId, bill, amount, collectionDate, note)
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "Collection recorded"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not record collection"
            }
        }
    }

    fun addPurchase(
        purchaseDate: String,
        supplierName: String,
        supplierPhone: String,
        material: MaterialItem?,
        materialName: String,
        quantity: Double,
        unit: String,
        unitBuyPrice: Double,
        paidAmount: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addPurchase(
                currentUserId,
                purchaseDate,
                supplierName,
                supplierPhone,
                material,
                materialName,
                quantity,
                unit,
                unitBuyPrice,
                paidAmount
            )
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "Purchase saved & stock increased"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save purchase"
            }
        }
    }

    fun paySupplierDue(purchase: PurchaseRecord, paymentAmount: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.paySupplierDue(currentUserId, purchase, paymentAmount)
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "Supplier payment recorded"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not update supplier due"
            }
        }
    }

    fun deletePurchase(purchase: PurchaseRecord) {
        viewModelScope.launch {
            val result = repository.deletePurchase(currentUserId, purchase.id)
            result.onSuccess {
                _toastMessage.value = "Purchase deleted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not delete purchase"
            }
        }
    }

    fun addExpense(
        expenseDate: String,
        category: String,
        amount: Double,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addExpense(currentUserId, expenseDate, category, amount, note)
            _isSaving.value = false
            result.onSuccess {
                _toastMessage.value = "Expense added"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save expense"
            }
        }
    }

    fun deleteExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            val result = repository.deleteExpense(currentUserId, expense.id)
            result.onSuccess {
                _toastMessage.value = "Expense deleted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not delete expense"
            }
        }
    }

    private companion object {
        const val TAG = "BusinessViewModel"
    }
}
