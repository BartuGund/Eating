package com.example.data

import com.example.model.BuiltInRecipe
import com.example.model.RecipeIngredient

object BuiltInRecipes {
    val list: List<BuiltInRecipe> = listOf(
        BuiltInRecipe(
            id = "hazir_mercimek_corbasi",
            name = "Süzme Mercimek Çorbası",
            icon = "🥣",
            description = "Klasik, ipeksi kıvamlı ve tereyağlı kırmızı mercimek çorbası.",
            minutes = 30,
            servings = 4,
            tags = listOf("çorba", "vejetaryen", "ekonomik"),
            ingredients = listOf(
                RecipeIngredient("mercimek", "Kırmızı Mercimek", 200.0, "1 su bardağı"),
                RecipeIngredient("sogan", "Kuru Soğan", 110.0, "1 orta boy"),
                RecipeIngredient("havuc", "Havuç", 90.0, "1 orta boy"),
                RecipeIngredient("patates", "Patates", 120.0, "1 küçük boy"),
                RecipeIngredient("tereyagi", "Tereyağı", 30.0, "2 yemek kaşığı"),
                RecipeIngredient("salca", "Domates Salçası", 15.0, "1 tatlı kaşığı"),
                RecipeIngredient("nane", "Kuru Nane", 4.0, "1 tatlı kaşığı")
            ),
            steps = listOf(
                "Soğan, havuç ve patatesi iri doğrayıp tereyağında 3 dakika soteleyin.",
                "Yıkanmış kırmızı mercimek, salça ve 1.2 litre sıcak su ekleyin.",
                "Sebzeler yumuşayana kadar 20 dakika pişirin.",
                "El blenderı ile pürüzsüzleştirip naneli tereyağı gezdirin."
            ),
            wikimediaQuery = "red lentil soup mercimek"
        ),
        BuiltInRecipe(
            id = "hazir_menemen",
            name = "Klasik Menemen",
            icon = "🍳",
            description = "Bol sulu domatesli, yeşil biberli sabah kahvaltısı klasiği.",
            minutes = 15,
            servings = 2,
            tags = listOf("kahvaltı", "vejetaryen", "hızlı"),
            ingredients = listOf(
                RecipeIngredient("domates", "Domates", 350.0, "3 orta boy"),
                RecipeIngredient("biber", "Yeşil Biber", 70.0, "2 adet"),
                RecipeIngredient("yumurta", "Yumurta", 180.0, "3 adet"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 28.0, "2 yemek kaşığı")
            ),
            steps = listOf(
                "Zeytinyağında ince doğranmış yeşil biberleri yumuşayana dek kavurun.",
                "Kabuğu soyulup küp doğranmış domatesleri ekleyip suyunu hafifçe çektirin.",
                "Yumurtaları kırın, tuz ekleyip hafifçe karıştırarak kıvam alınca ocaktan alın."
            ),
            wikimediaQuery = "menemen turkish dish"
        ),
        BuiltInRecipe(
            id = "hazir_karniyarik",
            name = "Fırında Karnıyarık",
            icon = "🍆",
            description = "Kızartmadan fırında hafifletilmiş, kıymalı iç harçlı patlıcan yemeği.",
            minutes = 50,
            servings = 4,
            tags = listOf("ana yemek", "geleneksel"),
            ingredients = listOf(
                RecipeIngredient("patlican", "Patlıcan", 650.0, "3-4 adet"),
                RecipeIngredient("kiyma", "Dana Kıyma", 300.0, "300 g"),
                RecipeIngredient("sogan", "Kuru Soğan", 110.0, "1 orta boy"),
                RecipeIngredient("domates", "Domates", 260.0, "2 orta boy"),
                RecipeIngredient("biber", "Yeşil Biber", 70.0, "2 adet"),
                RecipeIngredient("sarimsak", "Sarımsak", 10.0, "2 diş"),
                RecipeIngredient("salca", "Domates Salçası", 25.0, "1 yemek kaşığı"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 40.0, "3 yemek kaşığı")
            ),
            steps = listOf(
                "Alacalı soyulmuş patlıcanları zeytinyağı ile fırçalayıp 200°C fırında 20 dakika yumuşatın.",
                "Tavada soğan, sarımsak, biber ve kıymayı kavurun; doğranmış domates ve salça ekleyin.",
                "Patlıcanların ortasını yarıp kıymalı harcı doldurun, üzerine domates ve biber dilimleri yerleştirin.",
                "Salçalı sıcak su gezdirip 190°C fırında 20 dakika pişirin."
            ),
            wikimediaQuery = "karniyarik stuffed eggplant"
        ),
        BuiltInRecipe(
            id = "hazir_kisir",
            name = "Antakya Usulü Kısır",
            icon = "🥗",
            description = "İnce bulgur, taze maydanoz, domates ve limonla ferah bir klasik.",
            minutes = 20,
            servings = 4,
            tags = listOf("vejetaryen", "hızlı", "salata"),
            ingredients = listOf(
                RecipeIngredient("bulgur", "İnce Bulgur", 300.0, "1.5 su bardağı"),
                RecipeIngredient("salca", "Domates Salçası", 45.0, "2 yemek kaşığı"),
                RecipeIngredient("domates", "Domates", 200.0, "2 adet"),
                RecipeIngredient("salatalik", "Salatalık", 150.0, "1-2 adet"),
                RecipeIngredient("maydanoz", "Maydanoz", 50.0, "1 demet"),
                RecipeIngredient("limon", "Limon", 90.0, "1 adet"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 55.0, "4 yemek kaşığı"),
                RecipeIngredient("pul_biber", "Pul Biber", 6.0, "1 tatlı kaşığı")
            ),
            steps = listOf(
                "İnce bulguru kaynar suyla ıslatıp kapağı kapalı 10 dakika demlendirin.",
                "Salça, zeytinyağı, limon suyu ve baharatlarla bulguru iyice harmanlayın.",
                "İnce doğranmış domates, salatalık ve maydanozu ekleyip karıştırın."
            ),
            wikimediaQuery = "kisir bulgur salad"
        ),
        BuiltInRecipe(
            id = "hazir_mucver",
            name = "Kabak Mücver",
            icon = "🥞",
            description = "Beyaz peynir ve taze otlarla fırında ya da tavada çıtır kabak mücver.",
            minutes = 25,
            servings = 4,
            tags = listOf("vejetaryen", "ana yemek", "kahvaltı"),
            ingredients = listOf(
                RecipeIngredient("kabak", "Kabak", 450.0, "2-3 adet"),
                RecipeIngredient("yumurta", "Yumurta", 120.0, "2 adet"),
                RecipeIngredient("beyaz_peynir", "Beyaz Peynir", 100.0, "100 g"),
                RecipeIngredient("un", "Buğday Unu", 90.0, "3/4 su bardağı"),
                RecipeIngredient("maydanoz", "Maydanoz", 35.0, "yarım demet"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 40.0, "3 yemek kaşığı")
            ),
            steps = listOf(
                "Kabakları rendeleyip suyunu avucunuzla iyice sıkın.",
                "Yumurta, ufalanmış beyaz peynir, un, ince kıyılmış maydanoz ve tuzla karıştırın.",
                "Az zeytinyağlı tavada kaşık kaşık döküp iki yüzünü altın rengi olana dek pişirin.",
                "Yanında sarımsaklı yoğurt ile servis edin."
            ),
            wikimediaQuery = "zucchini fritters mucver"
        ),
        BuiltInRecipe(
            id = "hazir_tavuk_sote",
            name = "Sebzeli Tavuk Sote",
            icon = "🍗",
            description = "Biber, domates ve sarımsakla harmanlanmış pratik akşam yemeği.",
            minutes = 25,
            servings = 3,
            tags = listOf("ana yemek", "hızlı"),
            ingredients = listOf(
                RecipeIngredient("tavuk_gogsu", "Tavuk Göğsü", 450.0, "450 g"),
                RecipeIngredient("biber", "Yeşil Biber", 100.0, "3 adet"),
                RecipeIngredient("domates", "Domates", 260.0, "2 orta boy"),
                RecipeIngredient("sogan", "Kuru Soğan", 110.0, "1 orta boy"),
                RecipeIngredient("sarimsak", "Sarımsak", 10.0, "2 diş"),
                RecipeIngredient("salca", "Domates Salçası", 20.0, "1 yemek kaşığı"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 28.0, "2 yemek kaşığı")
            ),
            steps = listOf(
                "Küp doğranmış tavuk göğsünü yüksek ateşte mühürleyip suyunu çektirin.",
                "Soğan, sarımsak ve biberleri ekleyip 4 dakika soteleyin.",
                "Salça ve doğranmış domatesleri ekleyip kısık ateşte 10 dakika pişirin."
            ),
            wikimediaQuery = "chicken vegetable saute"
        ),
        BuiltInRecipe(
            id = "hazir_sutlac",
            name = "Fırın Sütlaç",
            icon = "🍮",
            description = "Üzeri nar gibi kızarmış, tam kıvamında geleneksel sütlü tatlı.",
            minutes = 45,
            servings = 6,
            tags = listOf("tatlı", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("sut", "Süt", 1000.0, "1 litre"),
                RecipeIngredient("pirinc", "Baldo Pirinç", 90.0, "yarım su bardağı"),
                RecipeIngredient("seker", "Toz Şeker", 180.0, "1 su bardağı"),
                RecipeIngredient("un", "Buğday Unu", 25.0, "2 yemek kaşığı")
            ),
            steps = listOf(
                "Yıkanmış pirinci az suyla yumuşayana kadar haşlayın.",
                "Sütü ve şekeri ekleyip orta ateşte 15 dakika kaynatın.",
                "Unu az sütle açıp tencereye ilave edin, kıvam alınca fırın kaplarına paylaştırın.",
                "220°C üst ızgarada üzerleri kızarana kadar 12 dakika pişirin."
            ),
            wikimediaQuery = "turkish baked rice pudding sutlac"
        ),
        BuiltInRecipe(
            id = "hazir_ispanakli_borek",
            name = "Ispanaklı Tepsi Böreği",
            icon = "🥧",
            description = "Peynirli ve taze ıspanaklı, yoğurt soslu çıtır yufka böreği.",
            minutes = 45,
            servings = 6,
            tags = listOf("hamur işi", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("yufka", "Taze Yufka", 500.0, "3 adet"),
                RecipeIngredient("ispanak", "Ispanak", 400.0, "400 g"),
                RecipeIngredient("beyaz_peynir", "Beyaz Peynir", 150.0, "150 g"),
                RecipeIngredient("sogan", "Kuru Soğan", 110.0, "1 orta boy"),
                RecipeIngredient("yumurta", "Yumurta", 120.0, "2 adet"),
                RecipeIngredient("yogurt", "Yoğurt", 150.0, "yarım su bardağı"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 70.0, "1/3 su bardağı")
            ),
            steps = listOf(
                "Doğranmış ıspanakları soğanla hafifçe soteleyip soğutun, beyaz peynirle karıştırın.",
                "Yoğurt, yumurta ve zeytinyağını çırparak börek sosunu hazırlayın.",
                "Tepsiye yufkaları soslayarak dizin, ortasına ıspanaklı harcı yayın.",
                "190°C fırında 30 dakika üzeri kızarana dek pişirin."
            ),
            wikimediaQuery = "turkish spinach borek"
        ),
        BuiltInRecipe(
            id = "hazir_saksuka",
            name = "Domates Soslu Şakşuka",
            icon = "🍅",
            description = "Patlıcan, kabak ve biberin sarımsaklı domates sosuyla buluşması.",
            minutes = 35,
            servings = 4,
            tags = listOf("vejetaryen", "ana yemek"),
            ingredients = listOf(
                RecipeIngredient("patlican", "Patlıcan", 440.0, "2 orta boy"),
                RecipeIngredient("kabak", "Kabak", 200.0, "1 adet"),
                RecipeIngredient("patates", "Patates", 170.0, "1 orta boy"),
                RecipeIngredient("domates", "Domates", 350.0, "3 orta boy"),
                RecipeIngredient("biber", "Yeşil Biber", 70.0, "2 adet"),
                RecipeIngredient("sarimsak", "Sarımsak", 12.0, "3 diş"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 55.0, "4 yemek kaşığı")
            ),
            steps = listOf(
                "Küp doğranmış patlıcan, kabak, patates ve biberi az zeytinyağı ile fırında veya tavada kızartın.",
                "Ayrı tavada sarımsaklı domates rendesi ve tuzu 10 dakika kaynatarak sos hazırlayın.",
                "Sebzeleri servis tabağına alıp sıcak domates sosunu üzerine gezdirin."
            ),
            wikimediaQuery = "turkish saksuka eggplant"
        ),
        BuiltInRecipe(
            id = "hazir_coban_salata",
            name = "Çoban Salata",
            icon = "🥗",
            description = "Taze domates, salatalık, biber ve zeytinyağlı klasik Türk salatası.",
            minutes = 10,
            servings = 3,
            tags = listOf("vejetaryen", "hızlı", "salata"),
            ingredients = listOf(
                RecipeIngredient("domates", "Domates", 260.0, "2 orta boy"),
                RecipeIngredient("salatalik", "Salatalık", 240.0, "2 adet"),
                RecipeIngredient("biber", "Yeşil Biber", 70.0, "2 adet"),
                RecipeIngredient("sogan", "Kuru Soğan", 65.0, "1 küçük boy"),
                RecipeIngredient("maydanoz", "Maydanoz", 25.0, "1/3 demet"),
                RecipeIngredient("limon", "Limon", 45.0, "yarım limon"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 28.0, "2 yemek kaşığı")
            ),
            steps = listOf(
                "Tüm sebzeleri eşit küçük küpler halinde doğrayın.",
                "Zeytinyağı, taze sıkılmış limon suyu ve tuz ekleyip karıştırın."
            ),
            wikimediaQuery = "coban salatasi turkish salad"
        ),
        BuiltInRecipe(
            id = "hazir_nohut_yemegi",
            name = "Etli / Sade Nohut Yemeği",
            icon = "🍲",
            description = "Lokum gibi pişmiş, salçalı suyuyla ekmek banmalık ev yemeği.",
            minutes = 55,
            servings = 4,
            tags = listOf("ana yemek", "vejetaryen", "ekonomik"),
            ingredients = listOf(
                RecipeIngredient("nohut", "Nohut", 350.0, "2 su bardağı"),
                RecipeIngredient("sogan", "Kuru Soğan", 110.0, "1 orta boy"),
                RecipeIngredient("salca", "Domates Salçası", 30.0, "1.5 yemek kaşığı"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 40.0, "3 yemek kaşığı"),
                RecipeIngredient("pul_biber", "Pul Biber", 5.0, "1 çay kaşığı")
            ),
            steps = listOf(
                "Bir gece önceden ıslatılmış nohutları süzün.",
                "Tencerede soğanı zeytinyağında kavurup salça ve pul biberi ekleyin.",
                "Nohutları ve üzerini geçecek kadar sıcak suyu ekleyip yumuşayana kadar pişirin."
            ),
            wikimediaQuery = "turkish chickpea stew nohut"
        ),
        BuiltInRecipe(
            id = "hazir_pilav",
            name = "Tereyağlı Şehriyeli Pilav",
            icon = "🍚",
            description = "Tane tane dökülen, arpa şehriyeli klasik Türk pirinç pilavı.",
            minutes = 25,
            servings = 4,
            tags = listOf("ana yemek", "vejetaryen", "hızlı"),
            ingredients = listOf(
                RecipeIngredient("pirinc", "Baldo Pirinç", 320.0, "2 su bardağı"),
                RecipeIngredient("sehriye", "Arpa Şehriye", 45.0, "3 yemek kaşığı"),
                RecipeIngredient("tereyagi", "Tereyağı", 42.0, "3 yemek kaşığı"),
                RecipeIngredient("zeytinyagi", "Zeytinyağı", 14.0, "1 yemek kaşığı")
            ),
            steps = listOf(
                "Pirinci ılık tuzlu suda 20 dakika bekletip nişastası gidene kadar yıkayın.",
                "Tereyağı ve zeytinyağında arpa şehriyeleri altın rengi olana dek kavurun.",
                "Pirinci ekleyip 3 dakika kavurun, 3 su bardağı sıcak su ve tuzla kısık ateşte demlendirin."
            ),
            wikimediaQuery = "turkish rice pilaf sehriye"
        ),
        BuiltInRecipe(
            id = "hazir_firin_makarna",
            name = "Kaşarlı Fırın Makarna",
            icon = "🍝",
            description = "Sütlü beşamel soslu ve erimiş kaşar peynirli doyurucu makarna.",
            minutes = 40,
            servings = 4,
            tags = listOf("ana yemek", "hamur işi", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("makarna", "Makarna", 400.0, "1 paket"),
                RecipeIngredient("sut", "Süt", 500.0, "2.5 su bardağı"),
                RecipeIngredient("kasar", "Kaşar Peyniri", 200.0, "200 g"),
                RecipeIngredient("tereyagi", "Tereyağı", 40.0, "3 yemek kaşığı"),
                RecipeIngredient("un", "Buğday Unu", 30.0, "3 yemek kaşığı")
            ),
            steps = listOf(
                "Makarnayı diri kalacak şekilde haşlayıp süzün.",
                "Tereyağında unu kavurup sütü yavaşça ekleyerek beşamel sos hazırlayın.",
                "Makarnayı sos ve rendelenmiş kaşarın yarısıyla karıştırıp fırın kabına yayın.",
                "Üzerine kalan kaşarı serpip 190°C fırında 20 dakika kızartın."
            ),
            wikimediaQuery = "baked pasta cheese gratin"
        ),
        BuiltInRecipe(
            id = "hazir_revani",
            name = "Limonlu İrmik Revanisi",
            icon = "🍰",
            description = "Hafif şerbetli, yumuşacık dokulu limon aromalı klasik revani.",
            minutes = 45,
            servings = 8,
            tags = listOf("tatlı", "hamur işi", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("irmik", "İrmik", 180.0, "1 su bardağı"),
                RecipeIngredient("un", "Buğday Unu", 120.0, "1 su bardağı"),
                RecipeIngredient("yumurta", "Yumurta", 180.0, "3 adet"),
                RecipeIngredient("yogurt", "Yoğurt", 200.0, "1 su bardağı"),
                RecipeIngredient("seker", "Toz Şeker", 360.0, "2 su bardağı"),
                RecipeIngredient("limon", "Limon", 90.0, "1 adet")
            ),
            steps = listOf(
                "Şeker ve suyu 12 dakika kaynatıp birkaç damla limon suyuyla soğumaya bırakın.",
                "Yumurta ve şekeri çırpıp yoğurt, irmik, un ve limon kabuğu rendesini ekleyin.",
                "180°C fırında 30 dakika pişirin, ılık kekin üzerine soğuk şerbeti dökün."
            ),
            wikimediaQuery = "revani semolina cake"
        ),
        BuiltInRecipe(
            id = "hazir_peynirli_omlet",
            name = "Maydanozlu Peynirli Omlet",
            icon = "🥚",
            description = "5 dakikada hazırlanan, protein dolu nefis sabah omleti.",
            minutes = 10,
            servings = 1,
            tags = listOf("kahvaltı", "hızlı", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("yumurta", "Yumurta", 120.0, "2 adet"),
                RecipeIngredient("beyaz_peynir", "Beyaz Peynir", 50.0, "50 g"),
                RecipeIngredient("maydanoz", "Maydanoz", 15.0, "bir tutam"),
                RecipeIngredient("tereyagi", "Tereyağı", 14.0, "1 yemek kaşığı")
            ),
            steps = listOf(
                "Yumurtaları bir kasede çırpın, ufalanmış beyaz peynir ve kıyılmış maydanozu ekleyin.",
                "Tereyağını tavada eritip karışımı dökün, iki katlayıp sıcak servis edin."
            ),
            wikimediaQuery = "cheese omelette herbs"
        ),
        BuiltInRecipe(
            id = "hazir_tarhana_corbasi",
            name = "Sarımsaklı Ev Tarhanası",
            icon = "🥣",
            description = "Naneli ve salçalı sosuyla şifa kaynağı geleneksel tarhana çorbası.",
            minutes = 20,
            servings = 4,
            tags = listOf("çorba", "hızlı", "vejetaryen"),
            ingredients = listOf(
                RecipeIngredient("tarhana", "Ev Tarhanası", 75.0, "4 yemek kaşığı"),
                RecipeIngredient("salca", "Domates Salçası", 20.0, "1 yemek kaşığı"),
                RecipeIngredient("sarimsak", "Sarımsak", 8.0, "2 diş"),
                RecipeIngredient("tereyagi", "Tereyağı", 28.0, "2 yemek kaşığı"),
                RecipeIngredient("nane", "Kuru Nane", 4.0, "1 tatlı kaşığı")
            ),
            steps = listOf(
                "Tarhanayı 1 su bardağı soğuk suyla eritin.",
                "Tereyağında ezilmiş sarımsak ve salçayı kavurup üzerine 4 su bardağı sıcak su ekleyin.",
                "Açılmış tarhanayı sürekli karıştırarak ilave edin ve 10 dakika kaynatın.",
                "Üzerine kuru nane serperek sıcak servis edin."
            ),
            wikimediaQuery = "turkish tarhana soup"
        )
    )
}
