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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MaterialCatalog
import com.example.data.MaterialItem
import com.example.data.StandardMaterialPreset
import com.example.data.formatQty
import com.example.data.formatRupees
import com.example.ui.components.ManualUnitField
import com.example.ui.components.MaterialTileArtwork
import com.example.ui.components.materialCategoryAccent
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

@Composable
fun MaterialsScreen(
    materials: List<MaterialItem>,
    initialLowStockOnly: Boolean,
    isSaving: Boolean,
    onAddMaterial: (name: String, category: String, unit: String, buy: Double, sell: Double, stock: Double, lowStock: Double, onDone: () -> Unit) -> Unit,
    onUpdateMaterial: (id: String, name: String, category: String, unit: String, buy: Double, sell: Double, stock: Double, lowStock: Double, onDone: () -> Unit) -> Unit,
    onDeleteMaterial: (MaterialItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLowStockOnly by remember(initialLowStockOnly) { mutableStateOf(initialLowStockOnly) }
    var editingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<MaterialItem?>(null) }

    val lowStockList = remember(materials) { materials.filter { it.needsRestock() } }
    val displayed = if (showLowStockOnly) lowStockList else materials
    val existingNames = remember(materials) { materials.map { it.name.lowercase() }.toSet() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMaterial = null
                    showAddDialog = true
                },
                containerColor = FestiveRed,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_material_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Custom Material")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlueDark, RoyalBlue, RoyalBlueBright)))
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column {
                        Text(
                            text = "Materials & Stock • பொருட்கள் & இருப்பு",
                            fontFamily = TamilFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = GoldenYellow
                        )
                        Text(
                            text = "${materials.size} materials • ${lowStockList.size} low stock",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // One-Tap Standard Materials Adding Strip
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "One-Tap Add Standard Materials",
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Tap any item below to add immediately, then tap Edit to enter your real prices, unit & stock.",
                        color = InkMuted,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaterialCatalog.standardPresets.forEach { preset: StandardMaterialPreset ->
                            val alreadyAdded = preset.name.lowercase() in existingNames
                            Surface(
                                onClick = {
                                    if (alreadyAdded) {
                                        val existing = materials.firstOrNull {
                                            it.name.equals(preset.name, ignoreCase = true)
                                        }
                                        if (existing != null) {
                                            editingMaterial = existing
                                            showAddDialog = true
                                        }
                                    } else {
                                        onAddMaterial(
                                            preset.name,
                                            preset.category,
                                            preset.suggestedUnit,
                                            0.0,
                                            0.0,
                                            0.0,
                                            preset.defaultLowStock
                                        ) {}
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (alreadyAdded) EmeraldGreen.copy(alpha = 0.14f) else GoldenSoft,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (alreadyAdded) EmeraldGreen else GoldenAmber
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preset_${preset.name.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (alreadyAdded) Icons.Filled.Check else Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = if (alreadyAdded) EmeraldGreen else RoyalBlueDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = preset.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = InkDark
                                        )
                                        Text(
                                            text = preset.tamilLabel,
                                            fontFamily = TamilFontFamily,
                                            fontSize = 10.sp,
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // All / Low Stock Filter Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = !showLowStockOnly,
                        onClick = { showLowStockOnly = false },
                        label = { Text("All (${materials.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = GoldenYellow
                        )
                    )
                    FilterChip(
                        selected = showLowStockOnly,
                        onClick = { showLowStockOnly = true },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (showLowStockOnly) GoldenYellow else FestiveRed,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Need Restock (${lowStockList.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FestiveRed,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (displayed.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, GoldenYellow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = if (showLowStockOnly) "All stock levels look good!" else "No materials added yet",
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalBlueDark,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (showLowStockOnly) {
                                    "Materials at or below their alert level appear here."
                                } else {
                                    "Tap any one-tap material chip above or tap the + button to add your stock."
                                },
                                color = InkMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(displayed, key = { it.id }) { mat ->
                    MaterialStockCard(
                        material = mat,
                        onEdit = {
                            editingMaterial = mat
                            showAddDialog = true
                        },
                        onDelete = { deleteCandidate = mat },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        MaterialEditorDialog(
            initial = editingMaterial,
            isSaving = isSaving,
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, unit, buy, sell, stock, low ->
                val existing = editingMaterial
                if (existing == null) {
                    onAddMaterial(name, cat, unit, buy, sell, stock, low) {
                        showAddDialog = false
                    }
                } else {
                    onUpdateMaterial(existing.id, name, cat, unit, buy, sell, stock, low) {
                        showAddDialog = false
                    }
                }
            }
        )
    }

    deleteCandidate?.let { mat ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${mat.name}?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("This removes ${mat.name} from your stock list. Existing saved bills remain safe.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMaterial(mat)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FestiveRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MaterialStockCard(
    material: MaterialItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val low = material.needsRestock()
    val accent = materialCategoryAccent(material.category)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (low) FestiveRedSoft.copy(alpha = 0.45f) else Color.White),
        border = BorderStroke(1.8.dp, if (low) FestiveRed else accent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialTileArtwork(
                category = material.category,
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = material.name,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalBlueDark,
                        fontSize = 15.sp
                    )
                    if (low) {
                        Surface(color = FestiveRed, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "RESTOCK",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Stock: ${formatQty(material.stockQuantity)} ${material.unit}  (Alert ≤ ${formatQty(material.lowStockAlertLevel)})",
                    fontWeight = FontWeight.Bold,
                    color = if (low) FestiveRed else EmeraldGreen,
                    fontSize = 13.sp
                )
                Text(
                    text = "Buy: ${formatRupees(material.buyPrice)}/${material.unit}  •  Sell: ${formatRupees(material.sellPrice)}/${material.unit}",
                    color = InkMuted,
                    fontSize = 12.sp
                )
            }
            Column {
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${material.name}", tint = RoyalBlue)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete ${material.name}", tint = FestiveRed)
                }
            }
        }
    }
}

@Composable
private fun MaterialEditorDialog(
    initial: MaterialItem?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, unit: String, buy: Double, sell: Double, stock: Double, low: Double) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "sengal") }
    var unit by remember { mutableStateOf(initial?.unit ?: "") }
    var buyText by remember { mutableStateOf(if (initial != null && initial.buyPrice > 0) formatQty(initial.buyPrice) else "") }
    var sellText by remember { mutableStateOf(if (initial != null && initial.sellPrice > 0) formatQty(initial.sellPrice) else "") }
    var stockText by remember { mutableStateOf(if (initial != null) formatQty(initial.stockQuantity) else "") }
    var lowText by remember { mutableStateOf(if (initial != null) formatQty(initial.lowStockAlertLevel) else "10") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "sengal" to "Sengal",
        "m_sand" to "M Sand",
        "free_sand" to "Free Sand",
        "jalli_kal" to "Jalli Kal",
        "steel" to "Steel",
        "cement" to "Cement",
        "other" to "Other"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Material" else "Edit Material",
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Material Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("material_name_input")
                )

                Text("Material Tile Icon", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalBlueDark)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                ManualUnitField(
                    unit = unit,
                    onUnitChange = { unit = it },
                    label = "Unit * (Type any custom unit)",
                    testTagPrefix = "material_unit"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyText,
                        onValueChange = { buyText = it },
                        label = { Text("Buy Price ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = { Text("Sell Price ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowText,
                        onValueChange = { lowText = it },
                        label = { Text("Low Alert ≤") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (errorMsg != null) {
                    Text(text = errorMsg ?: "", color = FestiveRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val cleanName = name.trim()
                    val cleanUnit = unit.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = "Enter a material name."
                        return@Button
                    }
                    if (cleanUnit.isEmpty()) {
                        errorMsg = "Type a unit (e.g. pieces, bags, loads, kg, ton)."
                        return@Button
                    }
                    onSave(
                        cleanName,
                        category,
                        cleanUnit,
                        buyText.toDoubleOrNull() ?: 0.0,
                        sellText.toDoubleOrNull() ?: 0.0,
                        stockText.toDoubleOrNull() ?: 0.0,
                        lowText.toDoubleOrNull() ?: 10.0
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("save_material_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
