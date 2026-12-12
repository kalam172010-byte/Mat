package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillRecord
import com.example.data.CollectionRecord
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.data.todayDateString
import com.example.ui.components.DateFieldButton
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.FestiveRedSoft
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenSoft
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.TamilFontFamily
import com.example.viewmodel.CustomerSummary

@Composable
fun CustomersScreen(
    customers: List<CustomerSummary>,
    collections: List<CollectionRecord>,
    isSaving: Boolean,
    onRecordCollection: (bill: BillRecord, amount: Double, date: String, note: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Customer Dues, 1 = Collections History
    var collectBillTarget by remember { mutableStateOf<BillRecord?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Customers & Collections • வாடிக்கையாளர் & வசூல்",
                    fontFamily = TamilFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = GoldenYellow
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Customer Dues (${customers.count { it.totalDue > 0 }})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldenYellow,
                            selectedLabelColor = InkDark,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            labelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Collections (${collections.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldenYellow,
                            selectedLabelColor = InkDark,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            labelColor = Color.White
                        )
                    )
                }
            }
        }

        if (selectedTab == 0) {
            if (customers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Group, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(44.dp))
                        Text("No customer bills yet", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark)
                        Text("Customers appear automatically by mobile number when you create bills.", color = InkMuted, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(customers, key = { it.customerMobile }) { cust ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(
                                1.5.dp,
                                if (cust.totalDue > 0.0) FestiveRed.copy(alpha = 0.6f) else EmeraldGreen.copy(alpha = 0.5f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Phone, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = cust.customerMobile,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            color = RoyalBlueDark
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (cust.totalDue > 0.0) FestiveRedSoft else EmeraldGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (cust.totalDue > 0.0) "Due: ${formatRupees(cust.totalDue)}" else "Settled",
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (cust.totalDue > 0.0) FestiveRed else EmeraldGreen,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${cust.billCount} bill(s) • Total Billed: ${formatRupees(cust.totalBilled)} • Paid: ${formatRupees(cust.totalPaid)}",
                                    color = InkMuted,
                                    fontSize = 12.sp
                                )

                                if (cust.unpaidBills.isNotEmpty()) {
                                    cust.unpaidBills.forEach { unpaidBill ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = GoldenSoft.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "Bill #${unpaidBill.billNumber} (${unpaidBill.billDate})",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = InkDark
                                                    )
                                                    Text(
                                                        text = "Credit: ${formatRupees(unpaidBill.creditBalance)}",
                                                        color = FestiveRed,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Button(
                                                    onClick = { collectBillTarget = unpaidBill },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                                    modifier = Modifier.height(42.dp).testTag("collect_bill_${unpaidBill.billNumber}")
                                                ) {
                                                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Collect", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (collections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No credit collections recorded yet.", color = InkMuted, fontWeight = FontWeight.SemiBold)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(collections, key = { it.id }) { col ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${col.customerMobile} • Bill #${col.billNumber}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlueDark
                                    )
                                    Text(
                                        text = "${col.collectionDate}${if (col.note.isNotBlank()) " • ${col.note}" else ""}",
                                        color = InkMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = "+ ${formatRupees(col.amount)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldGreen,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    collectBillTarget?.let { bill ->
        var amountText by remember(bill.id) { mutableStateOf(formatQty(bill.creditBalance)) }
        var dateStr by remember(bill.id) { mutableStateOf(todayDateString()) }
        var note by remember(bill.id) { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { collectBillTarget = null },
            title = { Text("Record Collection • Bill #${bill.billNumber}", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Customer: ${bill.customerMobile}\nPending Credit: ${formatRupees(bill.creditBalance)}",
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalBlueDark
                    )
                    DateFieldButton(
                        label = "Collection Date",
                        dateValue = dateStr,
                        onDateSelected = { dateStr = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Collected Amount ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (Cash / UPI / GPay)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err ?: "", color = FestiveRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) {
                            err = "Enter an amount greater than 0."
                        } else {
                            onRecordCollection(bill, amt, dateStr, note) {
                                collectBillTarget = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text("Save Collection", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { collectBillTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DeliveriesScreen(
    waitingDeliveries: List<BillRecord>,
    completedDeliveries: List<BillRecord>,
    onMarkCompleted: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCompleted by remember { mutableStateOf(false) }
    val list = if (showCompleted) completedDeliveries else waitingDeliveries

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Deliveries • டெலிவரி நிலை",
                    fontFamily = TamilFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = GoldenYellow
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !showCompleted,
                        onClick = { showCompleted = false },
                        leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Waiting (${waitingDeliveries.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldenYellow,
                            selectedLabelColor = InkDark,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            labelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = showCompleted,
                        onClick = { showCompleted = true },
                        leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Completed (${completedDeliveries.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldGreen,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            labelColor = Color.White
                        )
                    )
                }
            }
        }

        if (list.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(44.dp))
                    Text(
                        text = if (showCompleted) "No completed deliveries yet" else "No deliveries waiting!",
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { bill ->
                    val isWaiting = bill.deliveryStatus == BillRecord.DELIVERY_WAITING
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(
                            1.5.dp,
                            if (isWaiting) GoldenAmber else EmeraldGreen
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Bill #${bill.billNumber}  •  ${bill.customerMobile}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoyalBlueDark,
                                    fontSize = 16.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isWaiting) GoldenSoft else EmeraldGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (isWaiting) "WAITING" else "COMPLETED",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isWaiting) Color(0xFFB36200) else EmeraldGreen,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Date: ${bill.billDate}  •  Total: ${formatRupees(bill.grandTotal)}",
                                color = InkMuted,
                                fontSize = 12.sp
                            )
                            bill.items.forEach { item ->
                                Text(
                                    text = "• ${item.materialName}: ${formatQty(item.quantity)} ${item.unit}",
                                    color = InkDark,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                            if (isWaiting) {
                                Button(
                                    onClick = { onMarkCompleted(bill.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("complete_delivery_${bill.billNumber}")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GoldenYellow)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mark Delivery Completed", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
