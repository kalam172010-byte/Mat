package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillLineItem
import com.example.data.BillRecord
import com.example.data.MaterialItem
import com.example.data.ShopProfile
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.data.isValidTenDigitMobile
import com.example.data.todayDateString
import com.example.export.BillRenderer
import com.example.ui.components.DateFieldButton
import com.example.ui.components.ManualUnitField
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
import kotlin.math.max

@Composable
fun BillingScreen(
    shop: ShopProfile,
    ownerBitmap: Bitmap?,
    materials: List<MaterialItem>,
    bills: List<BillRecord>,
    isSaving: Boolean,
    initialTabCreate: Boolean,
    selectedBillForPreview: BillRecord?,
    onSelectBillForPreview: (BillRecord?) -> Unit,
    onCreateBill: (
        billDate: String,
        customerMobile: String,
        items: List<BillLineItem>,
        discount: Double,
        transportCharge: Double,
        paidAmount: Double,
        deliveryStatus: String,
        onCreated: (BillRecord) -> Unit
    ) -> Unit,
    onDeleteBill: (BillRecord) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateTab by remember(initialTabCreate) { mutableStateOf(initialTabCreate) }

    // Create Bill form state — STRICTLY Date + Customer Mobile + Materials + Pricing (NO customer name / vehicle / driver / site!)
    var billDate by remember { mutableStateOf(todayDateString()) }
    var customerMobile by remember { mutableStateOf("") }
    val cartItems = remember { mutableStateListOf<BillLineItem>() }

    var selectedMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var itemName by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("") }
    var itemUnit by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }

    var discountText by remember { mutableStateOf("") }
    var transportText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var deliveryStatus by remember { mutableStateOf(BillRecord.DELIVERY_WAITING) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val discount = max(0.0, discountText.toDoubleOrNull() ?: 0.0)
    val transport = max(0.0, transportText.toDoubleOrNull() ?: 0.0)
    val grandTotal = max(0.0, subtotal - discount + transport)
    val paid = max(0.0, paidText.toDoubleOrNull() ?: 0.0)
    val creditBalance = max(0.0, grandTotal - paid)

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Mode Switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Billing • பில் & ரசீது",
                    fontFamily = TamilFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = GoldenYellow
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showCreateTab = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showCreateTab) GoldenYellow else Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("billing_tab_create")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+ New Bill",
                                fontWeight = FontWeight.ExtraBold,
                                color = if (showCreateTab) InkDark else Color.White
                            )
                        }
                    }
                    Surface(
                        onClick = { showCreateTab = false },
                        shape = RoundedCornerShape(12.dp),
                        color = if (!showCreateTab) GoldenYellow else Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("billing_tab_history")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Saved Bills (${bills.size})",
                                fontWeight = FontWeight.ExtraBold,
                                color = if (!showCreateTab) InkDark else Color.White
                            )
                        }
                    }
                }
            }
        }

        if (showCreateTab) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Date & 10-Digit Customer Mobile ONLY (NO Customer Name!)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Bill #${shop.nextBillNumber} Details",
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalBlueDark,
                                fontSize = 15.sp
                            )
                            DateFieldButton(
                                label = "Bill Date",
                                dateValue = billDate,
                                onDateSelected = { billDate = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val mobileValid = isValidTenDigitMobile(customerMobile)
                            OutlinedTextField(
                                value = customerMobile,
                                onValueChange = { raw ->
                                    customerMobile = raw.filter { it.isDigit() }.take(10)
                                    validationError = null
                                },
                                label = { Text("Customer Mobile Number (10 digits) *") },
                                placeholder = { Text("e.g., 9876543210") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Phone, contentDescription = null, tint = RoyalBlue)
                                },
                                trailingIcon = {
                                    if (mobileValid) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Valid", tint = EmeraldGreen)
                                    }
                                },
                                supportingText = {
                                    Text(
                                        text = when {
                                            customerMobile.isEmpty() -> "Enter 10-digit mobile number"
                                            mobileValid -> "Valid 10-digit mobile number"
                                            else -> "${customerMobile.length}/10 digits required"
                                        },
                                        color = if (mobileValid) EmeraldGreen else FestiveRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("bill_customer_mobile_input")
                            )
                        }
                    }
                }

                // 2. Add Material Item to Multi-Item Bill
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, GoldenAmber)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Add Materials to Bill",
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalBlueDark,
                                fontSize = 15.sp
                            )

                            if (materials.isNotEmpty()) {
                                Text(
                                    text = "Tap a stock material to auto-fill price & unit:",
                                    fontSize = 12.sp,
                                    color = InkMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    materials.forEach { mat ->
                                        val isPicked = selectedMaterial?.id == mat.id
                                        FilterChip(
                                            selected = isPicked,
                                            onClick = {
                                                selectedMaterial = mat
                                                itemName = mat.name
                                                itemUnit = mat.unit
                                                itemPrice = if (mat.sellPrice > 0.0) formatQty(mat.sellPrice) else ""
                                            },
                                            label = {
                                                Text(
                                                    "${mat.name} (${formatQty(mat.stockQuantity)} ${mat.unit})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalBlue,
                                                selectedLabelColor = GoldenYellow
                                            )
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = itemName,
                                onValueChange = {
                                    itemName = it
                                    if (selectedMaterial != null && selectedMaterial?.name != it) {
                                        selectedMaterial = null
                                    }
                                },
                                label = { Text("Material Name *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("bill_item_name_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = itemQty,
                                    onValueChange = { itemQty = it },
                                    label = { Text("Quantity *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("bill_item_qty_input")
                                )
                                OutlinedTextField(
                                    value = itemPrice,
                                    onValueChange = { itemPrice = it },
                                    label = { Text("Price / Unit ₹ *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("bill_item_price_input")
                                )
                            }

                            ManualUnitField(
                                unit = itemUnit,
                                onUnitChange = { itemUnit = it },
                                label = "Unit * (Type manually or pick shortcut)",
                                testTagPrefix = "bill_item_unit"
                            )

                            Button(
                                onClick = {
                                    val cleanName = itemName.trim()
                                    val qty = itemQty.toDoubleOrNull() ?: 0.0
                                    val price = itemPrice.toDoubleOrNull() ?: 0.0
                                    val cleanUnit = itemUnit.trim()
                                    when {
                                        cleanName.isEmpty() -> validationError = "Enter or select a material name."
                                        qty <= 0.0 -> validationError = "Enter a quantity greater than 0."
                                        cleanUnit.isEmpty() -> validationError = "Type the unit (e.g., pieces, bags, loads, kg)."
                                        price < 0.0 -> validationError = "Price cannot be negative."
                                        else -> {
                                            validationError = null
                                            cartItems.add(
                                                BillLineItem(
                                                    materialId = selectedMaterial?.id ?: "",
                                                    materialName = cleanName,
                                                    unit = cleanUnit,
                                                    quantity = qty,
                                                    unitPrice = price,
                                                    buyPrice = selectedMaterial?.buyPrice ?: 0.0,
                                                    lineTotal = qty * price
                                                )
                                            )
                                            selectedMaterial = null
                                            itemName = ""
                                            itemQty = ""
                                            itemUnit = ""
                                            itemPrice = ""
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_item_to_bill_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = GoldenYellow)
                                Spacer(Modifier.width(8.dp))
                                Text("Add Material to Bill", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                        }
                    }
                }

                // 3. Added Items List
                if (cartItems.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = GoldenSoft.copy(alpha = 0.45f)),
                            border = BorderStroke(1.5.dp, GoldenAmber)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Bill Items (${cartItems.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoyalBlueDark
                                )
                                cartItems.forEachIndexed { idx, line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = line.materialName,
                                                fontWeight = FontWeight.Bold,
                                                color = InkDark,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "${formatQty(line.quantity)} ${line.unit} × ${formatRupees(line.unitPrice)}",
                                                color = InkMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Text(
                                            text = formatRupees(line.lineTotal),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = RoyalBlueDark,
                                            fontSize = 15.sp
                                        )
                                        IconButton(onClick = { cartItems.removeAt(idx) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = FestiveRed)
                                        }
                                    }
                                    if (idx < cartItems.lastIndex) HorizontalDivider(color = GoldenAmber.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }

                // 4. Totals, Discount, Transport, Paid / Credit & Delivery Status
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal", color = InkMuted, fontWeight = FontWeight.Bold)
                                Text(formatRupees(subtotal), fontWeight = FontWeight.ExtraBold, color = InkDark)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = discountText,
                                    onValueChange = { discountText = it },
                                    label = { Text("Discount ₹ (-)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = transportText,
                                    onValueChange = { transportText = it },
                                    label = { Text("Transport ₹ (+)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Grand Total Banner
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoyalBlue,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "GRAND TOTAL",
                                        color = GoldenYellow,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = formatRupees(grandTotal),
                                        color = GoldenYellow,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp
                                    )
                                }
                            }

                            // Paid Amount + Quick Full Paid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = paidText,
                                    onValueChange = { paidText = it },
                                    label = { Text("Paid Amount ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("bill_paid_amount_input")
                                )
                                OutlinedButton(
                                    onClick = { paidText = formatQty(grandTotal) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text("Full Paid", fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (creditBalance > 0.0) FestiveRedSoft else EmeraldGreen.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Credit Balance",
                                        fontWeight = FontWeight.Bold,
                                        color = if (creditBalance > 0.0) FestiveRed else EmeraldGreen
                                    )
                                    Text(
                                        text = formatRupees(creditBalance),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (creditBalance > 0.0) FestiveRed else EmeraldGreen
                                    )
                                }
                            }

                            // Delivery Status
                            Text("Delivery Status", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalBlueDark)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = deliveryStatus == BillRecord.DELIVERY_WAITING,
                                    onClick = { deliveryStatus = BillRecord.DELIVERY_WAITING },
                                    label = { Text("Delivery Waiting", fontWeight = FontWeight.Bold) }
                                )
                                FilterChip(
                                    selected = deliveryStatus == BillRecord.DELIVERY_COMPLETED,
                                    onClick = { deliveryStatus = BillRecord.DELIVERY_COMPLETED },
                                    label = { Text("Delivered", fontWeight = FontWeight.Bold) }
                                )
                            }

                            if (validationError != null) {
                                Text(
                                    text = validationError ?: "",
                                    color = FestiveRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            Button(
                                enabled = !isSaving,
                                onClick = {
                                    when {
                                        !isValidTenDigitMobile(customerMobile) -> {
                                            validationError = "Please enter a valid 10-digit customer mobile number."
                                        }
                                        cartItems.isEmpty() -> {
                                            validationError = "Add at least one material to the bill."
                                        }
                                        else -> {
                                            validationError = null
                                            val itemsSnapshot = cartItems.toList()
                                            onCreateBill(
                                                billDate,
                                                customerMobile,
                                                itemsSnapshot,
                                                discount,
                                                transport,
                                                paid,
                                                deliveryStatus
                                            ) { createdBill ->
                                                customerMobile = ""
                                                cartItems.clear()
                                                discountText = ""
                                                transportText = ""
                                                paidText = ""
                                                deliveryStatus = BillRecord.DELIVERY_WAITING
                                                onSelectBillForPreview(createdBill)
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("save_bill_button")
                            ) {
                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = GoldenYellow)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (isSaving) "Saving Bill..." else "Save Bill • Print / WhatsApp Photo",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Saved Bills History
            if (bills.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(48.dp))
                        Text("No bills created yet", fontWeight = FontWeight.ExtraBold, color = RoyalBlueDark, fontSize = 16.sp)
                        Text("Create your first bill in the New Bill tab.", color = InkMuted, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bills, key = { it.id }) { bill ->
                        Card(
                            onClick = { onSelectBillForPreview(bill) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.5.dp, GoldenAmber.copy(alpha = 0.55f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Text(
                                        text = formatRupees(bill.grandTotal),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldGreen,
                                        fontSize = 17.sp
                                    )
                                }
                                Text(
                                    text = "${bill.billDate}  •  " + bill.items.joinToString(", ") {
                                        "${it.materialName} (${formatQty(it.quantity)} ${it.unit})"
                                    },
                                    color = InkMuted,
                                    fontSize = 12.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Paid: ${formatRupees(bill.paidAmount)}  •  Credit: ${formatRupees(bill.creditBalance)}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (bill.creditBalance > 0.0) FestiveRed else EmeraldGreen,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Tap for Print & WhatsApp →",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlue,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedBillForPreview?.let { bill ->
        BillPreviewActionsDialog(
            shop = shop,
            ownerBitmap = ownerBitmap,
            bill = bill,
            onDismiss = { onSelectBillForPreview(null) },
            onDelete = {
                onDeleteBill(bill)
                onSelectBillForPreview(null)
            },
            onNotify = onNotify
        )
    }
}

@Composable
fun BillPreviewActionsDialog(
    shop: ShopProfile,
    ownerBitmap: Bitmap?,
    bill: BillRecord,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val billPhotoBitmap = remember(shop, ownerBitmap, bill) {
        BillRenderer.renderBillPhotoBitmap(context, shop, ownerBitmap, bill)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Bill #${bill.billNumber} • ${bill.customerMobile}",
                fontWeight = FontWeight.ExtraBold,
                color = RoyalBlueDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Colourful Bill Photo Preview
                Image(
                    bitmap = billPhotoBitmap.asImageBitmap(),
                    contentDescription = "Colourful Bill Photo Preview",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                // Send Bill Photo on WhatsApp (Primary)
                Button(
                    onClick = {
                        if (!isValidTenDigitMobile(bill.customerMobile)) {
                            onNotify("Customer mobile must be 10 digits before sending.")
                        } else {
                            val ok = BillRenderer.shareBillPhotoToWhatsApp(
                                context, billPhotoBitmap, bill.billNumber, bill.customerMobile
                            )
                            if (!ok) onNotify("Could not open share sheet.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("send_bill_photo_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = GoldenYellow)
                    Spacer(Modifier.width(8.dp))
                    Text("Send Bill Photo (WhatsApp)", fontWeight = FontWeight.ExtraBold)
                }

                // Save Photo + Open Customer WhatsApp Chat
                OutlinedButton(
                    onClick = {
                        val saved = BillRenderer.saveBillPhotoToGallery(context, billPhotoBitmap, bill.billNumber)
                        if (saved) {
                            onNotify("Bill photo saved to Gallery! Opening WhatsApp chat...")
                            BillRenderer.openCustomerWhatsAppChat(context, bill.customerMobile)
                        } else {
                            onNotify("Could not save photo to Gallery.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, EmeraldGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_and_whatsapp_chat_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = EmeraldGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Photo & Open WhatsApp Chat", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                }

                // Print Bill / Save PDF
                Button(
                    onClick = {
                        BillRenderer.printBill(context, shop, ownerBitmap, bill)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("print_bill_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = GoldenYellow)
                    Spacer(Modifier.width(8.dp))
                    Text("Print Bill / Save PDF", fontWeight = FontWeight.ExtraBold)
                }

                if (confirmDelete) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { confirmDelete = false },
                            modifier = Modifier.weight(1f)
                        ) { Text("Keep Bill") }
                        Button(
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(containerColor = FestiveRed),
                            modifier = Modifier.weight(1f)
                        ) { Text("Confirm Delete") }
                    }
                } else {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = FestiveRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Bill & Restore Stock", color = FestiveRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold) }
        }
    )
}
