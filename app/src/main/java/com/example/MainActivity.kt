package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.BillRecord
import com.example.data.BusinessRepository
import com.example.data.DefaultBusinessDetails
import com.example.data.OwnerPhotoStorage
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DeliveriesScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MaterialsScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ShopDetailsScreen
import com.example.ui.theme.FestiveRed
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.InkDark
import com.example.ui.theme.KamarajTheme
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.TamilFontFamily
import com.example.viewmodel.BusinessUiState
import com.example.viewmodel.BusinessViewModel
import com.example.widget.KamarajWidgetStore
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#071B5E")),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.parseColor("#071B5E")
            )
        )
        setContent {
            KamarajTheme {
                KamarajRootApp()
            }
        }
    }
}

private enum class AppDestination(val label: String, val icon: ImageVector, val isTopLevel: Boolean) {
    HOME("Home", Icons.Filled.Home, true),
    BILLING("Billing", Icons.Filled.ReceiptLong, true),
    MATERIALS("Stock", Icons.Filled.Inventory2, true),
    REPORTS("Reports", Icons.Filled.Assessment, true),
    SHOP("Shop", Icons.Filled.Storefront, true),
    CUSTOMERS("Customers", Icons.Filled.Home, false),
    PURCHASES("Purchases", Icons.Filled.Home, false),
    EXPENSES("Expenses", Icons.Filled.Home, false),
    DELIVERIES("Deliveries", Icons.Filled.Home, false)
}

@Composable
private fun KamarajRootApp() {
    val context = LocalContext.current
    val auth = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                Firebase.auth
            } else {
                null
            }
        }.getOrNull()
    }

    if (auth == null) {
        FirebaseConfigMissingScreen()
        return
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedBusinessApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalBlueDark)
            .statusBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.kamaraj_app_icon_clean),
                contentDescription = "Kamaraj Materials",
                modifier = Modifier.size(88.dp)
            )
            Text(
                text = DefaultBusinessDetails.SHOP_NAME,
                fontFamily = TamilFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = GoldenYellow,
                textAlign = TextAlign.Center
            )
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, GoldenYellow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Firebase Configuration Missing",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = FestiveRed,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "This APK was built without app/google-services.json, so Firebase Authentication and Cloud Sync are not packaged yet.\n\nTo fix:\n1. Add GOOGLE_SERVICES_JSON_BASE64 and DEBUG_KEYSTORE_BASE64 in GitHub Secrets, or\n2. Build and download the APK directly from AI Studio.",
                        fontSize = 14.sp,
                        color = InkDark,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedBusinessApp(currentUserId: String) {
    val context = LocalContext.current
    val viewModel: BusinessViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = BusinessRepository.resolveDatabaseId(app)
                val db = FirebaseFirestore.getInstance(databaseId)
                BusinessViewModel(
                    repository = BusinessRepository(db),
                    currentUserId = currentUserId,
                    onSyncWidget = { snapshot ->
                        KamarajWidgetStore.saveAndRefresh(app, snapshot)
                    }
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var materialsLowStockInitial by remember { mutableStateOf(false) }
    var billingStartInCreate by remember { mutableStateOf(true) }
    var previewBill by remember { mutableStateOf<BillRecord?>(null) }
    var ownerBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    // Load original owner photo from local file or synced Firestore base64
    val cloudPhotoBase64 = (uiState as? BusinessUiState.Success)?.data?.shopProfile?.ownerPhotoBase64
    LaunchedEffect(cloudPhotoBase64) {
        if (ownerBitmap == null) {
            ownerBitmap = OwnerPhotoStorage.loadLocalOrCloudOwnerPhoto(context, cloudPhotoBase64)
        }
    }

    // Handle system back on all non-Home screens cleanly
    BackHandler(enabled = destination != AppDestination.HOME) {
        destination = AppDestination.HOME
    }

    val topDestinations = remember {
        listOf(
            AppDestination.HOME,
            AppDestination.BILLING,
            AppDestination.MATERIALS,
            AppDestination.REPORTS,
            AppDestination.SHOP
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = RoyalBlueDark,
                        tonalElevation = 8.dp
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = destination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest == AppDestination.MATERIALS) materialsLowStockInitial = false
                                    if (dest == AppDestination.BILLING) billingStartInCreate = true
                                    destination = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = InkDark,
                                    selectedTextColor = GoldenYellow,
                                    indicatorColor = GoldenYellow,
                                    unselectedIconColor = Color.White.copy(alpha = 0.8f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = RoyalBlueDark,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = destination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest == AppDestination.MATERIALS) materialsLowStockInitial = false
                                    if (dest == AppDestination.BILLING) billingStartInCreate = true
                                    destination = dest
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = InkDark,
                                    selectedTextColor = GoldenYellow,
                                    indicatorColor = GoldenYellow,
                                    unselectedIconColor = Color.White,
                                    unselectedTextColor = Color.White
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(RoyalBlueDark)
                        .statusBarsPadding()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // Sub-screen back bar for Customers / Purchases / Expenses / Deliveries
                    if (!destination.isTopLevel) {
                        Surface(
                            color = RoyalBlueDark,
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { destination = AppDestination.HOME }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Home",
                                        tint = GoldenYellow
                                    )
                                }
                                Text(
                                    text = "Back to Home",
                                    color = GoldenYellow,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    when (val state = uiState) {
                        is BusinessUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = RoyalBlue)
                                    Text(
                                        text = "Loading Kamaraj Materials...",
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlueDark
                                    )
                                }
                            }
                        }

                        is BusinessUiState.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    shadowElevation = 4.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Unable to load business data",
                                            fontWeight = FontWeight.ExtraBold,
                                            color = FestiveRed
                                        )
                                        Text(text = state.message, fontSize = 13.sp)
                                        Button(onClick = { destination = AppDestination.HOME }) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }

                        is BusinessUiState.Success -> {
                            val data = state.data
                            when (destination) {
                                AppDestination.HOME -> HomeScreen(
                                    data = data,
                                    ownerBitmap = ownerBitmap,
                                    onOpenNewBill = {
                                        billingStartInCreate = true
                                        destination = AppDestination.BILLING
                                    },
                                    onOpenMaterials = { lowOnly ->
                                        materialsLowStockInitial = lowOnly
                                        destination = AppDestination.MATERIALS
                                    },
                                    onOpenCustomers = { destination = AppDestination.CUSTOMERS },
                                    onOpenPurchases = { destination = AppDestination.PURCHASES },
                                    onOpenExpenses = { destination = AppDestination.EXPENSES },
                                    onOpenDeliveries = { destination = AppDestination.DELIVERIES },
                                    onOpenReports = { destination = AppDestination.REPORTS },
                                    onOpenShopDetails = { destination = AppDestination.SHOP },
                                    onSelectBill = { bill ->
                                        previewBill = bill
                                        billingStartInCreate = false
                                        destination = AppDestination.BILLING
                                    }
                                )

                                AppDestination.MATERIALS -> MaterialsScreen(
                                    materials = data.materials,
                                    initialLowStockOnly = materialsLowStockInitial,
                                    isSaving = isSaving,
                                    onAddMaterial = { name, cat, unit, buy, sell, stock, low, onDone ->
                                        viewModel.addMaterial(name, cat, unit, buy, sell, stock, low, onDone)
                                    },
                                    onUpdateMaterial = { id, name, cat, unit, buy, sell, stock, low, onDone ->
                                        viewModel.updateMaterial(id, name, cat, unit, buy, sell, stock, low, onDone)
                                    },
                                    onDeleteMaterial = { viewModel.deleteMaterial(it) }
                                )

                                AppDestination.BILLING -> BillingScreen(
                                    shop = data.shopProfile,
                                    ownerBitmap = ownerBitmap,
                                    materials = data.materials,
                                    bills = data.bills,
                                    isSaving = isSaving,
                                    initialTabCreate = billingStartInCreate,
                                    selectedBillForPreview = previewBill,
                                    onSelectBillForPreview = { previewBill = it },
                                    onCreateBill = { date, mobile, items, disc, trans, paid, delStatus, onCreated ->
                                        viewModel.createBill(
                                            billDate = date,
                                            customerMobile = mobile,
                                            items = items,
                                            discount = disc,
                                            transportCharge = trans,
                                            paidAmount = paid,
                                            deliveryStatus = delStatus,
                                            currentMaterials = data.materials,
                                            currentNextBillNumber = data.shopProfile.nextBillNumber,
                                            onCreated = onCreated
                                        )
                                    },
                                    onDeleteBill = { bill -> viewModel.deleteBill(bill, data.materials) },
                                    onNotify = { viewModel.showMessage(it) }
                                )

                                AppDestination.CUSTOMERS -> CustomersScreen(
                                    customers = data.customerSummaries,
                                    collections = data.collections,
                                    isSaving = isSaving,
                                    onRecordCollection = { bill, amt, date, note, onDone ->
                                        viewModel.recordCollection(bill, amt, date, note, onDone)
                                    }
                                )

                                AppDestination.PURCHASES -> PurchasesScreen(
                                    materials = data.materials,
                                    purchases = data.purchases,
                                    totalSupplierDues = data.totalSupplierDues,
                                    isSaving = isSaving,
                                    onAddPurchase = { date, sup, phone, mat, matName, qty, unit, buy, paid, onDone ->
                                        viewModel.addPurchase(date, sup, phone, mat, matName, qty, unit, buy, paid, onDone)
                                    },
                                    onPaySupplierDue = { p, amt, onDone -> viewModel.paySupplierDue(p, amt, onDone) },
                                    onDeletePurchase = { viewModel.deletePurchase(it) }
                                )

                                AppDestination.EXPENSES -> ExpensesScreen(
                                    expenses = data.expenses,
                                    isSaving = isSaving,
                                    onAddExpense = { date, cat, amt, note, onDone ->
                                        viewModel.addExpense(date, cat, amt, note, onDone)
                                    },
                                    onDeleteExpense = { viewModel.deleteExpense(it) }
                                )

                                AppDestination.DELIVERIES -> DeliveriesScreen(
                                    waitingDeliveries = data.waitingDeliveries,
                                    completedDeliveries = data.completedDeliveries,
                                    onMarkCompleted = { viewModel.markDeliveryCompleted(it) }
                                )

                                AppDestination.REPORTS -> ReportsScreen(
                                    data = data,
                                    onNotify = { viewModel.showMessage(it) }
                                )

                                AppDestination.SHOP -> ShopDetailsScreen(
                                    data = data,
                                    ownerBitmap = ownerBitmap,
                                    isSaving = isSaving,
                                    onOwnerBitmapUpdated = { ownerBitmap = it },
                                    onSaveShopProfile = { name, addr, phone, owner, photo64 ->
                                        viewModel.updateShopProfile(name, addr, phone, owner, photo64)
                                    },
                                    onNotify = { viewModel.showMessage(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
