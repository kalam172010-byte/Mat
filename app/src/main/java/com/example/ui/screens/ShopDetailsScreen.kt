package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.data.OwnerPhotoStorage
import com.example.data.ShopProfile
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.ui.components.OwnerAvatar
import com.example.ui.components.ShopFlexHeader
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FestiveRed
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
import com.example.widget.KamarajTodayWidgetProvider
import kotlinx.coroutines.launch

@Composable
fun ShopDetailsScreen(
    data: BusinessData,
    ownerBitmap: Bitmap?,
    isSaving: Boolean,
    onOwnerBitmapUpdated: (Bitmap?) -> Unit,
    onSaveShopProfile: (shopName: String, address: String, phone: String, ownerName: String, photoBase64: String?) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var shopName by remember { mutableStateOf(data.shopProfile.shopName) }
    var address by remember { mutableStateOf(data.shopProfile.address) }
    var phone by remember { mutableStateOf(data.shopProfile.phone) }
    var ownerName by remember { mutableStateOf(data.shopProfile.ownerName) }
    var pendingPhotoBase64 by remember { mutableStateOf(data.shopProfile.ownerPhotoBase64) }

    LaunchedEffect(data.shopProfile) {
        shopName = data.shopProfile.shopName
        address = data.shopProfile.address
        phone = data.shopProfile.phone
        ownerName = data.shopProfile.ownerName
        if (pendingPhotoBase64 == null) {
            pendingPhotoBase64 = data.shopProfile.ownerPhotoBase64
        }
    }

    // Zero-permission Android Photo Picker for uploading the original owner photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (bmp, base64) = OwnerPhotoStorage.saveOwnerPhotoFromUri(context, uri)
                if (bmp != null) {
                    onOwnerBitmapUpdated(bmp)
                    pendingPhotoBase64 = base64
                    onSaveShopProfile(shopName, address, phone, ownerName, base64)
                    onNotify("Original owner photo updated on header and all bills!")
                } else {
                    onNotify("Could not read selected photo.")
                }
            }
        }
    }

    val previewProfile = ShopProfile(
        shopName = shopName.ifBlank { data.shopProfile.shopName },
        address = address,
        phone = phone,
        ownerName = ownerName,
        ownerPhotoBase64 = pendingPhotoBase64,
        nextBillNumber = data.shopProfile.nextBillNumber
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Header Preview
        item {
            ShopFlexHeader(
                shop = previewProfile,
                ownerBitmap = ownerBitmap,
                onEditShopClick = {}
            )
        }

        // Owner Photo Upload Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, GoldenYellow),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OwnerAvatar(
                        ownerBitmap = ownerBitmap,
                        ownerName = ownerName,
                        size = 82.dp,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Original Owner Photo",
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalBlueDark,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Appears in the app header, printable bills, and every WhatsApp bill photo.",
                            color = InkMuted,
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.height(48.dp).testTag("upload_owner_photo_button")
                        ) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = GoldenYellow)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (ownerBitmap == null) "Upload Owner Photo" else "Change Owner Photo",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Editable Business Details Form
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Edit Shop Details • கடை விவரங்கள்",
                        fontFamily = TamilFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark,
                        fontSize = 16.sp
                    )
                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("Business Name *") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shop_name_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Location / Address") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shop_address_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shop_phone_input")
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("Owner Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shop_owner_input")
                    )

                    Button(
                        enabled = !isSaving && shopName.isNotBlank(),
                        onClick = {
                            onSaveShopProfile(shopName, address, phone, ownerName, pendingPhotoBase64)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_shop_details_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, tint = GoldenYellow)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSaving) "Saving..." else "Save Shop Details",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // "Kamaraj Today" Home-Screen Widget Preview & Pin Action
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, RoyalBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Widgets, contentDescription = null, tint = RoyalBlue)
                        Text(
                            text = "\"Kamaraj Today\" Home-Screen Widget",
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalBlueDark,
                            fontSize = 15.sp
                        )
                    }

                    // Live Widget Preview in Royal Blue & Golden Yellow
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(2.dp, GoldenYellow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = data.shopProfile.shopName,
                                fontFamily = TamilFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldenYellow,
                                fontSize = 14.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetPreviewChip("Today Sales", formatRupees(data.todaySales), GoldenYellow, InkDark, Modifier.weight(1f))
                                WidgetPreviewChip("Collected", formatRupees(data.todayCollections), EmeraldGreen, Color.White, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetPreviewChip("Deliveries Waiting", "${data.waitingDeliveries.size}", Color(0xFFFFF4C4), InkDark, Modifier.weight(1f))
                                WidgetPreviewChip("Low Stock", "${data.lowStockMaterials.size}", FestiveRed, Color.White, Modifier.weight(1f))
                            }
                            if (data.lowStockMaterials.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Needs Restocking (Large Widget View):",
                                            color = GoldenYellow,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                        data.lowStockMaterials.take(4).forEach { mat ->
                                            Text(
                                                text = "• ${mat.name}: ${formatQty(mat.stockQuantity)} ${mat.unit}",
                                                color = Color.White,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, KamarajTodayWidgetProvider::class.java)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(provider, null, null)
                                    onNotify("Confirm on your home screen to place Kamaraj Today widget!")
                                } else {
                                    onNotify("Long-press your Android home screen → Widgets → Kamaraj Today.")
                                }
                            } else {
                                onNotify("Long-press your Android home screen → Widgets → Kamaraj Today.")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenYellow, contentColor = InkDark),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pin_widget_button")
                    ) {
                        Icon(Icons.Filled.AddToHomeScreen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add \"Kamaraj Today\" to Home Screen", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = {
                    signOut(credentialManager, scope)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, FestiveRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = FestiveRed)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = FestiveRed, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun WidgetPreviewChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(10.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = label, color = fg.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = fg, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
