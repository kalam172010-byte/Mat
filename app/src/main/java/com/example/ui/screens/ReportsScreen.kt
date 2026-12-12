package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.data.todayDateString
import com.example.export.CsvReportExporter
import com.example.ui.components.ColourfulMoneyCard
import com.example.ui.components.DateFieldButton
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenBright
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.TamilFontFamily
import com.example.viewmodel.BusinessData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class ReportPeriod(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom Dates")
}

@Composable
fun ReportsScreen(
    data: BusinessData,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = remember { todayDateString() }
    var period by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    var customStart by remember { mutableStateOf(firstDayOfMonth()) }
    var customEnd by remember { mutableStateOf(today) }

    val (startDate, endDate) = when (period) {
        ReportPeriod.TODAY -> today to today
        ReportPeriod.THIS_WEEK -> daysAgoString(6) to today
        ReportPeriod.THIS_MONTH -> firstDayOfMonth() to today
        ReportPeriod.CUSTOM -> (if (customStart <= customEnd) customStart else customEnd) to
            (if (customStart <= customEnd) customEnd else customStart)
    }

    val filteredBills = remember(data.bills, startDate, endDate) {
        data.bills.filter { it.billDate in startDate..endDate }
    }
    val filteredCollections = remember(data.collections, startDate, endDate) {
        data.collections.filter { it.collectionDate in startDate..endDate }
    }
    val filteredPurchases = remember(data.purchases, startDate, endDate) {
        data.purchases.filter { it.purchaseDate in startDate..endDate }
    }
    val filteredExpenses = remember(data.expenses, startDate, endDate) {
        data.expenses.filter { it.expenseDate in startDate..endDate }
    }

    val totalSales = filteredBills.sumOf { it.grandTotal }
    val totalCollections = filteredBills.sumOf { it.paidAmount } + filteredCollections.sumOf { it.amount }
    val totalCogs = filteredBills.sumOf { b -> b.items.sumOf { it.quantity * it.buyPrice } }
    val grossMargin = totalSales - totalCogs
    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val netProfit = grossMargin - totalExpenses
    val customerDuesInPeriod = filteredBills.sumOf { it.creditBalance }

    // Material-wise sales preserving manual units
    data class MaterialSalesRow(val name: String, val unit: String, val qty: Double, val sales: Double, val margin: Double)
    val materialSales = remember(filteredBills) {
        val map = linkedMapOf<String, MaterialSalesRow>()
        for (bill in filteredBills) {
            for (item in bill.items) {
                val key = "${item.materialName}__${item.unit}"
                val prev = map[key]
                val lineMargin = item.lineTotal - (item.quantity * item.buyPrice)
                map[key] = if (prev == null) {
                    MaterialSalesRow(item.materialName, item.unit, item.quantity, item.lineTotal, lineMargin)
                } else {
                    prev.copy(
                        qty = prev.qty + item.quantity,
                        sales = prev.sales + item.lineTotal,
                        margin = prev.margin + lineMargin
                    )
                }
            }
        }
        map.values.sortedByDescending { it.sales }
    }

    // Daily sales series for chart
    val dailySeries = remember(filteredBills) {
        filteredBills.groupBy { it.billDate }
            .map { (date, list) -> date to list.sumOf { it.grandTotal } }
            .sortedBy { it.first }
            .takeLast(10)
    }

    // Zero-permission SAF CSV export launcher
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = CsvReportExporter.buildReportCsv(
                shop = data.shopProfile,
                startDate = startDate,
                endDate = endDate,
                bills = filteredBills,
                collections = filteredCollections,
                purchases = filteredPurchases,
                expenses = filteredExpenses,
                materials = data.materials
            )
            val ok = CsvReportExporter.writeCsvToUri(context, uri, csv)
            onNotify(if (ok) "CSV Report saved successfully!" else "Could not save CSV report.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Period Filter Chips
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Business Reports • வியாபார அறிக்கை",
                        fontFamily = TamilFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = GoldenYellow
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p.label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldenYellow,
                                    selectedLabelColor = InkDark,
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                    Text(
                        text = "Period: $startDate to $endDate",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Custom Date Range Pickers
        if (period == ReportPeriod.CUSTOM) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateFieldButton(
                        label = "From Date",
                        dateValue = customStart,
                        onDateSelected = { customStart = it },
                        modifier = Modifier.weight(1f)
                    )
                    DateFieldButton(
                        label = "To Date",
                        dateValue = customEnd,
                        onDateSelected = { customEnd = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Key Metric Cards
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ColourfulMoneyCard(
                        title = "Total Sales",
                        tamilSubtitle = "மொத்த விற்பனை",
                        valueText = formatRupees(totalSales),
                        icon = Icons.Filled.CurrencyRupee,
                        gradientColors = listOf(RoyalBlueDark, RoyalBlueBright),
                        modifier = Modifier.weight(1f)
                    )
                    ColourfulMoneyCard(
                        title = "Collections",
                        tamilSubtitle = "மொத்த வசூல்",
                        valueText = formatRupees(totalCollections),
                        icon = Icons.Filled.AccountBalanceWallet,
                        gradientColors = listOf(Color(0xFF07733B), EmeraldGreenBright),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ColourfulMoneyCard(
                        title = "Net Profit",
                        tamilSubtitle = "நிகர லாபம் (Margin ${formatRupees(grossMargin)})",
                        valueText = formatRupees(netProfit),
                        icon = Icons.Filled.TrendingUp,
                        gradientColors = if (netProfit >= 0) listOf(Color(0xFFB36200), GoldenAmber) else listOf(Color(0xFF8C0D12), FestiveRed),
                        modifier = Modifier.weight(1f)
                    )
                    ColourfulMoneyCard(
                        title = "Stock Value",
                        tamilSubtitle = "இருப்பு மதிப்பு (Buy)",
                        valueText = formatRupees(data.totalStockBuyValue),
                        icon = Icons.Filled.Inventory2,
                        gradientColors = listOf(Color(0xFF1F3A68), Color(0xFF395FA1)),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Summary Strip (Expenses, Customer Dues, Supplier Dues)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, GoldenAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportSummaryLine("Expenses in Period", formatRupees(totalExpenses), FestiveRed)
                        ReportSummaryLine("Customer Dues (Period Bills)", formatRupees(customerDuesInPeriod), FestiveRed)
                        ReportSummaryLine("Supplier Dues (All)", formatRupees(data.totalSupplierDues), RoyalBlueDark)
                        ReportSummaryLine("Stock Potential Sell Value", formatRupees(data.totalStockSellValue), EmeraldGreen)
                    }
                }
            }
        }

        // Daily Sales Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Daily Sales Chart • தினசரி விற்பனை",
                        fontFamily = TamilFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark,
                        fontSize = 15.sp
                    )
                    if (dailySeries.isEmpty()) {
                        Text(
                            text = "No sales recorded in this date range yet.",
                            color = InkMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        val maxVal = dailySeries.maxOf { it.second }.coerceAtLeast(1.0)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val barCount = dailySeries.size
                            val gap = 14f
                            val barWidth = ((size.width - gap * (barCount + 1)) / barCount).coerceAtLeast(16f)
                            val chartBottom = size.height - 8f
                            val usableH = size.height - 24f

                            // Horizontal gridlines
                            for (g in 0..3) {
                                val y = chartBottom - (usableH * g / 3f)
                                drawLine(
                                    color = Color(0xFFE3E8F4),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 2f
                                )
                            }

                            dailySeries.forEachIndexed { idx, (_, amount) ->
                                val ratio = (amount / maxVal).toFloat().coerceIn(0.05f, 1f)
                                val barH = usableH * ratio
                                val x = gap + idx * (barWidth + gap)
                                val topY = chartBottom - barH
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(GoldenYellow, RoyalBlueBright, RoyalBlue)),
                                    topLeft = Offset(x, topY),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            dailySeries.forEach { (date, amt) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = date.takeLast(5),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = formatRupees(amt),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlueDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Material-Wise Sales Breakdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, GoldenAmber),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Material-Wise Sales • பொருள் வாரியான விற்பனை",
                        fontFamily = TamilFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark,
                        fontSize = 15.sp
                    )
                    if (materialSales.isEmpty()) {
                        Text("No materials sold in this range yet.", color = InkMuted, fontSize = 13.sp)
                    } else {
                        materialSales.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.name, fontWeight = FontWeight.Bold, color = InkDark, fontSize = 14.sp)
                                    Text(
                                        text = "Sold: ${formatQty(row.qty)} ${row.unit}",
                                        color = InkMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatRupees(row.sales), fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark)
                                    Text(
                                        text = "Margin: ${formatRupees(row.margin)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.margin >= 0) EmeraldGreen else FestiveRed
                                    )
                                }
                            }
                            if (idx < materialSales.lastIndex) HorizontalDivider(color = Color(0xFFECEFF6))
                        }
                    }
                }
            }
        }

        // Download CSV Report CTA
        item {
            Button(
                onClick = {
                    val fileName = "Kamaraj_Report_${startDate}_to_${endDate}.csv"
                    createCsvLauncher.launch(fileName)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(56.dp)
                    .testTag("download_csv_report_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, tint = GoldenYellow)
                Spacer(Modifier.width(10.dp))
                Text("Download Report as CSV", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun ReportSummaryLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = InkMuted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

private fun firstDayOfMonth(): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun daysAgoString(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}
