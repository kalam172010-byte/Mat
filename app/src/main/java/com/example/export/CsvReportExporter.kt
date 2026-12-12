package com.example.export

import android.content.Context
import android.net.Uri
import com.example.data.BillRecord
import com.example.data.CollectionRecord
import com.example.data.ExpenseRecord
import com.example.data.MaterialItem
import com.example.data.PurchaseRecord
import com.example.data.ShopProfile
import com.example.data.formatQty
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object CsvReportExporter {

    fun buildReportCsv(
        shop: ShopProfile,
        startDate: String,
        endDate: String,
        bills: List<BillRecord>,
        collections: List<CollectionRecord>,
        purchases: List<PurchaseRecord>,
        expenses: List<ExpenseRecord>,
        materials: List<MaterialItem>
    ): String {
        val sb = StringBuilder()
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""

        val totalSales = bills.sumOf { it.grandTotal }
        val totalCollected = bills.sumOf { it.paidAmount } + collections.sumOf { it.amount }
        val cogs = bills.sumOf { b -> b.items.sumOf { it.quantity * it.buyPrice } }
        val grossMargin = totalSales - cogs
        val totalExpenses = expenses.sumOf { it.amount }
        val netProfit = grossMargin - totalExpenses
        val stockValue = materials.sumOf { it.stockQuantity * it.buyPrice }
        val customerDues = bills.sumOf { it.creditBalance }

        sb.appendLine("${esc(shop.shopName)},${esc("Report Period: $startDate to $endDate")}")
        sb.appendLine()
        sb.appendLine("SUMMARY METRIC,AMOUNT (INR)")
        sb.appendLine("Total Sales,$totalSales")
        sb.appendLine("Total Collections,$totalCollected")
        sb.appendLine("Gross Margin,$grossMargin")
        sb.appendLine("Total Expenses,$totalExpenses")
        sb.appendLine("Net Profit,$netProfit")
        sb.appendLine("Customer Dues (in period),$customerDues")
        sb.appendLine("Current Stock Value (Buy),$stockValue")
        sb.appendLine()

        // Material-wise sales preserving manual units
        sb.appendLine("MATERIAL-WISE SALES")
        sb.appendLine("Material,Quantity,Unit,Sales Amount,Estimated Margin")
        data class MatAgg(val name: String, val unit: String, var qty: Double, var rev: Double, var cost: Double)
        val aggMap = linkedMapOf<String, MatAgg>()
        for (bill in bills) {
            for (item in bill.items) {
                val key = "${item.materialName}__${item.unit}"
                val entry = aggMap.getOrPut(key) { MatAgg(item.materialName, item.unit, 0.0, 0.0, 0.0) }
                entry.qty += item.quantity
                entry.rev += item.lineTotal
                entry.cost += item.quantity * item.buyPrice
            }
        }
        for (entry in aggMap.values) {
            sb.appendLine("${esc(entry.name)},${formatQty(entry.qty)},${esc(entry.unit)},${entry.rev},${entry.rev - entry.cost}")
        }
        sb.appendLine()

        // Bills detail (Customer Mobile only, NO customer name)
        sb.appendLine("BILLS")
        sb.appendLine("Bill No,Date,Customer Mobile,Items,Subtotal,Discount,Transport,Grand Total,Paid,Credit Balance,Delivery Status")
        for (b in bills) {
            val itemsStr = b.items.joinToString(" | ") { "${it.materialName} (${formatQty(it.quantity)} ${it.unit})" }
            sb.appendLine("${b.billNumber},${b.billDate},${b.customerMobile},${esc(itemsStr)},${b.subtotal},${b.discount},${b.transportCharge},${b.grandTotal},${b.paidAmount},${b.creditBalance},${b.deliveryStatus}")
        }
        sb.appendLine()

        // Purchases
        sb.appendLine("PURCHASES")
        sb.appendLine("Date,Supplier,Phone,Material,Quantity,Unit,Unit Buy Price,Total,Paid,Supplier Due")
        for (p in purchases) {
            sb.appendLine("${p.purchaseDate},${esc(p.supplierName)},${esc(p.supplierPhone)},${esc(p.materialName)},${formatQty(p.quantity)},${esc(p.unit)},${p.unitBuyPrice},${p.totalAmount},${p.paidAmount},${p.dueAmount}")
        }
        sb.appendLine()

        // Expenses
        sb.appendLine("EXPENSES")
        sb.appendLine("Date,Category,Amount,Note")
        for (e in expenses) {
            sb.appendLine("${e.expenseDate},${esc(e.category)},${e.amount},${esc(e.note)}")
        }

        return sb.toString()
    }

    fun writeCsvToUri(context: Context, uri: Uri, csvContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                // Write UTF-8 BOM so Excel displays Tamil script accurately
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                    writer.write(csvContent)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
