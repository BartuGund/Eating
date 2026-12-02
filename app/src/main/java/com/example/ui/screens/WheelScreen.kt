package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.TurkishCatalog
import com.example.model.RecipeDisplay
import com.example.model.RecipeIngredient
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.random.Random

@Composable
fun WheelScreen(
    recipes: List<RecipeDisplay>,
    onOpenRecipe: (RecipeDisplay) -> Unit,
    onAddMissingToShopping: (List<RecipeIngredient>) -> Unit,
    modifier: Modifier = Modifier
) {
    val filters = listOf("Tümü", "Elimdekilerle (%60+)", "Hızlı (≤25 dk)", "Vejetaryen", "Tatlı")
    var selectedFilter by remember { mutableStateOf("Tümü") }
    var isSpinning by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<RecipeDisplay?>(null) }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val pool = remember(recipes, selectedFilter) {
        val list = when (selectedFilter) {
            "Elimdekilerle (%60+)" -> recipes.filter { it.matchPercent >= 60 }
            "Hızlı (≤25 dk)" -> recipes.filter { it.minutes <= 25 }
            "Vejetaryen" -> recipes.filter { r -> r.tags.any { TurkishCatalog.normalizeTr(it) == "vejetaryen" } }
            "Tatlı" -> recipes.filter { r -> r.tags.any { TurkishCatalog.normalizeTr(it) == "tatli" } }
            else -> recipes
        }
        (if (list.isEmpty()) recipes else list).take(10)
    }

    val sliceColors = listOf(
        Color(0xFFC84B31),
        Color(0xFF3E6B48),
        Color(0xFFD99B26),
        Color(0xFF8C4A32),
        Color(0xFF5A7D60),
        Color(0xFFB56E2B),
        Color(0xFF9C3D28),
        Color(0xFF2D5337),
        Color(0xFFC98720),
        Color(0xFF705042)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = "Bugün Ne Pişirsem?",
            subtitle = "Filtreni seç ve çarkı çevir — mutfak kararsızlığına son"
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                FilterChip(
                    selected = selectedFilter == f,
                    onClick = {
                        if (!isSpinning) {
                            selectedFilter = f
                            winner = null
                        }
                    },
                    label = { Text(f) }
                )
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            val count = pool.size.coerceAtLeast(1)
            val sweep = 360f / count
            val pointerColor = MaterialTheme.colorScheme.onBackground
            val borderColor = MaterialTheme.colorScheme.surface

            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val diameter = size.minDimension
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                rotate(degrees = rotation.value, pivot = center) {
                    for (i in 0 until count) {
                        val startAngle = -90f + i * sweep
                        drawArc(
                            color = sliceColors[i % sliceColors.size],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize
                        )
                        drawArc(
                            color = borderColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize,
                            alpha = 0.25f
                        )
                    }
                    drawCircle(
                        color = borderColor,
                        radius = diameter * 0.14f,
                        center = center
                    )
                }

                // Top pointer triangle
                val ptrPath = Path().apply {
                    moveTo(center.x, 12f)
                    lineTo(center.x - 18f, -14f)
                    lineTo(center.x + 18f, -14f)
                    close()
                }
                drawPath(ptrPath, color = pointerColor)
            }

            Text(
                text = winner?.icon ?: "🍽️",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Button(
            onClick = {
                if (pool.isEmpty() || isSpinning) return@Button
                scope.launch {
                    isSpinning = true
                    winner = null
                    val extraTurns = 4 * 360f + Random.nextFloat() * 360f
                    val target = rotation.value + extraTurns
                    rotation.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing)
                    )
                    // Pointer sits at -90 deg (12 o'clock). Determine slice under pointer:
                    val normalizedAngle = ((360f - (target % 360f)) + 360f) % 360f
                    val sweep = 360f / pool.size
                    val index = floor(normalizedAngle / sweep).toInt() % pool.size
                    winner = pool[index]
                    isSpinning = false
                }
            },
            enabled = pool.isNotEmpty() && !isSpinning,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("spin_wheel_button")
        ) {
            Icon(Icons.Filled.Casino, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isSpinning) "Çark Dönüyor..." else "Çarkı Çevir!")
        }

        if (winner != null) {
            val w = winner!!
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wheel_winner_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${w.icon} ${w.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${w.minutes} dk • %${w.matchPercent} malzeme uyumu • ${w.reasonTr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (w.missingIngredients.isNotEmpty()) {
                        Text(
                            text = "Eksikler: ${w.missingIngredients.joinToString(", ") { it.name }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onOpenRecipe(w) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tarifi Aç")
                        }
                        if (w.missingIngredients.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onAddMissingToShopping(w.missingIngredients) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Eksikleri Ekle")
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Çarkta ${pool.size} tarif hazır. Çevir ve bugünkü menünü belirle!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
