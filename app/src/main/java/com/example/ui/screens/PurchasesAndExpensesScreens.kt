package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.data.ExpenseRecord
import com.example.data.MaterialCatalog
import com.example.data.MaterialItem
import com.example.data.PurchaseRecord
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.data.todayDateString
import com.example.ui.components.DateFieldButton
import com.example.ui.components.ManualUnitField
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.FestiveRedSoft
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.TamilFontFamily

@Composable
fun PurchasesScreen(
    materials: List<MaterialItem>,
    purchases: List<PurchaseRecord>,
    totalSupplierDues: Double,
    isSaving: Boolean,
    onAddPurchase: (
        date: String,
        supplierName: String,
        supplierPhone: String,
        material: MaterialItem?,
        materialName: String,
        quantity: Double,
        unit: String,
        unitBuyPrice: Double,
        paidAmount: Double,
        onDone: () -> Unit
    ) -> Unit,
    onPaySupplierDue: (PurchaseRecord, Double, () -> Unit) -> Unit,
    onDeletePurchase: (PurchaseRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var payDueTarget by remember { mutableStateOf<PurchaseRecord?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = EmeraldGreen,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_purchase_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Purchase / Stock-In")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column {
                        Text(
                            text = "Purchases & Stock-In • கொள்முதல்",
                            fontFamily = TamilFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = GoldenYellow
                        )
                        Text(
                            text = "${purchases.size} purchase(s) • Supplier Dues: ${formatRupees(totalSupplierDues)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (purchases.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, GoldenYellow),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AddShoppingCart, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(40.dp))
                            Text("No purchases recorded yet", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark)
                            Text("Tap + to log stock-in from suppliers. Linked material stock increases automatically.", color = InkMuted, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(purchases, key = { it.id }) { p ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, if (p.dueAmount > 0.0) FestiveRed.copy(alpha = 0.55f) else EmeraldGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${p.materialName} (+${formatQty(p.quantity)} ${p.unit})",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlueDark,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Supplier: ${p.supplierName}${if (p.supplierPhone.isNotBlank()) " (${p.supplierPhone})" else ""}",
                                        color = InkDark,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${p.purchaseDate} • Rate: ${formatRupees(p.unitBuyPrice)}/${p.unit}",
                                        color = InkMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(onClick = { onDeletePurchase(p) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Purchase", tint = FestiveRed)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total: ${formatRupees(p.totalAmount)} • Paid: ${formatRupees(p.paidAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    fontSize = 13.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (p.dueAmount > 0.0) FestiveRedSoft else EmeraldGreen.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (p.dueAmount > 0.0) "Due: ${formatRupees(p.dueAmount)}" else "Paid",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (p.dueAmount > 0.0) FestiveRed else EmeraldGreen,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (p.dueAmount > 0.0) {
                                Button(
                                    onClick = { payDueTarget = p },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = null, tint = GoldenYellow, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pay Supplier Due", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var dateStr by remember { mutableStateOf(todayDateString()) }
        var supplierName by remember { mutableStateOf("") }
        var supplierPhone by remember { mutableStateOf("") }
        var selectedMaterial by remember { mutableStateOf<MaterialItem?>(null) }
        var matName by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("") }
        var unitText by remember { mutableStateOf("") }
        var buyPriceText by remember { mutableStateOf("") }
        var paidText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        val calcTotal = (qtyText.toDoubleOrNull() ?: 0.0) * (buyPriceText.toDoubleOrNull() ?: 0.0)

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Purchase / Stock-In", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateFieldButton(
                        label = "Purchase Date",
                        dateValue = dateStr,
                        onDateSelected = { dateStr = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supplierName,
                        onValueChange = { supplierName = it },
                        label = { Text("Supplier Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supplierPhone,
                        onValueChange = { supplierPhone = it.filter { ch -> ch.isDigit() }.take(15) },
                        label = { Text("Supplier Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (materials.isNotEmpty()) {
                        Text("Link to Stock Material (auto-increases stock):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalBlueDark)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            materials.forEach { m ->
                                FilterChip(
                                    selected = selectedMaterial?.id == m.id,
                                    onClick = {
                                        selectedMaterial = m
                                        matName = m.name
                                        unitText = m.unit
                                        buyPriceText = if (m.buyPrice > 0) formatQty(m.buyPrice) else ""
                                    },
                                    label = { Text(m.name, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = matName,
                        onValueChange = {
                            matName = it
                            if (selectedMaterial != null && selectedMaterial?.name != it) selectedMaterial = null
                        },
                        label = { Text("Material Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("Quantity *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = buyPriceText,
                            onValueChange = { buyPriceText = it },
                            label = { Text("Buy Price ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ManualUnitField(
                        unit = unitText,
                        onUnitChange = { unitText = it },
                        label = "Unit * (Type manually or pick shortcut)",
                        testTagPrefix = "purchase_unit"
                    )

                    Text(
                        text = "Calculated Total: ${formatRupees(calcTotal)}",
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlue
                    )

                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Paid to Supplier ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                        val qty = qtyText.toDoubleOrNull() ?: 0.0
                        when {
                            supplierName.isBlank() -> err = "Enter supplier name."
                            matName.isBlank() -> err = "Select or enter material name."
                            qty <= 0.0 -> err = "Enter quantity > 0."
                            unitText.isBlank() -> err = "Type the unit."
                            else -> {
                                onAddPurchase(
                                    dateStr,
                                    supplierName,
                                    supplierPhone,
                                    selectedMaterial,
                                    matName,
                                    qty,
                                    unitText,
                                    buyPriceText.toDoubleOrNull() ?: 0.0,
                                    paidText.toDoubleOrNull() ?: 0.0
                                ) { showAddDialog = false }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text(if (isSaving) "Saving..." else "Save Stock-In", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    payDueTarget?.let { purchase ->
        var payAmount by remember(purchase.id) { mutableStateOf(formatQty(purchase.dueAmount)) }
        AlertDialog(
            onDismissRequest = { payDueTarget = null },
            title = { Text("Pay Supplier Due", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Supplier: ${purchase.supplierName}\nPending Due: ${formatRupees(purchase.dueAmount)}", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = payAmount,
                        onValueChange = { payAmount = it },
                        label = { Text("Amount Paid ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val amt = payAmount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onPaySupplierDue(purchase, amt) { payDueTarget = null }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) { Text("Record Payment") }
            },
            dismissButton = { TextButton(onClick = { payDueTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ExpensesScreen(
    expenses: List<ExpenseRecord>,
    isSaving: Boolean,
    onAddExpense: (date: String, category: String, amount: Double, note: String, onDone: () -> Unit) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val totalExpenses = expenses.sumOf { it.amount }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = FestiveRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Expense")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column {
                        Text(
                            text = "Business Expenses • செலவுகள்",
                            fontFamily = TamilFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = GoldenYellow
                        )
                        Text(
                            text = "${expenses.size} entries • Total: ${formatRupees(totalExpenses)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (expenses.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, GoldenYellow),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.TrendingDown, contentDescription = null, tint = FestiveRed, modifier = Modifier.size(40.dp))
                            Text("No expenses logged yet", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark)
                            Text("Tap + to track daily labour, diesel, rent, or loading expenses.", color = InkMuted, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(expenses, key = { it.id }) { exp ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.2.dp, FestiveRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.category, fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark, fontSize = 15.sp)
                                Text(
                                    text = "${exp.expenseDate}${if (exp.note.isNotBlank()) " • ${exp.note}" else ""}",
                                    color = InkMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = formatRupees(exp.amount),
                                fontWeight = FontWeight.ExtraBold,
                                color = FestiveRed,
                                fontSize = 16.sp
                            )
                            IconButton(onClick = { onDeleteExpense(exp) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Expense", tint = FestiveRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var dateStr by remember { mutableStateOf(todayDateString()) }
        var category by remember { mutableStateOf("Labour") }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Business Expense", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateFieldButton(
                        label = "Expense Date",
                        dateValue = dateStr,
                        onDateSelected = { dateStr = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MaterialCatalog.expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 12.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (Optional)") },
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
                        when {
                            category.isBlank() -> err = "Enter a category."
                            amt <= 0.0 -> err = "Enter an amount > 0."
                            else -> onAddExpense(dateStr, category, amt, note) { showAddDialog = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FestiveRed)
                ) { Text(if (isSaving) "Saving..." else "Save Expense", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
