package com.example.domain

import com.example.data.TurkishCatalog
import com.example.model.BuiltInRecipe
import com.example.model.HistoryEvent
import com.example.model.InventoryItem
import com.example.model.RecipeDisplay
import com.example.model.RecipeDoc
import com.example.model.RecipeIngredient
import kotlin.math.min
import kotlin.math.roundToInt

object PersonalizeEngine {

    /**
     * Phase 5 personalization:
     * 50% available ingredients match
     * 20% user taste affinity (tags from liked/cooked recipes)
     * 20% rescue of expiring-soon ingredients (<= 3 days remaining)
     * 10% community popularity
     * Halved if cooked within the last 3 days so suggestions stay fresh.
     */
    fun rankRecipes(
        builtIn: List<BuiltInRecipe>,
        community: List<RecipeDoc>,
        inventory: List<InventoryItem>,
        preferredTags: List<String>,
        history: List<HistoryEvent>,
        likedRecipeIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RecipeDisplay> {
        val invByCatalog = mutableMapOf<String, Double>()
        val invByNormName = mutableMapOf<String, Double>()
        val expiringCatalogIds = mutableSetOf<String>()
        val expiringNormNames = mutableSetOf<String>()

        for (item in inventory) {
            val catId = item.catalogId
            if (!catId.isNullOrBlank()) {
                invByCatalog[catId] = (invByCatalog[catId] ?: 0.0) + item.grams
            }
            val norm = TurkishCatalog.normalizeTr(item.name)
            invByNormName[norm] = (invByNormName[norm] ?: 0.0) + item.grams
            if (item.daysRemaining(nowMillis) <= 3) {
                if (!catId.isNullOrBlank()) expiringCatalogIds.add(catId)
                expiringNormNames.add(norm)
            }
        }

        val threeDaysAgoMillis = nowMillis - 3L * 86_400_000L
        val recentlyCookedIds = history
            .filter { event ->
                event.eventType == "cooked" &&
                    (event.createdAt?.toDate()?.time ?: 0L) >= threeDaysAgoMillis
            }
            .mapNotNull { it.recipeId }
            .toSet()

        val tagWeights = mutableMapOf<String, Int>()
        for (tag in preferredTags) {
            val normTag = TurkishCatalog.normalizeTr(tag)
            tagWeights[normTag] = (tagWeights[normTag] ?: 0) + 2
        }

        val allNormalized = mutableListOf<RecipeDisplay>()

        fun evaluate(
            id: String,
            name: String,
            icon: String,
            description: String,
            minutes: Int,
            servings: Int,
            tags: List<String>,
            ingredients: List<RecipeIngredient>,
            steps: List<String>,
            isBuiltIn: Boolean,
            authorId: String,
            authorName: String,
            visibility: String,
            photoBase64: String?,
            wikimediaQuery: String?,
            likeCount: Long,
            commentCount: Long,
            madeCount: Long,
            ratingCount: Long,
            ratingSum: Long
        ): RecipeDisplay {
            val missing = mutableListOf<RecipeIngredient>()
            val expiringUsed = mutableListOf<String>()
            var matchedRatioSum = 0.0

            for (ing in ingredients) {
                val availableGrams = when {
                    !ing.catalogId.isNullOrBlank() && invByCatalog.containsKey(ing.catalogId) ->
                        invByCatalog[ing.catalogId] ?: 0.0
                    else -> invByNormName[TurkishCatalog.normalizeTr(ing.name)] ?: 0.0
                }
                val needed = ing.grams.coerceAtLeast(1.0)
                val ratio = min(1.0, availableGrams / needed)
                matchedRatioSum += ratio
                if (availableGrams < needed * 0.75) {
                    missing.add(ing)
                }
                val isExpiring = (!ing.catalogId.isNullOrBlank() && ing.catalogId in expiringCatalogIds) ||
                    TurkishCatalog.normalizeTr(ing.name) in expiringNormNames
                if (isExpiring && availableGrams > 0.0) {
                    expiringUsed.add(ing.name)
                }
            }

            val totalIngs = ingredients.size.coerceAtLeast(1)
            val inventoryScore = (matchedRatioSum / totalIngs) * 100.0
            val matchPercent = inventoryScore.roundToInt().coerceIn(0, 100)

            val tasteMatch = tags.count { TurkishCatalog.normalizeTr(it) in tagWeights }
            val tasteScore = if (tags.isEmpty()) 0.0 else min(100.0, tasteMatch * 45.0)
            val likedBoost = if (id in likedRecipeIds) 15.0 else 0.0

            val expiringScore = if (expiringUsed.isNotEmpty()) {
                min(100.0, expiringUsed.size * 50.0)
            } else 0.0

            val popRaw = likeCount * 4.0 + madeCount * 6.0 + if (ratingCount > 0) (ratingSum.toDouble() / ratingCount) * 8.0 else 0.0
            val popScore = min(100.0, popRaw)

            var weighted = (inventoryScore * 0.50) +
                (min(100.0, tasteScore + likedBoost) * 0.20) +
                (expiringScore * 0.20) +
                (popScore * 0.10)

            val recentlyCooked = id in recentlyCookedIds
            if (recentlyCooked) {
                weighted *= 0.5
            }

            val reason = buildString {
                when {
                    expiringUsed.isNotEmpty() ->
                        append("Bozulmak üzere olan ${expiringUsed.first().lowercase()} için ideal")
                    matchPercent == 100 ->
                        append("Tüm malzemeler mutfağında hazır")
                    matchPercent >= 70 ->
                        append("Malzemelerin %$matchPercent'i elinde var")
                    tasteMatch > 0 ->
                        append("${tags.firstOrNull() ?: "Favori"} zevkine uygun")
                    madeCount > 0 || likeCount > 0 ->
                        append("Toplulukta ilgi görüyor")
                    else ->
                        append("Mutfağına yeni bir alternatif")
                }
                if (recentlyCooked) {
                    append(" (son 3 günde pişirildi)")
                }
            }

            return RecipeDisplay(
                id = id,
                name = name,
                icon = icon,
                description = description,
                minutes = minutes,
                servings = servings,
                tags = tags,
                ingredients = ingredients,
                steps = steps,
                builtIn = isBuiltIn,
                authorId = authorId,
                authorName = authorName,
                visibility = visibility,
                photoBase64 = photoBase64,
                wikimediaQuery = wikimediaQuery,
                likeCount = likeCount,
                commentCount = commentCount,
                madeCount = madeCount,
                ratingCount = ratingCount,
                ratingSum = ratingSum,
                matchPercent = matchPercent,
                personalScore = weighted,
                reasonTr = reason,
                missingIngredients = missing,
                expiringUsedNames = expiringUsed
            )
        }

        for (r in builtIn) {
            allNormalized.add(
                evaluate(
                    id = r.id,
                    name = r.name,
                    icon = r.icon,
                    description = r.description,
                    minutes = r.minutes,
                    servings = r.servings,
                    tags = r.tags,
                    ingredients = r.ingredients,
                    steps = r.steps,
                    isBuiltIn = true,
                    authorId = "mutfak_system",
                    authorName = "Mutfak Şefi",
                    visibility = "public",
                    photoBase64 = null,
                    wikimediaQuery = r.wikimediaQuery,
                    likeCount = 0L,
                    commentCount = 0L,
                    madeCount = 0L,
                    ratingCount = 0L,
                    ratingSum = 0L
                )
            )
        }

        for (r in community) {
            allNormalized.add(
                evaluate(
                    id = r.id,
                    name = r.name,
                    icon = r.icon,
                    description = r.description,
                    minutes = r.minutes,
                    servings = r.servings,
                    tags = r.tags,
                    ingredients = r.ingredients,
                    steps = r.steps,
                    isBuiltIn = false,
                    authorId = r.authorId,
                    authorName = r.authorName,
                    visibility = r.visibility,
                    photoBase64 = r.photoBase64,
                    wikimediaQuery = null,
                    likeCount = r.likeCount,
                    commentCount = r.commentCount,
                    madeCount = r.madeCount,
                    ratingCount = r.ratingCount,
                    ratingSum = r.ratingSum
                )
            )
        }

        return allNormalized.sortedByDescending { it.personalScore }
    }
}
