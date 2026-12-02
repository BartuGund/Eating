package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.TurkishCatalog
import com.example.domain.GamificationEngine
import com.example.model.AiVerificationResult
import com.example.model.CookLog
import com.example.model.ImageUtils
import com.example.model.RecipeComment
import com.example.model.RecipeDisplay
import com.example.model.RecipeDoc
import com.example.model.RecipeIngredient
import com.example.model.UiState
import com.example.model.WikimediaImage
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.WikimediaPicture
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailSheet(
    recipe: RecipeDisplay,
    currentUserId: String,
    isModerator: Boolean,
    isLiked: Boolean,
    myRating: Int?,
    comments: List<RecipeComment>,
    recipeCooks: List<CookLog>,
    showImages: Boolean,
    wikiImage: WikimediaImage?,
    aiImageBase64: String?,
    isGeneratingAiImage: Boolean,
    cookVerifyState: UiState<AiVerificationResult>?,
    onDismiss: () -> Unit,
    onCycleImage: () -> Unit,
    onGenerateAiImage: () -> Unit,
    onToggleLike: () -> Unit,
    onRate: (Int) -> Unit,
    onMarkCookedOnly: () -> Unit,
    onAddMissingToShopping: (List<RecipeIngredient>) -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onReport: (targetType: String, targetId: String, parentId: String?, reason: String) -> Unit,
    onVerifyCookPhoto: (Bitmap) -> Unit,
    onResetCookVerify: () -> Unit,
    onSubmitCookLog: (note: String?, bitmap: Bitmap?, deductInventory: Boolean, onDone: () -> Unit) -> Unit,
    onEditRecipe: () -> Unit,
    onDeleteRecipe: () -> Unit,
    onOpenUserProfile: (userId: String, displayName: String) -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var showCookDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var reportReason by remember { mutableStateOf("") }

    val isMine = !recipe.builtIn && recipe.authorId == currentUserId
    val activeBase64 = recipe.photoBase64 ?: aiImageBase64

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
            // Image header
            if (showImages) {
                if (!activeBase64.isNullOrBlank()) {
                    Base64PhotoBox(
                        base64 = activeBase64,
                        contentDescription = recipe.name,
                        height = 200.dp
                    )
                } else if (!recipe.wikimediaQuery.isNullOrBlank()) {
                    WikimediaPicture(
                        image = wikiImage,
                        fallbackEmoji = recipe.icon,
                        contentDescription = recipe.name,
                        height = 200.dp,
                        onCycleImage = onCycleImage
                    )
                }
            }

            if (activeBase64.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onGenerateAiImage,
                    enabled = !isGeneratingAiImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGeneratingAiImage) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Yapay zekâ görseli hazırlanıyor...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Yapay Zekâ ile Tabak Görseli Üret")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${recipe.icon} ${recipe.name}", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${recipe.authorName} • ${recipe.minutes} dk • ${recipe.servings} kişilik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            if (!recipe.builtIn) onOpenUserProfile(recipe.authorId, recipe.authorName)
                        }
                    )
                }
                if (!recipe.builtIn) {
                    Row {
                        if (isMine) {
                            IconButton(onClick = onEditRecipe) {
                                Icon(Icons.Filled.Edit, contentDescription = "Düzenle")
                            }
                            IconButton(onClick = onDeleteRecipe) {
                                Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            IconButton(onClick = onToggleLike) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Beğen",
                                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { reportTarget = Triple("recipe", recipe.id, null) }) {
                                Icon(Icons.Filled.Flag, contentDescription = "Şikayet Et")
                            }
                        }
                    }
                }
            }

            if (recipe.description.isNotBlank()) {
                Text(recipe.description, style = MaterialTheme.typography.bodyMedium)
            }

            // Star rating row for non-author community recipes
            if (!recipe.builtIn && !isMine) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (myRating != null) "Puanın: $myRating/5" else "Tarifi Puanla:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row {
                            (1..5).forEach { star ->
                                IconButton(onClick = { onRate(star) }) {
                                    Icon(
                                        imageVector = if ((myRating ?: 0) >= star) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = "$star yıldız",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action buttons: Cooked + Yaptim photo + Add missing
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showCookDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_cook_log_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Yaptım Fotoğrafı")
                }
                OutlinedButton(
                    onClick = onMarkCookedOnly,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stoktan Düş")
                }
            }

            if (recipe.missingIngredients.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onAddMissingToShopping(recipe.missingIngredients) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${recipe.missingIngredients.size} Eksik Malzemeyi Listeye Ekle")
                }
            }

            HorizontalDivider()

            Text("Malzemeler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            recipe.ingredients.forEach { ing ->
                val isMissing = recipe.missingIngredients.any {
                    TurkishCatalog.normalizeTr(it.name) == TurkishCatalog.normalizeTr(ing.name)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "• ${ing.name}" + if (isMissing) " (eksik)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ing.displayAmount} (${TurkishCatalog.formatGrams(ing.grams)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            Text("Hazırlanışı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            recipe.steps.forEachIndexed { idx, step ->
                Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (recipeCooks.isNotEmpty()) {
                HorizontalDivider()
                Text("Bu Tarifi Yapanlar (${recipeCooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                recipeCooks.take(5).forEach { cook ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cook.userName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (cook.verification == "onaylandi") "Onaylı" else "Bekliyor",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (!cook.photoBase64.isNullOrBlank()) {
                                Base64PhotoBox(base64 = cook.photoBase64, contentDescription = cook.recipeName, height = 130.dp)
                            }
                            if (!cook.note.isNullOrBlank()) {
                                Text(cook.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (!recipe.builtIn) {
                HorizontalDivider()
                Text("Yorumlar (${comments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Yorum yaz...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(commentText)
                                commentText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Yorum gönder")
                    }
                }

                comments.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(c.text, style = MaterialTheme.typography.bodySmall)
                        }
                        if (c.authorId == currentUserId || isMine || isModerator) {
                            IconButton(onClick = { onDeleteComment(c.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Yorumu sil", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(onClick = { reportTarget = Triple("comment", c.id, recipe.id) }) {
                                Icon(Icons.Filled.Flag, contentDescription = "Yorumu şikayet et", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCookDialog) {
        CookLogSubmitDialog(
            recipe = recipe,
            cookVerifyState = cookVerifyState,
            onVerifyPhoto = onVerifyCookPhoto,
            onResetVerify = onResetCookVerify,
            onDismiss = {
                onResetCookVerify()
                showCookDialog = false
            },
            onSubmit = { note, bitmap, deduct ->
                onSubmitCookLog(note, bitmap, deduct) {
                    showCookDialog = false
                }
            }
        )
    }

    if (reportTarget != null) {
        val (tType, tId, pId) = reportTarget!!
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("İçeriği Şikayet Et") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Şikayet nedeni") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reportReason.isNotBlank()) {
                            onReport(tType, tId, pId, reportReason)
                            reportReason = ""
                            reportTarget = null
                        }
                    }
                ) { Text("Gönder") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun CookLogSubmitDialog(
    recipe: RecipeDisplay,
    cookVerifyState: UiState<AiVerificationResult>?,
    onVerifyPhoto: (Bitmap) -> Unit,
    onResetVerify: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (note: String?, bitmap: Bitmap?, deductInventory: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf("") }
    var deductInventory by remember { mutableStateOf(true) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageUtils.loadAndResizeBitmap(context, uri, 512)
                selectedBitmap = bmp
                onResetVerify()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = cameraUri
        if (ok && uri != null) {
            scope.launch {
                val bmp = ImageUtils.loadAndResizeBitmap(context, uri, 512)
                selectedBitmap = bmp
                onResetVerify()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yaptım! Paylaş") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${recipe.icon} ${recipe.name} için tabak fotoğrafı ekle ve yapay zekâ ön kontrolüyle doğrulama al.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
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
                }

                if (selectedBitmap != null) {
                    Image(
                        bitmap = selectedBitmap!!.asImageBitmap(),
                        contentDescription = "Seçilen yemek fotoğrafı",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Button(
                        onClick = { onVerifyPhoto(selectedBitmap!!) },
                        enabled = cookVerifyState !is UiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_verify_cook_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Yapay Zekâ Ön Kontrolü Yap")
                    }
                }

                when (cookVerifyState) {
                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Gemini fotoğrafı inceliyor...", style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Success -> {
                        val res = cookVerifyState.data
                        Surface(
                            color = if (res.matchesRecipe) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ön Kontrol (%${res.confidence}): ${res.summaryTr}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is UiState.Error -> Text(
                        text = cookVerifyState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    null -> Unit
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Kısa not (isteğe bağlı)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = deductInventory,
                        onCheckedChange = { deductInventory = it }
                    )
                    Text("Kullanılan malzemeleri mutfaktan düş", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(note.takeIf { it.isNotBlank() }, selectedBitmap, deductInventory)
                },
                modifier = Modifier.testTag("submit_cook_button")
            ) {
                Text("Paylaş (+5 p)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
fun UserProfileDialog(
    userId: String,
    displayName: String,
    allRecipes: List<RecipeDoc>,
    allCooks: List<CookLog>,
    onDismiss: () -> Unit
) {
    val summary = remember(userId, allRecipes, allCooks) {
        GamificationEngine.computeUserSummary(userId, allRecipes, allCooks)
    }
    val userRecipes = remember(userId, allRecipes) {
        allRecipes.filter { it.authorId == userId && it.visibility == "public" }
    }
    val userCooks = remember(userId, allCooks) {
        allCooks.filter { it.userId == userId }.take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary.title.icon, style = MaterialTheme.typography.headlineSmall)
                Column {
                    Text(displayName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${summary.title.name} • ${summary.totalPoints} puan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Paylaştığı Tarifler (${userRecipes.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (userRecipes.isEmpty()) {
                    Text("Henüz herkese açık tarif yok.", style = MaterialTheme.typography.bodySmall)
                } else {
                    userRecipes.forEach { r ->
                        Text("${r.icon} ${r.name} • ❤️ ${r.likeCount}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider()
                Text("Son Pişirmeler (${userCooks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (userCooks.isEmpty()) {
                    Text("Henüz 'Yaptım' paylaşımı yok.", style = MaterialTheme.typography.bodySmall)
                } else {
                    userCooks.forEach { c ->
                        Text("🍽️ ${c.recipeName} (${c.verification})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
