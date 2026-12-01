package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.LightingPreset
import com.example.model.MaterialPreset
import com.example.model.RenderModelTier
import com.example.model.RenderStyle
import com.example.model.ResolutionOption
import com.example.model.SceneAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "CloudRenderService"
private const val RENDER_TIMEOUT_EFFICIENT_MS = 60_000L
private const val RENDER_TIMEOUT_PRO_MS = 90_000L
private const val ANALYSIS_TIMEOUT_MS = 45_000L
private const val MAX_INPUT_DIMENSION_PX = 1536

data class RenderPromptBundle(
    val fullPrompt: String,
    val style: RenderStyle,
    val lighting: LightingPreset,
    val material: MaterialPreset,
    val modelTier: RenderModelTier,
    val aspectRatio: AspectRatioOption,
    val resolution: ResolutionOption,
    val customPrompt: String
)

class CloudRenderService {

    private val analyzerModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "detectedSubject" to Schema.string(
                    description = "Short Indonesian description of the main 3D subject in the base image"
                ),
                "baseInputType" to Schema.string(
                    description = "Detected base format such as Model Clay 3D, Wireframe CAD, Sketsa Arsitektur, or Render Awal"
                ),
                "recommendedPrompt" to Schema.string(
                    description = "Concise Indonesian photorealistic enhancement details (15-30 words) describing surface textures, atmosphere, and environment"
                ),
                "recommendedStyleId" to Schema.enumeration(
                    values = RenderStyle.entries.map { it.id },
                    description = "Best matching RenderStyle ID"
                ),
                "recommendedLightingId" to Schema.enumeration(
                    values = LightingPreset.entries.map { it.id },
                    description = "Best matching LightingPreset ID"
                ),
                "recommendedMaterialId" to Schema.enumeration(
                    values = MaterialPreset.entries.map { it.id },
                    description = "Best matching MaterialPreset ID"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun analyzeBaseImage(baseBitmap: Bitmap): SceneAnalysisResult {
        val optimizedBitmap = withContext(Dispatchers.Default) {
            downscaleForCloud(baseBitmap, maxDimension = 1024)
        }
        return try {
            val response = withTimeout(ANALYSIS_TIMEOUT_MS) {
                analyzerModel.generateContent(
                    content {
                        image(optimizedBitmap)
                        text(
                            "Analisis gambar dasar 3D / sketsa ini untuk diubah menjadi render fotorealistis. " +
                                "Identifikasi objek utama, jenis input dasar, dan rekomendasikan gaya render, pencahayaan, material, " +
                                "serta detail prompt tambahan dalam Bahasa Indonesia yang presisi."
                        )
                    }
                )
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Analisis AI mengembalikan respons kosong.")
            val json = JSONObject(rawJson)
            SceneAnalysisResult(
                detectedSubject = json.optString("detectedSubject", "Objek 3D"),
                baseInputType = json.optString("baseInputType", "Gambar Dasar 3D"),
                recommendedPrompt = json.optString("recommendedPrompt", ""),
                recommendedStyleId = json.optString("recommendedStyleId", RenderStyle.STUDIO_PHOTOREAL.id),
                recommendedLightingId = json.optString("recommendedLightingId", LightingPreset.GOLDEN_HOUR.id),
                recommendedMaterialId = json.optString("recommendedMaterialId", MaterialPreset.AUTO_FROM_SCENE.id)
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scene analysis timed out", e)
            throw IllegalStateException("Analisis gambar dasar melebihi batas waktu. Silakan coba lagi.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene analysis failed", e)
            throw IllegalStateException(
                mapFirebaseError(e, "Gagal menganalisis gambar dasar."),
                e
            )
        }
    }

    suspend fun renderToPhotorealistic(
        baseBitmap: Bitmap,
        bundle: RenderPromptBundle
    ): Bitmap {
        val optimizedBitmap = withContext(Dispatchers.Default) {
            downscaleForCloud(baseBitmap, maxDimension = MAX_INPUT_DIMENSION_PX)
        }

        val imageModel = createImageModel(
            modelName = bundle.modelTier.modelName,
            aspectRatio = bundle.aspectRatio,
            resolution = bundle.resolution
        )

        val timeoutMs = if (bundle.modelTier == RenderModelTier.STUDIO_PRO ||
            bundle.resolution == ResolutionOption.RES_2K
        ) {
            RENDER_TIMEOUT_PRO_MS
        } else {
            RENDER_TIMEOUT_EFFICIENT_MS
        }

        return try {
            val response = withTimeout(timeoutMs) {
                imageModel.generateContent(
                    content {
                        image(optimizedBitmap)
                        text(bundle.fullPrompt)
                    }
                )
            }

            val renderedBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image

            renderedBitmap ?: throw IllegalStateException(
                "Model cloud tidak mengembalikan hasil gambar. Coba sesuaikan prompt atau rasio aspek."
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud 3D rendering timed out after ${timeoutMs}ms", e)
            throw IllegalStateException(
                "Pemrosesan render cloud melebihi batas waktu (${timeoutMs / 1000} detik). Coba gunakan mode Cloud Efisien atau resolusi 1K.",
                e
            )
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Quota exceeded during rendering", e)
            throw IllegalStateException(
                "Kuota API AI cloud terlampaui untuk sementara. Pastikan proyek Firebase aktif pada paket Blaze atau coba beberapa saat lagi.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud 3D rendering failed", e)
            throw IllegalStateException(
                mapFirebaseError(e, "Gagal memproses render 3D fotorealistis."),
                e
            )
        }
    }

    private fun createImageModel(
        modelName: String,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption
    ) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.toSdkAspectRatio())
                .setImageSize(resolution.toSdkImageSize())
                .build()
        }
    )

    fun buildRenderPrompt(
        style: RenderStyle,
        lighting: LightingPreset,
        material: MaterialPreset,
        modelTier: RenderModelTier,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption,
        customPrompt: String
    ): RenderPromptBundle {
        val cleanedCustom = customPrompt.trim()
        val directive = buildString {
            append(
                "Transform this base 3D image, clay model, wireframe, or architectural/product sketch " +
                    "into a breathtaking, 100% photorealistic photograph while strictly preserving the exact " +
                    "3D geometry, proportions, camera angle, perspective, and object placement of the uploaded base image. "
            )
            append("Remove any wireframe lines, gray clay shading, viewport grid, or unfinished blockout artifacts. ")
            append("Render Style: ${style.promptDirective}. ")
            append("Lighting & Atmosphere: ${lighting.promptDirective}. ")
            append("Surface Materials & PBR Textures: ${material.promptDirective}. ")
            if (cleanedCustom.isNotBlank()) {
                append("Additional user art direction: $cleanedCustom. ")
            }
            append(
                "Output must look like a real high-resolution photograph captured on a full-frame camera " +
                    "with natural global illumination, physically accurate shadows, ray-traced reflections, and crisp micro-textures."
            )
        }

        return RenderPromptBundle(
            fullPrompt = directive,
            style = style,
            lighting = lighting,
            material = material,
            modelTier = modelTier,
            aspectRatio = aspectRatio,
            resolution = resolution,
            customPrompt = cleanedCustom
        )
    }

    private fun downscaleForCloud(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        val longest = max(width, height)
        if (longest <= maxDimension) return source

        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }

    private fun mapFirebaseError(error: Exception, fallback: String): String {
        val msg = error.localizedMessage.orEmpty()
        return when {
            msg.contains("403") || msg.contains("AppCheck", ignoreCase = true) ->
                "Verifikasi keamanan App Check (403) gagal. Pastikan aplikasi terhubung ke layanan Firebase AI Logic."
            msg.contains("billing", ignoreCase = true) || msg.contains("Blaze", ignoreCase = true) ->
                "Model generasi gambar memerlukan proyek Firebase pada paket Blaze (pay-as-you-go)."
            msg.contains("network", ignoreCase = true) || msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Koneksi internet tidak stabil. Periksa jaringan Anda lalu coba render ulang."
            msg.isNotBlank() -> msg
            else -> fallback
        }
    }
}

private fun AspectRatioOption.toSdkAspectRatio(): AspectRatio = when (this) {
    AspectRatioOption.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
    AspectRatioOption.LANDSCAPE_4_3 -> AspectRatio.LANDSCAPE_4x3
    AspectRatioOption.LANDSCAPE_16_9 -> AspectRatio.LANDSCAPE_16x9
    AspectRatioOption.PORTRAIT_3_4 -> AspectRatio.PORTRAIT_3x4
    AspectRatioOption.PORTRAIT_9_16 -> AspectRatio.PORTRAIT_9x16
}

private fun ResolutionOption.toSdkImageSize(): ImageSize = when (this) {
    ResolutionOption.RES_1K -> ImageSize.SIZE_1K
    ResolutionOption.RES_2K -> ImageSize.SIZE_2K
}
