package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DefaultBusinessDetails {
    const val SHOP_NAME = "காமராஜ் பில்டிங் மெட்டீரியல் & சப்ளையர்ஸ்"
    const val ADDRESS = "Near Udayar Theru Arch, Koovathur"
    const val PHONE = "8012637218"
    const val OWNER_NAME = "Thambi Ira. Govindarajan"
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "profile",
    val shopName: String = DefaultBusinessDetails.SHOP_NAME,
    val address: String = DefaultBusinessDetails.ADDRESS,
    val phone: String = DefaultBusinessDetails.PHONE,
    val ownerName: String = DefaultBusinessDetails.OWNER_NAME,
    val ownerPhotoBase64: String? = null,
    val nextBillNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "other",
    val unit: String = "pieces",
    val buyPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stockQuantity: Double = 0.0,
    val lowStockAlertLevel: Double = 10.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun needsRestock(): Boolean = stockQuantity <= lowStockAlertLevel
}

@Keep
@IgnoreExtraProperties
data class BillLineItem(
    val materialId: String = "",
    val materialName: String = "",
    val unit: String = "",
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0,
    val buyPrice: Double = 0.0,
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "materialId" to materialId,
        "materialName" to materialName,
        "unit" to unit,
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "buyPrice" to buyPrice,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class BillRecord(
    @DocumentId val id: String = "",
    val billNumber: Long = 1L,
    val billDate: String = todayDateString(),
    val customerMobile: String = "",
    val items: List<BillLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val transportCharge: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paidAmount: Double = 0.0,
    val creditBalance: Double = 0.0,
    val deliveryStatus: String = DELIVERY_WAITING,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DELIVERY_WAITING = "WAITING"
        const val DELIVERY_COMPLETED = "COMPLETED"
    }
}

@Keep
@IgnoreExtraProperties
data class CollectionRecord(
    @DocumentId val id: String = "",
    val billId: String = "",
    val billNumber: Long = 1L,
    val customerMobile: String = "",
    val collectionDate: String = todayDateString(),
    val amount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val purchaseDate: String = todayDateString(),
    val supplierName: String = "",
    val supplierPhone: String = "",
    val materialId: String = "",
    val materialName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "",
    val unitBuyPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val expenseDate: String = todayDateString(),
    val category: String = "Labour",
    val amount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StandardMaterialPreset(
    val name: String,
    val tamilLabel: String,
    val category: String,
    val suggestedUnit: String,
    val defaultLowStock: Double
)

object MaterialCatalog {
    val standardPresets: List<StandardMaterialPreset> = listOf(
        StandardMaterialPreset("Sengal (Bricks)", "செங்கல்", "sengal", "pieces", 500.0),
        StandardMaterialPreset("M Sand", "எம் சாண்ட்", "m_sand", "units", 5.0),
        StandardMaterialPreset("Free Sand", "ஃப்ரீ சாண்ட்", "free_sand", "units", 5.0),
        StandardMaterialPreset("Jalli Kal", "ஜல்லி கல்", "jalli_kal", "units", 5.0),
        StandardMaterialPreset("Steel", "ஸ்டீல்", "steel", "kg", 200.0),
        StandardMaterialPreset("Cement ACC", "சிமெண்ட் ACC", "cement", "bags", 25.0),
        StandardMaterialPreset("Cement UltraTech", "சிமெண்ட் UltraTech", "cement", "bags", 25.0),
        StandardMaterialPreset("Cement Dalmia", "சிமெண்ட் Dalmia", "cement", "bags", 25.0)
    )

    val quickUnitShortcuts: List<String> = listOf(
        "pieces", "bags", "units", "loads", "kg", "ton", "cft", "brass"
    )

    val expenseCategories: List<String> = listOf(
        "Labour", "Diesel / Fuel", "Loading & Unloading", "Shop Rent", "Electricity", "Maintenance", "Other"
    )

    val showcaseTiles: List<Triple<String, String, String>> = listOf(
        Triple("sengal", "Sengal", "செங்கல்"),
        Triple("m_sand", "M Sand", "எம் சாண்ட்"),
        Triple("free_sand", "Free Sand", "ஃப்ரீ சாண்ட்"),
        Triple("jalli_kal", "Jalli Kal", "ஜல்லி கல்"),
        Triple("steel", "Steel", "ஸ்டீல்"),
        Triple("cement", "Cement", "சிமெண்ட்")
    )
}

fun todayDateString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

fun formatRupees(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        minimumFractionDigits = 0
    }
    return "₹${formatter.format(amount)}"
}

fun formatQty(qty: Double): String {
    return if (qty % 1.0 == 0.0) {
        qty.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
    }
}

fun isValidTenDigitMobile(mobile: String): Boolean {
    return mobile.length == 10 && mobile.all { it.isDigit() }
}
