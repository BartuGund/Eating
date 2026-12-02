package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.TurkishCatalog
import com.example.model.AutoSuggestion
import com.example.model.ShoppingItem
import com.example.ui.components.SectionHeader

@Composable
fun ShoppingScreen(
    shopping: List<ShoppingItem>,
    autoSuggestions: List<AutoSuggestion>,
    onAddShoppingItem: (catalogId: String?, name: String, icon: String, category: String, grams: Double) -> Unit,
    onToggleDone: (ShoppingItem) -> Unit,
    onDeleteItem: (ShoppingItem) -> Unit,
    onMoveCheckedToPantry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickName by remember { mutableStateOf("") }
    var quickGrams by remember { mutableStateOf("500") }
    val doneCount = remember(shopping) { shopping.count { it.done } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Alışveriş Listesi",
                subtitle = "${shopping.size} ürün • $doneCount tanesi alındı"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = quickName,
                            onValueChange = { quickName = it },
                            placeholder = { Text("Ürün ekle (ör. Süt, Domates)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.7f)
                                .testTag("shopping_name_input")
                        )
                        OutlinedTextField(
                            value = quickGrams,
                            onValueChange = { quickGrams = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Gram") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Button(
                        onClick = {
                            val clean = quickName.trim()
                            if (clean.isNotBlank()) {
                                val cat = TurkishCatalog.findByIdOrName(null, clean)
                                val grams = quickGrams.toDoubleOrNull()?.coerceAtLeast(10.0) ?: (cat?.defaultGrams ?: 500.0)
                                onAddShoppingItem(
                                    cat?.id,
                                    clean,
                                    cat?.icon ?: "🛒",
                                    cat?.category ?: "Temel Gıda",
                                    grams
                                )
                                quickName = ""
                            }
                        },
                        enabled = quickName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shopping_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Listeye Ekle")
                    }
                }
            }
        }

        if (doneCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$doneCount ürün alındı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Tek dokunuşla mutfak envanterine aktar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        FilledTonalButton(
                            onClick = onMoveCheckedToPantry,
                            modifier = Modifier.testTag("move_to_pantry_button")
                        ) {
                            Icon(Icons.Filled.Kitchen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mutfağa Taşı")
                        }
                    }
                }
            }
        }

        if (autoSuggestions.isNotEmpty()) {
            item {
                Text(
                    text = "Akıllı Öneriler",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(autoSuggestions, key = { it.name }) { sug ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.width(210.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${sug.icon} ${sug.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${sug.reason} • ${TurkishCatalog.formatGrams(sug.suggestedGrams)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = {
                                        onAddShoppingItem(
                                            sug.catalogId,
                                            sug.name,
                                            sug.icon,
                                            sug.category,
                                            sug.suggestedGrams
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("+ Ekle")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (shopping.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alışveriş listen boş. Yukarıdan ürün ekleyebilir veya akıllı önerilerden seçebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(shopping, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.done,
                            onCheckedChange = { onToggleDone(item) }
                        )
                        Text(item.icon, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${item.category} • ${TurkishCatalog.formatGrams(item.grams)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteItem(item) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Listeden sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}
