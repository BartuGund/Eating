package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.AiCulinaryService
import com.example.data.BuiltInRecipes
import com.example.data.MutfakRepository
import com.example.data.TurkishCatalog
import com.example.data.WikimediaAndFoodClient
import com.example.domain.AnalyticsEngine
import com.example.domain.GamificationEngine
import com.example.domain.PersonalizeEngine
import com.example.model.AiVerificationResult
import com.example.model.AutoSuggestion
import com.example.model.ContentReport
import com.example.model.CookLog
import com.example.model.GamificationSummary
import com.example.model.HistoryEvent
import com.example.model.ImageUtils
import com.example.model.InventoryItem
import com.example.model.KitchenAnalytics
import com.example.model.LeaderboardEntry
import com.example.model.OpenFoodFactsProduct
import com.example.model.RecipeComment
import com.example.model.RecipeDisplay
import com.example.model.RecipeDoc
import com.example.model.RecipeIngredient
import com.example.model.ShoppingItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.WikimediaImage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MutfakViewModel(
    val user: FirebaseUser,
    private val repository: MutfakRepository,
    private val wikimediaClient: WikimediaAndFoodClient,
    private val aiService: AiCulinaryService
) : ViewModel() {

    val uid: String = user.uid
    private val bootstrappedMod: Boolean = repository.isBootstrappedMod(user)

    private val _isModerator = MutableStateFlow(bootstrappedMod)
    val isModerator: StateFlow<Boolean> = _isModerator.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { err ->
            val firestoreError = generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && err is CancellationException) throw err
            _errorBanner.value = firestoreError?.localizedMessage
                ?: err.localizedMessage
                ?: "Veri senkronizasyon hatası"
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(uid).safeState(null)

    val userSettings: StateFlow<UserSettings> =
        repository.observeUserSettings(uid).safeState(UserSettings(id = "settings", userId = uid))

    val inventory: StateFlow<List<InventoryItem>> =
        repository.observeInventory(uid).safeState(emptyList())

    val shopping: StateFlow<List<ShoppingItem>> =
        repository.observeShopping(uid).safeState(emptyList())

    val history: StateFlow<List<HistoryEvent>> =
        repository.observeHistory(uid).safeState(emptyList())

    val publicRecipes: StateFlow<List<RecipeDoc>> =
        repository.observePublicRecipes().safeState(emptyList())

    val myRecipes: StateFlow<List<RecipeDoc>> =
        repository.observeMyRecipes(uid).safeState(emptyList())

    val myLikes: StateFlow<Set<String>> =
        repository.observeMyLikes(uid).safeState(emptySet())

    val myRatings: StateFlow<Map<String, Int>> =
        repository.observeMyRatings(uid).safeState(emptyMap())

    val publicCooks: StateFlow<List<CookLog>> =
        repository.observePublicCooks().safeState(emptyList())

    val myCooks: StateFlow<List<CookLog>> =
        repository.observeMyCooks(uid).safeState(emptyList())

    val reports: StateFlow<List<ContentReport>> =
        repository.observeReports(uid, bootstrappedMod).safeState(emptyList())

    val allCommunityRecipes: StateFlow<List<RecipeDoc>> =
        combine(publicRecipes, myRecipes) { pub, mine ->
            (mine + pub).distinctBy { it.id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allVisibleCooks: StateFlow<List<CookLog>> =
        combine(publicCooks, myCooks) { pub, mine ->
            (mine + pub).distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rankedRecipes: StateFlow<List<RecipeDisplay>> =
        combine(
            allCommunityRecipes,
            inventory,
            userSettings,
            history,
            myLikes
        ) { community, inv, settings, hist, likes ->
            PersonalizeEngine.rankRecipes(
                builtIn = BuiltInRecipes.list,
                community = community,
                inventory = inv,
                preferredTags = settings.preferredTags,
                history = hist,
                likedRecipeIds = likes
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val gamification: StateFlow<GamificationSummary> =
        combine(allCommunityRecipes, allVisibleCooks) { recipes, cooks ->
            GamificationEngine.computeUserSummary(uid, recipes, cooks)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            GamificationEngine.computeUserSummary(uid, emptyList(), emptyList())
        )

    val weeklyLeaderboard: StateFlow<List<LeaderboardEntry>> =
        combine(allCommunityRecipes, allVisibleCooks) { recipes, cooks ->
            GamificationEngine.computeLeaderboard(recipes, cooks, periodDays = 7)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val monthlyLeaderboard: StateFlow<List<LeaderboardEntry>> =
        combine(allCommunityRecipes, allVisibleCooks) { recipes, cooks ->
            GamificationEngine.computeLeaderboard(recipes, cooks, periodDays = 30)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trendingRecipeId: StateFlow<String?> =
        allVisibleCooks
            .map { GamificationEngine.findTrendingRecipeId(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val analytics: StateFlow<KitchenAnalytics> =
        history
            .map { AnalyticsEngine.compute(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000L),
                AnalyticsEngine.compute(emptyList())
            )

    val autoSuggestions: StateFlow<List<AutoSuggestion>> =
        combine(rankedRecipes, inventory, shopping) { recipes, inv, shop ->
            val shopNames = shop.map { TurkishCatalog.normalizeTr(it.name) }.toSet()
            val out = mutableListOf<AutoSuggestion>()

            // Suggest missing items from top 60%+ matching recipes
            for (r in recipes.filter { it.matchPercent in 50..95 }.take(4)) {
                for (m in r.missingIngredients) {
                    val norm = TurkishCatalog.normalizeTr(m.name)
                    if (norm !in shopNames && out.none { TurkishCatalog.normalizeTr(it.name) == norm }) {
                        val cat = TurkishCatalog.findByIdOrName(m.catalogId, m.name)
                        out.add(
                            AutoSuggestion(
                                name = m.name,
                                icon = cat?.icon ?: "🛒",
                                category = cat?.category ?: "Temel Gıda",
                                catalogId = cat?.id ?: m.catalogId,
                                suggestedGrams = m.grams.coerceAtLeast(cat?.defaultGrams ?: 250.0),
                                reason = "'${r.name}' için eksik"
                            )
                        )
                    }
                }
            }

            // Suggest staples running critically low
            for (item in inv) {
                val cat = TurkishCatalog.findByIdOrName(item.catalogId, item.name)
                if (cat != null && item.grams < cat.defaultGrams * 0.25) {
                    val norm = TurkishCatalog.normalizeTr(item.name)
                    if (norm !in shopNames && out.none { TurkishCatalog.normalizeTr(it.name) == norm }) {
                        out.add(
                            AutoSuggestion(
                                name = item.name,
                                icon = item.icon,
                                category = item.category,
                                catalogId = item.catalogId,
                                suggestedGrams = cat.defaultGrams,
                                reason = "Mutfakta azaldı (${TurkishCatalog.formatGrams(item.grams)} kaldı)"
                            )
                        )
                    }
                }
            }
            out.take(8)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Wikimedia, Barcode & AI States ---

    private val _wikimediaImages = MutableStateFlow<Map<String, WikimediaImage?>>(emptyMap())
    val wikimediaImages: StateFlow<Map<String, WikimediaImage?>> = _wikimediaImages.asStateFlow()
    private val inFlightWikiKeys = mutableSetOf<String>()

    private val _aiGeneratedImages = MutableStateFlow<Map<String, String>>(emptyMap())
    val aiGeneratedImages: StateFlow<Map<String, String>> = _aiGeneratedImages.asStateFlow()

    private val _generatingImageRecipeId = MutableStateFlow<String?>(null)
    val generatingImageRecipeId: StateFlow<String?> = _generatingImageRecipeId.asStateFlow()

    private val _barcodeState = MutableStateFlow<UiState<OpenFoodFactsProduct>?>(null)
    val barcodeState: StateFlow<UiState<OpenFoodFactsProduct>?> = _barcodeState.asStateFlow()

    private val _cookVerifyState = MutableStateFlow<UiState<AiVerificationResult>?>(null)
    val cookVerifyState: StateFlow<UiState<AiVerificationResult>?> = _cookVerifyState.asStateFlow()

    private val _activeComments = MutableStateFlow<List<RecipeComment>>(emptyList())
    val activeComments: StateFlow<List<RecipeComment>> = _activeComments.asStateFlow()
    private var commentsJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(user).onFailure { err ->
                _errorBanner.value = err.localizedMessage
            }
            _isModerator.value = repository.checkIsBootstrappedOrDocModerator(user)
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissErrorBanner() {
        _errorBanner.value = null
    }

    // --- Wikimedia & AI Image Helpers ---

    fun ensureWikimediaImage(cacheKey: String, query: String?) {
        if (query.isNullOrBlank()) return
        if (!userSettings.value.showImages) return
        if (_wikimediaImages.value.containsKey(cacheKey) || cacheKey in inFlightWikiKeys) return

        inFlightWikiKeys.add(cacheKey)
        viewModelScope.launch {
            try {
                val img = wikimediaClient.fetchWikimediaImage(cacheKey, query)
                _wikimediaImages.update { it + (cacheKey to img) }
            } finally {
                inFlightWikiKeys.remove(cacheKey)
            }
        }
    }

    fun cycleWikimediaImage(cacheKey: String, query: String?) {
        if (query.isNullOrBlank()) return
        viewModelScope.launch {
            val nextOffset = wikimediaClient.advanceOffset(cacheKey)
            val img = wikimediaClient.fetchWikimediaImage(cacheKey, query, forceOffset = nextOffset)
            _wikimediaImages.update { it + (cacheKey to img) }
        }
    }

    fun getSavedOrCachedAiRecipeImage(recipeId: String): String? {
        return _aiGeneratedImages.value[recipeId]
            ?: wikimediaClient.getSavedAiRecipeImage(recipeId)?.also { saved ->
                _aiGeneratedImages.update { it + (recipeId to saved) }
            }
    }

    fun generateAiRecipePhoto(recipe: RecipeDisplay) {
        if (_generatingImageRecipeId.value != null) return
        _generatingImageRecipeId.value = recipe.id
        viewModelScope.launch {
            aiService.generateRecipeImage(recipe.name, recipe.description)
                .onSuccess { bitmap ->
                    val b64 = ImageUtils.bitmapToBase64(bitmap, quality = 74)
                    wikimediaClient.saveAiRecipeImage(recipe.id, b64)
                    _aiGeneratedImages.update { it + (recipe.id to b64) }
                    showMessage("Yapay zekâ görseli oluşturuldu.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Görsel üretilemedi.")
                }
            _generatingImageRecipeId.value = null
        }
    }

    fun clearImageCaches() {
        wikimediaClient.clearImageCaches()
        _wikimediaImages.value = emptyMap()
        _aiGeneratedImages.value = emptyMap()
        showMessage("Görsel önbelleği temizlendi.")
    }

    // --- Barcode (Open Food Facts) ---

    fun lookupBarcode(barcode: String) {
        _barcodeState.value = UiState.Loading
        viewModelScope.launch {
            wikimediaClient.lookupBarcode(barcode)
                .onSuccess { product -> _barcodeState.value = UiState.Success(product) }
                .onFailure { err ->
                    _barcodeState.value = UiState.Error(err.localizedMessage ?: "Barkod bulunamadı.")
                }
        }
    }

    fun resetBarcodeState() {
        _barcodeState.value = null
    }

    // --- Inventory Actions ---

    fun addInventoryItem(
        catalogId: String?,
        name: String,
        icon: String,
        category: String,
        grams: Double,
        unitLabel: String,
        expiryDays: Int,
        barcode: String? = null,
        imageUrl: String? = null,
        attribution: String? = null
    ) {
        viewModelScope.launch {
            repository.addInventoryItem(
                catalogId = catalogId,
                name = name,
                icon = icon,
                category = category,
                grams = grams,
                unitLabel = unitLabel,
                expiryDays = expiryDays,
                barcode = barcode,
                imageUrl = imageUrl,
                attribution = attribution
            ).onSuccess {
                showMessage("$name mutfağa eklendi.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Malzeme eklenemedi.")
            }
        }
    }

    fun adjustInventoryGrams(item: InventoryItem, deltaGrams: Double) {
        viewModelScope.launch {
            val next = item.grams + deltaGrams
            repository.updateInventoryGrams(item, next).onFailure {
                showMessage(it.localizedMessage ?: "Miktar güncellenemedi.")
            }
        }
    }

    fun removeInventoryItem(item: InventoryItem, spoiled: Boolean) {
        viewModelScope.launch {
            repository.removeInventoryItem(item, spoiled)
                .onSuccess {
                    showMessage(if (spoiled) "${item.name} israf olarak kaydedildi." else "${item.name} tüketildi.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "İşlem yapılamadı.")
                }
        }
    }

    fun seedStarterPantry() {
        viewModelScope.launch {
            repository.seedStarterPantry()
                .onSuccess { showMessage("Başlangıç mutfak malzemeleri eklendi!") }
                .onFailure { showMessage(it.localizedMessage ?: "Örnek veriler eklenemedi.") }
        }
    }

    // --- Shopping List Actions ---

    fun addShoppingItem(
        catalogId: String?,
        name: String,
        icon: String,
        category: String,
        grams: Double
    ) {
        viewModelScope.launch {
            repository.addShoppingItem(catalogId, name, icon, category, grams)
                .onSuccess { showMessage("$name alışveriş listesine eklendi.") }
                .onFailure { showMessage(it.localizedMessage ?: "Listeye eklenemedi.") }
        }
    }

    fun addMissingIngredientsToShopping(missing: List<RecipeIngredient>) {
        if (missing.isEmpty()) return
        viewModelScope.launch {
            var added = 0
            val existing = shopping.value.map { TurkishCatalog.normalizeTr(it.name) }.toSet()
            for (ing in missing) {
                if (TurkishCatalog.normalizeTr(ing.name) in existing) continue
                val cat = TurkishCatalog.findByIdOrName(ing.catalogId, ing.name)
                repository.addShoppingItem(
                    catalogId = cat?.id ?: ing.catalogId,
                    name = ing.name,
                    icon = cat?.icon ?: "🛒",
                    category = cat?.category ?: "Temel Gıda",
                    grams = ing.grams.coerceAtLeast(10.0)
                ).onSuccess { added++ }
            }
            if (added > 0) showMessage("$added eksik malzeme listeye eklendi.")
            else showMessage("Eksik malzemeler zaten listenizde.")
        }
    }

    fun toggleShoppingDone(item: ShoppingItem) {
        viewModelScope.launch {
            repository.toggleShoppingDone(item).onFailure {
                showMessage(it.localizedMessage ?: "Güncellenemedi.")
            }
        }
    }

    fun deleteShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteShoppingItem(item).onFailure {
                showMessage(it.localizedMessage ?: "Silinemedi.")
            }
        }
    }

    fun moveCheckedToPantry() {
        val doneItems = shopping.value.filter { it.done }
        if (doneItems.isEmpty()) {
            showMessage("Önce aldığınız ürünleri işaretleyin.")
            return
        }
        viewModelScope.launch {
            repository.moveDoneShoppingToPantry(doneItems)
                .onSuccess { count -> showMessage("$count ürün mutfak envanterine taşındı.") }
                .onFailure { showMessage(it.localizedMessage ?: "Taşıma başarısız oldu.") }
        }
    }

    // --- Recipes & Social Actions ---

    fun saveRecipe(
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
        photoBase64: String?,
        onSaved: () -> Unit
    ) {
        val displayName = userProfile.value?.displayName?.ifBlank { null }
            ?: user.displayName?.ifBlank { null }
            ?: "Mutfak Şefi"
        viewModelScope.launch {
            repository.saveRecipe(
                existingId = existingId,
                authorName = displayName,
                name = name,
                icon = icon,
                description = description,
                minutes = minutes,
                servings = servings,
                visibility = visibility,
                tags = tags,
                ingredients = ingredients,
                steps = steps,
                photoBase64 = photoBase64
            ).onSuccess {
                showMessage(if (existingId == null) "Tarif paylaşıldı!" else "Tarif güncellendi!")
                onSaved()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Tarif kaydedilemedi.")
            }
        }
    }

    fun deleteRecipe(recipeId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
                .onSuccess {
                    showMessage("Tarif silindi.")
                    onDeleted()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Tarif silinemedi.") }
        }
    }

    fun toggleLike(recipe: RecipeDisplay) {
        val currentlyLiked = recipe.id in myLikes.value
        viewModelScope.launch {
            repository.toggleLike(
                recipeId = recipe.id,
                recipeAuthorId = recipe.authorId,
                currentlyLiked = currentlyLiked,
                builtIn = recipe.builtIn
            ).onSuccess {
                if (!currentlyLiked && recipe.tags.isNotEmpty()) {
                    repository.recordPreferredTags(recipe.tags, userSettings.value.preferredTags)
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Beğeni güncellenemedi.")
            }
        }
    }

    fun rateRecipe(recipe: RecipeDisplay, stars: Int) {
        val previous = myRatings.value[recipe.id]
        viewModelScope.launch {
            repository.rateRecipe(
                recipeId = recipe.id,
                recipeAuthorId = recipe.authorId,
                stars = stars,
                previousStars = previous,
                builtIn = recipe.builtIn
            ).onSuccess {
                showMessage("$stars yıldız puanınız kaydedildi.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Puan verilemedi.")
            }
        }
    }

    fun startObservingComments(recipe: RecipeDisplay) {
        commentsJob?.cancel()
        if (recipe.builtIn) {
            _activeComments.value = emptyList()
            return
        }
        commentsJob = viewModelScope.launch {
            repository.observeComments(recipe.id, recipe.visibility, recipe.authorId)
                .catch { _activeComments.value = emptyList() }
                .collect { _activeComments.value = it }
        }
    }

    fun stopObservingComments() {
        commentsJob?.cancel()
        commentsJob = null
        _activeComments.value = emptyList()
    }

    fun addComment(recipe: RecipeDisplay, text: String, onDone: () -> Unit = {}) {
        if (recipe.builtIn) {
            showMessage("Hazır tariflere yorum yapılamaz; kendi tarifinizi paylaşabilirsiniz.")
            return
        }
        val displayName = userProfile.value?.displayName?.ifBlank { null }
            ?: user.displayName?.ifBlank { null }
            ?: "Mutfak Üyesi"
        viewModelScope.launch {
            repository.addComment(
                recipeId = recipe.id,
                recipeAuthorId = recipe.authorId,
                recipeVisibility = recipe.visibility,
                authorName = displayName,
                text = text
            ).onSuccess {
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Yorum eklenemedi.")
            }
        }
    }

    fun deleteComment(recipe: RecipeDisplay, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(recipe.id, commentId, recipe.commentCount)
                .onFailure { showMessage(it.localizedMessage ?: "Yorum silinemedi.") }
        }
    }

    // --- Cook Execution & Phase 5 AI Verification ---

    fun markRecipeCookedOnly(recipe: RecipeDisplay) {
        viewModelScope.launch {
            repository.deductIngredientsForCookedRecipe(
                recipeId = recipe.id,
                recipeName = recipe.name,
                ingredients = recipe.ingredients,
                inventory = inventory.value
            ).onSuccess {
                repository.recordPreferredTags(recipe.tags, userSettings.value.preferredTags)
                showMessage("${recipe.name} pişirildi ve malzemeler stoktan düşüldü!")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Stok güncellenemedi.")
            }
        }
    }

    fun verifyCookPhotoWithAi(recipe: RecipeDisplay, bitmap: Bitmap) {
        _cookVerifyState.value = UiState.Loading
        viewModelScope.launch {
            aiService.verifyCookPhoto(
                recipeName = recipe.name,
                ingredientNames = recipe.ingredients.map { it.name },
                photoBitmap = bitmap
            ).onSuccess { result ->
                _cookVerifyState.value = UiState.Success(result)
            }.onFailure { err ->
                _cookVerifyState.value = UiState.Error(err.localizedMessage ?: "Ön kontrol yapılamadı.")
            }
        }
    }

    fun resetCookVerification() {
        _cookVerifyState.value = null
    }

    fun submitCookLog(
        recipe: RecipeDisplay,
        note: String?,
        photoBitmap: Bitmap?,
        deductInventory: Boolean,
        onSubmitted: () -> Unit
    ) {
        val displayName = userProfile.value?.displayName?.ifBlank { null }
            ?: user.displayName?.ifBlank { null }
            ?: "Mutfak Şefi"
        val aiResult = (_cookVerifyState.value as? UiState.Success)?.data
        val b64 = photoBitmap?.let { ImageUtils.bitmapToBase64(it, quality = 70) }
        viewModelScope.launch {
            repository.submitCookLog(
                recipeId = recipe.id,
                recipeName = recipe.name,
                recipeAuthorId = recipe.authorId,
                builtIn = recipe.builtIn,
                userName = displayName,
                note = note,
                photoBase64 = b64,
                aiVerdict = aiResult?.summaryTr,
                aiConfidence = aiResult?.confidence
            ).onSuccess {
                if (deductInventory) {
                    repository.deductIngredientsForCookedRecipe(
                        recipeId = recipe.id,
                        recipeName = recipe.name,
                        ingredients = recipe.ingredients,
                        inventory = inventory.value
                    )
                }
                repository.recordPreferredTags(recipe.tags, userSettings.value.preferredTags)
                _cookVerifyState.value = null
                showMessage("'Yaptım' paylaşımın alındı! +5 puan kazandın.")
                onSubmitted()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Paylaşım gönderilemedi.")
            }
        }
    }

    // --- Reports, Settings & Moderation ---

    fun submitReport(
        targetType: String,
        targetId: String,
        parentId: String?,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, parentId, reason)
                .onSuccess {
                    showMessage("Şikayet moderasyon ekibine iletildi.")
                    onDone()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Şikayet gönderilemedi.") }
        }
    }

    fun moderateCook(cookId: String, status: String) {
        viewModelScope.launch {
            repository.moderateCook(cookId, status)
                .onSuccess {
                    showMessage(if (status == "onaylandi") "Fotoğraf onaylandı." else "Fotoğraf reddedildi.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "İşlem başarısız.") }
        }
    }

    fun resolveReport(report: ContentReport, removeTarget: Boolean) {
        viewModelScope.launch {
            repository.resolveReport(report, removeTarget)
                .onSuccess {
                    showMessage(if (removeTarget) "İçerik kaldırıldı." else "Şikayet kapatıldı.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "İşlem başarısız.") }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(newName)
                .onSuccess { showMessage("Görünen ad güncellendi.") }
                .onFailure { showMessage(it.localizedMessage ?: "Ad güncellenemedi.") }
        }
    }

    fun toggleShowImages(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateShowImages(enabled)
                .onFailure { showMessage(it.localizedMessage ?: "Ayar kaydedilemedi.") }
        }
    }

    companion object {
        fun factory(context: Context, user: FirebaseUser): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return MutfakViewModel(
                        user = user,
                        repository = MutfakRepository(appContext),
                        wikimediaClient = WikimediaAndFoodClient(appContext),
                        aiService = AiCulinaryService()
                    ) as T
                }
            }
        }
    }
}
