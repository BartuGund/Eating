package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val catalogId: String? = null,
    val name: String = "",
    val icon: String = "🥬",
    val category: String = "Sebze",
    val grams: Double = 0.0,
    val unitLabel: String = "gram",
    val expiryDays: Int = 7,
    val addedAtMillis: Long = System.currentTimeMillis(),
    val barcode: String? = null,
    val imageUrl: String? = null,
    val attribution: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        val elapsedDays = ((nowMillis - addedAtMillis).coerceAtLeast(0L) / 86_400_000L).toInt()
        return expiryDays - elapsedDays
    }
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val catalogId: String? = null,
    val name: String = "",
    val icon: String = "🛒",
    val category: String = "Temel Gıda",
    val grams: Double = 250.0,
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "cooked", // cooked, added, spoiled, used
    val itemName: String = "",
    val category: String = "Genel",
    val recipeId: String? = null,
    val recipeName: String? = null,
    val grams: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val showImages: Boolean = true,
    val preferredTags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecipeIngredient(
    val catalogId: String? = null,
    val name: String = "",
    val grams: Double = 0.0,
    val displayAmount: String = ""
)

@Keep
@IgnoreExtraProperties
data class RecipeDoc(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val name: String = "",
    val icon: String = "🍲",
    val description: String = "",
    val minutes: Int = 30,
    val servings: Int = 4,
    val visibility: String = "public", // public, private
    val tags: List<String> = emptyList(),
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val photoBase64: String? = null,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val madeCount: Long = 0L,
    val ratingCount: Long = 0L,
    val ratingSum: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecipeComment(
    @DocumentId val id: String = "",
    val recipeId: String = "",
    val recipeAuthorId: String = "",
    val recipeVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecipeLike(
    @DocumentId val id: String = "",
    val recipeId: String = "",
    val recipeAuthorId: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecipeRating(
    @DocumentId val id: String = "",
    val recipeId: String = "",
    val recipeAuthorId: String = "",
    val userId: String = "",
    val stars: Int = 5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CookLog(
    @DocumentId val id: String = "",
    val recipeId: String = "",
    val recipeName: String = "",
    val recipeAuthorId: String = "",
    val userId: String = "",
    val userName: String = "",
    val note: String? = null,
    val photoBase64: String? = null,
    val verification: String = "bekliyor", // bekliyor, onaylandi, reddedildi
    val aiVerdict: String? = null,
    val aiConfidence: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "recipe", // recipe, comment, cook
    val targetId: String = "",
    val parentId: String? = null,
    val reason: String = "",
    val status: String = "acik", // acik, kapali, kaldirildi
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain Models (UI & Engines)

data class SizeOption(
    val key: String, // kucuk, orta, iri
    val label: String,
    val gramsPerPiece: Double,
    val wikimediaQuery: String? = null
)

data class CatalogItem(
    val id: String,
    val name: String,
    val icon: String,
    val category: String,
    val defaultGrams: Double,
    val gramsPerPiece: Double? = null,
    val gramsPerCup: Double? = null,
    val gramsPerTablespoon: Double? = null,
    val expiryDays: Int,
    val kcalPer100g: Int,
    val wikimediaQuery: String,
    val sizes: List<SizeOption> = emptyList()
)

data class BuiltInRecipe(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
    val minutes: Int,
    val servings: Int,
    val tags: List<String>,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val wikimediaQuery: String
)

data class RecipeDisplay(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
    val minutes: Int,
    val servings: Int,
    val tags: List<String>,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val builtIn: Boolean,
    val authorId: String,
    val authorName: String,
    val visibility: String,
    val photoBase64: String?,
    val wikimediaQuery: String?,
    val likeCount: Long,
    val commentCount: Long,
    val madeCount: Long,
    val ratingCount: Long,
    val ratingSum: Long,
    val matchPercent: Int,
    val personalScore: Double,
    val reasonTr: String,
    val missingIngredients: List<RecipeIngredient>,
    val expiringUsedNames: List<String>
) {
    val averageRating: Double
        get() = if (ratingCount > 0) ratingSum.toDouble() / ratingCount.toDouble() else 0.0
}

data class WikimediaImage(
    val imageUrl: String,
    val pageUrl: String,
    val author: String,
    val license: String,
    val fileName: String
)

data class OpenFoodFactsProduct(
    val barcode: String,
    val name: String,
    val brand: String,
    val category: String,
    val imageUrl: String?,
    val productUrl: String
)

data class AiVerificationResult(
    val matchesRecipe: Boolean,
    val confidence: Int,
    val summaryTr: String
)

data class ChefTitle(
    val name: String,
    val minPoints: Int,
    val icon: String
)

data class BadgeDef(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val earned: Boolean
)

data class LeaderboardEntry(
    val userId: String,
    val displayName: String,
    val points: Int,
    val title: ChefTitle,
    val recipeCount: Int,
    val verifiedCookCount: Int
)

data class GamificationSummary(
    val totalPoints: Int,
    val rewardPoints: Int,
    val title: ChefTitle,
    val nextTitle: ChefTitle?,
    val badges: List<BadgeDef>,
    val premiumDaysEarned: Int,
    val pointsToNextPremium: Int
)

data class DailyCookBucket(
    val dayLabel: String,
    val count: Int
)

data class KitchenAnalytics(
    val totalCooked: Int,
    val totalAddedGrams: Double,
    val totalSpoiledGrams: Double,
    val wastePercent: Int,
    val topWastedCategory: String?,
    val weeklyBuckets: List<DailyCookBucket>,
    val topRecipes: List<Pair<String, Int>>
)

data class AutoSuggestion(
    val name: String,
    val icon: String,
    val category: String,
    val catalogId: String?,
    val suggestedGrams: Double,
    val reason: String
)
