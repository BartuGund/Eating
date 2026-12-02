package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.TurkishCatalog
import com.example.model.ImageUtils
import com.example.model.RecipeDisplay
import com.example.model.RecipeIngredient
import com.example.ui.components.Base64PhotoBox
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorSheet(
    editingRecipe: RecipeDisplay?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        icon: String,
        description: String,
        minutes: Int,
        servings: Int,
        visibility: String,
        tags: List<String>,
        ingredients: List<RecipeIngredient>,
        steps: List<String>,
        photoBase64: String?
    ) -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(editingRecipe?.id) { mutableStateOf(editingRecipe?.name.orEmpty()) }
    var icon by remember(editingRecipe?.id) { mutableStateOf(editingRecipe?.icon ?: "🍲") }
    var description by remember(editingRecipe?.id) { mutableStateOf(editingRecipe?.description.orEmpty()) }
    var minutesText by remember(editingRecipe?.id) { mutableStateOf((editingRecipe?.minutes ?: 30).toString()) }
    var servingsText by remember(editingRecipe?.id) { mutableStateOf((editingRecipe?.servings ?: 4).toString()) }
    var visibility by remember(editingRecipe?.id) { mutableStateOf(editingRecipe?.visibility ?: "public") }

    val selectedTags = remember(editingRecipe?.id) {
        mutableStateListOf<String>().apply {
            addAll(editingRecipe?.tags ?: listOf("ana yemek"))
        }
    }
    val ingredients = remember(editingRecipe?.id) {
        mutableStateListOf<RecipeIngredient>().apply {
            addAll(editingRecipe?.ingredients ?: emptyList())
        }
    }
    val steps = remember(editingRecipe?.id) {
        mutableStateListOf<String>().apply {
            addAll(editingRecipe?.steps ?: listOf(""))
        }
    }

    var existingPhotoBase64 by remember(editingRecipe?.id) { mutableStateOf(editingRecipe?.photoBase64) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }

    var ingName by remember { mutableStateOf("") }
    var ingGrams by remember { mutableStateOf("150") }
    var ingCatalogId by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf("🍲", "🍳", "🥗", "🥣", "🍝", "🥧", "🍮", "🍗", "🍆", "🍰")
    val tagOptions = listOf("ana yemek", "çorba", "kahvaltı", "vejetaryen", "hızlı", "tatlı", "hamur işi", "salata")

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                pickedBitmap = ImageUtils.loadAndResizeBitmap(context, uri, 512)
                existingPhotoBase64 = null
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = cameraUri
        if (ok && uri != null) {
            scope.launch {
                pickedBitmap = ImageUtils.loadAndResizeBitmap(context, uri, 512)
                existingPhotoBase64 = null
            }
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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingRecipe == null) "Yeni Tarif Paylaş" else "Tarifi Düzenle",
                style = MaterialTheme.typography.headlineSmall
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(iconOptions) { emoji ->
                    FilterChip(
                        selected = icon == emoji,
                        onClick = { icon = emoji },
                        label = { Text(emoji) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tarif adı") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Kısa açıklama") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Süre (dk)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Porsiyon") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = visibility == "public",
                    onClick = { visibility = "public" },
                    label = { Text("Herkese Açık") }
                )
                FilterChip(
                    selected = visibility == "private",
                    onClick = { visibility = "private" },
                    label = { Text("Sadece Ben") }
                )
            }

            // Photo Upload
            Text("Tarif Fotoğrafı", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Galeri")
                }
                OutlinedButton(
                    onClick = {
                        val uri = ImageUtils.createCameraPhotoUri(context)
                        cameraUri = uri
                        cameraLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kamera")
                }
                if (pickedBitmap != null || !existingPhotoBase64.isNullOrBlank()) {
                    TextButton(onClick = {
                        pickedBitmap = null
                        existingPhotoBase64 = null
                    }) { Text("Kaldır") }
                }
            }
            if (pickedBitmap != null) {
                Image(
                    bitmap = pickedBitmap!!.asImageBitmap(),
                    contentDescription = "Seçilen tarif fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            } else if (!existingPhotoBase64.isNullOrBlank()) {
                Base64PhotoBox(base64 = existingPhotoBase64!!, contentDescription = name, height = 140.dp)
            }

            // Tags
            Text("Etiketler", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tagOptions) { tag ->
                    FilterChip(
                        selected = tag in selectedTags,
                        onClick = {
                            if (tag in selectedTags) selectedTags.remove(tag) else selectedTags.add(tag)
                        },
                        label = { Text(tag) }
                    )
                }
            }

            HorizontalDivider()

            // Ingredients
            Text("Malzemeler (${ingredients.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TurkishCatalog.items.take(15)) { cat ->
                    FilterChip(
                        selected = ingCatalogId == cat.id,
                        onClick = {
                            ingCatalogId = cat.id
                            ingName = cat.name
                            ingGrams = (cat.gramsPerPiece ?: 150.0).toInt().toString()
                        },
                        label = { Text("${cat.icon} ${cat.name}") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = ingName,
                    onValueChange = {
                        ingName = it
                        ingCatalogId = TurkishCatalog.findByIdOrName(null, it)?.id
                    },
                    label = { Text("Malzeme") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
                OutlinedTextField(
                    value = ingGrams,
                    onValueChange = { ingGrams = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Gram") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                IconButton(
                    onClick = {
                        val g = ingGrams.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0
                        if (ingName.isNotBlank()) {
                            ingredients.add(
                                RecipeIngredient(
                                    catalogId = ingCatalogId,
                                    name = ingName.trim(),
                                    grams = g,
                                    displayAmount = TurkishCatalog.formatGrams(g)
                                )
                            )
                            ingName = ""
                            ingCatalogId = null
                        }
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Malzeme ekle")
                }
            }

            ingredients.forEachIndexed { idx, ing ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${ing.name} • ${TurkishCatalog.formatGrams(ing.grams)}", style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { ingredients.removeAt(idx) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Malzemeyi sil", modifier = Modifier.size(16.dp))
                    }
                }
            }

            HorizontalDivider()

            // Reorderable Steps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Yapılış Adımları", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = { steps.add("") }) { Text("+ Adım Ekle") }
            }

            steps.forEachIndexed { idx, stepText ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { steps[idx] = it },
                        label = { Text("${idx + 1}. Adım") },
                        modifier = Modifier.weight(1f)
                    )
                    Column {
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    val tmp = steps[idx - 1]
                                    steps[idx - 1] = steps[idx]
                                    steps[idx] = tmp
                                }
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Yukarı taşı", modifier = Modifier.size(16.dp))
                            }
                        }
                        if (idx < steps.lastIndex) {
                            IconButton(
                                onClick = {
                                    val tmp = steps[idx + 1]
                                    steps[idx + 1] = steps[idx]
                                    steps[idx] = tmp
                                }
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Aşağı taşı", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (steps.size > 1) {
                        IconButton(onClick = { steps.removeAt(idx) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Adımı sil", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val photoB64 = pickedBitmap?.let { ImageUtils.bitmapToBase64(it, quality = 70) }
                        ?: existingPhotoBase64
                    onSave(
                        editingRecipe?.id,
                        name,
                        icon,
                        description,
                        (minutesText.toIntOrNull() ?: 30).coerceIn(1, 1440),
                        (servingsText.toIntOrNull() ?: 4).coerceIn(1, 50),
                        visibility,
                        selectedTags.toList(),
                        ingredients.toList(),
                        steps.map { it.trim() }.filter { it.isNotBlank() },
                        photoB64
                    )
                },
                enabled = name.isNotBlank() && ingredients.isNotEmpty() && steps.any { it.isNotBlank() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_recipe_button")
            ) {
                Text(if (editingRecipe == null) "Tarifi Paylaş" else "Değişiklikleri Kaydet")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
