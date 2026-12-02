package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ContentReport
import com.example.model.CookLog
import com.example.model.HistoryEvent
import com.example.model.InventoryItem
import com.example.model.RecipeComment
import com.example.model.RecipeDoc
import com.example.model.RecipeIngredient
import com.example.model.RecipeLike
import com.example.model.RecipeRating
import com.example.model.ShoppingItem
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MutfakRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Bu işlem için giriş yapmanız gerekiyor.")

    private fun currentUser(): FirebaseUser? = auth.currentUser

    private fun unwrapFirestoreError(error: Throwable, op: OperationType, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootCause = firestoreError ?: error
        val message = handleFirestoreError(rootCause, op, path)
        throw IllegalStateException(message, rootCause)
    }

    private fun newId(): String = UUID.randomUUID().toString()

    // --- User Profile & Moderator Check ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java)
            } else {
                val defaultName = user.displayName?.trim()?.take(40)?.ifBlank { null }
                    ?: user.email?.substringBefore('@')?.take(40)?.ifBlank { null }
                    ?: "Mutfak Şefi"
                val data = mapOf(
                    "userId" to user.uid,
                    "displayName" to defaultName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(data).await()
                UserProfile(id = user.uid, userId = user.uid, displayName = defaultName)
            }
            // Ensure private settings exist
            val settingsRef = docRef.collection("private").document("settings")
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                settingsRef.set(
                    mapOf(
                        "userId" to user.uid,
                        "showImages" to true,
                        "preferredTags" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(profile ?: UserProfile(id = user.uid, userId = user.uid, displayName = "Mutfak Şefi"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(IllegalStateException(msg, e))
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { unwrapFirestoreError(it, OperationType.GET, "users/$uid") }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val clean = newName.trim().take(40)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Görünen ad boş olamaz."))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    suspend fun checkIsBootstrappedOrDocModerator(user: FirebaseUser): Boolean {
        val isBootstrapped = user.email == "BartuGund@gmail.com" && user.isEmailVerified
        if (isBootstrapped) return true
        return try {
            val snap = db.collection("moderators").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun isBootstrappedMod(user: FirebaseUser?): Boolean =
        user != null && user.email == "BartuGund@gmail.com" && user.isEmailVerified

    // --- User Settings ---

    fun observeUserSettings(uid: String): Flow<UserSettings> =
        db.collection("users").document(uid).collection("private").document("settings")
            .snapshots()
            .map { snap ->
                snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserSettings(id = "settings", userId = uid)
            }
            .catch { unwrapFirestoreError(it, OperationType.GET, "users/$uid/private/settings") }

    suspend fun updateShowImages(showImages: Boolean): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/private/settings"
        return try {
            val ref = db.collection("users").document(uid).collection("private").document("settings")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "showImages" to showImages,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "showImages" to showImages,
                        "preferredTags" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    suspend fun recordPreferredTags(tags: List<String>, existingTags: List<String>): Result<Unit> {
        if (tags.isEmpty()) return Result.success(Unit)
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val updated = (tags + existingTags).distinct().take(20)
        val path = "users/$uid/private/settings"
        return try {
            db.collection("users").document(uid).collection("private").document("settings")
                .update(
                    mapOf(
                        "preferredTags" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    // --- Inventory ---

    fun observeInventory(uid: String): Flow<List<InventoryItem>> =
        db.collection("users").document(uid).collection("inventory")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.daysRemaining() }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "users/$uid/inventory") }

    suspend fun addInventoryItem(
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
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Malzeme adı boş olamaz."))
        val safeGrams = grams.coerceIn(1.0, 1_000_000.0)
        val safeExpiry = expiryDays.coerceIn(0, 3650)
        val id = newId()
        val path = "users/$uid/inventory/$id"
        return try {
            val data = buildMap<String, Any> {
                put("userId", uid)
                if (!catalogId.isNullOrBlank()) put("catalogId", catalogId.take(64))
                put("name", cleanName)
                put("icon", icon.ifBlank { "🥬" }.take(16))
                put("category", category.ifBlank { "Sebze" }.take(40))
                put("grams", safeGrams)
                put("unitLabel", unitLabel.ifBlank { "gram" }.take(30))
                put("expiryDays", safeExpiry)
                put("addedAtMillis", System.currentTimeMillis())
                if (!barcode.isNullOrBlank()) put("barcode", barcode.take(64))
                if (!imageUrl.isNullOrBlank()) put("imageUrl", imageUrl.take(600))
                if (!attribution.isNullOrBlank()) put("attribution", attribution.take(200))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(db.collection("users").document(uid).collection("inventory").document(id), data)
            val histRef = db.collection("users").document(uid).collection("history").document(newId())
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "eventType" to "added",
                    "itemName" to cleanName,
                    "category" to category.ifBlank { "Sebze" }.take(40),
                    "grams" to safeGrams,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    suspend fun updateInventoryGrams(item: InventoryItem, newGrams: Double): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/inventory/${item.id}"
        return try {
            val ref = db.collection("users").document(uid).collection("inventory").document(item.id)
            if (newGrams <= 0.0) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "grams" to newGrams.coerceIn(1.0, 1_000_000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    suspend fun removeInventoryItem(item: InventoryItem, spoiled: Boolean): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/inventory/${item.id}"
        return try {
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("inventory").document(item.id))
            val histRef = db.collection("users").document(uid).collection("history").document(newId())
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "eventType" to if (spoiled) "spoiled" else "used",
                    "itemName" to item.name.take(80),
                    "category" to item.category.take(40),
                    "grams" to item.grams.coerceIn(0.0, 1_000_000.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    suspend fun seedStarterPantry(): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val starters = listOf(
            "domates" to 650.0,
            "sogan" to 550.0,
            "biber" to 250.0,
            "yumurta" to 360.0,
            "mercimek" to 900.0,
            "tereyagi" to 200.0,
            "zeytinyagi" to 850.0,
            "salca" to 500.0,
            "bulgur" to 750.0,
            "yogurt" to 600.0,
            "maydanoz" to 60.0,
            "limon" to 180.0
        )
        return try {
            val batch = db.batch()
            val invCol = db.collection("users").document(uid).collection("inventory")
            val histCol = db.collection("users").document(uid).collection("history")
            val now = System.currentTimeMillis()
            for ((catId, grams) in starters) {
                val cat = TurkishCatalog.byId[catId] ?: continue
                val id = newId()
                batch.set(
                    invCol.document(id),
                    mapOf(
                        "userId" to uid,
                        "catalogId" to cat.id,
                        "name" to cat.name,
                        "icon" to cat.icon,
                        "category" to cat.category,
                        "grams" to grams,
                        "unitLabel" to "gram",
                        "expiryDays" to cat.expiryDays,
                        "addedAtMillis" to now,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    histCol.document(newId()),
                    mapOf(
                        "userId" to uid,
                        "eventType" to "added",
                        "itemName" to cat.name,
                        "category" to cat.category,
                        "grams" to grams,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "users/$uid/inventory"), e))
        }
    }

    // --- Shopping List ---

    fun observeShopping(uid: String): Flow<List<ShoppingItem>> =
        db.collection("users").document(uid).collection("shopping")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(compareBy<ShoppingItem> { it.done }.thenBy { it.name })
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "users/$uid/shopping") }

    suspend fun addShoppingItem(
        catalogId: String?,
        name: String,
        icon: String,
        category: String,
        grams: Double
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Ürün adı boş olamaz."))
        val id = newId()
        val path = "users/$uid/shopping/$id"
        return try {
            val data = buildMap<String, Any> {
                put("userId", uid)
                if (!catalogId.isNullOrBlank()) put("catalogId", catalogId.take(64))
                put("name", cleanName)
                put("icon", icon.ifBlank { "🛒" }.take(16))
                put("category", category.ifBlank { "Temel Gıda" }.take(40))
                put("grams", grams.coerceIn(1.0, 1_000_000.0))
                put("done", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("shopping").document(id).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    suspend fun toggleShoppingDone(item: ShoppingItem): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/shopping/${item.id}"
        return try {
            db.collection("users").document(uid).collection("shopping").document(item.id)
                .update(
                    mapOf(
                        "done" to !item.done,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    suspend fun deleteShoppingItem(item: ShoppingItem): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/shopping/${item.id}"
        return try {
            db.collection("users").document(uid).collection("shopping").document(item.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    suspend fun moveDoneShoppingToPantry(doneItems: List<ShoppingItem>): Result<Int> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (doneItems.isEmpty()) return Result.success(0)
        return try {
            val batch = db.batch()
            val invCol = db.collection("users").document(uid).collection("inventory")
            val shopCol = db.collection("users").document(uid).collection("shopping")
            val histCol = db.collection("users").document(uid).collection("history")
            val now = System.currentTimeMillis()

            for (item in doneItems) {
                val cat = TurkishCatalog.findByIdOrName(item.catalogId, item.name)
                val expiryDays = cat?.expiryDays ?: 14
                val safeGrams = item.grams.coerceIn(1.0, 1_000_000.0)
                val invData = buildMap<String, Any> {
                    put("userId", uid)
                    val cid = item.catalogId ?: cat?.id
                    if (!cid.isNullOrBlank()) put("catalogId", cid.take(64))
                    put("name", item.name.take(80))
                    put("icon", item.icon.ifBlank { "🥬" }.take(16))
                    put("category", item.category.ifBlank { "Temel Gıda" }.take(40))
                    put("grams", safeGrams)
                    put("unitLabel", "gram")
                    put("expiryDays", expiryDays)
                    put("addedAtMillis", now)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(invCol.document(newId()), invData)
                batch.set(
                    histCol.document(newId()),
                    mapOf(
                        "userId" to uid,
                        "eventType" to "added",
                        "itemName" to item.name.take(80),
                        "category" to item.category.ifBlank { "Temel Gıda" }.take(40),
                        "grams" to safeGrams,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(shopCol.document(item.id))
            }
            batch.commit().await()
            Result.success(doneItems.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, "users/$uid/shopping"), e))
        }
    }

    // --- History ---

    fun observeHistory(uid: String): Flow<List<HistoryEvent>> =
        db.collection("users").document(uid).collection("history")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(HistoryEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "users/$uid/history") }

    suspend fun deductIngredientsForCookedRecipe(
        recipeId: String,
        recipeName: String,
        ingredients: List<RecipeIngredient>,
        inventory: List<InventoryItem>
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            val invCol = db.collection("users").document(uid).collection("inventory")
            var totalUsed = 0.0
            for (ing in ingredients) {
                val match = inventory.firstOrNull { item ->
                    (!ing.catalogId.isNullOrBlank() && item.catalogId == ing.catalogId) ||
                        TurkishCatalog.normalizeTr(item.name) == TurkishCatalog.normalizeTr(ing.name)
                } ?: continue
                val remaining = match.grams - ing.grams
                totalUsed += ing.grams.coerceAtMost(match.grams)
                if (remaining <= 5.0) {
                    batch.delete(invCol.document(match.id))
                } else {
                    batch.update(
                        invCol.document(match.id),
                        mapOf(
                            "grams" to remaining,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val histRef = db.collection("users").document(uid).collection("history").document(newId())
            batch.set(
                histRef,
                mapOf(
                    "userId" to uid,
                    "eventType" to "cooked",
                    "itemName" to recipeName.take(80),
                    "category" to "Tarif",
                    "recipeId" to recipeId.take(128),
                    "recipeName" to recipeName.take(120),
                    "grams" to totalUsed.coerceIn(0.0, 1_000_000.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, "users/$uid/history"), e))
        }
    }

    // --- Recipes ---

    fun observePublicRecipes(): Flow<List<RecipeDoc>> =
        db.collection("recipes")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(RecipeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "recipes?visibility=public") }

    fun observeMyRecipes(uid: String): Flow<List<RecipeDoc>> =
        db.collection("recipes")
            .whereEqualTo("authorId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(RecipeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "recipes?authorId=$uid") }

    suspend fun saveRecipe(
        existingId: String?,
        authorName: String,
        name: String,
        icon: String,
        description: String,
        minutes: Int,
        servings: Int,
        visibility: String,
        tags: List<String>,
        ingredients: List<RecipeIngredient>,
        steps: List<String>,
        photoBase64: String?
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(120)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Tarif adı boş olamaz."))
        if (ingredients.isEmpty()) return Result.failure(IllegalArgumentException("En az bir malzeme ekleyin."))
        val cleanSteps = steps.map { it.trim() }.filter { it.isNotBlank() }.take(40)
        if (cleanSteps.isEmpty()) return Result.failure(IllegalArgumentException("En az bir yapılış adımı ekleyin."))

        val cleanIngredients = ingredients.take(60).map { ing ->
            buildMap<String, Any> {
                if (!ing.catalogId.isNullOrBlank()) put("catalogId", ing.catalogId.take(64))
                put("name", ing.name.trim().take(80))
                put("grams", ing.grams.coerceIn(1.0, 100_000.0))
                put("displayAmount", ing.displayAmount.trim().ifBlank { TurkishCatalog.formatGrams(ing.grams) }.take(40))
            }
        }

        val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        val safeVisibility = if (visibility == "private") "private" else "public"
        val safePhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
        val targetId = existingId ?: newId()
        val path = "recipes/$targetId"

        return try {
            val ref = db.collection("recipes").document(targetId)
            if (existingId == null) {
                val createMap = buildMap<String, Any> {
                    put("authorId", uid)
                    put("authorName", authorName.trim().ifBlank { "Mutfak Şefi" }.take(40))
                    put("name", cleanName)
                    put("icon", icon.ifBlank { "🍲" }.take(16))
                    put("description", description.trim().take(600))
                    put("minutes", minutes.coerceIn(1, 1440))
                    put("servings", servings.coerceIn(1, 50))
                    put("visibility", safeVisibility)
                    put("tags", cleanTags)
                    put("ingredients", cleanIngredients)
                    put("steps", cleanSteps)
                    if (safePhoto != null) put("photoBase64", safePhoto)
                    put("likeCount", 0L)
                    put("commentCount", 0L)
                    put("madeCount", 0L)
                    put("ratingCount", 0L)
                    put("ratingSum", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(createMap).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("authorName", authorName.trim().ifBlank { "Mutfak Şefi" }.take(40))
                    put("name", cleanName)
                    put("icon", icon.ifBlank { "🍲" }.take(16))
                    put("description", description.trim().take(600))
                    put("minutes", minutes.coerceIn(1, 1440))
                    put("servings", servings.coerceIn(1, 50))
                    put("visibility", safeVisibility)
                    put("tags", cleanTags)
                    put("ingredients", cleanIngredients)
                    put("steps", cleanSteps)
                    if (safePhoto != null) {
                        put("photoBase64", safePhoto)
                    } else {
                        put("photoBase64", FieldValue.delete())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updateMap).await()
            }
            Result.success(targetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId == null) OperationType.CREATE else OperationType.UPDATE
            Result.failure(IllegalStateException(handleFirestoreError(e, op, path), e))
        }
    }

    suspend fun deleteRecipe(recipeId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "recipes/$recipeId"
        return try {
            db.collection("recipes").document(recipeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    // --- Likes, Ratings, Comments ---

    fun observeMyLikes(uid: String): Flow<Set<String>> =
        db.collection("likes")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull {
                    it.toObject(RecipeLike::class.java)?.recipeId
                }.toSet()
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "likes?userId=$uid") }

    fun observeMyRatings(uid: String): Flow<Map<String, Int>> =
        db.collection("ratings")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull {
                    it.toObject(RecipeRating::class.java)
                }.associate { it.recipeId to it.stars }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "ratings?userId=$uid") }

    suspend fun toggleLike(
        recipeId: String,
        recipeAuthorId: String,
        currentlyLiked: Boolean,
        builtIn: Boolean
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (builtIn) {
            return Result.failure(IllegalArgumentException("Hazır tarifler yerine topluluk tariflerini beğenebilirsiniz."))
        }
        if (recipeAuthorId == uid) {
            return Result.failure(IllegalArgumentException("Kendi tarifinizi beğenemezsiniz."))
        }
        val likeId = "${recipeId}_${uid}"
        val likeRef = db.collection("likes").document(likeId)
        val recipeRef = db.collection("recipes").document(recipeId)
        return try {
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    recipeRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "recipeId" to recipeId,
                        "recipeAuthorId" to recipeAuthorId,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    recipeRef,
                    mapOf(
                        "likeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, "likes/$likeId"), e))
        }
    }

    suspend fun rateRecipe(
        recipeId: String,
        recipeAuthorId: String,
        stars: Int,
        previousStars: Int?,
        builtIn: Boolean
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (builtIn) {
            return Result.failure(IllegalArgumentException("Hazır tarifler yerine topluluk tariflerini puanlayabilirsiniz."))
        }
        if (recipeAuthorId == uid) {
            return Result.failure(IllegalArgumentException("Kendi tarifinizi puanlayamazsınız."))
        }
        val safeStars = stars.coerceIn(1, 5)
        val ratingId = "${recipeId}_${uid}"
        val ratingRef = db.collection("ratings").document(ratingId)
        val recipeRef = db.collection("recipes").document(recipeId)
        return try {
            val batch = db.batch()
            if (previousStars == null) {
                batch.set(
                    ratingRef,
                    mapOf(
                        "recipeId" to recipeId,
                        "recipeAuthorId" to recipeAuthorId,
                        "userId" to uid,
                        "stars" to safeStars,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    recipeRef,
                    mapOf(
                        "ratingCount" to FieldValue.increment(1L),
                        "ratingSum" to FieldValue.increment(safeStars.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val delta = (safeStars - previousStars).toLong()
                batch.update(
                    ratingRef,
                    mapOf(
                        "stars" to safeStars,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    recipeRef,
                    mapOf(
                        "ratingSum" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, "ratings/$ratingId"), e))
        }
    }

    fun observeComments(
        recipeId: String,
        recipeVisibility: String,
        recipeAuthorId: String
    ): Flow<List<RecipeComment>> {
        val uid = currentUser()?.uid.orEmpty()
        val col = db.collection("recipes").document(recipeId).collection("comments")
        val query = if (recipeVisibility == "public") {
            col.whereEqualTo("recipeVisibility", "public")
        } else {
            col.whereEqualTo("recipeAuthorId", recipeAuthorId.ifBlank { uid })
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(RecipeComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "recipes/$recipeId/comments") }
    }

    suspend fun addComment(
        recipeId: String,
        recipeAuthorId: String,
        recipeVisibility: String,
        authorName: String,
        text: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(500)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Yorum boş olamaz."))
        val commentId = newId()
        val commentRef = db.collection("recipes").document(recipeId).collection("comments").document(commentId)
        val recipeRef = db.collection("recipes").document(recipeId)
        return try {
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "recipeId" to recipeId,
                    "recipeAuthorId" to recipeAuthorId,
                    "recipeVisibility" to if (recipeVisibility == "private") "private" else "public",
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mutfak Üyesi" }.take(40),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                recipeRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    handleFirestoreError(e, OperationType.CREATE, "recipes/$recipeId/comments/$commentId"),
                    e
                )
            )
        }
    }

    suspend fun deleteComment(
        recipeId: String,
        commentId: String,
        currentCommentCount: Long
    ): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val commentRef = db.collection("recipes").document(recipeId).collection("comments").document(commentId)
        val recipeRef = db.collection("recipes").document(recipeId)
        return try {
            val batch = db.batch()
            batch.delete(commentRef)
            if (currentCommentCount > 0L) {
                batch.update(
                    recipeRef,
                    mapOf(
                        "commentCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    handleFirestoreError(e, OperationType.DELETE, "recipes/$recipeId/comments/$commentId"),
                    e
                )
            )
        }
    }

    // --- Cooks ("Yaptım") ---

    fun observePublicCooks(): Flow<List<CookLog>> =
        db.collection("cooks")
            .whereIn("verification", listOf("bekliyor", "onaylandi"))
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CookLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "cooks?verification=public") }

    fun observeMyCooks(uid: String): Flow<List<CookLog>> =
        db.collection("cooks")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CookLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "cooks?userId=$uid") }

    suspend fun submitCookLog(
        recipeId: String,
        recipeName: String,
        recipeAuthorId: String,
        builtIn: Boolean,
        userName: String,
        note: String?,
        photoBase64: String?,
        aiVerdict: String?,
        aiConfidence: Int?
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cookId = newId()
        val path = "cooks/$cookId"
        return try {
            val data = buildMap<String, Any> {
                put("recipeId", recipeId.take(128))
                put("recipeName", recipeName.trim().take(120))
                put("recipeAuthorId", recipeAuthorId.ifBlank { "mutfak_system" }.take(128))
                put("userId", uid)
                put("userName", userName.trim().ifBlank { "Mutfak Şefi" }.take(40))
                if (!note.isNullOrBlank()) put("note", note.trim().take(300))
                val safePhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
                if (safePhoto != null) put("photoBase64", safePhoto)
                put("verification", "bekliyor")
                if (!aiVerdict.isNullOrBlank()) put("aiVerdict", aiVerdict.trim().take(300))
                if (aiConfidence != null) put("aiConfidence", aiConfidence.coerceIn(0, 100))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(db.collection("cooks").document(cookId), data)
            if (!builtIn) {
                batch.update(
                    db.collection("recipes").document(recipeId),
                    mapOf(
                        "madeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    suspend fun moderateCook(cookId: String, status: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (status !in listOf("bekliyor", "onaylandi", "reddedildi")) {
            return Result.failure(IllegalArgumentException("Geçersiz durum."))
        }
        val path = "cooks/$cookId"
        return try {
            db.collection("cooks").document(cookId).update(
                mapOf(
                    "verification" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }

    suspend fun deleteCook(cookId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "cooks/$cookId"
        return try {
            db.collection("cooks").document(cookId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, path), e))
        }
    }

    // --- Reports ---

    fun observeReports(uid: String, bootstrappedMod: Boolean): Flow<List<ContentReport>> {
        val query = if (bootstrappedMod) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", uid)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { unwrapFirestoreError(it, OperationType.LIST, "reports") }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        parentId: String?,
        reason: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanReason = reason.trim().take(300)
        if (cleanReason.isBlank()) return Result.failure(IllegalArgumentException("Şikayet nedeni yazın."))
        val reportId = newId()
        val path = "reports/$reportId"
        return try {
            val data = buildMap<String, Any> {
                put("reporterId", uid)
                put("targetType", targetType)
                put("targetId", targetId.take(128))
                if (!parentId.isNullOrBlank()) put("parentId", parentId.take(128))
                put("reason", cleanReason)
                put("status", "acik")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("reports").document(reportId).set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    suspend fun resolveReport(
        report: ContentReport,
        removeTarget: Boolean
    ): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "reports/${report.id}"
        return try {
            val batch = db.batch()
            val newStatus = if (removeTarget) "kaldirildi" else "kapali"
            batch.update(
                db.collection("reports").document(report.id),
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (removeTarget) {
                when (report.targetType) {
                    "recipe" -> batch.delete(db.collection("recipes").document(report.targetId))
                    "cook" -> batch.delete(db.collection("cooks").document(report.targetId))
                    "comment" -> {
                        val pId = report.parentId
                        if (!pId.isNullOrBlank()) {
                            batch.delete(
                                db.collection("recipes").document(pId)
                                    .collection("comments").document(report.targetId)
                            )
                        }
                    }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }
}
