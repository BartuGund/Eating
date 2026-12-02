package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.OpenFoodFactsProduct
import com.example.model.WikimediaImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WikimediaAndFoodClient(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "mutfak_image_cache",
        Context.MODE_PRIVATE
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val memoryListCache = mutableMapOf<String, List<WikimediaImage>>()

    fun getSelectedOffset(key: String): Int = prefs.getInt("offset_$key", 0)

    fun advanceOffset(key: String): Int {
        val next = (getSelectedOffset(key) + 1) % 6
        prefs.edit().putInt("offset_$key", next).apply()
        return next
    }

    fun getSavedAiRecipeImage(recipeId: String): String? =
        prefs.getString("ai_img_$recipeId", null)

    fun saveAiRecipeImage(recipeId: String, base64: String) {
        prefs.edit().putString("ai_img_$recipeId", base64).apply()
    }

    fun clearImageCaches() {
        memoryListCache.clear()
        prefs.edit().clear().apply()
    }

    suspend fun fetchWikimediaImage(
        cacheKey: String,
        searchQuery: String,
        forceOffset: Int? = null
    ): WikimediaImage? = withContext(Dispatchers.IO) {
        val offset = forceOffset ?: getSelectedOffset(cacheKey)
        val results = memoryListCache[searchQuery] ?: fetchCommonsList(searchQuery).also {
            if (it.isNotEmpty()) memoryListCache[searchQuery] = it
        }
        if (results.isEmpty()) return@withContext null
        results[offset % results.size]
    }

    private fun fetchCommonsList(searchQuery: String): List<WikimediaImage> {
        return try {
            val encoded = URLEncoder.encode(searchQuery, "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php" +
                "?action=query&generator=search&gsrnamespace=6" +
                "&gsrsearch=$encoded&gsrlimit=8" +
                "&prop=imageinfo&iiprop=url|extmetadata&iiurlwidth=640" +
                "&format=json&origin=*"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MutfakAndroid/1.0 (https://aistudio.google.com)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                val root = JSONObject(body)
                val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
                val out = mutableListOf<WikimediaImage>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val title = page.optString("title")
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val thumbUrl = info.optString("thumburl").ifBlank { info.optString("url") }
                    if (thumbUrl.isBlank()) continue
                    val lower = thumbUrl.lowercase()
                    if (lower.endsWith(".svg") || lower.endsWith(".ogv") || lower.endsWith(".webm") || lower.endsWith(".pdf")) {
                        continue
                    }
                    val pageUrl = info.optString("descriptionurl")
                        .ifBlank { "https://commons.wikimedia.org/wiki/${URLEncoder.encode(title, "UTF-8")}" }
                    val meta = info.optJSONObject("extmetadata")
                    val rawAuthor = meta?.optJSONObject("Artist")?.optString("value").orEmpty()
                    val cleanAuthor = stripHtml(rawAuthor).ifBlank { "Wikimedia Commons" }.take(48)
                    val license = stripHtml(
                        meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                    ).ifBlank { "CC BY-SA" }
                    out.add(
                        WikimediaImage(
                            imageUrl = thumbUrl,
                            pageUrl = pageUrl,
                            author = cleanAuthor,
                            license = license,
                            fileName = title
                        )
                    )
                }
                out
            }
        } catch (e: Exception) {
            Log.w("WikimediaClient", "Failed to fetch Commons for $searchQuery", e)
            emptyList()
        }
    }

    suspend fun lookupBarcode(barcode: String): Result<OpenFoodFactsProduct> =
        withContext(Dispatchers.IO) {
            try {
                val cleaned = barcode.trim().filter { it.isDigit() }
                if (cleaned.length < 8) {
                    return@withContext Result.failure(IllegalArgumentException("Geçerli bir barkod girin (en az 8 rakam)."))
                }
                val url = "https://world.openfoodfacts.org/api/v2/product/$cleaned.json"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MutfakAndroid/1.0 (https://aistudio.google.com)")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Open Food Facts yanıt vermedi (${resp.code})."))
                    }
                    val body = resp.body?.string() ?: ""
                    val root = JSONObject(body)
                    if (root.optInt("status", 0) != 1) {
                        return@withContext Result.failure(IllegalStateException("Bu barkod Open Food Facts veritabanında bulunamadı."))
                    }
                    val p = root.optJSONObject("product")
                        ?: return@withContext Result.failure(IllegalStateException("Ürün bilgisi eksik."))
                    val name = p.optString("product_name_tr")
                        .ifBlank { p.optString("product_name") }
                        .ifBlank { p.optString("generic_name") }
                        .ifBlank { "Barkodlu Ürün ($cleaned)" }
                    val brand = p.optString("brands").split(",").firstOrNull().orEmpty().trim()
                    val cats = p.optString("categories_tags").lowercase()
                    val mappedCategory = when {
                        cats.contains("dairy") || cats.contains("milk") || cats.contains("cheese") || cats.contains("yogurt") -> "Süt & Kahvaltılık"
                        cats.contains("vegetable") || cats.contains("tomato") -> "Sebze"
                        cats.contains("fruit") -> "Meyve"
                        cats.contains("meat") || cats.contains("chicken") || cats.contains("fish") -> "Et & Protein"
                        cats.contains("pasta") || cats.contains("rice") || cats.contains("lentil") || cats.contains("bean") -> "Bakliyat & Tahıl"
                        cats.contains("sauce") || cats.contains("spice") -> "Baharat & Sos"
                        else -> "Temel Gıda"
                    }
                    val imageUrl = p.optString("image_front_url")
                        .ifBlank { p.optString("image_url") }
                        .takeIf { it.isNotBlank() }
                    Result.success(
                        OpenFoodFactsProduct(
                            barcode = cleaned,
                            name = name.take(75),
                            brand = brand,
                            category = mappedCategory,
                            imageUrl = imageUrl,
                            productUrl = "https://world.openfoodfacts.org/product/$cleaned"
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
