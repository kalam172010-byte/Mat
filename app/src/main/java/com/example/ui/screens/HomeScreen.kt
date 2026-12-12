package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillRecord
import com.example.data.MaterialCatalog
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.ui.components.ColourfulMoneyCard
import com.example.ui.components.MaterialTileArtwork
import com.example.ui.components.ShopFlexHeader
import com.example.ui.components.materialCategoryAccent
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenBright
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.FestiveRedBright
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
import com.example.viewmodel.BusinessData

@Composable
fun HomeScreen(
    data: BusinessData,
    ownerBitmap: Bitmap?,
    onOpenNewBill: () -> Unit,
    onOpenMaterials: (lowStockOnly: Boolean) -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenDeliveries: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenShopDetails: () -> Unit,
    onSelectBill: (BillRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Royal-Blue & Gold Flex Header
        item {
            ShopFlexHeader(
                shop = data.shopProfile,
                ownerBitmap = ownerBitmap,
                onEditShopClick = onOpenShopDetails
            )
        }

        // 2. Low-Stock Alert Banner (if any materials need restocking)
        if (data.lowStockMaterials.isNotEmpty()) {
            item {
                Card(
                    onClick = { onOpenMaterials(true) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = FestiveRedSoft),
                    border = BorderStroke(2.dp, FestiveRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_low_stock_alert")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = FestiveRed,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Low Stock",
                                    tint = GoldenYellow,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${data.lowStockMaterials.size} Materials Need Restocking!",
                                fontWeight = FontWeight.ExtraBold,
                                color = FestiveRed,
                                fontSize = 15.sp
                            )
                            Text(
                                text = data.lowStockMaterials.take(3).joinToString(", ") {
                                    "${it.name} (${formatQty(it.stockQuantity)} ${it.unit})"
                                },
                                color = InkDark,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "VIEW",
                            fontWeight = FontWeight.ExtraBold,
                            color = FestiveRed,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 3. Big Colourful Money & Operations Cards (NO "Balance to collect from customers" card!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColourfulMoneyCard(
                        title = "Today's Sales",
                        tamilSubtitle = "இன்றைய விற்பனை",
                        valueText = formatRupees(data.todaySales),
                        icon = Icons.Filled.CurrencyRupee,
                        gradientColors = listOf(RoyalBlueDark, RoyalBlueBright),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReports
                    )
                    ColourfulMoneyCard(
                        title = "Collected Today",
                        tamilSubtitle = "இன்றைய வசூல்",
                        valueText = formatRupees(data.todayCollections),
                        icon = Icons.Filled.AccountBalanceWallet,
                        gradientColors = listOf(Color(0xFF07733B), EmeraldGreenBright),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCustomers
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColourfulMoneyCard(
                        title = "Today's Expenses",
                        tamilSubtitle = "இன்றைய செலவு",
                        valueText = formatRupees(data.todayExpenses),
                        icon = Icons.Filled.TrendingDown,
                        gradientColors = listOf(Color(0xFFA81218), FestiveRedBright),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenExpenses
                    )
                    ColourfulMoneyCard(
                        title = "Deliveries Waiting",
                        tamilSubtitle = "டெலிவரி காத்திருப்பு",
                        valueText = "${data.waitingDeliveries.size}",
                        icon = Icons.Filled.LocalShipping,
                        gradientColors = listOf(Color(0xFFB36200), GoldenAmber),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDeliveries
                    )
                }
            }
        }

        // 4. Big Quick-Action Buttons
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Actions • விரைவு செயல்கள்",
                    fontFamily = TamilFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = RoyalBlueDark
                )

                // Hero Primary CTA: Create New Bill
                Surface(
                    onClick = onOpenNewBill,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(2.dp, GoldenYellow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .testTag("home_new_bill_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(FestiveRed, Color(0xFFE84A18))))
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = "New Bill",
                                    tint = GoldenYellow,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "+ CREATE NEW BILL",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "புதிய பில் உருவாக்கவும் • WhatsApp & Print",
                                        fontFamily = TamilFontFamily,
                                        color = GoldenSoft,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldenYellow
                            ) {
                                Text(
                                    text = "OPEN",
                                    color = InkDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // 2 rows x 3 quick buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "Stock",
                        tamil = "இருப்பு",
                        icon = Icons.Filled.Inventory2,
                        accent = RoyalBlue,
                        modifier = Modifier.weight(1f).testTag("qa_stock"),
                        onClick = { onOpenMaterials(false) }
                    )
                    QuickActionTile(
                        label = "Purchases",
                        tamil = "கொள்முதல்",
                        icon = Icons.Filled.AddShoppingCart,
                        accent = EmeraldGreen,
                        modifier = Modifier.weight(1f).testTag("qa_purchases"),
                        onClick = onOpenPurchases
                    )
                    QuickActionTile(
                        label = "Customers",
                        tamil = "வாடிக்கையாளர்",
                        icon = Icons.Filled.Group,
                        accent = GoldenAmber,
                        modifier = Modifier.weight(1f).testTag("qa_customers"),
                        onClick = onOpenCustomers
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "Deliveries",
                        tamil = "டெலிவரி",
                        icon = Icons.Filled.LocalShipping,
                        accent = Color(0xFF8E24AA),
                        modifier = Modifier.weight(1f).testTag("qa_deliveries"),
                        onClick = onOpenDeliveries
                    )
                    QuickActionTile(
                        label = "Expenses",
                        tamil = "செலவுகள்",
                        icon = Icons.Filled.TrendingDown,
                        accent = FestiveRed,
                        modifier = Modifier.weight(1f).testTag("qa_expenses"),
                        onClick = onOpenExpenses
                    )
                    QuickActionTile(
                        label = "Reports",
                        tamil = "அறிக்கை",
                        icon = Icons.Filled.Assessment,
                        accent = Color(0xFF00796B),
                        modifier = Modifier.weight(1f).testTag("qa_reports"),
                        onClick = onOpenReports
                    )
                }
            }
        }

        // 5. Colourful Material Tiles (Sengal, M Sand, Free Sand, Jalli Kal, Steel, Cement)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Building Materials • கட்டுமான பொருட்கள்",
                        fontFamily = TamilFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = RoyalBlueDark
                    )
                    Text(
                        text = "Manage →",
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onOpenMaterials(false) }
                    )
                }

                val rows = MaterialCatalog.showcaseTiles.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (catKey, engName, tamilName) ->
                            val matchingMats = data.materials.filter { it.category == catKey }
                            val stockBadge = when {
                                matchingMats.isEmpty() -> "Tap to add"
                                matchingMats.size == 1 -> "${formatQty(matchingMats.first().stockQuantity)} ${matchingMats.first().unit}"
                                else -> "${matchingMats.size} items in stock"
                            }
                            val isLow = matchingMats.any { it.needsRestock() }
                            MaterialShowcaseTile(
                                category = catKey,
                                title = engName,
                                tamilTitle = tamilName,
                                stockBadge = stockBadge,
                                isLowStock = isLow,
                                onClick = { onOpenMaterials(false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 6. Recent Bills Section (Starts empty cleanly for real entries!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Recent Bills • சமீபத்திய பில்கள்",
                    fontFamily = TamilFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = RoyalBlueDark
                )

                if (data.bills.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, GoldenYellow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Ready for your real entries!",
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalBlueDark,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Add your materials in Stock and tap Create New Bill to start billing customers.",
                                color = InkMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    data.bills.take(5).forEach { bill ->
                        Card(
                            onClick = { onSelectBill(bill) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.45f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bill #${bill.billNumber}  •  ${bill.customerMobile}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlueDark,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${bill.billDate}  •  ${bill.items.size} item(s)",
                                        color = InkMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatRupees(bill.grandTotal),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldGreen,
                                        fontSize = 16.sp
                                    )
                                    if (bill.creditBalance > 0.0) {
                                        Text(
                                            text = "Due: ${formatRupees(bill.creditBalance)}",
                                            fontWeight = FontWeight.Bold,
                                            color = FestiveRed,
                                            fontSize = 11.sp
                                        )
                                    } else {
                                        Text(
                                            text = "Paid",
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldGreen,
                                            fontSize = 11.sp
                                        )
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

@Composable
private fun QuickActionTile(
    label: String,
    tamil: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 3.dp,
        modifier = modifier.height(86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tamil,
                fontFamily = TamilFontFamily,
                fontSize = 10.sp,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MaterialShowcaseTile(
    category: String,
    title: String,
    tamilTitle: String,
    stockBadge: String,
    isLowStock: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = materialCategoryAccent(category)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, if (isLowStock) FestiveRed else accent.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                MaterialTileArtwork(
                    category = category,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(bottomEnd = 12.dp),
                    color = if (isLowStock) FestiveRed else accent,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = if (isLowStock) "LOW STOCK" else stockBadge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = tamilTitle,
                        fontFamily = TamilFontFamily,
                        color = GoldenYellow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
