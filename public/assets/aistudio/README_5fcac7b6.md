# Mutfak — uygulama (Faz 1-5)

Ev gıda envanteri, envantere göre tarif önerisi, "bugün ne pişirsem" çarkı, alışveriş listesi (Faz 1) ve
hesap + tarif paylaşımı (Faz 2), sosyal katman (Faz 3), oyunlaştırma (Faz 4), görsel doğrulama, kişiselleştirme ve analitik (Faz 5).
Önizleme: https://claude.ai/artifact/MctsA5GtKwk6fMirxWXqXq (deneme modu, örnek veriyle açılır; Elif hesabı moderatör, şifre deneme123).

## Çalıştırma
```
npm install
npm run dev      # geliştirme sunucusu
npm test         # birim testleri
npm run build    # üretim derlemesi (dist/)
```

## Backend: deneme modu ve Firebase
Uygulama iki backend'den biriyle çalışır, bileşenler farkı bilmez (`src/backend/types.ts`):
- **Deneme modu (varsayılan):** Firebase ayarı yoksa hesaplar, tarifler ve fotoğraflar bu tarayıcının
  localStorage'ında tutulur. Sadece denemek için; başka cihazdan görünmez.
- **Firebase:** `src/backend/config.ts` içindeki `INLINE` nesnesi doldurulunca (ya da `VITE_FIREBASE_*`
  ortam değişkenleriyle) Auth + Firestore + Storage kullanılır. Firebase paketi sadece o zaman yüklenir.
  Adrese `?yerel` eklenirse Firebase ayarı olsa bile deneme modu açılır.

### Firebase kurulumu (bir kez)
1. console.firebase.google.com > Proje oluştur.
2. Project settings > Your apps > Web app ekle, çıkan `firebaseConfig` değerlerini `src/backend/config.ts` > `INLINE`'a yapıştır.
3. Authentication > Sign-in method: **Email/Password** ve istersen **Google** aç.
   Authentication > Settings > Authorized domains: uygulamanın yayınlandığı alan adını (AI Studio önizleme alanı dahil) ekle.
4. Firestore Database oluştur (production mode), Rules sekmesine `firestore.rules` içeriğini yapıştır.
5. Storage'ı aç, Rules sekmesine `storage.rules` içeriğini yapıştır.
6. Moderatör eklemek: Firestore'da `moderators` koleksiyonuna, belge kimliği moderatörün uid'si olan boş bir belge ekle (uid: Authentication > Users).

### Gemini (Faz 5 fotoğraf ön kontrolü)
AI Studio Build'de `GEMINI_API_KEY` kendiliğinden gelir; `vite.config.ts` onu `process.env`'e aktarır. Yerelde `.env.local` dosyasına
`GEMINI_API_KEY=...` yazılabilir. İsteğe bağlı `GEMINI_MODEL` (varsayılan `gemini-3.8-flash`). Anahtar yoksa ön kontrol atlanır.

## Veri modeli (Firestore)
| Yol | İçerik | Erişim |
|---|---|---|
| `users/{uid}` | görünen ad | herkes okur, sahibi yazar |
| `users/{uid}/private/state` | envanter, liste, ayarlar | sadece sahibi |
| `recipes/{id}` | tarif: ad, malzemeler, adımlar, foto URL, yazar, `public`/`private` | public herkes, private sadece sahibi; yazma sadece sahibi |
| `recipes/{id}/comments/{cid}` | yorum | tarifi görebilen okur; yazan, tarif sahibi, moderatör siler |
| `likes/{tarifId_uid}` | beğeni | herkes okur; kendi tarifini beğenemez |
| `ratings/{tarifId_uid}` | 1-5 puan | herkes okur; kendi tarifini puanlayamaz |
| `cooks/{id}` | "yaptım" fotoğrafı, doğrulama durumu, yapay zekâ ön kontrolü | herkes okur; durumu sadece moderatör değiştirir |
| `reports/{id}` | şikayet | herkes oluşturur, moderatör okur |
| `moderators/{uid}` | boş belge | konsoldan elle |
| Storage `recipe-photos/`, `cook-photos/` `{uid}/...` | fotoğraflar (≤5 MB, image/*) | herkes okur, sahibi yazar |

Fotoğraflar yüklemeden önce tarayıcıda küçültülür (Firebase 1280 px, deneme modu 800 px, JPEG).

## Yapı (AI Studio'ya taşımaya uygun)
- `index.html`, `index.tsx`, `App.tsx`, `metadata.json` kökte (AI Studio Build düzeni).
- `src/types.ts` veri modeli. Tüm miktarlar **gram** olarak tutulur.
- `src/data/` katalog, birimler, hazır tarifler, ölçü referansı.
- `src/data/images.ts` görsel arama terimleri, `src/lib/images.ts` görsel kaynağı/önbellek/Gemini üretimi, `src/components/Picture.tsx` görsel + atıf.
- `src/lib/` dönüşüm, raf ömrü, eşleştirme, Open Food Facts, mutfak durumu (`store.ts`), tarif formu yardımcıları (`recipes.ts`), foto küçültme (`image.ts`).
- `src/backend/` sunucu sözleşmesi, deneme modu (`local.ts`), Firebase (`firebase.ts`), ayar (`config.ts`).
- `src/hooks/` oturum (`useAuth`) ve tarifler (`useCommunity`).
- `src/components/` ekranlar.

AI Studio'ya aktarırken: klasörü (node_modules ve dist hariç) zip'leyip yükle.

## Faz 2'de neler var
- **Hesap:** e-posta/şifre ile kayıt ve giriş, Google ile giriş ve şifre sıfırlama (Firebase'de), görünen ad değiştirme, çıkış.
  Giriş yapmadan da her şey çalışır. İlk girişte bu cihazdaki mutfak hesaba taşınır; sonra her değişiklik hesaba kaydedilir.
- **Tarif ekleme:** ad, simge, açıklama, süre, porsiyon, malzemeler (katalogdan seçilirse envanterle eşleşir,
  değilse serbest yazılır), sıralanabilir adımlar, etiketler, "herkes / sadece ben" görünürlüğü. Düzenleme ve silme.
- **Fotoğraf:** kamera ya da galeriden, yüklemeden önce küçültülür.
- **Tarifler ekranı:** "Elimdekilerle" (hazır + topluluk tarifleri envantere göre skorlu), "Topluluk" (paylaşılanlar, arama),
  "Tariflerim". Çark topluluk tariflerini de kullanır.

## Faz 3: sosyal katman
- Beğeni, 1-5 yıldız puan, yorum. Kendi tarifini beğenip puanlayamazsın.
- "Yaptım" fotoğrafı: tarif galerisine ve profile düşer, moderatör onaylayana kadar "doğrulama bekliyor".
- Profil: tarif sayısı, toplam beğeni, ortalama puan, yaptıkları. Bildir butonu (tarif, yorum, fotoğraf).
- Moderasyon (Ayarlar'da, sadece moderatöre): şikayeti kapat ya da içeriği kaldır, fotoğrafı onayla/reddet.
  Deneme modunda ilk kaydolan hesap moderatördür.

## Faz 4: oyunlaştırma (`src/lib/gamification.ts`, saf fonksiyonlar)
- Puan: tarif 10, doğrulanmış "yaptım" 15 (bekleyen 5), başkası tarifini yaptı 8 (bekleyen 3), beğeni 2
  (bir kişiden dönem başına en fazla 3 beğeni sayılır). Reddedilen fotoğraf 0.
- Unvan: Çırak 0, Kalfa 50, Aşçı 150, Usta 400, Şef 1000, Büyükusta 2500. Profilde ve tarifte yazarın yanında.
- 15 rozet: ilk tarif, 10 tarif, ilk tabak, 5 doğrulanmış fotoğraf, haftada 5 farklı tarif, 3 gün seri, 5 kişiye ilham,
  25 beğeni, 4,5+ puan, kategori uzmanlıkları (çorba, kahvaltı, tatlı, vejetaryen, ana yemek, hamur işi).
- Keşfet sekmesi: günün trend tarifi (24 saatte en çok farklı kişinin yaptığı; boşsa 7 gün), haftalık/aylık liderlik, sana özel, son yapılanlar.
- Ödül: her 200 ödül puanı 3 gün premium, ayda en fazla 7 gün. Ödüle sadece doğrulanmış fotoğraf ve sınırlı beğeni sayılır.
  Premium'un ne açacağı ve ödeme henüz yok; şimdilik sadece kazanım gösteriliyor.

## Faz 5: ileri seviye
- **Görsel doğrulama** (`src/lib/vision.ts`): "yaptım" fotoğrafı seçilince Gemini tarif adı ve malzemelerle karşılaştırır,
  sonuç kullanıcıya uyarı ve moderatöre yardımcı bilgi olarak gösterilir. Kontrol tarayıcıda çalıştığı için otomatik
  "onaylandı" vermiyor; bunun için aynı kontrol bir Cloud Function'a taşınmalı.
- **Kişiselleştirme** (`src/lib/personalize.ts`): %50 eldeki malzeme, %20 zevk (yaptığın/beğendiğin tariflerin etiketleri),
  %20 bozulmak üzere olanları değerlendirme, %10 popülerlik; son 3 günde yapılan yarı puan. Her öneride gerekçe yazar.
- **Analitik** (`src/lib/analytics.ts`, Ayarlar > İstatistiklerim): pişirme, eklenen/bozulan ürün, israf oranı ve kategorisi,
  haftalık pişirme grafiği, en sık pişirilenler, tarif yazarı için beğeni ve "kaç kişi yaptı".
  Mutfak geçmişi `AppState.history` içinde (son 1000 olay) tutulur.

## Görseller (tarif ve malzeme fotoğrafları)
Telif açısından güvenli üç kaynak kullanılır; tarif sitelerinden görsel kopyalanmaz.
- **Hazır tarifler ve taze malzemeler: Wikimedia Commons.** Commons'taki tüm dosyalar serbest lisanslıdır
  (CC BY, CC BY-SA, CC0, kamu malı). Görsel ilk görüldüğünde Commons API'den (`origin=*`, anahtar gerekmez) aranır,
  bu cihazda önbelleğe alınır. Yazar ve lisans her görselin altında yazılır ve dosya sayfasına bağlanır (CC BY/BY-SA atıf şartı).
  Arama terimleri `src/data/images.ts` içinde. Beğenmediğin görselde **Başka görsel** aynı aramadaki sıradaki sonuca geçer.
  Bir görseli herkes için sabitlemek istersen "Kaynak" bağlantısındaki dosya adını o kaydın `file` alanına yaz.
- **Boyut seçimi:** ürün eklerken küçük/orta/iri seçenekleri ürünün fotoğrafıyla, boyuta göre büyüyen daire içinde gösterilir.
  Domateste her boyutun kendi görseli var (çeri / sofralık / iri); başka ürünlere `sizes` alanıyla eklenebilir.
- **Barkodlu ürünler: Open Food Facts** ön yüz fotoğrafı (CC BY-SA). Eklerken büyük hâli ve atıf bağlantısı, envanterde küçük hâli görünür.
- **Kullanıcı tarifleri:** kullanıcının yüklediği fotoğraf. Fotoğrafsız topluluk tarifinde emoji kalır.
- **Gemini ile üretim (isteğe bağlı, AI Studio):** `GEMINI_API_KEY` varsa her görselin altında **✨ Gemini ile üret**,
  Ayarlar > Görseller'de de "hazır tariflere görsel üret" düğmesi çıkar. Üretilen görsel 512 px'e küçültülüp bu cihazda saklanır,
  "Yapay zekâ ile üretildi" diye işaretlenir. Model `GEMINI_IMAGE_MODEL` ile değiştirilebilir (varsayılan `gemini-2.5-flash-image`;
  AI Studio'da adı farklıysa bunu güncelle).
- Ayarlar > Görseller: görselleri kapatma (veri tasarrufu), önbelleği temizleme. Ağ yoksa ya da görsel bulunamazsa emoji gösterilir.

Yayın öncesi not: Commons seçimleri ve üretilen görseller şimdilik cihaz başına. Herkes aynı görseli görsün istenirse
seçilen dosya adları `images.ts`'e yazılmalı ya da üretilen görseller Firebase Storage'a yüklenip URL'si tarife kaydedilmeli.

## Yayına çıkmadan önce (bilinen sınırlar)
- Sayaçlar (beğeni, puan, yorum, yapılma) istemciden transaction ile güncelleniyor, kurallar ±1 ile sınırlıyor.
  Puanlar ve liderlik tablosu istemcide hesaplanıyor (500 fotoğraf / 2000 beğeni sınırıyla). Kullanıcı artınca ikisi de Cloud Functions'a taşınmalı.
- Moderatörün sildiği fotoğrafın dosyası Storage'da kalır (kural sadece sahibine silme izni veriyor).

## Tahminler ve bilinen sınırlar
- Topluluk listesi en fazla 300 tarif çeker ve istemcide sıralar (indeks kurmadan çalışsın diye). Kullanıcı artınca sayfalama + indeks gerekecek.
- Serbest malzemelerin kalorisi hesaplanmaz; envanterde aynı adla kayıt varsa eşleşir.
- Raf ömrü günleri, hazır tarif miktarları, besin değerleri yaklaşık (Faz 1 notları geçerli).
