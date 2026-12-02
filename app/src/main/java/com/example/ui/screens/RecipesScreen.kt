package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TurkishCatalog
import com.example.model.RecipeDisplay
import com.example.model.WikimediaImage
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.WikimediaPicture

@Composable
fun RecipesScreen(
    rankedRecipes: List<RecipeDisplay>,
    currentUserId: String,
    myLikes: Set<String>,
    showImages: Boolean,
    wikimediaImages: Map<String, WikimediaImage?>,
    aiGeneratedImages: Map<String, String>,
    onEnsureImage: (String, String?) -> Unit,
    onCycleImage: (String, String?) -> Unit,
    onOpenRecipe: (RecipeDisplay) -> Unit,
    onCreateRecipe: () -> Unit,
    onEditRecipe: (RecipeDisplay) -> Unit,
    onDeleteRecipe: (RecipeDisplay) -> Unit,
    onToggleLike: (RecipeDisplay) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Elimdekilerle, 1=Topluluk, 2=Tariflerim
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Tümü") }

    val availableTags = remember {
        listOf("Tümü", "ana yemek", "çorba", "kahvaltı", "vejetaryen", "hızlı", "tatlı", "hamur işi", "salata")
    }

    val displayedRecipes = remember(rankedRecipes, selectedSubTab, searchQuery, selectedTag, currentUserId) {
        val base = when (selectedSubTab) {
            0 -> rankedRecipes.sortedByDescending { it.personalScore }
            1 -> rankedRecipes.filter { !it.builtIn && it.visibility == "public" }
                .sortedByDescending { it.likeCount + it.madeCount }
            else -> rankedRecipes.filter { !it.builtIn && it.authorId == currentUserId }
        }
        val normQuery = TurkishCatalog.normalizeTr(searchQuery)
        val normTag = TurkishCatalog.normalizeTr(selectedTag)
        base.filter { r ->
            val qOk = normQuery.isBlank() ||
                TurkishCatalog.normalizeTr(r.name).contains(normQuery) ||
                r.ingredients.any { TurkishCatalog.normalizeTr(it.name).contains(normQuery) }
            val tagOk = selectedTag == "Tümü" || r.tags.any { TurkishCatalog.normalizeTr(it) == normTag }
            qOk && tagOk
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateRecipe,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_recipe_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Yeni Tarif Paylaş")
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
                    title = "Tarifler",
                    subtitle = "Elindeki malzemelere göre sıralanmış ve topluluktan tarifler"
                )
            }

            item {
                TabRow(selectedTabIndex = selectedSubTab) {
                    Tab(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        text = { Text("Elimdekilerle") },
                        modifier = Modifier.testTag("recipes_tab_pantry")
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        text = { Text("Topluluk") },
                        modifier = Modifier.testTag("recipes_tab_community")
                    )
                    Tab(
                        selected = selectedSubTab == 2,
                        onClick = { selectedSubTab = 2 },
                        text = { Text("Tariflerim") },
                        modifier = Modifier.testTag("recipes_tab_mine")
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tarif veya malzeme ara...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recipes_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableTags) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            if (displayedRecipes.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (selectedSubTab) {
                                    1 -> "Henüz topluluk tarifi yok"
                                    2 -> "Henüz kendi tarifini eklemedin"
                                    else -> "Aramanla eşleşen tarif bulunamadı"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sağ alttaki + düğmesiyle kendi tarifini oluşturup paylaşabilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedRecipes, key = { it.id }) { recipe ->
                    val wikiKey = "rec_${recipe.id}"
                    LaunchedEffect(wikiKey, showImages) {
                        if (showImages && recipe.photoBase64.isNullOrBlank() && !recipe.wikimediaQuery.isNullOrBlank()) {
                            onEnsureImage(wikiKey, recipe.wikimediaQuery)
                        }
                    }

                    RecipeSummaryCard(
                        recipe = recipe,
                        isMine = !recipe.builtIn && recipe.authorId == currentUserId,
                        isLiked = recipe.id in myLikes,
                        showImages = showImages,
                        wikiImage = wikimediaImages[wikiKey],
                        aiImageBase64 = aiGeneratedImages[recipe.id],
                        onCycleImage = { onCycleImage(wikiKey, recipe.wikimediaQuery) },
                        onClick = { onOpenRecipe(recipe) },
                        onEdit = { onEditRecipe(recipe) },
                        onDelete = { onDeleteRecipe(recipe) },
                        onToggleLike = { onToggleLike(recipe) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeSummaryCard(
    recipe: RecipeDisplay,
    isMine: Boolean,
    isLiked: Boolean,
    showImages: Boolean,
    wikiImage: WikimediaImage?,
    aiImageBase64: String?,
    onCycleImage: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleLike: () -> Unit
) {
    val activeBase64 = recipe.photoBase64 ?: aiImageBase64
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recipe_card_${recipe.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showImages) {
                when {
                    !activeBase64.isNullOrBlank() -> Base64PhotoBox(
                        base64 = activeBase64,
                        contentDescription = recipe.name,
                        height = 150.dp
                    )
                    !recipe.wikimediaQuery.isNullOrBlank() -> WikimediaPicture(
                        image = wikiImage,
                        fallbackEmoji = recipe.icon,
                        contentDescription = recipe.name,
                        height = 150.dp,
                        onCycleImage = onCycleImage
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(recipe.icon, style = MaterialTheme.typography.headlineSmall)
                    Column {
                        Text(
                            text = recipe.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = recipe.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (recipe.visibility == "private") {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Sadece ben",
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = when {
                        recipe.matchPercent >= 80 -> MaterialTheme.colorScheme.secondaryContainer
                        recipe.matchPercent >= 50 -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "%${recipe.matchPercent} uyum",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            recipe.matchPercent >= 80 -> MaterialTheme.colorScheme.onSecondaryContainer
                            recipe.matchPercent >= 50 -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (recipe.description.isNotBlank()) {
                Text(
                    text = recipe.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = recipe.reasonTr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${recipe.minutes} dk", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!recipe.builtIn) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (recipe.ratingCount > 0) String.format("%.1f", recipe.averageRating) else "-",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "${recipe.madeCount} yaptı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!recipe.builtIn && !isMine) {
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isLiked) "Beğeniyi kaldır" else "Beğen",
                                tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (recipe.likeCount > 0) {
                            Text("${recipe.likeCount}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isMine) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Tarifi düzenle")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Tarifi sil", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
