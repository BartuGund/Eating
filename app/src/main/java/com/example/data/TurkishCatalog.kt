package com.example.data

import com.example.model.CatalogItem
import com.example.model.SizeOption
import kotlin.math.roundToInt

object TurkishCatalog {
    val categories = listOf(
        "Tümü",
        "Sebze",
        "Meyve",
        "Bakliyat & Tahıl",
        "Süt & Kahvaltılık",
        "Et & Protein",
        "Temel Gıda",
        "Baharat & Sos"
    )

    val items: List<CatalogItem> = listOf(
        CatalogItem(
            id = "domates",
            name = "Domates",
            icon = "🍅",
            category = "Sebze",
            defaultGrams = 500.0,
            gramsPerPiece = 130.0,
            expiryDays = 7,
            kcalPer100g = 18,
            wikimediaQuery = "ripe red tomatoes",
            sizes = listOf(
                SizeOption("kucuk", "Küçük (Çeri)", 20.0, "cherry tomatoes"),
                SizeOption("orta", "Orta (Sofralık)", 130.0, "red tomato"),
                SizeOption("iri", "İri (Pembe/Büyük)", 240.0, "beefsteak tomato")
            )
        ),
        CatalogItem(
            id = "salatalik",
            name = "Salatalık",
            icon = "🥒",
            category = "Sebze",
            defaultGrams = 400.0,
            gramsPerPiece = 120.0,
            expiryDays = 7,
            kcalPer100g = 15,
            wikimediaQuery = "fresh cucumber",
            sizes = listOf(
                SizeOption("kucuk", "Küçük (Badem)", 70.0),
                SizeOption("orta", "Orta", 120.0),
                SizeOption("iri", "İri", 190.0)
            )
        ),
        CatalogItem(
            id = "sogan",
            name = "Kuru Soğan",
            icon = "🧅",
            category = "Sebze",
            defaultGrams = 500.0,
            gramsPerPiece = 110.0,
            expiryDays = 30,
            kcalPer100g = 40,
            wikimediaQuery = "yellow onion",
            sizes = listOf(
                SizeOption("kucuk", "Küçük", 65.0),
                SizeOption("orta", "Orta", 110.0),
                SizeOption("iri", "İri", 180.0)
            )
        ),
        CatalogItem(
            id = "sarimsak",
            name = "Sarımsak",
            icon = "🧄",
            category = "Sebze",
            defaultGrams = 100.0,
            gramsPerPiece = 45.0,
            expiryDays = 45,
            kcalPer100g = 149,
            wikimediaQuery = "garlic bulb"
        ),
        CatalogItem(
            id = "patates",
            name = "Patates",
            icon = "🥔",
            category = "Sebze",
            defaultGrams = 1000.0,
            gramsPerPiece = 170.0,
            expiryDays = 25,
            kcalPer100g = 77,
            wikimediaQuery = "raw potatoes",
            sizes = listOf(
                SizeOption("kucuk", "Küçük (Bebek)", 60.0),
                SizeOption("orta", "Orta", 170.0),
                SizeOption("iri", "İri (Kumpirlik)", 300.0)
            )
        ),
        CatalogItem(
            id = "biber",
            name = "Yeşil Biber",
            icon = "🫑",
            category = "Sebze",
            defaultGrams = 300.0,
            gramsPerPiece = 35.0,
            expiryDays = 7,
            kcalPer100g = 20,
            wikimediaQuery = "green bell pepper"
        ),
        CatalogItem(
            id = "patlican",
            name = "Patlıcan",
            icon = "🍆",
            category = "Sebze",
            defaultGrams = 600.0,
            gramsPerPiece = 220.0,
            expiryDays = 7,
            kcalPer100g = 25,
            wikimediaQuery = "eggplant aubergine",
            sizes = listOf(
                SizeOption("kucuk", "Küçük", 140.0),
                SizeOption("orta", "Orta", 220.0),
                SizeOption("iri", "İri", 340.0)
            )
        ),
        CatalogItem(
            id = "kabak",
            name = "Kabak",
            icon = "🥒",
            category = "Sebze",
            defaultGrams = 500.0,
            gramsPerPiece = 200.0,
            expiryDays = 8,
            kcalPer100g = 17,
            wikimediaQuery = "zucchini courgette"
        ),
        CatalogItem(
            id = "ispanak",
            name = "Ispanak",
            icon = "🥬",
            category = "Sebze",
            defaultGrams = 500.0,
            expiryDays = 4,
            kcalPer100g = 23,
            wikimediaQuery = "fresh spinach leaves"
        ),
        CatalogItem(
            id = "havuc",
            name = "Havuç",
            icon = "🥕",
            category = "Sebze",
            defaultGrams = 500.0,
            gramsPerPiece = 90.0,
            expiryDays = 14,
            kcalPer100g = 41,
            wikimediaQuery = "fresh carrots"
        ),
        CatalogItem(
            id = "maydanoz",
            name = "Maydanoz",
            icon = "🌿",
            category = "Sebze",
            defaultGrams = 80.0,
            gramsPerPiece = 60.0,
            expiryDays = 5,
            kcalPer100g = 36,
            wikimediaQuery = "fresh parsley"
        ),
        CatalogItem(
            id = "limon",
            name = "Limon",
            icon = "🍋",
            category = "Meyve",
            defaultGrams = 300.0,
            gramsPerPiece = 90.0,
            expiryDays = 18,
            kcalPer100g = 29,
            wikimediaQuery = "fresh lemon"
        ),
        CatalogItem(
            id = "elma",
            name = "Elma",
            icon = "🍎",
            category = "Meyve",
            defaultGrams = 600.0,
            gramsPerPiece = 160.0,
            expiryDays = 14,
            kcalPer100g = 52,
            wikimediaQuery = "red apple"
        ),
        CatalogItem(
            id = "mercimek",
            name = "Kırmızı Mercimek",
            icon = "🫘",
            category = "Bakliyat & Tahıl",
            defaultGrams = 1000.0,
            gramsPerCup = 190.0,
            expiryDays = 365,
            kcalPer100g = 352,
            wikimediaQuery = "red lentils"
        ),
        CatalogItem(
            id = "nohut",
            name = "Nohut",
            icon = "🫘",
            category = "Bakliyat & Tahıl",
            defaultGrams = 1000.0,
            gramsPerCup = 185.0,
            expiryDays = 365,
            kcalPer100g = 364,
            wikimediaQuery = "dried chickpeas"
        ),
        CatalogItem(
            id = "bulgur",
            name = "İnce Bulgur",
            icon = "🌾",
            category = "Bakliyat & Tahıl",
            defaultGrams = 1000.0,
            gramsPerCup = 175.0,
            expiryDays = 300,
            kcalPer100g = 342,
            wikimediaQuery = "bulgur wheat"
        ),
        CatalogItem(
            id = "pirinc",
            name = "Baldo Pirinç",
            icon = "🍚",
            category = "Bakliyat & Tahıl",
            defaultGrams = 1000.0,
            gramsPerCup = 185.0,
            expiryDays = 365,
            kcalPer100g = 360,
            wikimediaQuery = "white rice grains"
        ),
        CatalogItem(
            id = "makarna",
            name = "Makarna",
            icon = "🍝",
            category = "Bakliyat & Tahıl",
            defaultGrams = 500.0,
            gramsPerCup = 110.0,
            expiryDays = 365,
            kcalPer100g = 371,
            wikimediaQuery = "dry pasta penne"
        ),
        CatalogItem(
            id = "sehriye",
            name = "Arpa Şehriye",
            icon = "🌾",
            category = "Bakliyat & Tahıl",
            defaultGrams = 500.0,
            gramsPerCup = 160.0,
            gramsPerTablespoon = 15.0,
            expiryDays = 365,
            kcalPer100g = 355,
            wikimediaQuery = "orzo pasta"
        ),
        CatalogItem(
            id = "tarhana",
            name = "Ev Tarhanası",
            icon = "🥣",
            category = "Bakliyat & Tahıl",
            defaultGrams = 500.0,
            gramsPerTablespoon = 18.0,
            expiryDays = 180,
            kcalPer100g = 340,
            wikimediaQuery = "tarhana soup"
        ),
        CatalogItem(
            id = "un",
            name = "Buğday Unu",
            icon = "🥖",
            category = "Temel Gıda",
            defaultGrams = 1000.0,
            gramsPerCup = 120.0,
            gramsPerTablespoon = 10.0,
            expiryDays = 240,
            kcalPer100g = 364,
            wikimediaQuery = "wheat flour"
        ),
        CatalogItem(
            id = "seker",
            name = "Toz Şeker",
            icon = "🍚",
            category = "Temel Gıda",
            defaultGrams = 1000.0,
            gramsPerCup = 180.0,
            gramsPerTablespoon = 14.0,
            expiryDays = 730,
            kcalPer100g = 387,
            wikimediaQuery = "white sugar bowl"
        ),
        CatalogItem(
            id = "irmik",
            name = "İrmik",
            icon = "🌾",
            category = "Temel Gıda",
            defaultGrams = 500.0,
            gramsPerCup = 165.0,
            expiryDays = 240,
            kcalPer100g = 360,
            wikimediaQuery = "semolina"
        ),
        CatalogItem(
            id = "zeytinyagi",
            name = "Zeytinyağı",
            icon = "🫒",
            category = "Temel Gıda",
            defaultGrams = 1000.0,
            gramsPerCup = 200.0,
            gramsPerTablespoon = 13.5,
            expiryDays = 365,
            kcalPer100g = 884,
            wikimediaQuery = "olive oil bottle"
        ),
        CatalogItem(
            id = "tereyagi",
            name = "Tereyağı",
            icon = "🧈",
            category = "Süt & Kahvaltılık",
            defaultGrams = 250.0,
            gramsPerTablespoon = 14.0,
            expiryDays = 45,
            kcalPer100g = 717,
            wikimediaQuery = "butter block"
        ),
        CatalogItem(
            id = "yumurta",
            name = "Yumurta",
            icon = "🥚",
            category = "Süt & Kahvaltılık",
            defaultGrams = 360.0,
            gramsPerPiece = 60.0,
            expiryDays = 21,
            kcalPer100g = 155,
            wikimediaQuery = "chicken eggs",
            sizes = listOf(
                SizeOption("kucuk", "S (Küçük)", 48.0),
                SizeOption("orta", "M (Orta)", 60.0),
                SizeOption("iri", "L (Büyük)", 70.0)
            )
        ),
        CatalogItem(
            id = "sut",
            name = "Süt",
            icon = "🥛",
            category = "Süt & Kahvaltılık",
            defaultGrams = 1000.0,
            gramsPerCup = 210.0,
            expiryDays = 5,
            kcalPer100g = 61,
            wikimediaQuery = "glass of milk"
        ),
        CatalogItem(
            id = "yogurt",
            name = "Yoğurt",
            icon = "🥣",
            category = "Süt & Kahvaltılık",
            defaultGrams = 750.0,
            gramsPerCup = 220.0,
            gramsPerTablespoon = 20.0,
            expiryDays = 10,
            kcalPer100g = 63,
            wikimediaQuery = "plain yogurt bowl"
        ),
        CatalogItem(
            id = "beyaz_peynir",
            name = "Beyaz Peynir",
            icon = "🧀",
            category = "Süt & Kahvaltılık",
            defaultGrams = 400.0,
            expiryDays = 21,
            kcalPer100g = 264,
            wikimediaQuery = "feta white cheese"
        ),
        CatalogItem(
            id = "kasar",
            name = "Kaşar Peyniri",
            icon = "🧀",
            category = "Süt & Kahvaltılık",
            defaultGrams = 300.0,
            expiryDays = 28,
            kcalPer100g = 353,
            wikimediaQuery = "kashkaval yellow cheese"
        ),
        CatalogItem(
            id = "yufka",
            name = "Taze Yufka",
            icon = "🫓",
            category = "Temel Gıda",
            defaultGrams = 500.0,
            gramsPerPiece = 165.0,
            expiryDays = 4,
            kcalPer100g = 275,
            wikimediaQuery = "yufka phyllo dough"
        ),
        CatalogItem(
            id = "tavuk_gogsu",
            name = "Tavuk Göğsü",
            icon = "🍗",
            category = "Et & Protein",
            defaultGrams = 500.0,
            expiryDays = 3,
            kcalPer100g = 165,
            wikimediaQuery = "raw chicken breast"
        ),
        CatalogItem(
            id = "kiyma",
            name = "Dana Kıyma",
            icon = "🥩",
            category = "Et & Protein",
            defaultGrams = 400.0,
            expiryDays = 2,
            kcalPer100g = 250,
            wikimediaQuery = "ground beef minced meat"
        ),
        CatalogItem(
            id = "salca",
            name = "Domates Salçası",
            icon = "🥫",
            category = "Baharat & Sos",
            defaultGrams = 700.0,
            gramsPerTablespoon = 25.0,
            expiryDays = 60,
            kcalPer100g = 82,
            wikimediaQuery = "tomato paste"
        ),
        CatalogItem(
            id = "nane",
            name = "Kuru Nane",
            icon = "🌿",
            category = "Baharat & Sos",
            defaultGrams = 50.0,
            gramsPerTablespoon = 5.0,
            expiryDays = 365,
            kcalPer100g = 285,
            wikimediaQuery = "dried mint"
        ),
        CatalogItem(
            id = "pul_biber",
            name = "Pul Biber",
            icon = "🌶️",
            category = "Baharat & Sos",
            defaultGrams = 80.0,
            gramsPerTablespoon = 8.0,
            expiryDays = 365,
            kcalPer100g = 282,
            wikimediaQuery = "aleppo red pepper flakes"
        )
    )

    val byId: Map<String, CatalogItem> = items.associateBy { it.id }

    fun findByIdOrName(catalogId: String?, name: String): CatalogItem? {
        if (!catalogId.isNullOrBlank()) {
            byId[catalogId]?.let { return it }
        }
        val norm = normalizeTr(name)
        return items.firstOrNull { normalizeTr(it.name) == norm }
    }

    fun normalizeTr(input: String): String =
        input.trim()
            .lowercase()
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')

    fun formatGrams(grams: Double): String {
        return if (grams >= 1000.0) {
            val kg = grams / 1000.0
            if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else String.format("%.1f kg", kg)
        } else {
            "${grams.roundToInt()} g"
        }
    }

    val unitReferenceTips = listOf(
        "1 su bardağı su / süt" to "200–210 g",
        "1 su bardağı un" to "120 g",
        "1 su bardağı pirinç / mercimek" to "185–190 g",
        "1 yemek kaşığı salça" to "25 g",
        "1 yemek kaşığı yağ / tereyağı" to "14 g",
        "1 orta boy yumurta" to "60 g",
        "1 orta boy domates" to "130 g"
    )
}
