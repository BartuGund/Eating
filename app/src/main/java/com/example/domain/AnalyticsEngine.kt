package com.example.domain

import com.example.model.DailyCookBucket
import com.example.model.HistoryEvent
import com.example.model.KitchenAnalytics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object AnalyticsEngine {

    fun compute(
        history: List<HistoryEvent>,
        nowMillis: Long = System.currentTimeMillis()
    ): KitchenAnalytics {
        val cookedEvents = history.filter { it.eventType == "cooked" }
        val addedGrams = history.filter { it.eventType == "added" }.sumOf { it.grams }
        val spoiledEvents = history.filter { it.eventType == "spoiled" }
        val spoiledGrams = spoiledEvents.sumOf { it.grams }

        val denom = (addedGrams + spoiledGrams).coerceAtLeast(1.0)
        val wastePercent = if (addedGrams <= 0.0 && spoiledGrams <= 0.0) 0
        else ((spoiledGrams / denom) * 100.0).roundToInt().coerceIn(0, 100)

        val topWastedCategory = spoiledEvents
            .groupBy { it.category }
            .maxByOrNull { (_, list) -> list.sumOf { it.grams } }
            ?.key

        val dayFormat = SimpleDateFormat("EEE", Locale("tr", "TR"))
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val buckets = (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = dayCal.timeInMillis
            val end = start + 86_400_000L
            val count = cookedEvents.count { ev ->
                val t = ev.createdAt?.toDate()?.time ?: 0L
                t in start until end
            }
            DailyCookBucket(
                dayLabel = dayFormat.format(dayCal.time).replaceFirstChar { it.uppercase() }.take(3),
                count = count
            )
        }

        val topRecipes = cookedEvents
            .mapNotNull { it.recipeName?.takeIf { n -> n.isNotBlank() } ?: it.itemName.takeIf { n -> n.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        return KitchenAnalytics(
            totalCooked = cookedEvents.size,
            totalAddedGrams = addedGrams,
            totalSpoiledGrams = spoiledGrams,
            wastePercent = wastePercent,
            topWastedCategory = topWastedCategory,
            weeklyBuckets = buckets,
            topRecipes = topRecipes
        )
    }
}
