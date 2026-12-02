package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.TurkishCatalog
import com.example.model.CatalogItem
import com.example.model.InventoryItem
import com.example.model.OpenFoodFactsProduct
import com.example.model.UiState
import com.example.model.WikimediaImage
import com.example.ui.components.ExpiryBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.WikimediaPicture
import kotlin.math.roundToInt

@Composable
fun InventoryScreen(
    inventory: List<InventoryItem>,
    showImages: Boolean,
    wikimediaImages: Map<String, WikimediaImage?>,
    barcodeState: UiState<OpenFoodFactsProduct>?,
    onEnsureImage: (String, String?) -> Unit,
    onCycleImage: (String, String?) -> Unit,
    onLookupBarcode: (String) -> Unit,
    onResetBarcode: () -> Unit,
    onAddItem: (
        catalogId: String?,
        name: String,
        icon: String,
        category: String,
        grams: Double,
        unitLabel: String,
        expiryDays: Int,
        barcode: String?,
        imageUrl: String?,
        attribution: String?
    ) -> Unit,
    onAdjustGrams: (InventoryItem, Double) -> Unit,
    onRemoveItem: (InventoryItem, Boolean) -> Unit,
    onSeedStarterPantry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var showAddSheet by remember { mutableStateOf(false) }
    var showUnitGuide by remember { mutableStateOf(false) }
    var openBarcodeInSheet by remember { mutableStateOf(false) }

    val filtered = remember(inventory, searchQuery, selectedCategory) {
        val normQuery = TurkishCatalog.normalizeTr(searchQuery)
        inventory.filter { item ->
            val catOk = selectedCategory == "Tümü" || item.category == selectedCategory
            val qOk = normQuery.isBlank() || TurkishCatalog.normalizeTr(item.name).contains(normQuery)
            catOk && qOk
        }
    }

    val expiringSoonCount = remember(inventory) {
        inventory.count { it.daysRemaining() <= 3 }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    openBarcodeInSheet = false
                    showAddSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_inventory_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Malzeme Ekle")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Mutfağım",
                    subtitle = "${inventory.size} malzeme kayıtlı" +
                        if (expiringSoonCount > 0) " • $expiringSoonCount tanesinin SKT'si yaklaşıyor" else ""
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            openBarcodeInSheet = true
                            showAddSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_barcode_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Barkod Ara", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showUnitGuide = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_unit_guide_button")
                    ) {
                        Icon(Icons.Filled.Balance, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ölçü Rehberi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Malzeme ara (ör. domates, süt)...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TurkishCatalog.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("cat_chip_${TurkishCatalog.normalizeTr(cat)}")
                        )
                    }
                }
            }

            if (inventory.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_pantry),
                                contentDescription = "Boş kiler illüstrasyonu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                            Text(
                                text = "Mutfağın henüz boş",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Elindeki malzemeleri ekle ya da tek dokunuşla temel Türk mutfağı ürünleriyle başla.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSeedStarterPantry,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("seed_pantry_button")
                                ) {
                                    Text("Örnek Mutfağı Doldur")
                                }
                                Button(
                                    onClick = {
                                        openBarcodeInSheet = false
                                        showAddSheet = true
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Malzeme Ekle")
                                }
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Bu filtreye uygun malzeme bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val catalogItem = remember(item.catalogId, item.name) {
                        TurkishCatalog.findByIdOrName(item.catalogId, item.name)
                    }
                    val wikiKey = "inv_${item.catalogId ?: TurkishCatalog.normalizeTr(item.name)}"
                    val wikiQuery = catalogItem?.wikimediaQuery ?: item.name
                    LaunchedEffect(wikiKey, showImages) {
                        if (showImages && item.imageUrl.isNullOrBlank()) {
                            onEnsureImage(wikiKey, wikiQuery)
                        }
                    }

                    InventoryItemCard(
                        item = item,
                        showImages = showImages,
                        wikiImage = wikimediaImages[wikiKey],
                        onCycleImage = { onCycleImage(wikiKey, wikiQuery) },
                        onAdjustGrams = { delta -> onAdjustGrams(item, delta) },
                        onConsumed = { onRemoveItem(item, false) },
                        onSpoiled = { onRemoveItem(item, true) }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddIngredientSheet(
            initialBarcodeTab = openBarcodeInSheet,
            barcodeState = barcodeState,
            onLookupBarcode = onLookupBarcode,
            onResetBarcode = onResetBarcode,
            onDismiss = {
                showAddSheet = false
                onResetBarcode()
            },
            onConfirmAdd = { cid, name, icon, cat, grams, unit, exp, barcode, imgUrl, attr ->
                onAddItem(cid, name, icon, cat, grams, unit, exp, barcode, imgUrl, attr)
                showAddSheet = false
                onResetBarcode()
            }
        )
    }

    if (showUnitGuide) {
        UnitReferenceDialog(onDismiss = { showUnitGuide = false })
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    showImages: Boolean,
    wikiImage: WikimediaImage?,
    onCycleImage: () -> Unit,
    onAdjustGrams: (Double) -> Unit,
    onConsumed: () -> Unit,
    onSpoiled: () -> Unit
) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showImages) {
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(item.imageUrl).crossfade(true).build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                } else {
                    WikimediaPicture(
                        image = wikiImage,
                        fallbackEmoji = item.icon,
                        contentDescription = item.name,
                        height = 115.dp,
                        onCycleImage = onCycleImage
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = item.icon, style = MaterialTheme.typography.headlineSmall)
                    Column {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${item.category} • ${TurkishCatalog.formatGrams(item.grams)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ExpiryBadge(daysRemaining = item.daysRemaining())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAdjustGrams(-50.0) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "50 gram azalt", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("50g")
                    }
                    OutlinedButton(
                        onClick = { onAdjustGrams(50.0) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "50 gram ekle", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("50g")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onConsumed) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tükendi")
                    }
                    IconButton(onClick = onSpoiled) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Bozuldu olarak işaretle",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIngredientSheet(
    initialBarcodeTab: Boolean,
    barcodeState: UiState<OpenFoodFactsProduct>?,
    onLookupBarcode: (String) -> Unit,
    onResetBarcode: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmAdd: (
        catalogId: String?,
        name: String,
        icon: String,
        category: String,
        grams: Double,
        unitLabel: String,
        expiryDays: Int,
        barcode: String?,
        imageUrl: String?,
        attribution: String?
    ) -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var modeTab by remember { mutableStateOf(if (initialBarcodeTab) 1 else 0) } // 0 = Katalog/Serbest, 1 = Barkod
    var selectedCatalog by remember { mutableStateOf<CatalogItem?>(TurkishCatalog.items.first()) }
    var customName by remember { mutableStateOf(TurkishCatalog.items.first().name) }
    var customCategory by remember { mutableStateOf(TurkishCatalog.items.first().category) }
    var customIcon by remember { mutableStateOf(TurkishCatalog.items.first().icon) }
    var expiryText by remember { mutableStateOf(TurkishCatalog.items.first().expiryDays.toString()) }

    // Unit & visual size state
    var unitMode by remember { mutableStateOf("gram") } // gram, adet, bardak, kasik
    var selectedSizeIndex by remember { mutableStateOf(1) } // 0=küçük, 1=orta, 2=iri
    var amountText by remember { mutableStateOf("500") }

    // Barcode fields
    var barcodeInput by remember { mutableStateOf("") }
    var scannedBarcode by remember { mutableStateOf<String?>(null) }
    var scannedImageUrl by remember { mutableStateOf<String?>(null) }
    var scannedAttribution by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(barcodeState) {
        if (barcodeState is UiState.Success) {
            val p = barcodeState.data
            selectedCatalog = null
            customName = if (p.brand.isNotBlank()) "${p.brand} ${p.name}" else p.name
            customCategory = p.category
            customIcon = "📦"
            expiryText = "60"
            unitMode = "gram"
            amountText = "500"
            scannedBarcode = p.barcode
            scannedImageUrl = p.imageUrl
            scannedAttribution = "Open Food Facts (${p.barcode})"
        }
    }

    val computedGrams = remember(amountText, unitMode, selectedCatalog, selectedSizeIndex) {
        val qty = amountText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val cat = selectedCatalog
        when (unitMode) {
            "adet" -> {
                val perPiece = if (cat != null && cat.sizes.isNotEmpty()) {
                    cat.sizes.getOrNull(selectedSizeIndex)?.gramsPerPiece ?: cat.gramsPerPiece ?: 100.0
                } else {
                    cat?.gramsPerPiece ?: 100.0
                }
                qty * perPiece
            }
            "bardak" -> qty * (cat?.gramsPerCup ?: 200.0)
            "kasik" -> qty * (cat?.gramsPerTablespoon ?: 15.0)
            else -> qty
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Mutfağa Malzeme Ekle", style = MaterialTheme.typography.headlineSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    label = { Text("Katalog / Serbest") }
                )
                FilterChip(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1 },
                    label = { Text("Barkod (Open Food Facts)") }
                )
            }

            if (modeTab == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = barcodeInput,
                        onValueChange = { barcodeInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Barkod numarası (ör. 8690504010005)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onLookupBarcode(barcodeInput) }) {
                        Text("Ara")
                    }
                }
                when (barcodeState) {
                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Food Facts sorgulanıyor...", style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Error -> Text(
                        text = barcodeState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    is UiState.Success -> {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Bulundu: ${barcodeState.data.name} (${barcodeState.data.category})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    null -> Unit
                }
            } else {
                Text("Hızlı Katalog Seçimi", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCatalog == null,
                            onClick = {
                                selectedCatalog = null
                                customName = ""
                                customIcon = "🥫"
                                scannedBarcode = null
                                scannedImageUrl = null
                                scannedAttribution = null
                                onResetBarcode()
                            },
                            label = { Text("✏️ Serbest Yaz") }
                        )
                    }
                    items(TurkishCatalog.items) { cat ->
                        FilterChip(
                            selected = selectedCatalog?.id == cat.id,
                            onClick = {
                                selectedCatalog = cat
                                customName = cat.name
                                customCategory = cat.category
                                customIcon = cat.icon
                                expiryText = cat.expiryDays.toString()
                                unitMode = if (cat.sizes.isNotEmpty() || cat.gramsPerPiece != null) "adet" else "gram"
                                amountText = if (unitMode == "adet") "3" else cat.defaultGrams.roundToInt().toString()
                                selectedSizeIndex = 1
                                scannedBarcode = null
                                scannedImageUrl = null
                                scannedAttribution = null
                            },
                            label = { Text("${cat.icon} ${cat.name}") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("Malzeme adı") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_ingredient_name_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TurkishCatalog.categories.drop(1).forEach { cat ->
                    FilterChip(
                        selected = customCategory == cat,
                        onClick = { customCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            // Unit selector
            Text("Birim & Miktar", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = unitMode == "gram", onClick = { unitMode = "gram" }, label = { Text("Gram") })
                if (selectedCatalog?.gramsPerPiece != null || selectedCatalog == null) {
                    FilterChip(selected = unitMode == "adet", onClick = { unitMode = "adet" }, label = { Text("Adet") })
                }
                if (selectedCatalog?.gramsPerCup != null) {
                    FilterChip(selected = unitMode == "bardak", onClick = { unitMode = "bardak" }, label = { Text("Su Bardağı") })
                }
                if (selectedCatalog?.gramsPerTablespoon != null) {
                    FilterChip(selected = unitMode == "kasik", onClick = { unitMode = "kasik" }, label = { Text("Yemek Kaşığı") })
                }
            }

            // Visual Small / Medium / Large size selector when applicable
            val sizes = selectedCatalog?.sizes.orEmpty()
            if (unitMode == "adet" && sizes.isNotEmpty()) {
                Text("Boy Seçimi", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sizes.forEachIndexed { idx, opt ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedSizeIndex == idx) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedSizeIndex = idx }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = selectedCatalog?.icon ?: "🍅",
                                    style = when (idx) {
                                        0 -> MaterialTheme.typography.bodyLarge
                                        1 -> MaterialTheme.typography.titleLarge
                                        else -> MaterialTheme.typography.headlineSmall
                                    }
                                )
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${opt.gramsPerPiece.roundToInt()} g",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = {
                        Text(
                            when (unitMode) {
                                "adet" -> "Adet"
                                "bardak" -> "Bardak"
                                "kasik" -> "Kaşık"
                                else -> "Miktar (g)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = expiryText,
                    onValueChange = { expiryText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Raf ömrü (gün)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Kaydedilecek miktar: ${TurkishCatalog.formatGrams(computedGrams.coerceAtLeast(1.0))}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = {
                    val grams = computedGrams.coerceAtLeast(1.0)
                    val exp = (expiryText.toIntOrNull() ?: 7).coerceIn(0, 3650)
                    onConfirmAdd(
                        selectedCatalog?.id,
                        customName,
                        customIcon,
                        customCategory,
                        grams,
                        unitMode,
                        exp,
                        scannedBarcode,
                        scannedImageUrl,
                        scannedAttribution
                    )
                },
                enabled = customName.isNotBlank() && computedGrams > 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_add_ingredient_button")
            ) {
                Text("Mutfağa Ekle")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UnitReferenceDialog(onDismiss: () -> Unit) {
    var selectedItem by remember { mutableStateOf(TurkishCatalog.items.first { it.gramsPerCup != null || it.gramsPerTablespoon != null }) }
    var amountStr by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("bardak") }

    val qty = amountStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val converted = when (unit) {
        "bardak" -> qty * (selectedItem.gramsPerCup ?: 200.0)
        "kasik" -> qty * (selectedItem.gramsPerTablespoon ?: 15.0)
        "adet" -> qty * (selectedItem.gramsPerPiece ?: 100.0)
        else -> qty
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ölçü Rehberi & Dönüştürücü") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hızlı Gram Dönüştürücü", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TurkishCatalog.items.filter { it.gramsPerCup != null || it.gramsPerTablespoon != null || it.gramsPerPiece != null }) { item ->
                        FilterChip(
                            selected = selectedItem.id == item.id,
                            onClick = {
                                selectedItem = item
                                unit = when {
                                    item.gramsPerCup != null -> "bardak"
                                    item.gramsPerTablespoon != null -> "kasik"
                                    else -> "adet"
                                }
                            },
                            label = { Text("${item.icon} ${item.name}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Miktar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Column(modifier = Modifier.weight(1.2f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (selectedItem.gramsPerCup != null) {
                                FilterChip(selected = unit == "bardak", onClick = { unit = "bardak" }, label = { Text("Bardak") })
                            }
                            if (selectedItem.gramsPerTablespoon != null) {
                                FilterChip(selected = unit == "kasik", onClick = { unit = "kasik" }, label = { Text("Kaşık") })
                            }
                            if (selectedItem.gramsPerPiece != null) {
                                FilterChip(selected = unit == "adet", onClick = { unit = "adet" }, label = { Text("Adet") })
                            }
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${selectedItem.name}: ≈ ${TurkishCatalog.formatGrams(converted)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                HorizontalDivider()
                Text("Standart Mutfak Ölçüleri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TurkishCatalog.unitReferenceTips.forEach { (measure, gramEq) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(measure, style = MaterialTheme.typography.bodySmall)
                        Text(gramEq, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
