package com.example.ui.components

import android.app.DatePickerDialog
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MaterialCatalog
import com.example.data.ShopProfile
import com.example.ui.theme.BrickTerracotta
import com.example.ui.theme.CementTeal
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.FreeSandGold
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenSoft
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.InkDark
import com.example.ui.theme.JalliSlate
import com.example.ui.theme.MSandOchre
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SteelIndigo
import com.example.ui.theme.TamilFontFamily
import java.util.Calendar
import java.util.Locale

@Composable
fun OwnerAvatar(
    ownerBitmap: Bitmap?,
    ownerName: String,
    size: Dp = 74.dp,
    onClick: (() -> Unit)? = null
) {
    val imageBitmap = remember(ownerBitmap) { ownerBitmap?.asImageBitmap() }
    val modifier = Modifier
        .size(size)
        .clip(CircleShape)
        .border(3.5.dp, GoldenYellow, CircleShape)
        .background(RoyalBlueDark)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Owner Photo - $ownerName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "Upload Owner Photo",
                    tint = GoldenYellow,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}

@Composable
fun ShopFlexHeader(
    shop: ShopProfile,
    ownerBitmap: Bitmap?,
    onEditShopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OwnerAvatar(
                        ownerBitmap = ownerBitmap,
                        ownerName = shop.ownerName,
                        size = 76.dp,
                        onClick = onEditShopClick
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shop.shopName,
                            fontFamily = TamilFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            lineHeight = 25.sp,
                            color = GoldenYellow,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Address",
                                tint = GoldenYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = shop.address,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = "Phone",
                                tint = GoldenYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = shop.phone,
                                color = GoldenSoft,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Surface(
                        onClick = onEditShopClick,
                        shape = CircleShape,
                        color = GoldenYellow.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, GoldenYellow),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("edit_shop_header_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Shop Details",
                                tint = GoldenYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Gold Owner Nameplate Ribbon
                Surface(
                    onClick = onEditShopClick,
                    shape = RoundedCornerShape(14.dp),
                    color = GoldenYellow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "உரிமையாளர்: ${shop.ownerName}",
                            fontFamily = TamilFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (ownerBitmap == null) "Add Photo" else "Shop Details",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = RoyalBlueDark
                        )
                    }
                }
            }
            // Festive Gold & Red bottom strip
            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(3.dp).background(GoldenYellow))
                Box(Modifier.fillMaxWidth().height(3.dp).background(FestiveRed))
            }
        }
    }
}

@Composable
fun ColourfulMoneyCard(
    title: String,
    tamilSubtitle: String,
    valueText: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.5.dp, GoldenYellow.copy(alpha = 0.65f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = GoldenYellow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Text(
                    text = valueText,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tamilSubtitle,
                    fontFamily = TamilFontFamily,
                    color = GoldenSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun materialCategoryAccent(category: String): Color = when (category) {
    "sengal" -> BrickTerracotta
    "m_sand" -> MSandOchre
    "free_sand" -> FreeSandGold
    "jalli_kal" -> JalliSlate
    "steel" -> SteelIndigo
    "cement" -> CementTeal
    else -> RoyalBlue
}

fun materialCategoryIcon(category: String): ImageVector = when (category) {
    "sengal" -> Icons.Filled.ViewModule
    "m_sand" -> Icons.Filled.Landscape
    "free_sand" -> Icons.Filled.Layers
    "jalli_kal" -> Icons.Filled.GridView
    "steel" -> Icons.Filled.Construction
    "cement" -> Icons.Filled.Inventory2
    else -> Icons.Filled.Inventory2
}

@Composable
fun MaterialTileArtwork(
    category: String,
    modifier: Modifier = Modifier
) {
    when (category) {
        "sengal" -> {
            Image(
                painter = painterResource(id = R.drawable.img_mat_sengal_1797061428626),
                contentDescription = "Sengal Bricks",
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        "m_sand" -> {
            Image(
                painter = painterResource(id = R.drawable.img_mat_sand_1797061431286),
                contentDescription = "M Sand",
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterStart,
                modifier = modifier
            )
        }
        "free_sand" -> {
            Image(
                painter = painterResource(id = R.drawable.img_mat_sand_1797061431286),
                contentDescription = "Free Sand",
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = modifier
            )
        }
        "steel" -> {
            Image(
                painter = painterResource(id = R.drawable.img_mat_steel_jalli_1797061431205),
                contentDescription = "Steel TMT Rods",
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterStart,
                modifier = modifier
            )
        }
        "jalli_kal" -> {
            Image(
                painter = painterResource(id = R.drawable.img_mat_steel_jalli_1797061431205),
                contentDescription = "Jalli Kal Aggregate",
                contentScale = ContentScale.Crop,
                alignment = Alignment.BottomEnd,
                modifier = modifier
            )
        }
        "cement" -> {
            // Crisp custom multi-bag Cement illustration with zero garbled text
            Canvas(
                modifier = modifier.background(
                    Brush.linearGradient(listOf(RoyalBlue, CementTeal, EmeraldGreen))
                )
            ) {
                val w = size.width
                val h = size.height
                // Back bag
                drawRoundRect(
                    color = Color(0xFFFFD000),
                    topLeft = Offset(w * 0.14f, h * 0.22f),
                    size = Size(w * 0.42f, h * 0.68f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFFD61F26),
                    topLeft = Offset(w * 0.14f, h * 0.44f),
                    size = Size(w * 0.42f, h * 0.18f)
                )
                // Front bag
                drawRoundRect(
                    color = Color(0xFFFFF8E1),
                    topLeft = Offset(w * 0.44f, h * 0.16f),
                    size = Size(w * 0.44f, h * 0.74f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFF0D2B8E),
                    topLeft = Offset(w * 0.44f, h * 0.38f),
                    size = Size(w * 0.44f, h * 0.22f)
                )
                drawRoundRect(
                    color = Color(0xFFFFD000),
                    topLeft = Offset(w * 0.52f, h * 0.66f),
                    size = Size(w * 0.28f, h * 0.08f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        else -> {
            Box(
                modifier = modifier.background(
                    Brush.linearGradient(listOf(RoyalBlue, GoldenAmber))
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = "Material",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun ManualUnitField(
    unit: String,
    onUnitChange: (String) -> Unit,
    label: String = "Unit (Type manually or pick shortcut)",
    testTagPrefix: String = "manual_unit",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = unit,
            onValueChange = onUnitChange,
            label = { Text(label) },
            placeholder = { Text("e.g., pieces, bags, units, loads, kg, ton") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalBlue,
                focusedLabelColor = RoyalBlue
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_input")
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MaterialCatalog.quickUnitShortcuts.forEach { shortcut ->
                val selected = unit.equals(shortcut, ignoreCase = true)
                AssistChip(
                    onClick = { onUnitChange(shortcut) },
                    label = {
                        Text(
                            text = shortcut,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (selected) GoldenYellow else GoldenSoft.copy(alpha = 0.65f),
                        labelColor = InkDark
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selected) RoyalBlue else GoldenAmber.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
fun DateFieldButton(
    label: String,
    dateValue: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val parts = dateValue.split("-")
            val cal = Calendar.getInstance()
            val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
            val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
            DatePickerDialog(context, { _, year, month, day ->
                val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                onDateSelected(formatted)
            }, y, m, d).show()
        },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.6f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.height(54.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = label,
            tint = RoyalBlue,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(text = label, fontSize = 10.sp, color = RoyalBlue, fontWeight = FontWeight.Bold)
            Text(text = dateValue, fontSize = 14.sp, color = InkDark, fontWeight = FontWeight.ExtraBold)
        }
    }
}
