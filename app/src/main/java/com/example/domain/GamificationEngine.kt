package com.example.domain

import com.example.data.TurkishCatalog
import com.example.model.BadgeDef
import com.example.model.ChefTitle
import com.example.model.CookLog
import com.example.model.GamificationSummary
import com.example.model.LeaderboardEntry
import com.example.model.RecipeDoc
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.min

object GamificationEngine {

    val titles = listOf(
        ChefTitle("Çırak", 0, "🥄"),
        ChefTitle("Kalfa", 50, "🍳"),
        ChefTitle("Aşçı", 150, "🔪"),
        ChefTitle("Usta", 400, "🍲"),
        ChefTitle("Şef", 1000, "👨‍🍳"),
        ChefTitle("Büyükusta", 2500, "👑")
    )

    fun titleForPoints(points: Int): ChefTitle =
        titles.lastOrNull { points >= it.minPoints } ?: titles.first()

    fun nextTitleForPoints(points: Int): ChefTitle? =
        titles.firstOrNull { points < it.minPoints }

    /**
     * Phase 4 scoring:
     * - Recipe authored: +10
     * - Own cook log: +15 if onaylandi, +5 if bekliyor, 0 if reddedildi
     * - Someone else cooked your recipe: +8 if onaylandi, +3 if bekliyor, 0 if reddedildi
     * - Likes received: +2 per like (capped at 3 likes per liker; represented via recipe.likeCount * 2 when aggregate)
     * Reward points exclude pending cooks (only verified cooks + recipes + likes).
     */
    fun computeUserSummary(
        userId: String,
        recipes: List<RecipeDoc>,
        cooks: List<CookLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): GamificationSummary {
        val myRecipes = recipes.filter { it.authorId == userId }
        val myCooks = cooks.filter { it.userId == userId }
        val inspiredCooks = cooks.filter { it.recipeAuthorId == userId && it.userId != userId }

        val recipePoints = myRecipes.size * 10
        val ownCookTotal = myCooks.sumOf {
            when (it.verification) {
                "onaylandi" -> 15
                "bekliyor" -> 5
                else -> 0
            }
        }
        val ownCookVerified = myCooks.count { it.verification == "onaylandi" } * 15

        val inspiredTotal = inspiredCooks.sumOf {
            when (it.verification) {
                "onaylandi" -> 8
                "bekliyor" -> 3
                else -> 0
            }
        }
        val inspiredVerified = inspiredCooks.count { it.verification == "onaylandi" } * 8

        val totalLikes = myRecipes.sumOf { it.likeCount }.toInt()
        val likePoints = totalLikes * 2

        val totalPoints = recipePoints + ownCookTotal + inspiredTotal + likePoints
        val rewardPoints = recipePoints + ownCookVerified + inspiredVerified + likePoints

        val title = titleForPoints(totalPoints)
        val nextTitle = nextTitleForPoints(totalPoints)

        // 200 reward points = 3 days premium, max 7 days/month
        val blocks = rewardPoints / 200
        val premiumDays = min(7, blocks * 3)
        val pointsToNext = 200 - (rewardPoints % 200)

        val badges = evaluateBadges(
            myRecipes = myRecipes,
            myCooks = myCooks,
            inspiredCooks = inspiredCooks,
            totalLikes = totalLikes,
            nowMillis = nowMillis
        )

        return GamificationSummary(
            totalPoints = totalPoints,
            rewardPoints = rewardPoints,
            title = title,
            nextTitle = nextTitle,
            badges = badges,
            premiumDaysEarned = premiumDays,
            pointsToNextPremium = pointsToNext
        )
    }

    private fun evaluateBadges(
        myRecipes: List<RecipeDoc>,
        myCooks: List<CookLog>,
        inspiredCooks: List<CookLog>,
        totalLikes: Int,
        nowMillis: Long
    ): List<BadgeDef> {
        val verifiedCooks = myCooks.count { it.verification == "onaylandi" }
        val sevenDaysAgo = nowMillis - TimeUnit.DAYS.toMillis(7)
        val recentDistinctRecipes = myCooks
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= sevenDaysAgo }
            .map { it.recipeId }
            .distinct()
            .count()

        val cookDayKeys = myCooks.mapNotNull { log ->
            val millis = log.createdAt?.toDate()?.time ?: return@mapNotNull null
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.distinct().sorted()

        var maxStreak = if (cookDayKeys.isEmpty()) 0 else 1
        var currentStreak = 1
        for (i in 1 until cookDayKeys.size) {
            if (cookDayKeys[i] == cookDayKeys[i - 1] + 1) {
                currentStreak++
                if (currentStreak > maxStreak) maxStreak = currentStreak
            } else {
                currentStreak = 1
            }
        }

        val distinctInspiredUsers = inspiredCooks.map { it.userId }.distinct().count()
        val ratingTotalCount = myRecipes.sumOf { it.ratingCount }
        val ratingTotalSum = myRecipes.sumOf { it.ratingSum }
        val avgRating = if (ratingTotalCount >= 3) ratingTotalSum.toDouble() / ratingTotalCount else 0.0

        val allTags = myRecipes.flatMap { it.tags }.map { TurkishCatalog.normalizeTr(it) }
        fun hasCategoryMastery(tag: String) = allTags.count { it == TurkishCatalog.normalizeTr(tag) } >= 2

        return listOf(
            BadgeDef("ilk_tarif", "İlk Tarif", "Topluluğa ilk tarifini ekle", "📝", myRecipes.isNotEmpty()),
            BadgeDef("on_tarif", "Tarif Ustası", "10 tarif paylaş", "📚", myRecipes.size >= 10),
            BadgeDef("ilk_tabak", "İlk Tabak", "İlk 'Yaptım' fotoğrafını paylaş", "🍽️", myCooks.isNotEmpty()),
            BadgeDef("bes_onayli", "Onaylı Şef", "5 doğrulanmış yemek fotoğrafı", "✅", verifiedCooks >= 5),
            BadgeDef("haftalik_bes", "Çeşitlilik", "1 haftada 5 farklı tarif pişir", "🌈", recentDistinctRecipes >= 5),
            BadgeDef("uc_gun_seri", "3 Gün Seri", "Üst üste 3 gün mutfağa gir", "🔥", maxStreak >= 3),
            BadgeDef("bes_ilham", "İlham Kaynağı", "5 farklı kişi tarifini pişirsin", "✨", distinctInspiredUsers >= 5),
            BadgeDef("yirmi_bes_begeni", "Sevilen Lezzet", "Tariflerin 25 beğeni alsın", "❤️", totalLikes >= 25),
            BadgeDef("yuksek_puan", "4.5+ Yıldız", "En az 3 oyda 4.5 ortalama yakala", "⭐", avgRating >= 4.5),
            BadgeDef("uzman_corba", "Çorbacı", "2 çorba tarifi paylaş", "🥣", hasCategoryMastery("çorba")),
            BadgeDef("uzman_kahvalti", "Kahvaltı Şefi", "2 kahvaltı tarifi paylaş", "🍳", hasCategoryMastery("kahvaltı")),
            BadgeDef("uzman_tatli", "Tatlı Ustası", "2 tatlı tarifi paylaş", "🍮", hasCategoryMastery("tatlı")),
            BadgeDef("uzman_vejetaryen", "Yeşil Mutfak", "2 vejetaryen tarif paylaş", "🥗", hasCategoryMastery("vejetaryen")),
            BadgeDef("uzman_ana", "Ana Yemek", "2 ana yemek tarifi paylaş", "🍲", hasCategoryMastery("ana yemek")),
            BadgeDef("uzman_hamur", "Hamur İşi", "2 hamur işi tarifi paylaş", "🥐", hasCategoryMastery("hamur işi"))
        )
    }

    fun computeLeaderboard(
        recipes: List<RecipeDoc>,
        cooks: List<CookLog>,
        periodDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<LeaderboardEntry> {
        val cutoff = nowMillis - TimeUnit.DAYS.toMillis(periodDays.toLong())
        val userNames = mutableMapOf<String, String>()
        val pointsMap = mutableMapOf<String, Int>()
        val recipeCountMap = mutableMapOf<String, Int>()
        val cookCountMap = mutableMapOf<String, Int>()

        for (r in recipes) {
            userNames[r.authorId] = r.authorName
            val time = r.createdAt?.toDate()?.time ?: nowMillis
            if (time >= cutoff) {
                pointsMap[r.authorId] = (pointsMap[r.authorId] ?: 0) + 10 + (r.likeCount.toInt() * 2)
                recipeCountMap[r.authorId] = (recipeCountMap[r.authorId] ?: 0) + 1
            } else if (r.likeCount > 0) {
                pointsMap[r.authorId] = (pointsMap[r.authorId] ?: 0) + (r.likeCount.toInt() * 2)
            }
        }

        for (c in cooks) {
            userNames[c.userId] = c.userName
            val time = c.createdAt?.toDate()?.time ?: nowMillis
            if (time >= cutoff && c.verification != "reddedildi") {
                val pts = if (c.verification == "onaylandi") 15 else 5
                pointsMap[c.userId] = (pointsMap[c.userId] ?: 0) + pts
                if (c.verification == "onaylandi") {
                    cookCountMap[c.userId] = (cookCountMap[c.userId] ?: 0) + 1
                }
                if (c.recipeAuthorId.isNotBlank() && c.recipeAuthorId != c.userId) {
                    val insp = if (c.verification == "onaylandi") 8 else 3
                    pointsMap[c.recipeAuthorId] = (pointsMap[c.recipeAuthorId] ?: 0) + insp
                }
            }
        }

        return pointsMap.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(15)
            .map { (uid, pts) ->
                LeaderboardEntry(
                    userId = uid,
                    displayName = userNames[uid]?.ifBlank { "Mutfak Üyesi" } ?: "Mutfak Üyesi",
                    points = pts,
                    title = titleForPoints(pts),
                    recipeCount = recipeCountMap[uid] ?: 0,
                    verifiedCookCount = cookCountMap[uid] ?: 0
                )
            }
    }

    /**
     * Trending recipe of the day: most distinct cooks in last 24h (falls back to 7 days).
     */
    fun findTrendingRecipeId(
        cooks: List<CookLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        val valid = cooks.filter { it.verification != "reddedildi" }
        val dayCutoff = nowMillis - TimeUnit.HOURS.toMillis(24)
        val dayWinner = valid
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= dayCutoff }
            .groupBy { it.recipeId }
            .maxByOrNull { (_, logs) -> logs.map { it.userId }.distinct().size }
            ?.key
        if (dayWinner != null) return dayWinner

        val weekCutoff = nowMillis - TimeUnit.DAYS.toMillis(7)
        return valid
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= weekCutoff }
            .groupBy { it.recipeId }
            .maxByOrNull { (_, logs) -> logs.map { it.userId }.distinct().size }
            ?.key
    }
}
