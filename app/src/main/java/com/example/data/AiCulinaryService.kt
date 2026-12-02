package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiVerificationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCulinaryService"

class AiCulinaryService {

    private val verificationSchema = Schema.obj(
        properties = mapOf(
            "matchesRecipe" to Schema.boolean(
                description = "True if the photo plausibly shows the named cooked dish or its ingredients"
            ),
            "confidence" to Schema.integer(
                description = "Confidence percentage between 0 and 100"
            ),
            "summaryTr" to Schema.string(
                description = "Short 1-2 sentence Turkish evaluation helpful for the user and moderator"
            )
        )
    )

    private val visionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verificationSchema
            }
        )
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun verifyCookPhoto(
        recipeName: String,
        ingredientNames: List<String>,
        photoBitmap: Bitmap
    ): Result<AiVerificationResult> {
        return try {
            val prompt = buildString {
                append("Kullanıcı '$recipeName' tarifini pişirdiğini belirterek bu fotoğrafı yükledi. ")
                if (ingredientNames.isNotEmpty()) {
                    append("Tarifin başlıca malzemeleri: ${ingredientNames.joinToString(", ")}. ")
                }
                append("Fotoğraf gerçekten pişirilmiş bir yemeği ve bu tarife uygun bir tabağı/tencereyi gösteriyor mu? ")
                append("Türkçe kısa, yapıcı ve moderatöre yardımcı bir ön kontrol özeti yaz.")
            }

            val response = withTimeout(60_000L) {
                visionModel.generateContent(
                    content {
                        image(photoBitmap)
                        text(prompt)
                    }
                )
            }

            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Yapay zekâ boş yanıt döndürdü."))

            val obj = JSONObject(rawJson)
            val matches = obj.optBoolean("matchesRecipe", false)
            val confidence = obj.optInt("confidence", 50).coerceIn(0, 100)
            val summary = obj.optString("summaryTr", "Fotoğraf ön kontrolü tamamlandı.")
                .take(280)

            Result.success(
                AiVerificationResult(
                    matchesRecipe = matches,
                    confidence = confidence,
                    summaryTr = summary
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision verification timed out", e)
            Result.failure(IllegalStateException("Görsel doğrulama zaman aşımına uğradı (60 sn)."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision verification failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Görsel doğrulama yapılamadı."))
        }
    }

    suspend fun generateRecipeImage(
        recipeName: String,
        description: String
    ): Result<Bitmap> {
        return try {
            val prompt = "Appetizing editorial overhead food photography of Turkish dish '$recipeName'. " +
                "$description. Served in a warm ceramic dish on a rustic wooden kitchen table, natural daylight, no text."
            val response = withTimeout(60_000L) {
                imageGenModel.generateContent(prompt)
            }
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<com.google.firebase.ai.type.ImagePart>()
                ?.firstOrNull()?.image
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("Model görsel döndürmedi."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            Result.failure(IllegalStateException("Görsel üretimi zaman aşımına uğradı (60 sn)."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded", e)
            Result.failure(IllegalStateException("Görsel üretimi kota sınırına ulaşıldı. Daha sonra tekrar deneyin."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Görsel üretilemedi."))
        }
    }
}
